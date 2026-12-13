package com.satyamai.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SupabaseConfig(
    val projectUrl: String,
    val anonKey: String,
    val accessToken: String,
    val ownerId: String
)

class SecureCredentialStore(context: Context) {
    private val preferences = context.getSharedPreferences("secure_config", Context.MODE_PRIVATE)
    private val keyAlias = "satyamai_supabase_config_v1"

    fun save(config: SupabaseConfig) {
        val cleartext = JSONObject()
            .put("projectUrl", config.projectUrl)
            .put("anonKey", config.anonKey)
            .put("accessToken", config.accessToken)
            .put("ownerId", config.ownerId)
            .toString()
            .toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(cleartext)
        val payload = cipher.iv + encrypted
        if (!preferences.edit().putString("config", Base64.encodeToString(payload, Base64.NO_WRAP)).commit()) {
            throw IOException("Could not save encrypted Supabase credentials.")
        }
    }

    fun load(): SupabaseConfig? {
        val encoded = preferences.getString("config", null) ?: return null
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        if (payload.size <= GCM_IV_LENGTH) {
            throw IOException("Stored Supabase credentials are incomplete.")
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateKey(),
            GCMParameterSpec(GCM_TAG_LENGTH_BITS, payload.copyOfRange(0, GCM_IV_LENGTH))
        )
        val cleartext = cipher.doFinal(payload.copyOfRange(GCM_IV_LENGTH, payload.size))
        val values = JSONObject(String(cleartext, Charsets.UTF_8))
        return SupabaseConfig(
            projectUrl = values.getString("projectUrl"),
            anonKey = values.getString("anonKey"),
            accessToken = values.getString("accessToken"),
            ownerId = values.getString("ownerId")
        )
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_LENGTH_BITS = 128
    }
}
