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
import androidx.compose.foundation.layout.weight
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
    var newDescription by remember { mutableStateOf("") }
    var newRoles by remember { mutableStateOf("STUDENT") }
    var newLevels by remember { mutableStateOf("") }
    var newGrades by remember { mutableStateOf("") }
    var newPrograms by remember { mutableStateOf("") }
    var newVisibility by remember { mutableStateOf("AFTER_CLOSE") }
    var editConfig by remember { mutableStateOf(false) }
    var formMode by remember { mutableStateOf<String?>(null) }
    var formA by remember { mutableStateOf("") }
    var formB by remember { mutableStateOf("") }
    var formC by remember { mutableStateOf("") }
    var formD by remember { mutableStateOf("") }
    var formE by remember { mutableStateOf("") }
    var formF by remember { mutableStateOf("") }
    var formG by remember { mutableStateOf("ACTIVE") }
    var formH by remember { mutableStateOf("") }
    var targetId by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.refresh() }
    val actionLabel = when (confirmAction) {
        "open" -> "Open election and seal the voter roll"
        "close" -> "Close voting and seal the ballot chain"
        "publish" -> "Publish final results"
        "cancel" -> "Cancel this election"
        "deletePosition" -> "Delete this position and all its candidates"
        "deleteCandidate" -> "Delete this candidate"
        else -> ""
    }
    if (createDialog) {
        AlertDialog(onDismissRequest = { createDialog = false },
            title = { Text("Create election", color = AdminBrown) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(newTitle, { newTitle = it }, label = { Text("Election title") })
                OutlinedTextField(newStart, { newStart = it }, label = { Text("Start date/time (ISO 8601)") })
                OutlinedTextField(newEnd, { newEnd = it }, label = { Text("End date/time (ISO 8601)") })
                OutlinedTextField(newDescription, { newDescription = it }, label = { Text("Description") })
                OutlinedTextField(newRoles, { newRoles = it }, label = { Text("Eligible roles (comma-separated)") })
                OutlinedTextField(newLevels, { newLevels = it }, label = { Text("Academic levels: JHS, SHS, COLLEGE") })
                OutlinedTextField(newGrades, { newGrades = it }, label = { Text("Eligible grade levels (comma-separated)") })
                OutlinedTextField(newPrograms, { newPrograms = it }, label = { Text("Eligible programs (comma-separated)") })
                OutlinedTextField(newVisibility, { newVisibility = it.uppercase() }, label = { Text("Results visibility: AFTER_CLOSE / LIVE") })
            } },
            confirmButton = { TextButton(onClick = {
                viewModel.createElection(newTitle, newStart, newEnd, newDescription, newRoles, newLevels, newGrades, newPrograms, newVisibility)
                createDialog = false
            }) { Text("Create", color = AdminBrown) } },
            dismissButton = { TextButton(onClick = { createDialog = false }) { Text("Cancel") } })
    }
    if (editConfig && state.selected != null) {
        val current = state.selected!!
        AlertDialog(onDismissRequest = { editConfig = false },
            title = { Text("Election settings & eligibility", color = AdminBrown) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(newTitle, { newTitle = it }, label = { Text("Election title") })
                OutlinedTextField(newDescription, { newDescription = it }, label = { Text("Description") })
                OutlinedTextField(newStart, { newStart = it }, label = { Text("Start date/time (ISO 8601)") })
                OutlinedTextField(newEnd, { newEnd = it }, label = { Text("End date/time (ISO 8601)") })
                OutlinedTextField(newVisibility, { newVisibility = it.uppercase() }, label = { Text("Results visibility: AFTER_CLOSE / LIVE") })
                OutlinedTextField(newRoles, { newRoles = it }, label = { Text("Eligible roles (comma-separated)") })
                OutlinedTextField(newLevels, { newLevels = it }, label = { Text("Academic levels: JHS, SHS, COLLEGE") })
                OutlinedTextField(newGrades, { newGrades = it }, label = { Text("Grade levels (comma-separated)") })
                OutlinedTextField(newPrograms, { newPrograms = it }, label = { Text("Programs (comma-separated)") })
                Text("Eligibility can only change before the voter roll is sealed.", color = AdminMuted, fontSize = 11.sp)
            } },
            confirmButton = { TextButton(onClick = {
                viewModel.updateElectionConfig(newTitle, newDescription, newStart, newEnd, newVisibility, newRoles, newLevels, newGrades, newPrograms)
                editConfig = false
            }) { Text("Save", color = AdminBrown) } },
            dismissButton = { TextButton(onClick = { editConfig = false }) { Text("Cancel") } })
    }
    if (formMode != null) {
        val mode = formMode
        AlertDialog(onDismissRequest = { formMode = null },
            title = { Text(when (mode) { "position" -> "Add ballot position"; "editPosition" -> "Edit ballot position"; "candidate" -> "Add candidate"; "editCandidate" -> "Edit candidate"; else -> "Appoint election officer" }, color = AdminBrown) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mode == "position" || mode == "editPosition") {
                    OutlinedTextField(formA, { formA = it }, label = { Text("Position title") })
                    OutlinedTextField(formH, { formH = it }, label = { Text("Position description (optional)") })
                    OutlinedTextField(formB, { formB = it }, label = { Text("Scope: CAMPUS / LEVEL / GRADE / PROGRAM") })
                    OutlinedTextField(formC, { formC = it }, label = { Text("Max selections (1–50)") })
                    OutlinedTextField(formD, { formD = it }, label = { Text("Academic level (for LEVEL)") })
                    OutlinedTextField(formE, { formE = it }, label = { Text("Grade level (for GRADE)") })
                    OutlinedTextField(formF, { formF = it }, label = { Text("Program (for PROGRAM)") })
                    Text("Enter only the matching scope value. CAMPUS requires no extra value.", color = AdminMuted, fontSize = 11.sp)
                } else if (mode == "candidate" || mode == "editCandidate") {
                    if (mode == "candidate") OutlinedTextField(formA, { formA = it }, label = { Text("Position ID") })
                    OutlinedTextField(formB, { formB = it }, label = { Text("Candidate display name") })
                    if (mode == "candidate") OutlinedTextField(formC, { formC = it }, label = { Text("Campus Person ID") })
                    OutlinedTextField(formD, { formD = it }, label = { Text("Party (optional)") })
                    OutlinedTextField(formE, { formE = it }, label = { Text("Slogan (optional)") })
                    OutlinedTextField(formF, { formF = it }, label = { Text("Biography (optional)") })
                    if (mode == "editCandidate") OutlinedTextField(formG, { formG = it.uppercase() }, label = { Text("Status: ACTIVE / WITHDRAWN / DISQUALIFIED") })
                } else {
                    OutlinedTextField(formA, { formA = it }, label = { Text("Campus user ID") })
                    OutlinedTextField(formB, { formB = it }, label = { Text("Officer role (e.g. MEMBER)") })
                }
            } },
            confirmButton = { TextButton(onClick = {
                when (mode) {
                    "position" -> viewModel.addScopedPosition(formA, formH, formB.uppercase(), formC.toIntOrNull() ?: 1, formD, formE, formF)
                    "editPosition" -> viewModel.updatePosition(targetId, formA, formH, formB.uppercase(), formC.toIntOrNull() ?: 1, formD, formE, formF)
                    "candidate" -> viewModel.addCandidate(formA, formB, formC, false, formD, formE, formF)
                    "editCandidate" -> viewModel.updateCandidate(targetId, formB, formD, formE, formF, formG)
                    else -> viewModel.addOfficer(formA, formB.ifBlank { "MEMBER" })
                }
                formA = ""; formB = ""; formC = ""; formD = ""; formE = ""; formF = ""; formG = "ACTIVE"; formH = ""; formMode = null
            }) { Text("Save", color = AdminBrown) } },
            dismissButton = { TextButton(onClick = { formMode = null }) { Text("Cancel") } })
    }
    if (confirmAction != null) {
        AlertDialog(onDismissRequest = { confirmAction = null },
            title = { Text("Confirm election action", color = AdminBrown) },
            text = { Text("$actionLabel? This action is recorded in the election audit log.", color = AdminMuted) },
            confirmButton = { TextButton(onClick = {
                val action = confirmAction!!; confirmAction = null
                when (action) {
                    "deletePosition" -> viewModel.deletePosition(targetId)
                    "deleteCandidate" -> viewModel.deleteCandidate(targetId)
                    else -> viewModel.runAction(action)
                }
            }) { Text("Confirm", color = AdminBrown) } },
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
                AdminSection("Ballot configuration")
                if (selected.status in setOf("DRAFT", "SCHEDULED")) {
                    Button(onClick = {
                        newTitle = selected.title; newDescription = selected.description
                        newStart = selected.startsAt; newEnd = selected.endsAt
                        newRoles = selected.eligibilityRoles.joinToString(",")
                        newLevels = selected.eligibleLevels.joinToString(",")
                        newGrades = selected.eligibleGrades.joinToString(",")
                        newPrograms = selected.eligiblePrograms.joinToString(",")
                        newVisibility = selected.resultsVisibility
                        editConfig = true
                    }, modifier = Modifier.fillMaxWidth()) { Text("Edit election settings & eligibility") }
                    Button(onClick = { formA = ""; formB = "CAMPUS"; formC = "1"; formD = ""; formE = ""; formF = ""; formH = ""; formMode = "position" }, modifier = Modifier.fillMaxWidth()) { Text("Add position") }
                    Button(onClick = { formA = ""; formB = ""; formC = ""; formD = ""; formE = ""; formF = ""; formMode = "candidate" }, modifier = Modifier.fillMaxWidth()) { Text("Add candidate") }
                } else {
                    Text("Ballot positions and candidates are locked after opening.", color = AdminMuted, fontSize = 12.sp)
                }
                selected.positionItems.forEach { position ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(position.title, color = AdminBrown, fontWeight = FontWeight.Bold)
                            Text(position.scope + " • max " + position.maxSelections + " selections" +
                                listOfNotNull(position.levelType, position.gradeLevel, position.program).filter { it.isNotBlank() }.joinToString(prefix = " • "), color = AdminMuted, fontSize = 12.sp)
                            if (selected.status in setOf("DRAFT", "SCHEDULED")) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        targetId = position.id; formA = position.title; formB = position.scope
                                        formH = position.description; formC = position.maxSelections.toString(); formD = position.levelType.orEmpty()
                                        formE = position.gradeLevel.orEmpty(); formF = position.program.orEmpty()
                                        formMode = "editPosition"
                                    }) { Text("Edit", color = AdminBrown) }
                                    TextButton(onClick = { targetId = position.id; confirmAction = "deletePosition" }) { Text("Delete", color = Color(0xFF9A2D24)) }
                                }
                            }
                            position.candidates.forEach { candidate ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(candidate.displayName + " • " + candidate.status, color = AdminBrown, fontSize = 13.sp)
                                        Text(candidate.party.orEmpty(), color = AdminMuted, fontSize = 11.sp)
                                    }
                                    if (selected.status in setOf("DRAFT", "SCHEDULED")) {
                                        TextButton(onClick = {
                                            targetId = candidate.id; formA = ""; formB = candidate.displayName
                                            formC = ""; formD = candidate.party.orEmpty(); formE = candidate.slogan
                                            formF = candidate.bio; formG = candidate.status; formMode = "editCandidate"
                                        }) { Text("Edit", color = AdminBrown) }
                                        TextButton(onClick = { targetId = candidate.id; confirmAction = "deleteCandidate" }) { Text("Delete", color = Color(0xFF9A2D24)) }
                                    }
                                }
                                if (selected.status in setOf("DRAFT", "SCHEDULED") && candidate.status == "ACTIVE") {
                                    TextButton(onClick = { viewModel.updateCandidateStatus(candidate.id, "WITHDRAWN") }) { Text("Withdraw candidate", color = AdminMuted) }
                                }
                            }
                        }
                    }
                }
                AdminSection("Election officers")
                if (userRole in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR") && selected.status !in setOf("PUBLISHED", "CANCELLED")) {
                    OutlinedButton(onClick = { formMode = "officer" }, modifier = Modifier.fillMaxWidth()) { Text("Appoint officer", color = AdminBrown) }
                }
                selected.officers.forEach { officer ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(officer.name.ifBlank { officer.email }, color = AdminBrown)
                            Text(officer.email + " • " + officer.role, color = AdminMuted, fontSize = 11.sp)
                        }
                        if (userRole in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")) {
                            TextButton(onClick = { viewModel.removeOfficer(officer.id) }) { Text("Remove", color = Color(0xFF9A2D24)) }
                        }
                    }
                }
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
                OutlinedButton(onClick = { viewModel.refreshReporting() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Refresh turnout, results & chain report", color = AdminBrown)
                }
                state.reporting?.let { report ->
                    AdminSection("Election reporting")
                    Text("Live turnout: ${report.turnout.voted} / ${report.turnout.eligible} (${report.turnout.percent}%)",
                        color = AdminBrown, fontWeight = FontWeight.Bold)
                    Text("${report.turnout.recentVotes} votes in the last ${report.turnout.windowMinutes} minutes • ${report.turnout.ratePerMinute} votes/minute",
                        color = AdminMuted, fontSize = 12.sp)
                    Text("Turnout by role", color = AdminBrown, fontWeight = FontWeight.SemiBold)
                    report.turnout.byRole.forEach { (role, count) -> Text("$role: $count", color = AdminMuted, fontSize = 12.sp) }
                    Text("Student turnout by academic level", color = AdminBrown, fontWeight = FontWeight.SemiBold)
                    report.turnout.byLevel.forEach { (level, count) -> Text("$level: $count", color = AdminMuted, fontSize = 12.sp) }
                    report.results?.let { results ->
                        Text("Aggregate results • ${results.ballotsCounted} ballots counted / ${results.ballotsCast} recorded",
                            color = AdminBrown, fontWeight = FontWeight.SemiBold)
                        if (results.chainMismatch) {
                            Text("WARNING: ballot count does not match the election counter. Investigate before publishing.",
                                color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                        }
                        results.positions.forEach { position ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(position.title, color = AdminBrown, fontWeight = FontWeight.Bold)
                                    Text("${position.ballotsWithChoice} ballots with a choice • ${position.abstentions} abstentions",
                                        color = AdminMuted, fontSize = 11.sp)
                                    position.candidates.forEach { candidate ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(Modifier.weight(1f)) {
                                                Text("${candidate.rank}. ${candidate.displayName}", color = AdminBrown, fontWeight = FontWeight.Medium)
                                                Text(candidate.party.orEmpty(), color = AdminMuted, fontSize = 11.sp)
                                            }
                                            Text("${candidate.votes} • ${candidate.percent}%", color = AdminBrown, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } ?: Text("Results are not currently available to this account or are restricted by election publication settings.",
                        color = AdminMuted, fontSize = 12.sp)
                    AdminSection("Ballot-chain verification")
                    Text("Chain cryptographic validation: " + if (report.chain.chainValid) "VALID" else "INVALID",
                        color = if (report.chain.chainValid) AdminBrown else Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                    Text("Matches sealed head: " + when (report.chain.matchesSealedHead) {
                        true -> "YES"
                        false -> "NO — INVESTIGATE"
                        null -> "Not sealed yet"
                    }, color = if (report.chain.matchesSealedHead == false || !report.chain.chainValid) Color(0xFFB3261E) else AdminBrown,
                        fontWeight = FontWeight.Bold)
                    report.chain.reason?.let { Text(it, color = Color(0xFFB3261E), fontSize = 11.sp) }
                    report.chain.brokenAtSeq?.let { Text("First broken ballot sequence: #$it", color = Color(0xFFB3261E), fontSize = 11.sp) }
                    Text("Ballots in chain: ${report.chain.totalBallots} • Hash recipe: ${report.chain.recipe}",
                        color = AdminMuted, fontSize = 11.sp)
                    Text("Only aggregate results and integrity status are displayed here; individual ballot selections are not shown.",
                        color = AdminMuted, fontSize = 11.sp)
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
