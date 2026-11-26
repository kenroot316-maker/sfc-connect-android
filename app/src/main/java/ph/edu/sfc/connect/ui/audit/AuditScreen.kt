package ph.edu.sfc.connect.ui.audit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AuditFilters
import ph.edu.sfc.connect.domain.model.AuditRecord
import ph.edu.sfc.connect.domain.repository.AuditRepository
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class AuditUiState(
    val loading: Boolean = false,
    val rows: List<AuditRecord> = emptyList(),
    val query: String = "",
    val entity: String = "",
    val action: String = "",
    val campusId: String = "",
    val error: String? = null
)

class AuditViewModel(private val repository: AuditRepository?) : ViewModel() {
    private val _state = MutableStateFlow(AuditUiState())
    val state: StateFlow<AuditUiState> = _state.asStateFlow()

    fun updateQuery(value: String) { _state.value = _state.value.copy(query = value) }
    fun updateEntity(value: String) { _state.value = _state.value.copy(entity = value) }
    fun updateAction(value: String) { _state.value = _state.value.copy(action = value) }
    fun updateCampus(value: String) { _state.value = _state.value.copy(campusId = value) }

    fun refresh() {
        val source = repository
        if (source == null) {
            _state.value = _state.value.copy(loading = false, error = "Audit logs are not configured for this session.")
            return
        }
        val current = _state.value
        viewModelScope.launch {
            _state.value = current.copy(loading = true, error = null)
            val result = source.load(
                AuditFilters(current.query, current.entity, current.action, current.campusId),
                limit = 200
            )
            _state.value = _state.value.copy(
                loading = false,
                rows = result.getOrDefault(emptyList()),
                error = result.exceptionOrNull()?.message
            )
        }
    }
}

@Composable
fun AuditScreen(viewModel: AuditViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Governance audit", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Searchable administrative activity · newest first")
                }
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
        item {
            OutlinedTextField(state.query, viewModel::updateQuery, Modifier.fillMaxWidth(), label = { Text("Search actor, action or entity") }, singleLine = true)
            OutlinedTextField(state.entity, viewModel::updateEntity, Modifier.fillMaxWidth(), label = { Text("Entity contains") }, singleLine = true)
            OutlinedTextField(state.action, viewModel::updateAction, Modifier.fillMaxWidth(), label = { Text("Action contains") }, singleLine = true)
            OutlinedTextField(state.campusId, viewModel::updateCampus, Modifier.fillMaxWidth(), label = { Text("Campus ID (network roles only)") }, singleLine = true)
            Button(onClick = viewModel::refresh, modifier = Modifier.fillMaxWidth(), enabled = !state.loading) { Text("Apply filters / Refresh") }
        }
        if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        state.error?.let { message ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = viewModel::refresh) { Text("Retry") }
                    }
                }
            }
        }
        item { Text("${state.rows.size} audit records", fontWeight = FontWeight.Bold) }
        if (!state.loading && state.rows.isEmpty() && state.error == null) {
            item { Text("No audit records match these filters.") }
        }
        items(state.rows, key = { it.id }) { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(row.action, fontWeight = FontWeight.Bold)
                    Text("${row.entity}${row.entityId?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.bodyMedium)
                    Text("By ${row.actorName} · ${row.createdAt.replace('T', ' ').take(19)}", style = MaterialTheme.typography.bodySmall)
                    row.campusId?.let { Text("Campus: $it", style = MaterialTheme.typography.bodySmall) }
                    row.metadata?.takeIf { it.isNotEmpty() }?.let { Text(it.entries.joinToString { e -> "${e.key}: ${e.value}" }, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        item { Text("Showing up to 200 records. Server-side access scope and permissions apply.", style = MaterialTheme.typography.bodySmall) }
    }
}
