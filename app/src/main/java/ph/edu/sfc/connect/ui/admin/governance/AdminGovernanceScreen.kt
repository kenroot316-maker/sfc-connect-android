package ph.edu.sfc.connect.ui.admin.governance

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.domain.model.AuditEntry
import ph.edu.sfc.connect.domain.model.CampusMetrics
import ph.edu.sfc.connect.domain.model.GovernedCampus
import java.text.NumberFormat
import java.util.Locale

private val GovBrown = Color(0xFF3F2A20)
private val GovBrownLight = Color(0xFF735541)
private val GovGold = Color(0xFFB68D4E)
private val GovIvory = Color(0xFFF8F5EF)
private val GovMuted = Color(0xFF8A776B)
private val GovRed = Color(0xFF9A332B)

@Composable
fun AdminGovernanceScreen(
    viewModel: AdminGovernanceViewModel,
    role: String,
    ownCampusId: String?,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var editCampus by remember { mutableStateOf<GovernedCampus?>(null) }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.exportedCsv) {
        val csv = state.exportedCsv ?: return@LaunchedEffect
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "SFC Connect audit export")
                putExtra(Intent.EXTRA_TEXT, csv)
            }
            context.startActivity(Intent.createChooser(send, "Share audit CSV"))
        }
        viewModel.clearExportedCsv()
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            OutlinedButton(onClick = onBack) { Text("Back", color = GovBrown) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("SCHOOL GOVERNANCE", color = GovMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text("Administration & oversight", color = GovBrown, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    when (role) {
                        "SUPER_ADMIN" -> "Network performance, campus configuration and school-wide audit."
                        "HR_OFFICER" -> "Network performance, campus overview and account governance audit."
                        "CAMPUS_ADMIN" -> "Your campus configuration and activity trail."
                        else -> "Review the activity trail for your campus."
                    },
                    color = GovBrownLight,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        state.errorMessage?.let { message ->
            item {
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFFFEEE9), shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
                    Text(message, Modifier.padding(12.dp), color = GovRed, fontSize = 12.sp)
                }
            }
        }
        state.actionMessage?.let { message ->
            item {
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFE9F1E8), shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
                    Text(message, Modifier.padding(12.dp), color = Color(0xFF315B39), fontSize = 12.sp)
                }
            }
        }

        if (viewModel.canViewNetwork) {
            item {
                SectionHeader("Network overview", "Live totals from the school API")
            }
            if (state.isLoadingNetwork && state.networkSummary == null) {
                item { LoadingCard("Loading network metrics…") }
            }
            state.networkSummary?.let { summary ->
                item {
                    summary.totals?.let { metrics ->
                        NetworkTotalsCard(metrics, summary.generatedAt)
                    }
                }
                item {
                    Text("Campus comparison", color = GovBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                items(summary.campuses, key = { it.id }) { metrics ->
                    CampusMetricsCard(metrics)
                }
            }
        }

        if (viewModel.canViewCampusDirectory || viewModel.canViewOwnCampus) {
            item {
                SectionHeader("Campus administration", if (viewModel.canEditCampus) "Super Admin configuration" else "Read-only campus information")
            }
            if (state.isLoadingCampuses && state.campuses.isEmpty()) {
                item { LoadingCard("Loading campuses…") }
            }
            if (viewModel.canViewOwnCampus) {
                state.selectedCampus?.let { campus ->
                    item {
                        CampusDetailCard(
                            campus = campus,
                            canEdit = false,
                            onEdit = {}
                        )
                    }
                }
                if (state.selectedCampus == null && state.isConfigured) {
                    item { LoadingCard("Loading your campus…") }
                }
            } else {
                items(state.campuses, key = { it.id }) { campus ->
                    CampusDirectoryCard(
                        campus = campus,
                        canEdit = viewModel.canEditCampus,
                        onOpen = { viewModel.openCampus(campus.id) },
                        onEdit = { viewModel.openCampus(campus.id) }
                    )
                }
                if (state.isLoadingCampuses && state.campuses.isEmpty()) {
                    item { LoadingCard("Loading campus directory…") }
                }
            }
        }

        if (viewModel.canViewAudit) {
            item {
                SectionHeader("Governance audit trail", "Authenticated activity records · latest 300")
            }
            item {
                AuditFilterCard(
                    query = state.auditQuery,
                    entity = state.auditEntity,
                    action = state.auditAction,
                    campusId = state.auditCampusId,
                    campuses = if (viewModel.canFilterAuditByCampus) state.campuses else emptyList(),
                    canFilterCampus = viewModel.canFilterAuditByCampus,
                    isLoading = state.isLoadingAudit,
                    isExporting = state.isExportingAudit,
                    onQuery = viewModel::updateAuditQuery,
                    onEntity = viewModel::updateAuditEntity,
                    onAction = viewModel::updateAuditAction,
                    onCampus = viewModel::updateAuditCampus,
                    onSearch = viewModel::searchAudit,
                    onExport = viewModel::exportAudit
                )
            }
            if (state.isLoadingAudit && state.auditEntries.isEmpty()) {
                item { LoadingCard("Loading audit records…") }
            } else if (state.auditEntries.isEmpty()) {
                item {
                    EmptyCard(
                        "No audit entries found",
                        "Try a different filter. The activity feed only displays records visible to your role."
                    )
                }
            } else {
                items(state.auditEntries, key = { it.id }) { entry ->
                    AuditEntryCard(entry)
                }
            }
        }

        item {
            Text(
                "All campus access, audit visibility and configuration changes are validated by I-LEARN on the server. Offline sessions cannot access this workspace.",
                color = GovMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }

    state.selectedCampus?.takeIf { !viewModel.canViewOwnCampus }?.let { campus ->
        CampusDetailDialog(
            campus = campus,
            canEdit = viewModel.canEditCampus,
            onDismiss = viewModel::closeCampusDetail,
            onEdit = { editCampus = campus }
        )
    }

    editCampus?.let { campus ->
        CampusSettingsDialog(
            campus = campus,
            isSaving = state.isUpdatingCampus,
            errorMessage = state.errorMessage,
            onDismiss = { if (!state.isUpdatingCampus) editCampus = null },
            onSave = { name, faith, levels ->
                viewModel.updateCampus(name, faith, levels)
                editCampus = null
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = GovBrown, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(subtitle, color = GovMuted, fontSize = 11.sp)
    }
}

@Composable
private fun NetworkTotalsCard(metrics: CampusMetrics, generatedAt: String) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = GovBrown),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("NETWORK TOTAL", color = Color(0xFFE7D8BE), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricTile("Enrolled", metrics.enrolled.toString(), "of ${metrics.capacity} capacity", light = true)
                MetricTile("At risk", metrics.atRiskCount.toString(), "unique learners", light = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricTile("Collection", percent(metrics.collectionRatePct), money(metrics.collectedTotal), light = true)
                MetricTile("Attendance", metrics.attendanceRatePct?.let(::percent) ?: "—", "${metrics.attendanceMarks} marks", light = true)
            }
            Text("Updated: $generatedAt", color = Color(0xFFD9C6A9), fontSize = 9.sp)
        }
    }
}

@Composable
private fun CampusMetricsCard(metrics: CampusMetrics) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(metrics.name, color = GovBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(metrics.academicYearCode, metrics.levelTypes.joinToString().takeIf(String::isNotBlank))
                            .joinToString(" • "),
                        color = GovMuted,
                        fontSize = 10.sp
                    )
                }
                Text("${metrics.enrolled} / ${metrics.capacity}", color = GovBrown, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            MetricBar("Capacity", metrics.fillPct)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SmallMetric("Collection", percent(metrics.collectionRatePct))
                SmallMetric("Attendance", metrics.attendanceRatePct?.let(::percent) ?: "—")
                SmallMetric("At risk", metrics.atRiskCount.toString())
            }
            Text("Collected ${money(metrics.collectedTotal)} of ${money(metrics.assessedTotal)} assessed", color = GovMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, note: String, light: Boolean) {
    Column(Modifier.padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = if (light) Color(0xFFE2D3BC) else GovMuted, fontSize = 10.sp)
        Text(value, color = if (light) Color.White else GovBrown, fontWeight = FontWeight.Bold, fontSize = 23.sp)
        Text(note, color = if (light) Color(0xFFD9C6A9) else GovMuted, fontSize = 9.sp)
    }
}

