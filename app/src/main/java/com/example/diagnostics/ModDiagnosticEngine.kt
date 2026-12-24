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

        if (lower.contains("wofmixim.c10") || lower.contains("wofmixim")) {
            findings.add(
                DiagnosticFinding(
                    title = "Bilinmeyen ibare: Wofmixim.c10",
                    status = VerificationStatus.UNKNOWN,
                    detail = "'Wofmixim.c10' doğrulanmış bir Xiaomi sistem bileşeni olarak varsayılamaz. Tek başına dosya/dize adından zararlı yazılım, bozuk dosya veya yama sonucu çıkarılamaz.",
                    nextStep = "Bu ibarenin geçtiği tam ekran görüntüsünü, tam log satırını, dosya yolunu veya paket adını (salt-okunur log dosyası olarak) seçip inceleyin."
                )
            )
            findings.add(
                DiagnosticFinding(
                    title = "Güvenli doğrulama ve geri dönüş hazırlığı",
                    status = VerificationStatus.PROBABLE,
                    detail = "OTA veya güncelleme öncesi verilerinizi yedeklemek, doğru bölge paketini ve bootloader kilit durumunu doğrulamak en güvenli yoldur.",
                    nextStep = "Bilinmeyen dosyaları otomatik silmeyin veya sistem bölümüne müdahale etmeyin. Gerekirse resmî ROM'a dönüş ihtimalini Bootloader/ROM Sağlığı ekranlarından kontrol edin."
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
