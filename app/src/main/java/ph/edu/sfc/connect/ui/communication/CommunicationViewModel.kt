package ph.edu.sfc.connect.ui.communication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.data.security.EncryptedOfflineStore
import ph.edu.sfc.connect.domain.model.Announcement
import ph.edu.sfc.connect.domain.model.NotificationItem
import ph.edu.sfc.connect.domain.repository.SchoolDataRepository

data class CommunicationUiState(
    val isLoading: Boolean = false,
    val notifications: List<NotificationItem> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val activeSuspension: Announcement? = null,
    val unreadCount: Int = 0,
    val errorMessage: String? = null,
    val isConfigured: Boolean = false,
    val isCached: Boolean = false,
    val lastSyncedAtMillis: Long? = null
)

private data class CommunicationCacheSnapshot(
    val notifications: List<NotificationItem>,
    val announcements: List<Announcement>,
    val unreadCount: Int,
    val activeSuspension: Announcement? = null
)

/** Loads the signed-in user's inbox and role-filtered announcement feed. */
class CommunicationViewModel(
    private val repository: SchoolDataRepository?,
    private val offlineStore: EncryptedOfflineStore? = null,
    private val cacheNamespace: String? = null
) : ViewModel() {
    private val gson = Gson()
    private val _uiState = MutableStateFlow(
        CommunicationUiState(isConfigured = repository != null)
    )
    val uiState: StateFlow<CommunicationUiState> = _uiState.asStateFlow()

    init {
        restoreCachedSnapshot()
    }

    private fun restoreCachedSnapshot() {
        val namespace = cacheNamespace ?: return
        val saved = runCatching {
            offlineStore?.read(namespace, CACHE_MAX_AGE_MILLIS)
        }.getOrNull() ?: return
        val snapshot = runCatching {
            gson.fromJson(saved.json, CommunicationCacheSnapshot::class.java)
        }.getOrNull() ?: return
        _uiState.value = _uiState.value.copy(
            notifications = snapshot.notifications.orEmpty(),
            announcements = snapshot.announcements.orEmpty(),
            activeSuspension = snapshot.activeSuspension,
            unreadCount = snapshot.unreadCount,
            isCached = true,
            lastSyncedAtMillis = saved.savedAtMillis
        )
    }

    /** Remove in-memory school data when the authenticated account changes or signs out. */
    fun clearForSessionChange() {
        _uiState.value = CommunicationUiState(isConfigured = repository != null)
    }

    fun refresh() {
        val source = repository
        if (source == null) {
            val current = _uiState.value
            val hasData = current.notifications.isNotEmpty() || current.announcements.isNotEmpty() || current.activeSuspension != null
            _uiState.value = current.copy(
                isLoading = false,
                isConfigured = false,
                isCached = hasData,
                errorMessage = if (hasData) {
                    "Offline mode: showing saved announcements and notifications. Reconnect to sync your inbox."
                } else {
                    "Your inbox has not been synced to this device yet. Connect to the school service to load it."
                }
            )
            return
        }
        viewModelScope.launch {
            val previous = _uiState.value
            _uiState.value = previous.copy(isLoading = true, errorMessage = null)
            val inbox = source.notifications()
            val notices = source.announcements()
            val count = source.unreadCount()
            val suspension = source.activeSuspension()
            val failures = listOfNotNull(
                inbox.exceptionOrNull(),
                notices.exceptionOrNull(),
                count.exceptionOrNull(),
                suspension.exceptionOrNull()
            )
            val notifications = inbox.getOrNull()?.items ?: previous.notifications
            val announcements = notices.getOrNull() ?: previous.announcements
            val unread = count.getOrNull() ?: inbox.getOrNull()?.unreadCount ?: previous.unreadCount
            val activeSuspension = if (suspension.isSuccess) suspension.getOrNull() else previous.activeSuspension
            val successCount = listOf(inbox, notices, count, suspension).count { it.isSuccess }
            val syncedAt = if (successCount > 0) System.currentTimeMillis() else previous.lastSyncedAtMillis
            val hasData = notifications.isNotEmpty() || announcements.isNotEmpty() || activeSuspension != null

            if (successCount > 0 && hasData) {
                runCatching {
                    val namespace = cacheNamespace ?: return@runCatching
                    offlineStore?.write(
                        namespace,
                        gson.toJson(CommunicationCacheSnapshot(notifications, announcements, unread, activeSuspension))
                    )
                }
            }

            _uiState.value = CommunicationUiState(
                isConfigured = true,
                isLoading = false,
                notifications = notifications,
                announcements = announcements,
                activeSuspension = activeSuspension,
                unreadCount = unread,
                errorMessage = failures.firstOrNull()?.message,
                isCached = failures.isNotEmpty() && hasData,
                lastSyncedAtMillis = syncedAt
            )
        }
    }

    fun markRead(id: String) {
        val source = repository ?: return
        viewModelScope.launch {
            source.markNotificationRead(id).onSuccess {
                refresh()
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(errorMessage = error.message)
            }
        }
    }

    fun markAllRead() {
        val source = repository ?: return
        viewModelScope.launch {
            source.markAllNotificationsRead().onSuccess {
                refresh()
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(errorMessage = error.message)
            }
        }
    }

    private companion object {
        const val CACHE_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
