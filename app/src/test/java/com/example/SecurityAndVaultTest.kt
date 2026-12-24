package com.example

import com.example.core.security.AesGcmCodec
import com.example.core.security.SensitiveDataRedactor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator

class SecurityAndVaultTest {

    @Test
    fun redactorMasksImeiImsiIccidSerialPasswordPhoneAndPrivateKey() {
        val raw = """
            IMEI1: 356789012345678
            IMSI=286011234567890
            ICCID=89900112345678901234
            ro.boot.serialno=OBSIDIAN998877
            password=MyUltraSecret123
            phone=+90 555 123 4567
            standalone_id 490154203237518
            -----BEGIN PRIVATE KEY-----
            MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSj
            -----END PRIVATE KEY-----
        """.trimIndent()

        val redacted = SensitiveDataRedactor.redact(raw)

        assertFalse(redacted.contains("356789012345678"))
        assertFalse(redacted.contains("286011234567890"))
        assertFalse(redacted.contains("89900112345678901234"))
        assertFalse(redacted.contains("OBSIDIAN998877"))
        assertFalse(redacted.contains("MyUltraSecret123"))
        assertFalse(redacted.contains("555 123 4567"))
        assertFalse(redacted.contains("490154203237518"))
        assertFalse(redacted.contains("MIIEvQIBADAN"))
        assertTrue(redacted.contains("[REDACTED_PRIVATE_KEY]"))
        assertTrue(redacted.contains("5678"))
        assertTrue(redacted.contains("8877"))
    }

    @Test
    fun maskIdentifierHandlesShortAndBlankValues() {
        assertEquals("Erişim kısıtlı / yok", SensitiveDataRedactor.maskIdentifierKeepingLast4(""))
        assertEquals("****", SensitiveDataRedactor.maskIdentifierKeepingLast4("1234"))
        assertTrue(SensitiveDataRedactor.maskIdentifierKeepingLast4("356789012345678").endsWith("5678"))
    }

    @Test
    fun aesGcmRoundtripAndUniqueIv() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val payload = "MiGoat Service Suite redakte rapor içeriği".toByteArray(StandardCharsets.UTF_8)

        val enc1 = AesGcmCodec.encrypt(payload, key)
        val enc2 = AesGcmCodec.encrypt(payload, key)

        val iv1 = enc1.copyOfRange(2, 2 + AesGcmCodec.IV_LENGTH_BYTES)
        val iv2 = enc2.copyOfRange(2, 2 + AesGcmCodec.IV_LENGTH_BYTES)
        assertFalse("Each encryption must use a unique random IV", iv1.contentEquals(iv2))

        val dec1 = AesGcmCodec.decrypt(enc1, key)
        val dec2 = AesGcmCodec.decrypt(enc2, key)
        assertArrayEquals(payload, dec1)
        assertArrayEquals(payload, dec2)
    }

    @Test(expected = AEADBadTagException::class)
    fun aesGcmDetectsCiphertextTampering() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val payload = "Kritik teknisyen bulgusu".toByteArray(StandardCharsets.UTF_8)
        val enc = AesGcmCodec.encrypt(payload, key)

        // Flip one bit in the ciphertext tail (GCM tag/payload)
        enc[enc.lastIndex] = (enc[enc.lastIndex].toInt() xor 0x01).toByte()
        AesGcmCodec.decrypt(enc, key)
    }
}
