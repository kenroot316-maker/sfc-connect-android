package ph.edu.sfc.connect.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import ph.edu.sfc.connect.domain.model.ApplicantDraftValues
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class ApplicantDraftEditsSnapshot(
    val reference: String,
    val values: ApplicantDraftValues
)

/**
 * Encrypted local recovery for edits not yet acknowledged by the admissions API.
 * Stores only the application reference and form values, never document bytes
 * or applicant credentials. The encryption key is non-exportable in Android Keystore.
 */
class ApplicantDraftEditsStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    @Synchronized
    fun read(): ApplicantDraftEditsSnapshot? {
        val ciphertext = preferences.getString(KEY_CIPHERTEXT, null) ?: return null
        val ivText = preferences.getString(KEY_IV, null) ?: return clearAndReturnNull()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, Base64.decode(ivText, Base64.NO_WRAP))
            )
            gson.fromJson(
                String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8),
                ApplicantDraftEditsSnapshot::class.java
            )?.takeIf { it.reference.isNotBlank() }
        } catch (_: Exception) {
            clear()
            deleteKey()
            null
        }
    }

    @Synchronized
    fun write(snapshot: ApplicantDraftEditsSnapshot) {
        require(snapshot.reference.isNotBlank())
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = Base64.encodeToString(
            cipher.doFinal(gson.toJson(snapshot).toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP
        )
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        check(preferences.edit().putString(KEY_CIPHERTEXT, ciphertext).putString(KEY_IV, iv).commit()) {
            "Unable to save encrypted offline application edits."
        }
    }

    @Synchronized
    fun clear() {
        check(preferences.edit().clear().commit()) {
            "Unable to clear encrypted offline application edits."
        }
    }

    private fun clearAndReturnNull(): ApplicantDraftEditsSnapshot? {
        clear()
        return null
    }

    private fun deleteKey() {
        runCatching {
            KeyStore.getInstance(ANDROID_KEY_STORE).apply {
                load(null)
                deleteEntry(KEY_ALIAS)
            }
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
        const val PREFS_NAME = "sfc_connect_offline_applicant_edits"
        const val KEY_CIPHERTEXT = "draft_edits_ciphertext"
        const val KEY_IV = "draft_edits_iv"
        const val KEY_ALIAS = "sfc_connect_offline_edits_aes"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_LENGTH_BITS = 128
    }
}
