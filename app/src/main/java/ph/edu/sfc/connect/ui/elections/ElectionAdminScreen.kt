package ph.edu.sfc.connect.ui.elections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AdminBrown = Color(0xFF4A3024)
private val AdminMuted = Color(0xFF6B4938)
private val AdminIvory = Color(0xFFF7F2E9)
private val AdminGold = Color(0xFFC6A15B)

@Composable
fun ElectionAdminScreen(viewModel: ElectionAdminViewModel, onBack: () -> Unit, userRole: String = "") {
    val state by viewModel.state.collectAsState()
    var confirmAction by remember { mutableStateOf<String?>(null) }
    var createDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newStart by remember { mutableStateOf("") }
    var newEnd by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.refresh() }
    val actionLabel = when (confirmAction) {
        "open" -> "Open election and seal the voter roll"
        "close" -> "Close voting and seal the ballot chain"
        "publish" -> "Publish final results"
        "cancel" -> "Cancel this election"
        else -> ""
    }
    if (createDialog) {
        AlertDialog(onDismissRequest = { createDialog = false },
            title = { Text("Create election", color = AdminBrown) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(newTitle, { newTitle = it }, label = { Text("Election title") })
                OutlinedTextField(newStart, { newStart = it }, label = { Text("Start date/time (ISO 8601)") })
                OutlinedTextField(newEnd, { newEnd = it }, label = { Text("End date/time (ISO 8601)") })
            } },
            confirmButton = { TextButton(onClick = {
                viewModel.createElection(newTitle, newStart, newEnd, "")
                createDialog = false
            }) { Text("Create", color = AdminBrown) } },
            dismissButton = { TextButton(onClick = { createDialog = false }) { Text("Cancel") } })
    }
    if (confirmAction != null) {
        AlertDialog(onDismissRequest = { confirmAction = null },
            title = { Text("Confirm election action", color = AdminBrown) },
            text = { Text("$actionLabel? This action is recorded in the election audit log.", color = AdminMuted) },
            confirmButton = { TextButton(onClick = { val action = confirmAction!!; confirmAction = null; viewModel.runAction(action) }) { Text("Confirm", color = AdminBrown) } },
            dismissButton = { TextButton(onClick = { confirmAction = null }) { Text("Not now") } })
    }
    Surface(Modifier.fillMaxSize(), color = AdminIvory) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedButton(onClick = { if (state.selected != null) viewModel.back() else onBack() }) { Text("Back", color = AdminBrown) }
            Text("SFC CONNECT • ELECTION COMMISSION", color = AdminMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Text(state.selected?.title ?: "Election administration", color = AdminBrown, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            if (state.loading) CircularProgressIndicator(color = AdminBrown)
            state.error?.let { Text(it, color = AdminMuted, fontSize = 13.sp) }
            val selected = state.selected
            if (selected == null) {
                Text("Only elections assigned to your account or manageable by your campus role are listed.", color = AdminMuted, fontSize = 13.sp)
                if (userRole in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")) {
                    Button(onClick = { createDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Create election") }
                }
                if (state.elections.isEmpty() && !state.loading && state.error == null) {
                    Text(if (state.configured) "No elections are assigned to your account." else
                        "Election management will become available after the approved school API connection is configured.", color = AdminMuted)
                }
                state.elections.forEach { election ->
                    Card(Modifier.fillMaxWidth().clickable { viewModel.open(election.id) },
                        colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(election.title, color = AdminBrown, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("${election.kind} • ${election.status}", color = AdminMuted, fontSize = 12.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${election.voted}/${election.eligible} voted", color = AdminBrown)
                                Text("${election.positions} positions • ${election.candidates} candidates", color = AdminMuted, fontSize = 12.sp)
                            }
                            Text("Manage election", color = AdminBrown, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Text("Status: ${selected.status} • Results: ${selected.resultsVisibility}", color = AdminBrown, fontWeight = FontWeight.SemiBold)
                Text("Positions: ${selected.positions} • Candidates: ${selected.candidates}", color = AdminMuted)
                Text("Turnout: ${selected.voted} / ${selected.eligible} • Ballots cast: ${selected.ballotsCast}", color = AdminBrown)
                Text("Schedule: ${selected.startsAt} — ${selected.endsAt}", color = AdminMuted, fontSize = 12.sp)
                Text("Lifecycle", color = AdminBrown, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                LifecycleRow("Voter roll sealed", selected.rollSealedAt)
                LifecycleRow("Opened", selected.openedAt)
                LifecycleRow("Closed", selected.closedAt)
                LifecycleRow("Results published", selected.publishedAt)
                OutlinedButton(onClick = { viewModel.inspect() }, modifier = Modifier.fillMaxWidth()) { Text("Refresh roll & integrity audit", color = AdminBrown) }
                state.roll?.let { roll ->
                    AdminSection("Eligibility roll")
                    Text("State: ${if (roll.sealed) "Sealed" else "Preview only"} • Eligible: ${roll.total} • Voted: ${roll.voted}",
                        color = AdminBrown)
                    Text("Eligible without portal login: ${roll.withoutLogin}", color = AdminMuted)
                    roll.byRole.forEach { (role, count) -> Text("$role: $count", color = AdminMuted) }
                    roll.byLevel.forEach { (level, count) -> Text("${level.ifBlank { "Unspecified level" }}: $count", color = AdminMuted) }
                }
                state.audit?.let { audit ->
                    AdminSection("Ballot integrity")
                    Text("Ballots stored: ${audit.ballotsStored} • Counter: ${audit.ballotsCast}", color = AdminBrown)
                    Text("Counter matches stored ballots: ${if (audit.agrees) "Yes" else "NO — INVESTIGATE"}",
                        color = if (audit.agrees) AdminMuted else Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                    Text("Voted marks: ${audit.votedMarked} • Eligible: ${audit.eligible}", color = AdminMuted)
                    Text("Ballot has voter identity column: ${audit.ballotHasVoterColumn}", color = AdminMuted)
                    Text("Hash recipe: ${audit.recipe}", color = AdminMuted, fontSize = 11.sp)
                }
                AdminSection("Lifecycle actions")
                when (selected.status) {
                    "DRAFT", "SCHEDULED" -> AdminAction("Open and seal voter roll", enabled = true) { confirmAction = "open" }
                    "OPEN" -> AdminAction("Close voting", enabled = true) { confirmAction = "close" }
                    "CLOSED" -> AdminAction("Publish results", enabled = true) { confirmAction = "publish" }
                }
                if (selected.status !in setOf("PUBLISHED", "CANCELLED")) {
                    OutlinedButton(onClick = { confirmAction = "cancel" }, modifier = Modifier.fillMaxWidth()) {
                        Text("Cancel election", color = Color(0xFF9A2D24))
                    }
                }
                Text("Actions are validated by the server against your campus role or election-officer appointment. Opening seals eligibility; closing seals the ballot chain; published results cannot be cancelled.",
                    color = AdminMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LifecycleRow(label: String, value: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = AdminMuted, fontSize = 12.sp)
        Text(value ?: "Not yet", color = AdminBrown, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AdminSection(title: String) {
    Text(title, color = AdminBrown, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Surface(Modifier.fillMaxWidth().height(2.dp), color = AdminGold) {}
}

@Composable
private fun AdminAction(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(label) }
}
