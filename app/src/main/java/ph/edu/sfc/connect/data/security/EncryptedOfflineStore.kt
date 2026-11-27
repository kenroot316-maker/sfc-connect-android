package ph.edu.sfc.connect.data.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class OfflineJsonSnapshot(
    val json: String,
    val savedAtMillis: Long
)

/** Storage contract for encrypted, account-scoped offline snapshots. */
interface OfflineDataStore {
    fun write(namespace: String, json: String)
    fun read(namespace: String, maxAgeMillis: Long): OfflineJsonSnapshot?
    fun remove(namespace: String)
    fun clearAccount(userId: String)
}

/** Pure age policy shared with unit tests. The maximum-age boundary is inclusive. */
internal fun isOfflineSnapshotFresh(savedAtMillis: Long, nowMillis: Long, maxAgeMillis: Long): Boolean =
    savedAtMillis > 0L && maxAgeMillis > 0L && nowMillis >= savedAtMillis && nowMillis - savedAtMillis <= maxAgeMillis

/**
 * Small encrypted, account-scoped offline cache for read-only app snapshots.
 * Values are AES-GCM encrypted with a non-exportable Android Keystore key.
 */
class EncryptedOfflineStore(context: Context) : OfflineDataStore {
    private val preferences: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    override fun write(namespace: String, json: String) {
        require(namespace.isNotBlank())
        require(json.isNotBlank())
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = Base64.encodeToString(
            cipher.doFinal(json.toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP
        )
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val key = digest(namespace)
        val names = preferences.getStringSet(KEY_NAMESPACES, emptySet()).orEmpty().toMutableSet()
        names += namespace
        check(
            preferences.edit()
                .putString("payload_$key", ciphertext)
                .putString("iv_$key", iv)
                .putLong("saved_$key", System.currentTimeMillis())
                .putStringSet(KEY_NAMESPACES, names)
                .commit()
        ) { "Unable to save encrypted offline data." }
    }

    @Synchronized
    override fun read(namespace: String, maxAgeMillis: Long): OfflineJsonSnapshot? {
        require(maxAgeMillis > 0)
        val key = digest(namespace)
        val ciphertext = preferences.getString("payload_$key", null) ?: return null
        val ivText = preferences.getString("iv_$key", null) ?: run {
            remove(namespace)
            return null
        }
        val savedAt = preferences.getLong("saved_$key", 0L)
        if (!isOfflineSnapshotFresh(savedAt, System.currentTimeMillis(), maxAgeMillis)) {
            remove(namespace)
            return null
        }
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, Base64.decode(ivText, Base64.NO_WRAP))
            )
            val json = String(
                cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)),
                Charsets.UTF_8
            )
            OfflineJsonSnapshot(json, savedAt)
        } catch (_: Exception) {
            remove(namespace)
            null
        }
    }

    @Synchronized
    override fun remove(namespace: String) {
        val key = digest(namespace)
        val names = preferences.getStringSet(KEY_NAMESPACES, emptySet()).orEmpty().toMutableSet()
        names.remove(namespace)
        preferences.edit()
            .remove("payload_$key")
            .remove("iv_$key")
            .remove("saved_$key")
            .putStringSet(KEY_NAMESPACES, names)
            .commit()
    }

    /** Erases every cached snapshot belonging to one authenticated account. */
    @Synchronized
    override fun clearAccount(userId: String) {
        val prefix = "account:$userId:"
        val names = preferences.getStringSet(KEY_NAMESPACES, emptySet()).orEmpty().toSet()
        names.filter { it.startsWith(prefix) }.forEach(::remove)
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
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )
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

    private fun digest(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private companion object {
        const val PREFS_NAME = "sfc_connect_encrypted_offline_cache"
        const val KEY_NAMESPACES = "namespace_index"
        const val KEY_ALIAS = "sfc_connect_offline_cache_aes"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_LENGTH_BITS = 128
    }
}
