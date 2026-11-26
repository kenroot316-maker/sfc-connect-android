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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ElectionBrown = Color(0xFF3F2A20)
private val ElectionMuted = Color(0xFF735541)
private val ElectionIvory = Color(0xFFF8F5EF)
private val ElectionGold = Color(0xFFB68D4E)

@Composable
fun ElectionsScreen(viewModel: ElectionsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var showVoteConfirmation by androidx.compose.runtime.remember(state.ballot?.id) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(Unit) { viewModel.refresh() }
    Surface(Modifier.fillMaxSize(), color = ElectionIvory) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedButton(onClick = { if (state.ballot != null) viewModel.back() else onBack() }) { Text("Back", color = ElectionBrown) }
            Text("SFC CONNECT • ELECTIONS", color = ElectionMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text(state.ballot?.title ?: "Voting centre", color = ElectionBrown, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            if (state.loading) CircularProgressIndicator(color = ElectionBrown)
            state.error?.let { Text(it, color = ElectionMuted, fontSize = 13.sp) }
            state.receipts.forEach { receipt ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your ballot was submitted", color = ElectionBrown, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Election reference: ${receipt.electionId}", color = ElectionMuted, fontSize = 11.sp)
                        Text("Private receipt code — save it somewhere secure. It is shown only once by the school server.", color = ElectionMuted)
                        Text(receipt.code, color = ElectionBrown, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(receipt.code)) }, modifier = Modifier.fillMaxWidth()) { Text("Copy receipt code") }
                        Text("Ballot #${receipt.sequence} • ${receipt.castDay}", color = ElectionMuted)
                        Text(receipt.note, color = ElectionMuted, fontSize = 12.sp)
                        OutlinedButton(
                            onClick = { viewModel.verifySavedReceipt(receipt) },
                            enabled = !state.loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (state.loading) "Verifying…" else "Verify this receipt") }
                        if (state.verifiedElectionId == receipt.electionId) {
                            state.verified?.let { verified ->
                                Text(
                                    "Receipt verified • ballot #${verified.sequence} • ${verified.castDay}",
                                    color = ElectionBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                verified.selections.forEach { selection ->
                                    Text(
                                        "${selection.position}: ${if (selection.abstained) "Abstained" else selection.candidates.joinToString()}",
                                        color = ElectionMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val ballot = state.ballot
            if (ballot == null) {
                if (state.elections.isEmpty() && !state.loading && state.error == null) {
                    Text(if (state.configured) "There are no elections assigned to your account right now." else
                        "Your eligible elections will appear here after the approved school connection is enabled.", color = ElectionMuted)
                }
                state.elections.forEach { election ->
                    Card(Modifier.fillMaxWidth().clickable { viewModel.open(election.id) },
                        colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(election.title, color = ElectionBrown, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("${election.status} • ${if (election.hasVoted) "Ballot submitted" else "Not yet voted"}",
                                color = ElectionMuted, fontSize = 12.sp)
                            Text(if (election.resultsPublic) "Results are public" else "Results are not public",
                                color = ElectionMuted, fontSize = 12.sp)
                            Text("Open election", color = ElectionBrown, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Text("Choose up to the allowed number of candidates for each position. You may leave a position blank.",
                    color = ElectionMuted, fontSize = 13.sp)
                Text("Status: ${ballot.status} • ${if (ballot.open) "Voting open" else "Voting closed"}",
                    color = ElectionBrown, fontWeight = FontWeight.SemiBold)
                ballot.positions.forEach { position ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(position.title, color = ElectionBrown, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Select up to ${position.maxSelections}", color = ElectionMuted, fontSize = 12.sp)
                            position.description?.let { Text(it, color = ElectionMuted, fontSize = 13.sp) }
                            position.candidates.forEach { candidate ->
                                val selected = candidate.id in state.selections[position.id].orEmpty()
                                Row(Modifier.fillMaxWidth().clickable(enabled = ballot.open && !ballot.hasVoted) {
                                    viewModel.toggle(position.id, candidate.id)
                                }.padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(candidate.name, color = ElectionBrown, fontWeight = FontWeight.SemiBold)
                                        candidate.party?.let { Text(it, color = ElectionMuted, fontSize = 12.sp) }
                                        candidate.slogan?.let { Text(it, color = ElectionMuted, fontSize = 12.sp) }
                                    }
                                    Text(if (selected) "✓ Selected" else "Select", color = if (selected) ElectionGold else ElectionMuted)
                                }
                            }
                        }
                    }
                }
                if (ballot.open && !ballot.hasVoted) {
                    Text("Review your choices before submitting. A submitted ballot cannot be changed.", color = ElectionMuted, fontSize = 12.sp)
                    Button(
                        onClick = { showVoteConfirmation = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.loading && ballot.open && !ballot.hasVoted
                    ) {
                        Text("Review and submit")
                    }
                }
                if (ballot.hasVoted) {
                    Text("Our records show that you have already voted. Use your private receipt to verify your ballot.", color = ElectionMuted)
                    OutlinedTextField(value = state.receiptInput, onValueChange = viewModel::setReceipt,
                        modifier = Modifier.fillMaxWidth(), label = { Text("Receipt code") }, singleLine = true)
                    OutlinedButton(onClick = { viewModel.verifyReceipt() }, modifier = Modifier.fillMaxWidth()) { Text("Verify receipt") }
                    state.verified?.let { verified ->
                        Text("Receipt verified • ballot #${verified.sequence} • ${verified.castDay}", color = ElectionBrown, fontWeight = FontWeight.Bold)
                        verified.selections.forEach { selection ->
                            Text("${selection.position}: ${if (selection.abstained) "Abstained" else selection.candidates.joinToString()}", color = ElectionMuted)
                        }
                    }
                }

                if (showVoteConfirmation) {
                    val selectedCount = ballot.positions.sumOf { position ->
                        state.selections[position.id].orEmpty().size
                    }
                    val abstentionCount = ballot.positions.count { position ->
                        state.selections[position.id].orEmpty().isEmpty()
                    }
                    AlertDialog(
                        onDismissRequest = { if (!state.loading) showVoteConfirmation = false },
                        title = { Text("Submit your ballot?", color = ElectionBrown, fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "You selected $selectedCount candidate(s) across ${ballot.positions.size} position(s).",
                                    color = ElectionBrown
                                )
                                Text(
                                    "$abstentionCount position(s) will be recorded as blank/abstained.",
                                    color = ElectionMuted,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "Once the school server accepts this ballot, it cannot be changed. Your private receipt will be shown once; save it securely.",
                                    color = ElectionMuted,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showVoteConfirmation = false
                                    viewModel.submitVote()
                                },
                                enabled = !state.loading
                            ) { Text(if (state.loading) "Submitting…" else "Confirm vote", color = ElectionBrown, fontWeight = FontWeight.Bold) }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showVoteConfirmation = false },
                                enabled = !state.loading
                            ) { Text("Review choices", color = ElectionMuted) }
                        },
                        containerColor = Color.White
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
