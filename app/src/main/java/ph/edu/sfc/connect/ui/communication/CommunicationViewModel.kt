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
    val unreadCount: Int = 0,
    val notificationTotal: Int = 0,
    val notificationOffset: Int = 0,
    val isLoadingMoreNotifications: Boolean = false,
    val errorMessage: String? = null,
    val isConfigured: Boolean = false,
    val isCached: Boolean = false,
    val lastSyncedAtMillis: Long? = null
) {
    val hasMoreNotifications: Boolean
        get() = notificationOffset < notificationTotal
}

private data class CommunicationCacheSnapshot(
    val notifications: List<NotificationItem>,
    val announcements: List<Announcement>,
    val unreadCount: Int,
    // Nullable so snapshots written by older app versions remain readable.
    val notificationTotal: Int? = null,
    val notificationOffset: Int? = null
)

/** Loads the signed-in user's inbox and role-filtered announcement feed. */
class CommunicationViewModel(
    private val repository: SchoolDataRepository?,
    private val offlineStore: EncryptedOfflineStore? = null,
    private val cacheNamespace: String? = null
) : ViewModel() {
    private val gson = Gson()
    private var sessionGeneration = 0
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
        val notifications = snapshot.notifications.orEmpty()
        _uiState.value = _uiState.value.copy(
            notifications = notifications,
            announcements = snapshot.announcements.orEmpty(),
            unreadCount = snapshot.unreadCount.coerceAtLeast(0),
            notificationTotal = (snapshot.notificationTotal ?: notifications.size).coerceAtLeast(0),
            notificationOffset = (snapshot.notificationOffset ?: notifications.size)
                .coerceAtLeast(notifications.size),
            isCached = true,
            lastSyncedAtMillis = saved.savedAtMillis
        )
    }

    /** Remove in-memory school data and invalidate in-flight work on account changes/sign-out. */
    fun clearForSessionChange() {
        sessionGeneration += 1
        _uiState.value = CommunicationUiState(isConfigured = repository != null)
    }

    fun refresh() {
        val source = repository
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMoreNotifications) return
        if (source == null) {
            val hasData = current.notifications.isNotEmpty() || current.announcements.isNotEmpty()
            _uiState.value = current.copy(
                isLoading = false,
                isLoadingMoreNotifications = false,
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

        val generation = sessionGeneration
        viewModelScope.launch {
            val previous = _uiState.value
            _uiState.value = previous.copy(isLoading = true, errorMessage = null)
            val inbox = source.notifications(limit = PAGE_SIZE, offset = 0, unreadOnly = false)
            val notices = source.announcements()
            val count = source.unreadCount()
            if (generation != sessionGeneration) return@launch

            val inboxPage = inbox.getOrNull()
            val previousWindow = NotificationWindow(
                items = previous.notifications,
                total = previous.notificationTotal,
                nextOffset = previous.notificationOffset,
                unreadCount = previous.unreadCount
            )
            val window = inboxPage?.let { NotificationWindow.first(it) } ?: previousWindow
            val notifications = window.items
            val announcements = notices.getOrNull() ?: previous.announcements
            val unread = count.getOrNull() ?: inboxPage?.unreadCount ?: previous.unreadCount
            val failures = listOfNotNull(
                inbox.exceptionOrNull(),
                notices.exceptionOrNull(),
                count.exceptionOrNull()
            )
            val successCount = listOf(inbox, notices, count).count { it.isSuccess }
            val syncedAt = if (successCount > 0) System.currentTimeMillis() else previous.lastSyncedAtMillis
            val hasData = notifications.isNotEmpty() || announcements.isNotEmpty()

            if (successCount > 0 && hasData) {
                runCatching {
                    val namespace = cacheNamespace ?: return@runCatching
                    offlineStore?.write(
                        namespace,
                        gson.toJson(
                            CommunicationCacheSnapshot(
                                notifications = notifications,
                                announcements = announcements,
                                unreadCount = unread,
                                notificationTotal = window.total,
                                notificationOffset = window.nextOffset
                            )
                        )
                    )
                }
            }

            _uiState.value = CommunicationUiState(
                isConfigured = true,
                isLoading = false,
                notifications = notifications,
                announcements = announcements,
                unreadCount = unread,
                notificationTotal = window.total,
                notificationOffset = window.nextOffset,
                isLoadingMoreNotifications = false,
                errorMessage = failures.firstOrNull()?.message,
                isCached = failures.isNotEmpty() && hasData,
                lastSyncedAtMillis = syncedAt
            )
        }
    }

    /** Fetch the next server page; offsets advance by rows returned, not deduplicated rows. */
    fun loadMoreNotifications() {
        val source = repository ?: return
        val current = _uiState.value
        if (
            current.isLoading ||
            current.isLoadingMoreNotifications ||
            !current.hasMoreNotifications
        ) return

        val generation = sessionGeneration
        viewModelScope.launch {
            val before = _uiState.value
            if (
                before.isLoading ||
                before.isLoadingMoreNotifications ||
                !before.hasMoreNotifications
            ) return@launch

            _uiState.value = before.copy(isLoadingMoreNotifications = true, errorMessage = null)
            val result = source.notifications(
                limit = PAGE_SIZE,
                offset = before.notificationOffset,
                unreadOnly = false
            )
            if (generation != sessionGeneration) return@launch

            result.fold(
                onSuccess = { page ->
                    val latest = _uiState.value
                    val window = NotificationWindow(
                        items = latest.notifications,
                        total = latest.notificationTotal,
                        nextOffset = latest.notificationOffset,
                        unreadCount = latest.unreadCount
                    ).append(page)
                    val nextState = latest.copy(
                        notifications = window.items,
                        notificationTotal = window.total,
                        notificationOffset = window.nextOffset,
                        unreadCount = window.unreadCount,
                        isLoadingMoreNotifications = false,
                        isCached = false,
                        lastSyncedAtMillis = System.currentTimeMillis()
                    )

                    if (window.items.isNotEmpty() || nextState.announcements.isNotEmpty()) {
                        runCatching {
                            val namespace = cacheNamespace ?: return@runCatching
                            offlineStore?.write(
                                namespace,
                                gson.toJson(
                                    CommunicationCacheSnapshot(
                                        notifications = nextState.notifications,
                                        announcements = nextState.announcements,
                                        unreadCount = nextState.unreadCount,
                                        notificationTotal = nextState.notificationTotal,
                                        notificationOffset = nextState.notificationOffset
                                    )
                                )
                            )
                        }
                    }
                    _uiState.value = nextState
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingMoreNotifications = false,
                        errorMessage = error.message
                    )
                }
            )
        }
    }

    fun markRead(id: String) {
        val source = repository ?: return
        if (_uiState.value.isLoadingMoreNotifications) return
        val generation = sessionGeneration
        viewModelScope.launch {
            source.markNotificationRead(id).onSuccess {
                if (generation == sessionGeneration) refresh()
            }.onFailure { error ->
                if (generation == sessionGeneration) {
                    _uiState.value = _uiState.value.copy(errorMessage = error.message)
                }
            }
        }
    }

    fun markAllRead() {
        val source = repository ?: return
        if (_uiState.value.isLoadingMoreNotifications) return
        val generation = sessionGeneration
        viewModelScope.launch {
            source.markAllNotificationsRead().onSuccess {
                if (generation == sessionGeneration) refresh()
            }.onFailure { error ->
                if (generation == sessionGeneration) {
                    _uiState.value = _uiState.value.copy(errorMessage = error.message)
                }
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val CACHE_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
