package ph.edu.sfc.connect.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.util.Locale

private val FinanceBrown = Color(0xFF3F2A20)
private val FinanceMuted = Color(0xFF806E62)
private val FinanceGold = Color(0xFFB68D4E)

@Composable
fun FinanceScreen(viewModel: FinanceViewModel, onBack: () -> Unit, onManage: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    val money = remember { NumberFormat.getCurrencyInstance(Locale("en", "PH")) }
    val context = LocalContext.current
    var exportError by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.AccountBalance, contentDescription = "Finance office", tint = FinanceGold)
                Column(Modifier.weight(1f)) {
                    Text("FINANCE OFFICE", color = FinanceMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("Finance overview", color = FinanceBrown, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(onClick = viewModel::retryCurrent) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh finance report", tint = FinanceBrown)
                }
            }
            Text("Live, read-only campus finance information.", color = FinanceMuted, fontSize = 12.sp)
            TextButton(onClick = onManage) {
                Text("Manage fee items and official receipts", color = FinanceBrown, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FinanceSection.entries.forEach { section ->
                    val selected = state.section == section
                    TextButton(
                        onClick = { viewModel.selectSection(section) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(contentColor = if (selected) FinanceBrown else FinanceMuted)
                    ) {
                        Text(
                            when (section) {
                                FinanceSection.OVERVIEW -> "Overview"
                                FinanceSection.COLLECTIONS -> "Collections"
                                FinanceSection.AGING -> "Receivables"
                            },
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            HorizontalDivider(color = FinanceGold.copy(alpha = 0.45f), thickness = 1.dp)
        }
        if (state.loading && when (state.section) {
                FinanceSection.OVERVIEW -> state.overview == null
                FinanceSection.COLLECTIONS -> state.collections == null
                FinanceSection.AGING -> state.aging == null
            }) item {
            Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = FinanceGold)
                    Spacer(Modifier.height(8.dp))
                    Text("Loading live finance data…", color = FinanceMuted, fontSize = 12.sp)
                }
            }
        }
        state.error?.let { message -> item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF2E8))) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(message, color = FinanceBrown, fontSize = 13.sp)
                    Button(onClick = viewModel::retryCurrent) { Text("Try again") }
                }
            }
        } }
        exportError?.let { message -> item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF2E8))) {
                Text(message, modifier = Modifier.padding(12.dp), color = FinanceBrown, fontSize = 11.sp)
            }
        } }
        when (state.section) {
            FinanceSection.OVERVIEW -> state.overview?.let { data ->
                item { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinanceMetric("Collected today", money.format(data.dayCollected), "${data.dayPaymentCount} confirmed payments · ${data.dayDate}")
                    FinanceMetric("Collected this month", money.format(data.monthCollected), data.monthLabel)
                    FinanceMetric("Receivables", money.format(data.receivables), "Fee assessments less confirmed payments")
                    FinanceMetric("Pending confirmations", data.pendingConfirmations.toString(), "Payments awaiting confirmation")
                } }
                item { Text("COLLECTION BY METHOD", color = FinanceMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                if (data.monthByMethod.isEmpty()) item { FinanceEmpty("No confirmed collections recorded this month.") }
                else items(data.monthByMethod.entries.sortedByDescending { it.value }) { entry ->
                    FinanceReportRow(entry.key.replace('_', ' '), money.format(entry.value))
                }
            }
            FinanceSection.COLLECTIONS -> {
                item {
                    CollectionFilterPanel(
                        day = state.collectionDay,
                        orFrom = state.orFrom,
                        orTo = state.orTo,
                        loading = state.loading,
                        onDayChange = viewModel::updateCollectionDay,
                        onOrFromChange = viewModel::updateOrFrom,
                        onOrToChange = viewModel::updateOrTo,
                        onApply = viewModel::applyCollectionFilters,
                        onClear = viewModel::clearCollectionFilters
                    )
                }
                state.collections?.let { report ->
                    item {
                        OutlinedButton(
                            enabled = !state.loading,
                            onClick = {
                                runCatching {
                                    val file = createFinanceCollectionsCsv(context, report)
                                    shareFinanceCsv(context, file, "Collections report ${report.date}")
                                    exportError = null
                                }.onFailure { exportError = it.message ?: "The collections CSV could not be exported." }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Export collections CSV") }
                    }
                    item { FinanceMetric("Total collected", money.format(report.totalAmount), "${report.paymentCount} confirmed receipts · ${report.date}") }
                    if (report.rows.isEmpty()) item { FinanceEmpty("No confirmed collections match these filters.") }
                    items(report.rows) { row ->
                        FinanceReportCard(
                            title = row.studentName,
                            value = money.format(row.amount),
                            detail = "OR ${row.orNumber} · ${row.method.replace('_', ' ')}",
                            footer = row.receivedByName?.let { "Received by $it" } ?: row.paidAt
                        )
                    }
                }
            }
            FinanceSection.AGING -> state.aging?.let { report ->
                item {
                    OutlinedButton(
                        enabled = !state.loading,
                        onClick = {
                            runCatching {
                                val file = createFinanceAgingCsv(context, report)
                                shareFinanceCsv(context, file, "Receivables aging ${report.asOf}")
                                exportError = null
                            }.onFailure { exportError = it.message ?: "The receivables CSV could not be exported." }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export receivables CSV") }
                }
                item { FinanceMetric("Outstanding receivables", money.format(report.receivables), "As of ${report.asOf} · ${report.rows.size} unpaid assessments") }
                if (report.bucketTotals.isNotEmpty()) {
                    item { Text("AGING BUCKETS", color = FinanceMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                    items(report.bucketTotals) { bucket ->
                        FinanceReportRow("${bucket.bucket} days · ${bucket.rows} records", money.format(bucket.amount))
                    }
                }
                if (report.rows.isEmpty()) item { FinanceEmpty("No outstanding assessments were found.") }
                items(report.rows) { row ->
                    FinanceReportCard(
                        title = row.studentName,
                        value = money.format(row.balance),
                        detail = "${row.academicYearCode} · ${row.bucket} days outstanding",
                        footer = "Assessed ${money.format(row.assessed)} · Paid ${money.format(row.paid)}"
                    )
                }
            }
        }
        item {
            Text(
                "Financial records are displayed for review only. Payment posting, confirmation, refunds and voids must be completed through the authorized finance workflow.",
                color = FinanceMuted, fontSize = 10.sp
            )
            TextButton(onClick = onBack) { Text("Back to services", color = FinanceBrown) }
        }
    }
}


@Composable
private fun CollectionFilterPanel(
    day: String,
    orFrom: String,
    orTo: String,
    loading: Boolean,
    onDayChange: (String) -> Unit,
    onOrFromChange: (String) -> Unit,
    onOrToChange: (String) -> Unit,
    onApply: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("FILTER COLLECTIONS", color = FinanceBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            OutlinedTextField(
                value = day,
                onValueChange = onDayChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !loading,
                label = { Text("Collection date (YYYY-MM-DD)") },
                placeholder = { Text("Leave blank for default date") }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = orFrom,
                    onValueChange = onOrFromChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !loading,
                    label = { Text("OR from") }
                )
                OutlinedTextField(
                    value = orTo,
                    onValueChange = onOrToChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !loading,
                    label = { Text("OR to") }
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onApply, enabled = !loading, colors = ButtonDefaults.buttonColors(containerColor = FinanceBrown)) {
                    Text("Apply filters")
                }
                TextButton(onClick = onClear, enabled = !loading) {
                    Text("Clear", color = FinanceMuted)
                }
            }
        }
    }
}

@Composable
private fun FinanceMetric(title: String, value: String, detail: String) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = FinanceMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = FinanceBrown, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = FinanceMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun FinanceReportRow(title: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = FinanceBrown, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = FinanceBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FinanceReportCard(title: String, value: String, detail: String, footer: String) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = FinanceBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(value, color = FinanceBrown, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text(detail, color = FinanceMuted, fontSize = 11.sp)
            Text(footer, color = FinanceMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun FinanceEmpty(message: String) {
    Text(message, color = FinanceMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp))
}
