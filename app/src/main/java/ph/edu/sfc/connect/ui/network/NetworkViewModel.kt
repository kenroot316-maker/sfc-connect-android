package ph.edu.sfc.connect.ui.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.NetworkSummary
import ph.edu.sfc.connect.domain.repository.NetworkRepository

data class NetworkUiState(
    val loading: Boolean = false,
    val summary: NetworkSummary? = null,
    val error: String? = null
)

class NetworkViewModel(private val repository: NetworkRepository?) : ViewModel() {
    private val _state = MutableStateFlow(NetworkUiState())
    val state: StateFlow<NetworkUiState> = _state.asStateFlow()

    fun refresh() {
        val source = repository
        if (source == null) {
            _state.value = _state.value.copy(loading = false, error = "Network overview is unavailable in this session.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = try { source.loadSummary() } catch (e: Exception) { Result.failure(e) }
            _state.value = _state.value.copy(
                loading = false,
                summary = result.getOrNull() ?: _state.value.summary,
                error = result.exceptionOrNull()?.message
            )
        }
    }
}
