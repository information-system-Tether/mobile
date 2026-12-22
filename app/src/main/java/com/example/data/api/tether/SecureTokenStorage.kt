package com.example.data.api.tether

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive auth tokens in SharedPreferences using Android KeyStore AES-256-GCM
 * (with graceful fallback in JVM/Robolectric unit tests without AndroidKeyStore provider).
 */
internal object SecureTokenStorage {
    private const val KEYSTORE_ALIAS = "tether_jwt_aes_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val ENC_PREFIX = "enc_v1:"

    private fun getOrCreateKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            (ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey) ?: run {
                val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                gen.init(
                    KeyGenParameterSpec.Builder(
                        KEYSTORE_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build()
                )
                gen.generateKey()
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun writeToken(prefs: SharedPreferences, key: String, token: String?) {
        if (token.isNullOrBlank()) {
            prefs.edit().remove(key).apply()
            return
        }
        val stored = try {
            val secret = getOrCreateKey()
            if (secret != null) {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, secret)
                val iv = cipher.iv
                val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
                val combined = ByteArray(1 + iv.size + encrypted.size)
                combined[0] = iv.size.toByte()
                System.arraycopy(iv, 0, combined, 1, iv.size)
                System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
                ENC_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
            } else {
                token
            }
        } catch (_: Throwable) {
            token
        }
        prefs.edit().putString(key, stored).apply()
    }

    fun readToken(prefs: SharedPreferences, key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        if (!raw.startsWith(ENC_PREFIX)) return raw
        return try {
            val payload = Base64.decode(raw.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            val ivLen = payload[0].toInt() and 0xFF
            if (payload.size <= 1 + ivLen) return null
            val iv = payload.copyOfRange(1, 1 + ivLen)
            val cipherText = payload.copyOfRange(1 + ivLen, payload.size)
            val secret = getOrCreateKey() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }
}
