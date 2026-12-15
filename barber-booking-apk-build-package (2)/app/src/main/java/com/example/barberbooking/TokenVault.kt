package com.example.barberbooking

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the API bearer token encrypted with an AES key held by Android Keystore.
 * This is a small token vault for the demo app; production should also support
 * token expiry/revocation and device backup policy.
 */
object TokenVault {
    private const val STORE = "barber_secure_session"
    private const val TOKEN = "access_token"
    private const val ROLE = "user_role"
    private const val KEY_ALIAS = "barber_booking_session_key"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    fun save(context: Context, token: String, role: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .edit().putString(TOKEN, Base64.encodeToString(packed, Base64.NO_WRAP)).putString(ROLE, role).apply()
    }

    fun read(context: Context): String? = runCatching {
        val packed = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .getString(TOKEN, null) ?: return null
        val bytes = Base64.decode(packed, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val payload = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(payload), Charsets.UTF_8)
    }.getOrNull()

    fun readRole(context: Context): String =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString(ROLE, "CUSTOMER") ?: "CUSTOMER"

    fun clear(context: Context) {
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .edit().remove(TOKEN).remove(ROLE).apply()
    }
}
