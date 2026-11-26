package ph.edu.sfc.connect.ui.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.util.Locale
import ph.edu.sfc.connect.domain.model.CampusMetrics

@Composable
fun NetworkOverviewScreen(viewModel: NetworkViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { if (state.summary == null && !state.loading) viewModel.refresh() }
    val currency = NumberFormat.getCurrencyInstance(Locale("en", "PH"))

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Network overview", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Cross-campus performance and learner risk indicators", style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.loading && state.summary == null) {
            item { CircularProgressIndicator() }
        }
        state.error?.let { message ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
                        OutlinedButton(onClick = viewModel::refresh) { Text("Retry") }
                    }
                }
            }
        }
        state.summary?.let { summary ->
            item {
                Text("Network totals", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                MetricsCard(summary.totals, currency)
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Campuses", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = viewModel::refresh) { Text("Refresh") }
                }
                Text("Updated: ${summary.generatedAt}", style = MaterialTheme.typography.bodySmall)
            }
            items(summary.campuses, key = { it.id }) { campus ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(campus.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Levels: ${campus.levelTypes.joinToString().ifBlank { "Not configured" }} • AY: ${campus.academicYearCode ?: "Not configured"}", style = MaterialTheme.typography.bodySmall)
                    MetricsCard(campus, currency)
                }
            }
            if (summary.campuses.isEmpty()) {
                item { Text("No campuses are available in this network scope.") }
            }
        }
    }
}

@Composable
private fun MetricsCard(metrics: CampusMetrics, currency: NumberFormat) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricLine("Enrolled / capacity", "${metrics.enrolled} / ${metrics.capacity} (${metrics.fillPct}%)")
            MetricLine("Assessed", currency.format(metrics.assessedTotal))
            MetricLine("Collected", "${currency.format(metrics.collectedTotal)} (${metrics.collectionRatePct}%)")
            MetricLine("Attendance rate", metrics.attendanceRatePct?.let { "${it}%" } ?: "No attendance marks")
            MetricLine("At-risk learners", metrics.atRiskCount.toString())
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
