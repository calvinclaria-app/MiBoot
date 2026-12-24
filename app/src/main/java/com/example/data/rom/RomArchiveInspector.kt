package com.example.data.rom

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.core.model.CheckStatus
import com.example.core.model.PackageType
import com.example.core.model.ParsedScriptSummary
import com.example.core.model.RomImageEntry
import com.example.core.model.RomManifest
import com.example.core.model.StructuredError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Inspects Fastboot ROM archives (.tgz / .tar.gz), classifies Recovery/OTA .zip files,
 * and scans pre-extracted SAF folders. Never executes scripts inside ROM packages.
 */
class RomArchiveInspector(private val context: Context) {

    suspend fun inspectArchiveUri(
        uri: Uri,
        computeImageHashes: Boolean = true,
        onProgress: (String) -> Unit = {}
    ): RomManifest = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "rom_archive"
        val lowerName = displayName.lowercase()

        if (lowerName.endsWith(".zip")) {
            return@withContext inspectZipPackage(uri, displayName)
        }

        if (!lowerName.endsWith(".tgz") && !lowerName.endsWith(".tar.gz") && !lowerName.endsWith(".tar")) {
            return@withContext RomManifest(
                sourceLabel = displayName,
                isArchive = true,
                packageType = if (lowerName.endsWith(".img")) PackageType.SINGLE_IMAGE else PackageType.UNKNOWN,
                codenameCandidate = extractCodenameFromName(displayName),
                regionCandidate = extractRegionFromName(displayName),
                androidVersionCandidate = null,
                hyperOsVersionCandidate = extractHyperOsHint(displayName),
                hasImagesFolder = false,
                images = emptyList(),
                scripts = emptyList(),
                androidInfoText = null,
                sha256ManifestFound = false,
                errors = listOf(
                    StructuredError(
                        code = "UNSUPPORTED_ARCHIVE",
                        whatHappened = "Seçilen dosya desteklenen bir Fastboot TGZ/TAR.GZ arşivi değil ($displayName).",
                        possibleCause = "Tekil bir IMG, Recovery ZIP veya farklı biçimde bir dosya seçilmiş olabilir.",
                        safeNextStep = "Fastboot ROM için .tgz/.tar.gz arşivi veya çıkarılmış ROM klasörünü seçin. Tekil boot.img için Root modülünü kullanın."
                    )
                )
            )
        }

        val images = mutableListOf<RomImageEntry>()
        val scripts = mutableListOf<ParsedScriptSummary>()
        var androidInfo: String? = null
        var hasImagesFolder = false
        var shaManifestFound = false
        val expectedHashes = mutableMapOf<String, String>()
        val errors = mutableListOf<StructuredError>()
        val warnings = mutableListOf<String>()

        val archiveSizeBytes = queryFileSize(uri)
        val freeBytes = queryAvailableStorageBytes()
        if (freeBytes in 0 until LOW_STORAGE_THRESHOLD_BYTES) {
            warnings.add(
                "Depolama boş alanı düşük (${formatBytes(freeBytes)}). Büyük ROM arşivlerini çıkarmadan veya doğrulamadan önce yer açın."
            )
        }