@Composable
private fun SmallMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(value, color = GovBrown, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(label, color = GovMuted, fontSize = 9.sp)
    }
}

@Composable
private fun MetricBar(label: String, value: Int) {
    val safe = value.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = GovMuted, fontSize = 10.sp)
            Text(percent(safe), color = GovBrown, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Surface(Modifier.fillMaxWidth(), color = Color(0xFFEDE6DC), shape = androidx.compose.foundation.shape.RoundedCornerShape(50)) {
            Box(Modifier.fillMaxWidth().padding(2.dp)) {
                Surface(
                    Modifier.fillMaxWidth(safe / 100f).padding(vertical = 1.dp).height(7.dp),
                    color = GovGold,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
                ) {}
            }
        }
    }
}

@Composable
private fun CampusDirectoryCard(
    campus: GovernedCampus,
    canEdit: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(campus.name, color = GovBrown, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                campus.levelTypes.joinToString(" • ").ifBlank { "No academic levels configured" },
                color = GovMuted,
                fontSize = 11.sp
            )
            Text("Faith Formation: ${if (campus.faithFormationEnabled) "Enabled" else "Disabled"}", color = GovMuted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpen) { Text("View details", color = GovBrown) }
                if (canEdit) Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = GovBrown)
                ) { Text("Configure") }
            }
        }
    }
}

