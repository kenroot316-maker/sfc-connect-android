package ph.edu.sfc.connect.data.security

import com.google.gson.Gson
import com.google.gson.JsonParser
import ph.edu.sfc.connect.domain.model.ElectionReceipt

/**
 * Account-scoped encrypted storage for one-time election receipt codes.
 *
 * The backing cache uses AES-GCM with an Android Keystore key. The namespace
 * belongs to the authenticated user and is automatically erased by
 * EncryptedOfflineStore.clearAccount() during sign-out/account replacement.
 * Receipt codes are never logged or sent to analytics.
 */
class ElectionReceiptStore(
    private val cache: EncryptedOfflineStore,
    userId: String
) {
    private val gson = Gson()
    private val namespace = "account:$userId:election-receipts"

    init {
        require(userId.isNotBlank()) { "A signed-in user is required for receipt storage." }
    }

    @Synchronized
    fun read(): List<ElectionReceipt> {
        val snapshot = cache.read(namespace, RECEIPT_MAX_AGE_MILLIS) ?: return emptyList()
        return runCatching {
            JsonParser.parseString(snapshot.json).asJsonArray.map { element ->
                gson.fromJson(element, ElectionReceipt::class.java)
            }.filter { it.electionId.isNotBlank() && it.code.isNotBlank() }
        }.getOrElse {
            cache.remove(namespace)
            emptyList()
        }
    }

    @Synchronized
    fun save(receipts: List<ElectionReceipt>) {
        val safe = receipts
            .filter { it.electionId.isNotBlank() && it.code.isNotBlank() }
            .distinctBy { it.electionId }
        if (safe.isEmpty()) {
            cache.remove(namespace)
        } else {
            cache.write(namespace, gson.toJson(safe))
        }
    }

    @Synchronized
    fun clear() {
        cache.remove(namespace)
    }

    private companion object {
        // Keep a receipt available for later verification without retaining it
        // indefinitely on a shared device.
        const val RECEIPT_MAX_AGE_MILLIS = 365L * 24L * 60L * 60L * 1000L
    }
}
