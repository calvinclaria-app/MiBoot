package com.example.adb

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Signature
import java.security.interfaces.RSAPublicKey

/**
 * Manages the ADB RSA-2048 keypair inside Android Keystore.
 * Private keys never leave hardware/Keystore, are never logged, and are never uploaded.
 */
class AdbKeyManager {

    private fun getOrCreateKeyPair(): KeyPair {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingEntry = ks.getEntry(KEY_ALIAS, null) as? KeyStore.PrivateKeyEntry
        if (existingEntry != null) {
            return KeyPair(existingEntry.certificate.publicKey, existingEntry.privateKey)
        }

        val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setKeySize(2048)
            .setDigests(KeyProperties.DIGEST_SHA1, KeyProperties.DIGEST_SHA256)
            .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
            .build()
        generator.initialize(spec)
        return generator.generateKeyPair()
    }

    fun hasKey(): Boolean {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            ks.containsAlias(KEY_ALIAS)
        }.getOrDefault(false)
    }

    fun signAuthToken(token: ByteArray): Result<ByteArray> = runCatching {
        val pair = getOrCreateKeyPair()
        val sig = Signature.getInstance("SHA1withRSA")
        sig.initSign(pair.private)
        sig.update(token)
        sig.sign()
    }

    /**
     * Formats the RSA-2048 public key in the Android ADB public-key binary struct
     * (Base64 encoded + user label + null terminator).
     */
    fun exportAdbPublicKeyBytes(userLabel: String = "migoat@android"): Result<ByteArray> = runCatching {
        val pubKey = getOrCreateKeyPair().public as RSAPublicKey
        val encodedStruct = encodeRsaPublicKeyForAdb(pubKey)
        val b64 = Base64.encodeToString(encodedStruct, Base64.NO_WRAP)
        "$b64 $userLabel\u0000".toByteArray(StandardCharsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "migoat_adb_rsa2048_v1"

        private const val RSANUMBYTES = 256
        private const val RSANUMWORDS = RSANUMBYTES / 4

        fun encodeRsaPublicKeyForAdb(pubKey: RSAPublicKey): ByteArray {
            val r32 = BigInteger.ONE.shiftLeft(32)
            val n = pubKey.modulus
            val n0Inv = n.remainder(r32).modInverse(r32).negate().toInt()
            val rr = BigInteger.ONE.shiftLeft(RSANUMBYTES * 8).modPow(BigInteger.valueOf(2), n)

            val buf = ByteBuffer.allocate(4 + 4 + RSANUMBYTES + RSANUMBYTES + 4).order(ByteOrder.LITTLE_ENDIAN)
            buf.putInt(RSANUMWORDS)
            buf.putInt(n0Inv)

            writeLittleEndianWords(buf, n, RSANUMWORDS)
            writeLittleEndianWords(buf, rr, RSANUMWORDS)
            buf.putInt(pubKey.publicExponent.toInt())
            return buf.array()
        }

        private fun writeLittleEndianWords(buf: ByteBuffer, value: BigInteger, words: Int) {
            val mask = BigInteger.valueOf(0xFFFFFFFFL)
            var current = value
            repeat(words) {
                buf.putInt(current.and(mask).toInt())
                current = current.shiftRight(32)
            }
        }
    }
}