@Composable
private fun CampusDetailCard(campus: GovernedCampus, canEdit: Boolean, onEdit: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(campus.name, color = GovBrown, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Slug: ${campus.slug}", color = GovMuted, fontSize = 11.sp)
            Text("Levels: ${campus.levelTypes.joinToString().ifBlank { "None" }}", color = GovBrownLight, fontSize = 12.sp)
            Text("Faith Formation: ${if (campus.faithFormationEnabled) "Enabled" else "Disabled"}", color = GovBrownLight, fontSize = 12.sp)
            campus.counts?.let { counts ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SmallMetric("Students", counts.students.toString())
                    SmallMetric("Sections", counts.sections.toString())
                    SmallMetric("Academic years", counts.academicYears.toString())
                    SmallMetric("Accounts", counts.users.toString())
                }
            }
            if (canEdit) Button(onClick = onEdit, colors = ButtonDefaults.buttonColors(containerColor = GovBrown)) {
                Text("Configure campus")
            }
        }
    }
}

@Composable
private fun CampusDetailDialog(
    campus: GovernedCampus,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(campus.name, color = GovBrown, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Campus slug: ${campus.slug}", color = GovMuted, fontSize = 11.sp)
                Text("Academic levels: ${campus.levelTypes.joinToString().ifBlank { "None" }}", color = GovBrownLight, fontSize = 12.sp)
                Text("Faith Formation: ${if (campus.faithFormationEnabled) "Enabled" else "Disabled"}", color = GovBrownLight, fontSize = 12.sp)
                campus.counts?.let { counts ->
                    Text("Students: ${counts.students}", color = GovBrown)
                    Text("Sections: ${counts.sections}", color = GovBrown)
                    Text("Academic years: ${counts.academicYears}", color = GovBrown)
                    Text("User accounts: ${counts.users}", color = GovBrown)
                }
            }
        },
        confirmButton = {
            if (canEdit) TextButton(onClick = onEdit) { Text("Configure", color = GovBrown) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = GovMuted) } },
        containerColor = Color.White
    )
}

