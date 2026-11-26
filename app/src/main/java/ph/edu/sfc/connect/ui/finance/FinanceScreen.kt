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
fun FinanceScreen(viewModel: FinanceViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    val money = NumberFormat.getCurrencyInstance(Locale("en", "PH"))
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = FinanceGold)
                Column(Modifier.weight(1f)) {
                    Text("FINANCE OFFICE", color = FinanceMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("Finance overview", color = FinanceBrown, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
                TextButton(onClick = viewModel::refresh) { Icon(Icons.Outlined.Refresh, contentDescription = "Refresh") }
            }
            Text("Read-only campus collections and receivables summary.", color = FinanceMuted, fontSize = 12.sp)
        }
        if (state.loading && state.overview == null) item {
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
                    Button(onClick = viewModel::refresh) { Text("Try again") }
                }
            }
        } }
        state.overview?.let { data ->
            item { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FinanceMetric("Collected today", money.format(data.dayCollected), "${data.dayPaymentCount} confirmed payments · ${data.dayDate}")
                FinanceMetric("Collected this month", money.format(data.monthCollected), data.monthLabel)
                FinanceMetric("Receivables", money.format(data.receivables), "Fee assessments less confirmed payments")
                FinanceMetric("Pending confirmations", data.pendingConfirmations.toString(), "Payments awaiting confirmation")
            } }
            item { Text("COLLECTION BY METHOD", color = FinanceMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
            if (data.monthByMethod.isEmpty()) item { Text("No confirmed collections recorded this month.", color = FinanceMuted, fontSize = 13.sp) }
            else items(data.monthByMethod.entries.sortedByDescending { it.value }.toList()) { entry ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(entry.key.replace('_', ' '), color = FinanceBrown, fontSize = 13.sp)
                    Text(money.format(entry.value), color = FinanceBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item { TextButton(onClick = onBack) { Text("Back to services", color = FinanceBrown) } }
    }
}
@Composable
private fun FinanceMetric(title: String, value: String, detail: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = FinanceMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = FinanceBrown, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = FinanceMuted, fontSize = 10.sp)
        }
    }
}
