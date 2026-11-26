package ph.edu.sfc.connect.ui.finance
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.FinanceOverview
import ph.edu.sfc.connect.domain.repository.FinanceRepository

data class FinanceUiState(val loading: Boolean = false, val overview: FinanceOverview? = null, val error: String? = null)
class FinanceViewModel(private val repository: FinanceRepository?) : ViewModel() {
    private val _state = MutableStateFlow(FinanceUiState())
    val state: StateFlow<FinanceUiState> = _state.asStateFlow()
    fun refresh() {
        val source = repository
        if (source == null) { _state.value = FinanceUiState(error = "Finance service is not available in this session."); return }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            source.loadOverview().fold(
                onSuccess = { _state.value = FinanceUiState(overview = it) },
                onFailure = { _state.value = FinanceUiState(error = it.message ?: "Unable to load finance overview.") }
            )
        }
    }
}
