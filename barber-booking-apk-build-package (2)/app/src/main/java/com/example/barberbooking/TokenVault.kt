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
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * ذخیره امن نشست برنامه با استفاده از Android Keystore
 */
object TokenVault {

    private const val STORE = "barber_secure_session"
    private const val TOKEN = "access_token"
    private const val ROLE = "user_role"
    private const val KEY_ALIAS = "barber_booking_session_key"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }

        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let {
            return it
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setRandomizedEncryptionRequired(true)
                .build()
        )

        return generator.generateKey()
    }

    fun save(
        context: Context,
        token: String,
        role: String
    ) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.ENCRYPT_MODE,
            key()
        )

        val encrypted = cipher.doFinal(
            token.toByteArray(Charsets.UTF_8)
        )

        val packed = cipher.iv + encrypted

        context.getSharedPreferences(
            STORE,
            Context.MODE_PRIVATE
        )
            .edit()
            .putString(
                TOKEN,
                Base64.encodeToString(
                    packed,
                    Base64.NO_WRAP
                )
            )
            .putString(ROLE, role)
            .apply()
    }

    fun read(context: Context): String? = runCatching {

        val packed = context.getSharedPreferences(
            STORE,
            Context.MODE_PRIVATE
        )
            .getString(TOKEN, null) ?: return null

        val bytes = Base64.decode(
            packed,
            Base64.NO_WRAP
        )

        val iv = bytes.copyOfRange(0, 12)
        val payload = bytes.copyOfRange(12, bytes.size)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.DECRYPT_MODE,
            key(),
            GCMParameterSpec(128, iv)
        )

        String(
            cipher.doFinal(payload),
            Charsets.UTF_8
        )

    }.getOrNull()

    fun readRole(context: Context): String {
        return context.getSharedPreferences(
            STORE,
            Context.MODE_PRIVATE
        )
            .getString(ROLE, "CUSTOMER")
            ?: "CUSTOMER"
    }

    /**
     * ساخت حساب محلی در اولین ورود و بررسی رمز در ورودهای بعدی.
     * این روش مالکیت شماره موبایل را تأیید نمی‌کند.
     */
    fun authenticateLocal(
        context: Context,
        phone: String,
        pin: String,
        role: String
    ): Boolean {

        if (phone.length !in 10..15) return false

        if (pin.length !in 4..8) return false

        if (!pin.all(Char::isDigit)) return false

        val prefs = context.getSharedPreferences(
            STORE,
            Context.MODE_PRIVATE
        )

        val accountKey = "local_account_${role}_${phone}"

        val stored = prefs.getString(accountKey, null)

        // حساب قبلاً ساخته شده؛ رمز را بررسی می‌کنیم.
        if (stored != null) {

            val parts = stored.split(":")

            if (parts.size != 2) return false

            val salt = runCatching {
                Base64.decode(parts[0], Base64.NO_WRAP)
            }.getOrNull() ?: return false

            val expected = runCatching {
                Base64.decode(parts[1], Base64.NO_WRAP)
            }.getOrNull() ?: return false

            val actual = MessageDigest
                .getInstance("SHA-256")
                .digest(
                    salt + pin.toByteArray(Charsets.UTF_8)
                )

            return MessageDigest.isEqual(
                expected,
                actual
            )
        }

        // اولین ورود؛ ساخت حساب محلی
        val salt = ByteArray(16).also {
            SecureRandom().nextBytes(it)
        }

        val hash = MessageDigest
            .getInstance("SHA-256")
            .digest(
                salt + pin.toByteArray(Charsets.UTF_8)
            )

        val value =
            Base64.encodeToString(
                salt,
                Base64.NO_WRAP
            ) + ":" +
            Base64.encodeToString(
                hash,
                Base64.NO_WRAP
            )

        return prefs.edit()
            .putString(accountKey, value)
            .commit()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(
            STORE,
            Context.MODE_PRIVATE
        )
            .edit()
            .remove(TOKEN)
            .remove(ROLE)
            .apply()
    }
}
