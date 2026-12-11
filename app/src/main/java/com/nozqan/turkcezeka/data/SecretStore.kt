package com.nozqan.turkcezeka.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecretStore(context: Context) {
    private val preferences = context.getSharedPreferences("secure_provider", Context.MODE_PRIVATE)
    private val alias = "turkce_zeka_provider_key"

    fun saveApiKey(value: String) {
        if (value.isBlank()) {
            deleteApiKey()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8))
        val payload = cipher.iv + encrypted
        check(preferences.edit().putString("api_key", Base64.encodeToString(payload, Base64.NO_WRAP)).commit()) {
            "Şifreli API anahtarı kaydedilemedi."
        }
    }

    fun readApiKey(): String? {
        val encoded = preferences.getString("api_key", null) ?: return null
        return try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            require(payload.size > 12) { "Şifreli anahtar verisi bozuk." }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, payload, 0, 12))
            String(cipher.doFinal(payload, 12, payload.size - 12), Charsets.UTF_8)
        } catch (e: Exception) {
            throw IllegalStateException("API anahtarı güvenli alandan okunamadı. Anahtarı yeniden girin.", e)
        }
    }

    fun deleteApiKey() {
        check(preferences.edit().remove("api_key").commit()) { "API anahtarı silinemedi." }
    }

    fun hasApiKey(): Boolean = !preferences.getString("api_key", null).isNullOrBlank()

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
