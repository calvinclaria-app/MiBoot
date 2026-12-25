package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class VaultEntryMeta(
    val id: String,
    val fileName: String,
    val sizeBytes: Long,
    val modifiedAtMillis: Long
)

/**
 * Pure AES-256-GCM framing helper so encryption, decryption, unique IV,
 * and tamper detection (AEADBadTagException) can be strictly unit tested.
 * Binary format: [1 byte version=1][1 byte ivLen=12][12 bytes IV][ciphertext + 16 byte GCM tag]
 */
object AesGcmCodec {
    private const val FORMAT_VERSION: Byte = 1
    const val IV_LENGTH_BYTES = 12
    const val GCM_TAG_BITS = 128
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun encrypt(plainBytes: ByteArray, key: SecretKey, random: SecureRandom = SecureRandom()): ByteArray {
        val iv = ByteArray(IV_LENGTH_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainBytes)

        val out = ByteArray(2 + iv.size + cipherBytes.size)
        out[0] = FORMAT_VERSION
        out[1] = iv.size.toByte()
        System.arraycopy(iv, 0, out, 2, iv.size)
        System.arraycopy(cipherBytes, 0, out, 2 + iv.size, cipherBytes.size)
        return out
    }

    fun decrypt(blob: ByteArray, key: SecretKey): ByteArray {
        require(blob.size > 2 + IV_LENGTH_BYTES) { "Şifreli veri bozuk veya eksik." }
        val version = blob[0]
        require(version == FORMAT_VERSION) { "Desteklenmeyen şifreli kayıt sürümü: $version" }
        val ivLen = blob[1].toInt() and 0xFF
        require(ivLen == IV_LENGTH_BYTES && blob.size > 2 + ivLen) { "Geçersiz IV uzunluğu: $ivLen" }

        val iv = blob.copyOfRange(2, 2 + ivLen)
        val cipherBytes = blob.copyOfRange(2 + ivLen, blob.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherBytes)
    }
}

/**
 * Offline encrypted local technician report vault backed by Android Keystore AES-256-GCM.
 * Key material never touches SharedPreferences or plaintext files.
 * Deleting the Keystore key renders existing encrypted blobs permanently unrecoverable.
 */
class EncryptedTechnicianVault(context: Context) {

    private val vaultDir = File(context.applicationContext.filesDir, VAULT_DIR_NAME)

    private fun ensureVaultDir(): File {
        if (!vaultDir.exists()) {
            vaultDir.mkdirs()
        }
        return vaultDir
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun hasKeystoreKey(): Boolean {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            ks.containsAlias(KEY_ALIAS)
        }.getOrDefault(false)
    }

    fun saveRedactedReport(id: String, plainContent: String): Result<VaultEntryMeta> = runCatching {
        val safeId = sanitizeId(id)
        val sanitizedText = SensitiveDataRedactor.redact(plainContent)
        val key = getOrCreateKey()
        val encrypted = AesGcmCodec.encrypt(sanitizedText.toByteArray(StandardCharsets.UTF_8), key)
        val target = File(ensureVaultDir(), "$safeId.enc")
        target.writeBytes(encrypted)
        VaultEntryMeta(
            id = safeId,
            fileName = target.name,
            sizeBytes = target.length(),
            modifiedAtMillis = target.lastModified()
        )
    }

    fun readReport(id: String): Result<String> = runCatching {
        val safeId = sanitizeId(id)
        val target = File(vaultDir, "$safeId.enc")
        require(target.exists()) { "Şifreli rapor bulunamadı: $safeId" }
        val key = getOrCreateKey()
        val plain = AesGcmCodec.decrypt(target.readBytes(), key)
        String(plain, StandardCharsets.UTF_8)
    }

    fun listReports(): List<VaultEntryMeta> {
        if (!vaultDir.exists()) return emptyList()
        return vaultDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".enc") }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                VaultEntryMeta(
                    id = it.name.removeSuffix(".enc"),
                    fileName = it.name,
                    sizeBytes = it.length(),
                    modifiedAtMillis = it.lastModified()
                )
            }
            .orEmpty()
    }

    fun deleteReport(id: String): Result<Unit> = runCatching {
        val safeId = sanitizeId(id)
        val target = File(vaultDir, "$safeId.enc")
        if (target.exists()) {
            target.delete()
        }
    }

    fun clearVaultAndDeleteKey(): Result<Unit> = runCatching {
        vaultDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                file.delete()
            }
        }
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (ks.containsAlias(KEY_ALIAS)) {
            ks.deleteEntry(KEY_ALIAS)
        }
    }

    private fun sanitizeId(raw: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        return clean.ifBlank { "report_${System.currentTimeMillis()}" }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "migoat_technician_vault_aes256_v1"
        private const val VAULT_DIR_NAME = "migoat_vault"
    }
}
