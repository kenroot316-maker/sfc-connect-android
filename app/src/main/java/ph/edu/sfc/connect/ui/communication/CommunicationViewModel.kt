package ph.edu.sfc.connect.ui.communication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.Announcement
import ph.edu.sfc.connect.domain.model.NotificationItem
import ph.edu.sfc.connect.domain.repository.SchoolDataRepository

data class CommunicationUiState(
    val isLoading: Boolean = false,
    val notifications: List<NotificationItem> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val unreadCount: Int = 0,
    val errorMessage: String? = null,
    val isConfigured: Boolean = false
)

/** Loads only the signed-in user's inbox and role-filtered announcement feed. */
class CommunicationViewModel(
    private val repository: SchoolDataRepository?
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        CommunicationUiState(isConfigured = repository != null)
    )
    val uiState: StateFlow<CommunicationUiState> = _uiState.asStateFlow()

    fun refresh() {
        val source = repository
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "The secure school API has not been connected to an approved test environment yet."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val inbox = source.notifications()
            val notices = source.announcements()
            val count = source.unreadCount()
            val inboxFailure = inbox.exceptionOrNull()
            val noticesFailure = notices.exceptionOrNull()
            val countFailure = count.exceptionOrNull()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                notifications = inbox.getOrNull()?.items ?: _uiState.value.notifications,
                announcements = notices.getOrNull() ?: _uiState.value.announcements,
                unreadCount = count.getOrNull() ?: inbox.getOrNull()?.unreadCount ?: _uiState.value.unreadCount,
                errorMessage = inboxFailure?.message ?: noticesFailure?.message ?: countFailure?.message
            )
        }
    }

    fun markRead(id: String) {
        val source = repository ?: return
        viewModelScope.launch {
            source.markNotificationRead(id).onSuccess {
                _uiState.value = _uiState.value.copy(
                    notifications = _uiState.value.notifications.map {
                        if (it.id == id) it.copy(readAt = "read") else it
                    },
                    unreadCount = (_uiState.value.unreadCount - it).coerceAtLeast(0)
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(errorMessage = error.message)
            }
        }
    }

    fun markAllRead() {
        val source = repository ?: return
        viewModelScope.launch {
            source.markAllNotificationsRead().onSuccess {
                _uiState.value = _uiState.value.copy(
                    notifications = _uiState.value.notifications.map {
                        if (it.isRead) it else it.copy(readAt = "read")
                    },
                    unreadCount = (_uiState.value.unreadCount - it).coerceAtLeast(0)
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(errorMessage = error.message)
            }
        }
    }
}
