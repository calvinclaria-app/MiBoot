package com.example.root

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.model.RootImageReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * Inspects user-selected boot / init_boot / vendor_boot images strictly read-only.
 * Calculates real size, streaming SHA-256, and checks Android boot magic header ("ANDROID!").
 * V1.0 intentionally does NOT fake Magisk/APatch patching.
 */
class RootImageInspector(private val context: Context) {

    suspend fun inspectUri(uri: Uri): Result<RootImageReport> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryName(uri) ?: "selected_image.img"
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Seçilen imaj dosyası okunamadı.")
            stream.use { analyzeStream(fileName, it) }
        }
    }

    private fun queryName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    companion object {
        private val ANDROID_BOOT_MAGIC = "ANDROID!".toByteArray(Charsets.US_ASCII)

        fun analyzeStream(fileName: String, input: InputStream): RootImageReport {
            val md = MessageDigest.getInstance("SHA-256")
            val headerBytes = ByteArray(64)
            var headerCaptured = 0
            val buf = ByteArray(64 * 1024)
            var totalBytes = 0L

            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                if (headerCaptured < headerBytes.size) {
                    val toCopy = minOf(n, headerBytes.size - headerCaptured)
                    System.arraycopy(buf, 0, headerBytes, headerCaptured, toCopy)
                    headerCaptured += toCopy
                }
                md.update(buf, 0, n)
                totalBytes += n
            }

            val sha256 = md.digest().joinToString("") { "%02x".format(it) }
            val hasMagic = headerCaptured >= 8 &&
                headerBytes.copyOfRange(0, 8).contentEquals(ANDROID_BOOT_MAGIC)

            val headerVersion = if (hasMagic && headerCaptured >= 44) {
                ByteBuffer.wrap(headerBytes, 40, 4).order(ByteOrder.LITTLE_ENDIAN).int.takeIf { it in 0..4 }
            } else {
                null
            }

            val lower = fileName.lowercase()
            val role = when {
                lower.contains("init_boot") -> "init_boot.img (dosya adına göre — doğrulanmış profil gerekir)"
                lower.contains("vendor_boot") -> "vendor_boot.img (dosya adına göre — doğrulanmış profil gerekir)"
                lower.contains("boot") -> "boot.img (dosya adına göre — doğrulanmış profil gerekir)"
                else -> "Bilinmeyen imaj bölümü"
            }

            val warning = if (!hasMagic) {
                "Dosya başında standart 'ANDROID!' boot başlığı bulunamadı. Yanlış dosya veya sıkıştırılmış/özel imaj olabilir."
            } else {
                "Android boot başlığı tespit edildi (v${headerVersion ?: "?"}). Hangi bölümün yamalanacağı yalnızca cihaz profili ve ROM yapısına göre belirlenmelidir; tahmin etmeyin."
            }

            return RootImageReport(
                fileName = fileName,
                sizeBytes = totalBytes,
                sha256 = sha256,
                hasAndroidBootMagic = hasMagic,
                headerVersion = headerVersion,
                inferredImageRole = role,
                warning = warning
            )
        }
    }
}
