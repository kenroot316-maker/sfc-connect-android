package ph.edu.sfc.connect.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Minimal session-token contract so authentication and upload workflows can be tested in isolation. */
interface SessionTokenStore {
    fun read(): String?
    fun write(token: String)
    fun clear()
}

/**
 * Stores only AES-GCM ciphertext and its IV in private app preferences.
 * The AES key is generated and retained by Android Keystore and is never exported.
 */
class KeystoreTokenStore(context: Context) : SessionTokenStore {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    override fun read(): String? {
        val ciphertext = preferences.getString(KEY_CIPHERTEXT, null) ?: return null
        val ivText = preferences.getString(KEY_IV, null) ?: return clearAndReturnNull()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, Base64.decode(ivText, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) {
            clear()
            deleteKey()
            null
        }
    }

    @Synchronized
    override fun write(token: String) {
        require(token.isNotBlank()) { "Access token must not be blank." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = Base64.encodeToString(cipher.doFinal(token.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        check(preferences.edit().putString(KEY_CIPHERTEXT, encrypted).putString(KEY_IV, iv).commit()) {
            "Unable to persist encrypted session."
        }
    }

    @Synchronized
    override fun clear() {
        preferences.edit().clear().commit()
    }

    private fun clearAndReturnNull(): String? {
        clear()
        return null
    }

    private fun deleteKey() {
        try {
            KeyStore.getInstance(ANDROID_KEY_STORE).apply {
                load(null)
                deleteEntry(KEY_ALIAS)
            }
        } catch (_: Exception) {
            // The next sign-in will report a safe generic failure if Keystore is unavailable.
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        try {
            (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { existingKey ->
                // Probe the key now so an invalidated key is replaced before a new sign-in.
                Cipher.getInstance(TRANSFORMATION).init(Cipher.ENCRYPT_MODE, existingKey)
                return existingKey
            }
        } catch (_: Exception) {
            // Replace an invalid or unreadable key; ciphertext is discarded.
            keyStore.deleteEntry(KEY_ALIAS)
            preferences.edit().clear().commit()
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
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

    private companion object {
        const val PREFS_NAME = "sfc_connect_secure_session"
        const val KEY_CIPHERTEXT = "access_token_ciphertext"
        const val KEY_IV = "access_token_iv"
        const val KEY_ALIAS = "sfc_connect_session_aes"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_LENGTH_BITS = 128
    }
}