        try {
            val rawStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("SAF akışı açılamadı.")

            rawStream.use { input ->
                val buffered = BufferedInputStream(input, 64 * 1024)
                val tarStream = if (lowerName.endsWith(".tar")) {
                    TarArchiveInputStream(buffered)
                } else {
                    TarArchiveInputStream(GzipCompressorInputStream(buffered))
                }

                tarStream.use { tar ->
                    var entry = tar.nextEntry
                    var entryCount = 0
                    var totalDeclaredBytes = 0L
                    while (entry != null) {
                        entryCount++
                        if (entryCount > MAX_ARCHIVE_ENTRIES) {
                            errors.add(
                                StructuredError(
                                    code = "ARCHIVE_BOMB_ENTRY_LIMIT",
                                    whatHappened = "Arşiv izin verilen maksimum dosya sayısını ($MAX_ARCHIVE_ENTRIES) aştı.",
                                    possibleCause = "Bozuk veya aşırı büyütülmüş (archive bomb) bir arşiv seçilmiş olabilir.",
                                    safeNextStep = "Arşiv taraması durduruldu. Yalnızca resmî Xiaomi Fastboot ROM arşivini kullanın."
                                )
                            )
                            break
                        }

                        if (entry.isSymbolicLink || entry.isLink) {
                            errors.add(
                                StructuredError(
                                    code = "ARCHIVE_SYMLINK_BLOCKED",
                                    whatHappened = "Arşiv içinde sembolik/sert bağlantı (symlink/link) tespit edildi: ${entry.name}",
                                    possibleCause = "Güvenli olmayan veya değiştirilmiş bir arşiv paketlenmiş olabilir.",
                                    safeNextStep = "Arşiv içeriği güvenilmez kabul edildi; bu paketi kullanmayın."
                                )
                            )
                            entry = tar.nextEntry
                            continue
                        }

                        val normPath = validateArchiveEntryPath(entry.name)
                        if (normPath == null) {
                            errors.add(
                                StructuredError(
                                    code = "ARCHIVE_PATH_TRAVERSAL",
                                    whatHappened = "Güvensiz arşiv yolu (path traversal / mutlak yol) engellendi: ${entry.name}",
                                    possibleCause = "Arşivde '..' veya kök dizin yolu barındıran zararlı/hatalı bir kayıt bulunuyor.",
                                    safeNextStep = "Tarama güvenliğiniz için durduruldu. Yalnızca doğrulanmış resmî arşivi kullanın."
                                )
                            )
                            break
                        }

                        if (entry.size > 0L) {
                            totalDeclaredBytes += entry.size
                            if (isExcessiveExpansion(archiveSizeBytes, totalDeclaredBytes)) {
                                errors.add(
                                    StructuredError(
                                        code = "ARCHIVE_BOMB_RATIO",
                                        whatHappened = "Arşiv açılma boyutu veya sıkıştırma oranı güvenli sınırı aştı (${formatBytes(totalDeclaredBytes)}).",
                                        possibleCause = "Aşırı sıkıştırılmış (archive bomb) veya hatalı üst veriye sahip bir arşiv olabilir.",
                                        safeNextStep = "Tarama durduruldu. Arşiv boyutunu ve kaynağını doğrulayın."
                                    )
                                )
                                break
                            }
                        }

                        val fileName = normPath.substringAfterLast('/')
                        val lowerPath = normPath.lowercase()

                        if (lowerPath.contains("/images/") || lowerPath.startsWith("images/")) {
                            hasImagesFolder = true
                        }

                        if (!entry.isDirectory) {
                            when {
                                fileName.equals("android-info.txt", ignoreCase = true) -> {
                                    androidInfo = readTextSafely(tar, 64 * 1024)
                                }
                                fileName.lowercase().startsWith("flash_all") &&
                                    (fileName.lowercase().endsWith(".bat") || fileName.lowercase().endsWith(".sh")) -> {
                                    onProgress("Betik güvenli ayrıştırılıyor: $fileName")
                                    val text = readTextSafely(tar, 256 * 1024)
                                    scripts.add(SafeBatchParser.parse(fileName, text))
                                }
                                fileName.lowercase().contains("sha256") || fileName.lowercase().endsWith(".md5") -> {
                                    shaManifestFound = true
                                    val text = readTextSafely(tar, 256 * 1024)
                                    if (fileName.lowercase().contains("sha256")) {
                                        expectedHashes.putAll(parseSha256Manifest(text))
                                    }
                                }
                                isImageFile(lowerPath, fileName.lowercase()) -> {
                                    onProgress("İmaj taranıyor: $fileName")
                                    val size = entry.size
                                    val hash = if (computeImageHashes && size in 1..MAX_HASH_SIZE_BYTES) {
                                        computeSha256(tar, entrySizeLimit = size)
                                    } else {
                                        null
                                    }
                                    val status = when {
                                        size <= 0L -> CheckStatus.FAIL
                                        hash == null && size > MAX_HASH_SIZE_BYTES -> CheckStatus.WARNING
                                        else -> CheckStatus.PASS
                                    }
                                    val note = when {
                                        size <= 0L -> "Boş veya okunamayan boyut"
                                        hash == null && size > MAX_HASH_SIZE_BYTES ->
                                            "Büyük imaj (${formatBytes(size)}) — tam tarama belleği korumak için atlandı"
                                        else -> "Arşiv içinden okundu (${formatBytes(size)})"
                                    }
                                    images.add(
                                        RomImageEntry(
                                            relativePath = normPath,
                                            fileName = fileName,
                                            sizeBytes = size,
                                            readable = size > 0L,
                                            sha256 = hash,
                                            status = status,
                                            note = note
                                        )
                                    )
                                }
                            }
                        }
                        entry = tar.nextEntry
                    }
                }
            }
        } catch (e: Exception) {
            errors.add(
                StructuredError(
                    code = "ARCHIVE_READ_FAILED",
                    whatHappened = "ROM arşivi okunamadı veya akış kesildi: ${e.message ?: "Bilinmeyen hata"}",
                    possibleCause = "İndirme yarım kalmış, dosya bozuk veya depolama sağlayıcısı bağlantısı kesilmiş olabilir.",
                    safeNextStep = "ROM paketini resmî kaynaktan yeniden indirin ve yerel depolamadan seçerek tekrar tarayın."
                )
            )
        }

