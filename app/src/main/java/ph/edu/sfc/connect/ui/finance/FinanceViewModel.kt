package ph.edu.sfc.connect.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.FinanceAgingReport
import ph.edu.sfc.connect.domain.model.FinanceCollectionsReport
import ph.edu.sfc.connect.domain.model.FinanceOverview
import ph.edu.sfc.connect.domain.repository.FinanceRepository

enum class FinanceSection { OVERVIEW, COLLECTIONS, AGING }

data class FinanceUiState(
    val loading: Boolean = false,
    val overview: FinanceOverview? = null,
    val collections: FinanceCollectionsReport? = null,
    val aging: FinanceAgingReport? = null,
    val section: FinanceSection = FinanceSection.OVERVIEW,
    val error: String? = null,
    val collectionDay: String = "",
    val orFrom: String = "",
    val orTo: String = ""
)

class FinanceViewModel(private val repository: FinanceRepository?) : ViewModel() {
    private val _state = MutableStateFlow(FinanceUiState())
    val state: StateFlow<FinanceUiState> = _state.asStateFlow()

    fun selectSection(section: FinanceSection) {
        _state.value = _state.value.copy(section = section, error = null)
        when (section) {
            FinanceSection.OVERVIEW -> if (_state.value.overview == null) refresh()
            FinanceSection.COLLECTIONS -> if (_state.value.collections == null) loadCollections()
            FinanceSection.AGING -> if (_state.value.aging == null) loadAging()
        }
    }

    fun refresh() = loadOverview()

    fun retryCurrent() {
        when (_state.value.section) {
            FinanceSection.OVERVIEW -> loadOverview()
            FinanceSection.COLLECTIONS -> loadCollections()
            FinanceSection.AGING -> loadAging()
        }
    }

    fun updateCollectionDay(value: String) {
        _state.value = _state.value.copy(collectionDay = value.take(10), error = null)
    }

    fun updateOrFrom(value: String) {
        _state.value = _state.value.copy(orFrom = value.trim(), error = null)
    }

    fun updateOrTo(value: String) {
        _state.value = _state.value.copy(orTo = value.trim(), error = null)
    }

    fun clearCollectionFilters() {
        _state.value = _state.value.copy(
            collectionDay = "",
            orFrom = "",
            orTo = "",
            collections = null,
            error = null
        )
        loadCollections()
    }

    fun applyCollectionFilters() {
        val current = _state.value
        val day = current.collectionDay.trim()
        if (day.isNotEmpty() && runCatching { LocalDate.parse(day) }.isFailure) {
            _state.value = current.copy(error = "Enter a valid collection date in YYYY-MM-DD format.")
            return
        }
        _state.value = current.copy(collections = null, error = null)
        loadCollections()
    }

    private fun loadOverview() = execute { repository ->
        repository.loadOverview().map { data ->
            _state.value = _state.value.copy(overview = data)
        }
    }

    private fun loadCollections() {
        val filters = _state.value
        execute { repository ->
            repository.loadCollections(
                day = filters.collectionDay.trim().takeIf(String::isNotEmpty),
                orFrom = filters.orFrom.trim().takeIf(String::isNotEmpty),
                orTo = filters.orTo.trim().takeIf(String::isNotEmpty)
            ).map { data ->
                _state.value = _state.value.copy(collections = data)
            }
        }
    }

    private fun loadAging() = execute { repository ->
        repository.loadAging().map { data ->
            _state.value = _state.value.copy(aging = data)
        }
    }

    private fun execute(request: suspend (FinanceRepository) -> Result<Unit>) {
        val source = repository
        if (source == null) {
            _state.value = _state.value.copy(
                loading = false,
                error = "Finance service is not available in this session."
            )
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = try {
                request(source)
            } catch (e: Exception) {
                Result.failure(e)
            }
            _state.value = _state.value.copy(
                loading = false,
                error = result.exceptionOrNull()?.message
            )
        }
    }
}