@Composable
private fun CampusSettingsDialog(
    campus: GovernedCampus,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String, Boolean, Set<String>) -> Unit
) {
    var name by remember(campus.id) { mutableStateOf(campus.name) }
    var faith by remember(campus.id) { mutableStateOf(campus.faithFormationEnabled) }
    val levels = remember(campus.id) { androidx.compose.runtime.mutableStateListOf<String>().apply { addAll(campus.levelTypes) } }
    val options = listOf("JHS", "SHS", "COLLEGE")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Campus configuration", color = GovBrown, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Changes apply to the campus configuration and are recorded in the governance audit trail.", color = GovMuted, fontSize = 11.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Campus name") },
                    enabled = !isSaving
                )
                Text("Academic levels", color = GovBrown, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                options.forEach { level ->
                    FilterChip(
                        selected = level in levels,
                        onClick = { if (level in levels) levels.remove(level) else levels.add(level) },
                        enabled = !isSaving,
                        label = { Text(level) }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Faith Formation module", color = GovBrown, fontWeight = FontWeight.SemiBold)
                        Text("Campus-level module availability.", color = GovMuted, fontSize = 10.sp)
                    }
                    Switch(checked = faith, onCheckedChange = { faith = it }, enabled = !isSaving)
                }
                errorMessage?.let { Text(it, color = GovRed, fontSize = 11.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, faith, levels.toSet()) }, enabled = !isSaving && name.isNotBlank()) {
                Text(if (isSaving) "Saving…" else "Save settings", color = GovBrown, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel", color = GovMuted) } },
        containerColor = Color.White
    )
}

@Composable
private fun AuditFilterCard(
    query: String,
    entity: String,
    action: String,
    campusId: String,
    campuses: List<GovernedCampus>,
    canFilterCampus: Boolean,
    isLoading: Boolean,
    isExporting: Boolean,
    onQuery: (String) -> Unit,
    onEntity: (String) -> Unit,
    onAction: (String) -> Unit,
    onCampus: (String) -> Unit,
    onSearch: () -> Unit,
    onExport: () -> Unit
) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(query, onQuery, Modifier.fillMaxWidth(), label = { Text("Search actor, action or entity") }, singleLine = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(entity, onEntity, Modifier.weight(1f), label = { Text("Entity") }, singleLine = true)
                OutlinedTextField(action, onAction, Modifier.weight(1f), label = { Text("Action") }, singleLine = true)
            }
            if (canFilterCampus) {
                OutlinedTextField(
                    campusId,
                    onCampus,
                    Modifier.fillMaxWidth(),
                    label = { Text("Campus ID filter (optional)") },
                    singleLine = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSearch, enabled = !isLoading, colors = ButtonDefaults.buttonColors(containerColor = GovBrown)) {
                    Text(if (isLoading) "Searching…" else "Search")
                }
                OutlinedButton(onClick = onExport, enabled = !isExporting && !isLoading) {
                    Text(if (isExporting) "Preparing…" else "Export CSV", color = GovBrown)
                }
            }
        }
    }
}

@Composable
private fun AuditEntryCard(entry: AuditEntry) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(entry.action, color = GovBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(entry.createdAt, color = GovMuted, fontSize = 9.sp)
            }
            Text("${entry.entity}${entry.entityId?.let { " · $it" } ?: ""}", color = GovBrownLight, fontSize = 11.sp)
            Text("By ${entry.actorName} · ${entry.campusId ?: "Network-wide"}", color = GovMuted, fontSize = 10.sp)
            entry.metaJson?.takeIf(String::isNotBlank)?.let {
                Text(it.take(900), color = GovMuted, fontSize = 9.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun LoadingCard(label: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(20.dp), color = GovGold, strokeWidth = 2.dp)
            Text(label, color = GovMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EmptyCard(title: String, message: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = GovBrown, fontWeight = FontWeight.Bold)
            Text(message, color = GovMuted, fontSize = 12.sp)
        }
    }
}

private fun percent(value: Int) = "$value%"
private fun money(value: Double): String =
    NumberFormat.getCurrencyInstance(Locale("en", "PH")).format(value)
