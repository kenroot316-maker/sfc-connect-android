package ph.edu.sfc.connect.ui.faith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Locale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.FaithFormationEvent
import ph.edu.sfc.connect.domain.model.FaithFormationOverview
import ph.edu.sfc.connect.domain.repository.FaithFormationRepository

data class FaithFormationUiState(
    val loading: Boolean = false,
    val overview: FaithFormationOverview? = null,
    val events: List<FaithFormationEvent> = emptyList(),
    val sacraments: List<ph.edu.sfc.connect.domain.model.FaithSacramentRecord> = emptyList(),
    val serviceLogs: List<ph.edu.sfc.connect.domain.model.FaithServiceHourLog> = emptyList(),
    val error: String? = null
)

class FaithFormationViewModel(private val repository: FaithFormationRepository?) : ViewModel() {
    private val _state = MutableStateFlow(FaithFormationUiState())
    val state: StateFlow<FaithFormationUiState> = _state.asStateFlow()

    fun refresh() {
        val source = repository
        if (source == null) {
            _state.value = _state.value.copy(loading = false, error = "Faith Formation is not configured for this session.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val overview = source.loadOverview()
            val events = source.loadEvents()
            val sacraments = source.loadSacraments()
            val serviceLogs = source.loadServiceLogs()
            val error = overview.exceptionOrNull()?.message ?: events.exceptionOrNull()?.message ?: sacraments.exceptionOrNull()?.message ?: serviceLogs.exceptionOrNull()?.message
            _state.value = FaithFormationUiState(
                loading = false,
                overview = overview.getOrNull(),
                events = events.getOrDefault(emptyList()),
                sacraments = sacraments.getOrDefault(emptyList()),
                serviceLogs = serviceLogs.getOrDefault(emptyList()),
                error = error
            )
        }
    }
}

@Composable
fun FaithFormationScreen(viewModel: FaithFormationViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Faith Formation", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Saint Francis College · campus formation")
                }
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
        if (state.loading) item { CircularProgressIndicator() }
        state.error?.let { message ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
                        Button(onClick = viewModel::refresh) { Text("Retry") }
                    }
                }
            }
        }
        state.overview?.let { overview ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FORMATION OVERVIEW", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric("Upcoming events", overview.upcomingEvents.toString(), Modifier.weight(1f))
                        Metric("Total events", overview.totalEvents.toString(), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric("Sacraments", overview.sacraments.toString(), Modifier.weight(1f))
                        Metric("Pending service logs", overview.pendingServiceLogs.toString(), Modifier.weight(1f))
                    }
                    Metric("Approved service hours", String.format(Locale.getDefault(), "%.1f hrs", overview.approvedHours), Modifier.fillMaxWidth())
                }
            }
            item { Text("SACRAMENTS BY TYPE", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            items(overview.sacramentsByType) { item ->
                Card { Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(item.type.replace('_', ' ')); Text(item.count.toString(), fontWeight = FontWeight.Bold)
                } }
            }
        }
        item { Spacer(Modifier.height(4.dp)); Text("SACRAMENT RECORDS", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        if (!state.loading && state.sacraments.isEmpty() && state.error == null) {
            item { Text("No sacrament records are currently available.") }
        }
        items(state.sacraments, key = { "sacrament-${it.id}" }) { record ->
            Card {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(record.studentName, fontWeight = FontWeight.Bold)
                    Text(record.type.replace('_', ' ') + (record.date?.let { " · $it" } ?: ""))
                    record.churchName?.takeIf(String::isNotBlank)?.let { Text("Church: $it") }
                    record.officiant?.takeIf(String::isNotBlank)?.let { Text("Officiant: $it") }
                    record.notes?.takeIf(String::isNotBlank)?.let { Text(it) }
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)); Text("SERVICE-HOUR LOGS", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        if (!state.loading && state.serviceLogs.isEmpty() && state.error == null) {
            item { Text("No service-hour logs are currently available.") }
        }
        items(state.serviceLogs, key = { "service-${it.id}" }) { log ->
            Card {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(log.studentName, fontWeight = FontWeight.Bold)
                    Text("${log.hours} hours · ${log.date} · ${log.status}")
                    Text(log.description)
                    log.reviewNote?.takeIf(String::isNotBlank)?.let { Text("Review: $it") }
                    log.reviewerName?.takeIf(String::isNotBlank)?.let { Text("Reviewed by: $it") }
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)); Text("FORMATION EVENTS", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        if (!state.loading && state.events.isEmpty() && state.error == null) {
            item { Text("No formation events are currently available.") }
        }
        items(state.events, key = { it.id }) { event ->
            Card {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(event.title, fontWeight = FontWeight.Bold)
                    Text(event.kind.replace('_', ' ') + if (event.upcoming) " · UPCOMING" else "")
                    Text(event.startsAt.replace('T', ' ').take(16))
                    event.location?.takeIf(String::isNotBlank)?.let { Text(it) }
                    event.description?.takeIf(String::isNotBlank)?.let { Text(it) }
                    Text("Attendance recorded: ${event.attendanceCount}")
                }
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
