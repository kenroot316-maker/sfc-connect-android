package ph.edu.sfc.connect.data.security

import com.google.gson.Gson
import ph.edu.sfc.connect.domain.model.AuthenticatedUser

/**
 * Last validated account identity used only for a short, read-only offline session.
 * The actual access token remains in the separate KeystoreTokenStore.
 */
class OfflineSessionStore(
    private val cache: EncryptedOfflineStore
) {
    private val gson = Gson()

    fun save(user: AuthenticatedUser) {
        val previousUserId = cache.read(SESSION_NAMESPACE, CLEANUP_MAX_AGE_MILLIS)?.let { saved ->
            runCatching { gson.fromJson(saved.json, AuthenticatedUser::class.java)?.userId }.getOrNull()
        }
        if (!previousUserId.isNullOrBlank() && previousUserId != user.userId) {
            cache.clearAccount(previousUserId)
        }
        cache.write(SESSION_NAMESPACE, gson.toJson(user.copy(isOfflineSession = false)))
    }

    fun read(): AuthenticatedUser? {
        val snapshot = cache.read(SESSION_NAMESPACE, SESSION_MAX_AGE_MILLIS) ?: return null
        return runCatching {
            gson.fromJson(snapshot.json, AuthenticatedUser::class.java)
                ?.takeIf { it.userId.isNotBlank() && it.email.isNotBlank() }
                ?.copy(isOfflineSession = true)
        }.getOrNull()
    }

    fun clear() {
        val previous = cache.read(SESSION_NAMESPACE, CLEANUP_MAX_AGE_MILLIS)
        val userId = previous?.let {
            runCatching {
                gson.fromJson(it.json, AuthenticatedUser::class.java)?.userId
            }.getOrNull()
        }
        cache.remove(SESSION_NAMESPACE)
        userId?.takeIf(String::isNotBlank)?.let(cache::clearAccount)
    }

    private companion object {
        const val SESSION_NAMESPACE = "last-authenticated-session"
        const val SESSION_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
        const val CLEANUP_MAX_AGE_MILLIS = 30L * 24L * 60L * 60L * 1000L
    }
}