        val codename = scripts.firstNotNullOfOrNull { it.targetProductCheck }
            ?: extractCodenameFromAndroidInfo(androidInfo)
            ?: extractCodenameFromName(displayName)

        val packageType = if (hasImagesFolder && (scripts.isNotEmpty() || images.isNotEmpty())) {
            PackageType.FASTBOOT_ROM
        } else {
            PackageType.UNKNOWN
        }

        if (!shaManifestFound) {
            warnings.add("Arşiv içinde SHA-256 manifesti bulunmadı. Hesaplanan hash değerlerini resmî sağlayıcı değeriyle elle karşılaştırın.")
        }

        return@withContext RomManifest(
            sourceLabel = displayName,
            isArchive = true,
            packageType = packageType,
            codenameCandidate = codename,
            regionCandidate = extractRegionFromName(displayName),
            androidVersionCandidate = extractAndroidVersion(displayName, androidInfo),
            hyperOsVersionCandidate = extractHyperOsHint(displayName),
            hasImagesFolder = hasImagesFolder,
            images = images.sortedBy { it.fileName.lowercase() },
            scripts = scripts.sortedBy { it.fileName.lowercase() },
            androidInfoText = androidInfo,
            sha256ManifestFound = shaManifestFound,
            expectedSha256Map = expectedHashes,
            errors = errors,
            warnings = warnings
        )
    }

    suspend fun inspectFolderUri(
        treeUri: Uri,
        onProgress: (String) -> Unit = {}
    ): RomManifest = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri)
        val folderName = root?.name ?: "Seçilen ROM Klasörü"
        if (root == null || !root.isDirectory || !root.canRead()) {
            return@withContext RomManifest(
                sourceLabel = folderName,
                isArchive = false,
                packageType = PackageType.UNKNOWN,
                codenameCandidate = null,
                regionCandidate = null,
                androidVersionCandidate = null,
                hyperOsVersionCandidate = null,
                hasImagesFolder = false,
                images = emptyList(),
                scripts = emptyList(),
                androidInfoText = null,
                sha256ManifestFound = false,
                errors = listOf(
                    StructuredError(
                        code = "FOLDER_UNREADABLE",
                        whatHappened = "Seçilen ROM klasörü okunamıyor.",
                        possibleCause = "SAF klasör izni verilmemiş veya klasör taşınmış/silinmiş olabilir.",
                        safeNextStep = "Çıkarılmış Fastboot ROM ana klasörünü (images/ ve flash_all.bat içeren) yeniden seçin."
                    )
                )
            )
        }

        val images = mutableListOf<RomImageEntry>()
        val scripts = mutableListOf<ParsedScriptSummary>()
        var androidInfo: String? = null
        var hasImagesFolder = false
        var shaManifestFound = false
        val expectedHashes = mutableMapOf<String, String>()
        val warnings = mutableListOf<String>()

        root.listFiles().forEach { child ->
            val name = child.name ?: return@forEach
            val lower = name.lowercase()
            when {
                child.isDirectory && lower == "images" -> {
                    hasImagesFolder = true
                    child.listFiles().forEach { imgFile ->
                        val imgName = imgFile.name ?: return@forEach
                        val imgLower = imgName.lowercase()
                        if (imgFile.isFile && (imgLower.endsWith(".img") || imgLower.endsWith(".bin") || imgLower.endsWith(".mbn") || imgLower.endsWith(".elf"))) {
                            onProgress("İmaj doğrulanıyor: $imgName")
                            val size = imgFile.length()
                            val readable = imgFile.canRead()
                            val hash = if (readable && size in 1..MAX_HASH_SIZE_BYTES) {
                                runCatching {
                                    context.contentResolver.openInputStream(imgFile.uri)?.use { computeSha256(it) }
                                }.getOrNull()
                            } else null
                            images.add(
                                RomImageEntry(
                                    relativePath = "images/$imgName",
                                    fileName = imgName,
                                    sizeBytes = size,
                                    readable = readable,
                                    sha256 = hash,
                                    status = when {
                                        !readable || size <= 0L -> CheckStatus.FAIL
                                        hash == null && size > MAX_HASH_SIZE_BYTES -> CheckStatus.WARNING
                                        else -> CheckStatus.PASS
                                    },
                                    note = if (hash == null && size > MAX_HASH_SIZE_BYTES) {
                                        "Büyük dosya (${formatBytes(size)}) — performans için tam hash atlandı"
                                    } else {
                                        "Okunabilir (${formatBytes(size)})"
                                    }
                                )
                            )
                        } else if (imgName.equals("android-info.txt", ignoreCase = true)) {
                            androidInfo = context.contentResolver.openInputStream(imgFile.uri)?.use {
                                readTextSafely(it, 64 * 1024)
                            }
                        }
                    }
                }
                child.isFile && lower == "android-info.txt" -> {
                    androidInfo = context.contentResolver.openInputStream(child.uri)?.use {
                        readTextSafely(it, 64 * 1024)
                    }
                }
                child.isFile && lower.startsWith("flash_all") && (lower.endsWith(".bat") || lower.endsWith(".sh")) -> {
                    onProgress("Betik güvenli ayrıştırılıyor: $name")
                    val text = context.contentResolver.openInputStream(child.uri)?.use {
                        readTextSafely(it, 256 * 1024)
                    }.orEmpty()
                    scripts.add(SafeBatchParser.parse(name, text))
                }
                child.isFile && lower.contains("sha256") -> {
                    shaManifestFound = true
                    val text = context.contentResolver.openInputStream(child.uri)?.use {
                        readTextSafely(it, 256 * 1024)
                    }.orEmpty()
                    expectedHashes.putAll(parseSha256Manifest(text))
                }
            }
        }

        if (!shaManifestFound) {
            warnings.add("Klasörde SHA-256 manifesti bulunamadı. Tek başına hash bütünlüğü ROM'un resmî olduğunu kanıtlamaz.")
        }

        val codename = scripts.firstNotNullOfOrNull { it.targetProductCheck }
            ?: extractCodenameFromAndroidInfo(androidInfo)
            ?: extractCodenameFromName(folderName)

        return@withContext RomManifest(
            sourceLabel = folderName,
            isArchive = false,
            packageType = if (hasImagesFolder) PackageType.FASTBOOT_ROM else PackageType.UNKNOWN,
            codenameCandidate = codename,
            regionCandidate = extractRegionFromName(folderName),
            androidVersionCandidate = extractAndroidVersion(folderName, androidInfo),
            hyperOsVersionCandidate = extractHyperOsHint(folderName),
            hasImagesFolder = hasImagesFolder,
            images = images.sortedBy { it.fileName.lowercase() },
            scripts = scripts.sortedBy { it.fileName.lowercase() },
            androidInfoText = androidInfo,
            sha256ManifestFound = shaManifestFound,
            expectedSha256Map = expectedHashes,
            warnings = warnings
        )
    }

    private fun inspectZipPackage(uri: Uri, displayName: String): RomManifest {
        var hasPayloadBin = false
        var hasUpdaterScript = false
        var hasMetadata = false
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<StructuredError>()
        val archiveSizeBytes = queryFileSize(uri)

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    var entry = zip.nextEntry
                    var count = 0
                    var totalDeclaredBytes = 0L
                    while (entry != null && count < MAX_ZIP_SCAN_ENTRIES) {
                        val validPath = validateArchiveEntryPath(entry.name)
                        if (validPath == null) {
                            errors.add(
                                StructuredError(
                                    code = "ZIP_SLIP_BLOCKED",
                                    whatHappened = "ZIP arşivinde güvensiz dosya yolu engellendi: ${entry.name}",
                                    possibleCause = "ZIP slip / path traversal içeren zararlı veya bozuk arşiv olabilir.",
                                    safeNextStep = "Bu ZIP paketini kullanmayın; resmî kaynaktan yeniden indirin."
                                )
                            )
                            break
                        }
                        if (entry.size > 0L) {
                            totalDeclaredBytes += entry.size
                            if (isExcessiveExpansion(archiveSizeBytes, totalDeclaredBytes)) {
                                errors.add(
                                    StructuredError(
                                        code = "ZIP_BOMB_RATIO",
                                        whatHappened = "ZIP açılma boyutu veya oranı güvenli sınırı aştı (${formatBytes(totalDeclaredBytes)}).",
                                        possibleCause = "Aşırı sıkıştırılmış veya hatalı bir ZIP paketi olabilir.",
                                        safeNextStep = "ZIP taraması durduruldu."
                                    )
                                )
                                break
                            }
                        }
                        val lower = validPath.lowercase()
                        if (lower.endsWith("payload.bin")) hasPayloadBin = true
                        if (lower.contains("updater-script")) hasUpdaterScript = true
                        if (lower.contains("meta-inf/com/android/metadata")) hasMetadata = true
                        entry = zip.nextEntry
                        count++
                    }
                }
            }
        }

        val pkgType = when {
            hasPayloadBin || (hasMetadata && displayName.contains("ota", ignoreCase = true)) -> PackageType.OTA_PACKAGE
            hasUpdaterScript || hasMetadata -> PackageType.RECOVERY_ROM
            else -> PackageType.UNKNOWN
        }

        warnings.add("ZIP paketleri Fastboot ROM değildir; MiGoat Fastboot üzerinden yalnızca .tgz/.tar.gz veya çıkarılmış Fastboot klasörünü analiz eder.")

        return RomManifest(
            sourceLabel = displayName,
            isArchive = true,
            packageType = pkgType,
            codenameCandidate = extractCodenameFromName(displayName),
            regionCandidate = extractRegionFromName(displayName),
            androidVersionCandidate = extractAndroidVersion(displayName, null),
            hyperOsVersionCandidate = extractHyperOsHint(displayName),
            hasImagesFolder = false,
            images = emptyList(),
            scripts = emptyList(),
            androidInfoText = null,
            sha256ManifestFound = false,
            errors = errors,
            warnings = warnings
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
    }

    private fun queryAvailableStorageBytes(): Long {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes
        }.getOrDefault(-1L)
    }

    companion object {
        const val MAX_HASH_SIZE_BYTES = 256L * 1024L * 1024L // 256 MB cap during archive preview scan
        const val MAX_ARCHIVE_ENTRIES = 2000
        const val MAX_ZIP_SCAN_ENTRIES = 500
        const val MAX_TOTAL_UNCOMPRESSED_BYTES = 24L * 1024L * 1024L * 1024L // 24 GB safety ceiling
        const val MAX_DECOMPRESSION_RATIO = 100L
        const val LOW_STORAGE_THRESHOLD_BYTES = 512L * 1024L * 1024L // 512 MB warning threshold

        /**
         * Validates an archive entry path against ZIP slip / path traversal,
         * absolute paths, drive letters, and null bytes.
         * Returns the normalized safe relative path or null if rejected.
         */
        fun validateArchiveEntryPath(rawPath: String): String? {
            if (rawPath.isBlank() || rawPath.contains('\u0000')) return null
            val unified = rawPath.replace('\\', '/')
            if (unified.startsWith("/") || Regex("^[a-zA-Z]:").containsMatchIn(unified)) return null
            val stripped = unified.removePrefix("./").trimEnd('/')
            if (stripped.isEmpty()) return null
            val segments = stripped.split('/')
            if (segments.any { it == ".." || it == "." && segments.size > 1 }) return null
            return stripped
        }

        /**
         * Checks total uncompressed size and decompression ratio against known archive size
         * to guard against decompression bombs.
         */
        fun isExcessiveExpansion(compressedSizeBytes: Long, declaredUncompressedBytes: Long): Boolean {
            if (declaredUncompressedBytes > MAX_TOTAL_UNCOMPRESSED_BYTES) return true
            if (compressedSizeBytes > 0L && declaredUncompressedBytes > 64L * 1024L * 1024L) {
                if (declaredUncompressedBytes / compressedSizeBytes > MAX_DECOMPRESSION_RATIO) {
                    return true
                }
            }
            return false
        }

        fun isImageFile(lowerPath: String, lowerName: String): Boolean {
            return (lowerPath.contains("images/") || lowerName.endsWith(".img")) &&
                (lowerName.endsWith(".img") || lowerName.endsWith(".bin") || lowerName.endsWith(".mbn") || lowerName.endsWith(".elf"))
        }

        fun computeSha256(stream: InputStream, entrySizeLimit: Long? = null): String {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(64 * 1024)
            var totalRead = 0L
            while (true) {
                val maxRead = if (entrySizeLimit != null) {
                    minOf(buf.size.toLong(), entrySizeLimit - totalRead).toInt()
                } else {
                    buf.size
                }
                if (maxRead <= 0) break
                val n = stream.read(buf, 0, maxRead)
                if (n <= 0) break
                md.update(buf, 0, n)
                totalRead += n
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        fun readTextSafely(stream: InputStream, maxBytes: Int): String {
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var total = 0
            while (total < maxBytes) {
                val n = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
                if (n <= 0) break
                out.write(buf, 0, n)
                total += n
            }
            return out.toString(StandardCharsets.UTF_8.name())
        }

        fun parseSha256Manifest(content: String): Map<String, String> {
            val result = mutableMapOf<String, String>()
            val regex = Regex("""^([a-fA-F0-9]{64})\s+\*?(.+)$""")
            content.lineSequence().forEach { line ->
                val match = regex.matchEntire(line.trim()) ?: return@forEach
                val hash = match.groupValues[1].lowercase()
                val file = match.groupValues[2].trim().substringAfterLast('/').substringAfterLast('\\')
                result[file] = hash
            }
            return result
        }

        fun extractCodenameFromAndroidInfo(text: String?): String? {
            if (text.isNullOrBlank()) return null
            val match = Regex("""require\s+board=([a-zA-Z0-9_|,-]+)""", RegexOption.IGNORE_CASE).find(text)
            return match?.groupValues?.getOrNull(1)?.trim()
        }

        fun extractCodenameFromName(name: String): String? {
            val parts = name.lowercase().split("_", "-")
            return parts.firstOrNull { token ->
                token.length in 4..14 &&
                    token.all { it.isLetter() } &&
                    token !in setOf("images", "global", "miui", "hyperos", "fastboot", "recovery", "ota")
            }
        }

        fun extractRegionFromName(name: String): String? {
            val upper = name.uppercase()
            return when {
                upper.contains("WOFMIXM") -> "Global (WOFMIXM)"
                upper.contains("TRXM") || upper.contains("_TR_") -> "TR (Türkiye)"
                upper.contains("EUXM") || upper.contains("_EEA_") -> "EEA (Avrupa)"
                upper.contains("MIXM") || upper.contains("_GLOBAL_") -> "Global"
                upper.contains("CNXM") || upper.contains("_CN_") -> "CN (Çin)"
                upper.contains("INXM") || upper.contains("_IN_") -> "IN (Hindistan)"
                upper.contains("RUXM") || upper.contains("_RU_") -> "RU (Rusya)"
                else -> null
            }
        }

        fun extractAndroidVersion(name: String, androidInfo: String?): String? {
            val match = Regex("""(1[3-7]\.0|Android\s*1[3-7])""", RegexOption.IGNORE_CASE).find(androidInfo.orEmpty() + " " + name)
            return match?.value
        }

        fun extractHyperOsHint(name: String): String? {
            val match = Regex("""OS(\d+(?:\.\d+){1,3})""", RegexOption.IGNORE_CASE).find(name)
            return match?.let { "HyperOS ${it.groupValues[1]}" }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes < 0L) return "UNKNOWN"
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return "%.1f KB".format(kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return "%.1f MB".format(mb)
            val gb = mb / 1024.0
            return "%.2f GB".format(gb)
        }
    }
}
