package ph.edu.sfc.connect.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import ph.edu.sfc.connect.domain.model.ApplicantCredential
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Persists only an applicant reference, campus code, and draft/tracking secret.
 * The payload is AES-GCM encrypted; its non-exportable key lives in Android
 * Keystore. It uses a separate key and preference file from the signed-in JWT.
 */
class ApplicantCredentialStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    @Synchronized
    fun read(): ApplicantCredential? {
        val ciphertext = preferences.getString(KEY_CIPHERTEXT, null) ?: return null
        val ivText = preferences.getString(KEY_IV, null) ?: return clearAndReturnNull()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, Base64.decode(ivText, Base64.NO_WRAP))
            )
            val json = String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
            gson.fromJson(json, ApplicantCredential::class.java)
        } catch (_: Exception) {
            clear()
            deleteKey()
            null
        }
    }

    @Synchronized
    fun write(credential: ApplicantCredential) {
        require(credential.reference.isNotBlank() && credential.secret.isNotBlank())
        require(credential.kind == ph.edu.sfc.connect.domain.model.ApplicantCredentialKind.TRACKING || credential.campusCode.isNotBlank())
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val json = gson.toJson(credential)
        val ciphertext = Base64.encodeToString(cipher.doFinal(json.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        check(preferences.edit().putString(KEY_CIPHERTEXT, ciphertext).putString(KEY_IV, iv).commit()) {
            "Unable to save encrypted applicant access."
        }
    }

    @Synchronized
    fun clear() {
        preferences.edit().clear().commit()
    }

    private fun clearAndReturnNull(): ApplicantCredential? {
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
            // Access is unavailable, but no unencrypted credential is retained.
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        try {
            (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { key ->
                Cipher.getInstance(TRANSFORMATION).init(Cipher.ENCRYPT_MODE, key)
                return key
            }
        } catch (_: Exception) {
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
        const val PREFS_NAME = "sfc_connect_secure_applicant_access"
        const val KEY_CIPHERTEXT = "applicant_access_ciphertext"
        const val KEY_IV = "applicant_access_iv"
        const val KEY_ALIAS = "sfc_connect_applicant_aes"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_LENGTH_BITS = 128
    }
}
