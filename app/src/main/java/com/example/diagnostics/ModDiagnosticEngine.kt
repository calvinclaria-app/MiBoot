package com.example.diagnostics

import android.content.Context
import android.net.Uri
import com.example.core.model.DiagnosticFinding
import com.example.core.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Read-only diagnostic analyzer.
 * Strictly avoids speculating about unknown identifiers (e.g., "Wofmixim.c10"),
 * never deletes system files, and never forces OTA updates.
 */
class ModDiagnosticEngine(private val context: Context) {

    fun analyzeQuery(inputText: String): List<DiagnosticFinding> {
        val trimmed = inputText.trim()
        if (trimmed.isEmpty()) return emptyList()
        val lower = trimmed.lowercase()
        val findings = mutableListOf<DiagnosticFinding>()

        if (lower.contains("wofmixm.c10") || lower.contains("wofmixim.c10") ||
            lower.contains("wofmixm") || lower.contains("wofmixim") || lower.contains("obsidian")
        ) {
            findings.add(
                DiagnosticFinding(
                    title = "WOFMIXM.C10 / yazılım ibaresi incelemesi",
                    status = VerificationStatus.UNKNOWN,
                    detail = "'3.0.305.0.WOFMIXM.C10' / 'WOFMIXM.C10' ifadesi tek başına bozuk ROM, zararlı yazılım veya yama kanıtı değildir. Mevcut başlangıç profili (Redmi Note 14 Pro 4G / obsidian, bootloader açık, root yok) yalnızca kullanıcı bildirimidir ve Fastboot ile doğrulanmamıştır.",
                    nextStep = "Kesin kök neden uydurulmaz. Varsa tam OTA/Fastboot log dosyasını salt-okunur seçin veya Fastboot Komut Merkezi'nden getvar sonuçlarını kaydedin."
                )
            )
            findings.add(
                DiagnosticFinding(
                    title = "Veri silmeyen ön kontrol listesi (OTA / Güncelleme)",
                    status = VerificationStatus.PROBABLE,
                    detail = "Root bulunmaması ve Magisk/APatch kurulu olmaması normal durumdur. Güncelleme veya inceleme öncesi veri silmeyen salt-okunur doğrulamalar önceliklidir.",
                    nextStep = "1) Yedek alın. 2) Fastboot'ta product/unlocked/current-slot/anti değerlerini doğrulayın. 3) Bölge (Global / WOFMIXM) ve tam model eşleşmesini resmî kaynakla kontrol edin. 4) HyperOS 4 desteğini yalnızca resmî dağıtım kaynağıyla teyit edin."
                )
            )
            findings.add(
                DiagnosticFinding(
                    title = "C10 / kilitleme güvenlik uyarısı",
                    status = VerificationStatus.PROBABLE,
                    detail = "C10 eki içeren veya kaynağı doğrulanmamış sistemlerde bootloader kilitleme yüksek risk taşır.",
                    nextStep = "Otomatik dosya silme yapmayın; MiGoat içinde bootloader kilitleme komutu tamamen kaldırılmıştır."
                )
            )
        }

        if (lower.contains("anti") || lower.contains("rollback") || lower.contains("arb")) {
            findings.add(
                DiagnosticFinding(
                    title = "Anti-Rollback (ARB) uyarısı tespit edildi",
                    status = VerificationStatus.PROBABLE,
                    detail = "Metin içinde anti-rollback veya sürüm düşürme riskine işaret eden anahtar kelime var.",
                    nextStep = "Fastboot üzerinden 'getvar anti' yanıtını kontrol edin. ARB değeri doğrulanamıyorsa eski sürüme geçmeye çalışmayın."
                )
            )
        }

        if (lower.contains("remote:") || lower.contains("fail")) {
            findings.add(
                DiagnosticFinding(
                    title = "Fastboot FAIL / uzak hata satırı",
                    status = VerificationStatus.PROBABLE,
                    detail = "Log metninde cihaz bootloader'ından dönen bir hata kalıbı bulunuyor.",
                    nextStep = "Cihazın kilitli olup olmadığını, doğru bölüm adını ve Fastboot vs FastbootD modunu doğrulayın."
                )
            )
        }

        if (findings.isEmpty()) {
            findings.add(
                DiagnosticFinding(
                    title = "Kesin eşleşme bulunamadı: '$trimmed'",
                    status = VerificationStatus.UNKNOWN,
                    detail = "MiGoat bu metnin nedenini kesin olarak doğrulayamıyor ve tahmine dayalı müdahale önermiyor.",
                    nextStep = "İlgili tam log dosyasını (SAF ile salt-okunur) içe aktarın veya Fastboot Komut Merkezi'nden 'getvar all' çıktısını inceleyin."
                )
            )
        }

        return findings
    }

    suspend fun analyzeLogUri(uri: Uri, searchTerm: String): List<DiagnosticFinding> = withContext(Dispatchers.IO) {
        val findings = mutableListOf<DiagnosticFinding>()
        val term = searchTerm.trim().lowercase()
        var linesScanned = 0
        val matchedLines = mutableListOf<String>()

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input)).use { reader ->
                    var line = reader.readLine()
                    while (line != null && linesScanned < 5000) {
                        linesScanned++
                        val lower = line.lowercase()
                        val interesting = (term.isNotEmpty() && lower.contains(term)) ||
                            lower.contains("wofmixim") ||
                            lower.contains("error") ||
                            lower.contains("fail") ||
                            lower.contains("ota")
                        if (interesting && matchedLines.size < 12) {
                            matchedLines.add("Satır $linesScanned: ${line.take(140)}")
                        }
                        line = reader.readLine()
                    }
                }
            }
        }.onFailure { err ->
            findings.add(
                DiagnosticFinding(
                    title = "Log dosyası okunamadı",
                    status = VerificationStatus.UNKNOWN,
                    detail = err.message ?: "SAF okuma hatası.",
                    nextStep = "Düz metin (.txt / .log) dosyasını yerel depolamadan yeniden seçin."
                )
            )
            return@withContext findings
        }

        if (matchedLines.isNotEmpty()) {
            findings.add(
                DiagnosticFinding(
                    title = "Log içinde ${matchedLines.size} eşleşme bulundu ($linesScanned satır tarandı)",
                    status = VerificationStatus.VERIFIED,
                    detail = matchedLines.joinToString("\n"),
                    nextStep = "Eşleşen satırlarda dosya yolu veya paket adı geçiyorsa resmî Xiaomi destek kaynaklarıyla karşılaştırın. Otomatik silme yapmayın."
                )
            )
        } else {
            findings.add(
                DiagnosticFinding(
                    title = "Log dosyasında eşleşme bulunamadı ($linesScanned satır tarandı)",
                    status = VerificationStatus.UNKNOWN,
                    detail = "Aranan ifade ('${searchTerm.ifBlank { "genel hata" }}') bu dosyada görünmedi.",
                    nextStep = "Farklı bir OTA/sistem log dosyası seçin veya ekran görüntüsündeki tam paket adını/yolu yazın."
                )
            )
        }

        findings
    }
}
