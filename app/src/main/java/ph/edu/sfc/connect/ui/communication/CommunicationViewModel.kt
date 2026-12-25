package ph.edu.sfc.connect.ui.communication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import java.time.LocalDate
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
    val errorMessage: String? = null,
    val isConfigured: Boolean = false,
    val isCached: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val canPublishAnnouncement: Boolean = false,
    val canBroadcastSuspension: Boolean = false,
    val isPublishingAnnouncement: Boolean = false,
    val isPublishingSuspension: Boolean = false,
    val publicationErrorMessage: String? = null,
    val publicationSuccessMessage: String? = null
)

private data class CommunicationCacheSnapshot(
    val notifications: List<NotificationItem>,
    val announcements: List<Announcement>,
    val unreadCount: Int
)

/** Loads the signed-in user's inbox and role-filtered announcement feed. */
class CommunicationViewModel(
    private val repository: SchoolDataRepository?,
    private val role: String = "",
    private val offlineStore: EncryptedOfflineStore? = null,
    private val cacheNamespace: String? = null
) : ViewModel() {
    private val gson = Gson()
    private val canPublishAnnouncement = role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN")
    private val canBroadcastSuspension = role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL")
    private val _uiState = MutableStateFlow(emptyState())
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
            unreadCount = snapshot.unreadCount,
            isCached = true,
            lastSyncedAtMillis = saved.savedAtMillis
        )
    }

    /** Remove in-memory school data when the authenticated account changes or signs out. */
    fun clearForSessionChange() {
        _uiState.value = emptyState()
    }

    private fun emptyState() = CommunicationUiState(
        isConfigured = repository != null,
        canPublishAnnouncement = canPublishAnnouncement,
        canBroadcastSuspension = canBroadcastSuspension
    )

    fun dismissPublicationFeedback() {
        _uiState.value = _uiState.value.copy(
            publicationErrorMessage = null,
            publicationSuccessMessage = null
        )
    }

    fun publishAnnouncement(
        title: String,
        body: String,
        audience: List<String>,
        pinned: Boolean
    ) {
        if (!canPublishAnnouncement) {
            _uiState.value = _uiState.value.copy(
                publicationErrorMessage = "Only campus administrators and super administrators can publish general announcements."
            )
            return
        }
        val source = repository ?: run {
            _uiState.value = _uiState.value.copy(
                publicationErrorMessage = "The school publishing service is not connected."
            )
            return
        }
        val current = _uiState.value
        if (current.isPublishingAnnouncement || current.isPublishingSuspension) return

        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        val allowedAudiences = setOf(
            "ALL", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL",
            "DEAN", "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC", "HR_OFFICER"
        )
        val cleanAudience = audience.distinct().filter { it in allowedAudiences }
        if (cleanTitle.isBlank() || cleanTitle.length > 200) {
            _uiState.value = current.copy(publicationErrorMessage = "Enter a title between 1 and 200 characters.")
            return
        }
        if (cleanBody.isBlank() || cleanBody.length > 4000) {
            _uiState.value = current.copy(publicationErrorMessage = "Enter announcement text up to 4,000 characters.")
            return
        }
        if (cleanAudience.isEmpty() || ("ALL" in cleanAudience && cleanAudience.size > 1)) {
            _uiState.value = current.copy(publicationErrorMessage = "Choose either everyone or one or more specific school roles.")
            return
        }

        _uiState.value = current.copy(
            isPublishingAnnouncement = true,
            publicationErrorMessage = null,
            publicationSuccessMessage = null
        )
        viewModelScope.launch {
            source.publishAnnouncement(cleanTitle, cleanBody, cleanAudience, pinned).fold(
                onSuccess = { announcement ->
                    val latest = _uiState.value
                    _uiState.value = latest.copy(
                        isPublishingAnnouncement = false,
                        announcements = (listOf(announcement) + latest.announcements)
                            .distinctBy { it.id }
                            .take(200),
                        publicationErrorMessage = null,
                        publicationSuccessMessage = "Announcement published to the selected audience."
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isPublishingAnnouncement = false,
                        publicationErrorMessage = error.message ?: "The school service rejected the announcement."
                    )
                }
            )
        }
    }

    fun publishSuspension(date: String, reason: String, levels: List<String>) {
        if (!canBroadcastSuspension) {
            _uiState.value = _uiState.value.copy(
                publicationErrorMessage = "Your role cannot publish class-suspension notices."
            )
            return
        }
        val source = repository ?: run {
            _uiState.value = _uiState.value.copy(
                publicationErrorMessage = "The school publishing service is not connected."
            )
            return
        }
        val current = _uiState.value
        if (current.isPublishingAnnouncement || current.isPublishingSuspension) return

        val cleanDate = date.trim()
        val cleanReason = reason.trim()
        val cleanLevels = levels.map(String::trim).filter(String::isNotEmpty).distinct().takeIf { it.isNotEmpty() }
        val parsedDate = runCatching { LocalDate.parse(cleanDate) }.getOrNull()
        if (parsedDate == null) {
            _uiState.value = current.copy(
                publicationErrorMessage = "Enter a real calendar date using YYYY-MM-DD."
            )
            return
        }
        if (cleanReason.isBlank() || cleanReason.length > 2000) {
            _uiState.value = current.copy(
                publicationErrorMessage = "Enter a reason up to 2,000 characters."
            )
            return
        }
        if (cleanLevels.orEmpty().any { it.length > 60 }) {
            _uiState.value = current.copy(
                publicationErrorMessage = "Each academic level label must be 60 characters or fewer."
            )
            return
        }

        _uiState.value = current.copy(
            isPublishingSuspension = true,
            publicationErrorMessage = null,
            publicationSuccessMessage = null
        )
        viewModelScope.launch {
            source.publishSuspension(cleanDate, cleanReason, cleanLevels).fold(
                onSuccess = { announcement ->
                    val latest = _uiState.value
                    _uiState.value = latest.copy(
                        isPublishingSuspension = false,
                        announcements = (listOf(announcement) + latest.announcements)
                            .distinctBy { it.id }
                            .take(200),
                        publicationErrorMessage = null,
                        publicationSuccessMessage = "Class-suspension notice published. The school service will display it to eligible school portals."
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isPublishingSuspension = false,
                        publicationErrorMessage = error.message ?: "The school service rejected the suspension notice."
                    )
                }
            )
        }
    }

    fun refresh() {
        val source = repository
        if (source == null) {
            val current = _uiState.value
            val hasData = current.notifications.isNotEmpty() || current.announcements.isNotEmpty()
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
            val failures = listOfNotNull(
                inbox.exceptionOrNull(),
                notices.exceptionOrNull(),
                count.exceptionOrNull()
            )
            val notifications = inbox.getOrNull()?.items ?: previous.notifications
            val announcements = notices.getOrNull() ?: previous.announcements
            val unread = count.getOrNull() ?: inbox.getOrNull()?.unreadCount ?: previous.unreadCount
            val successCount = listOf(inbox, notices, count).count { it.isSuccess }
            val syncedAt = if (successCount > 0) System.currentTimeMillis() else previous.lastSyncedAtMillis
            val hasData = notifications.isNotEmpty() || announcements.isNotEmpty()

            if (successCount > 0 && hasData) {
                runCatching {
                    val namespace = cacheNamespace ?: return@runCatching
                    offlineStore?.write(
                        namespace,
                        gson.toJson(CommunicationCacheSnapshot(notifications, announcements, unread))
                    )
                }
            }

            _uiState.value = CommunicationUiState(
                isConfigured = true,
                isLoading = false,
                notifications = notifications,
                announcements = announcements,
                unreadCount = unread,
                errorMessage = failures.firstOrNull()?.message,
                isCached = failures.isNotEmpty() && hasData,
                lastSyncedAtMillis = syncedAt,
                canPublishAnnouncement = canPublishAnnouncement,
                canBroadcastSuspension = canBroadcastSuspension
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
