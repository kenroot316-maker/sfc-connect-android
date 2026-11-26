package ph.edu.sfc.connect.ui.elections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.ElectionBallot
import ph.edu.sfc.connect.domain.model.ElectionReceipt
import ph.edu.sfc.connect.domain.model.ElectionSummary
import ph.edu.sfc.connect.domain.model.VerifiedElectionBallot
import ph.edu.sfc.connect.domain.repository.ElectionsRepository
import ph.edu.sfc.connect.data.security.ElectionReceiptStore

data class ElectionsState(
    val configured: Boolean = false, val loading: Boolean = false, val error: String? = null,
    val elections: List<ElectionSummary> = emptyList(), val ballot: ElectionBallot? = null,
    val selections: Map<String, List<String>> = emptyMap(), val receipt: ElectionReceipt? = null,
    val receipts: List<ElectionReceipt> = emptyList(),
    val verified: VerifiedElectionBallot? = null,
    val verifiedElectionId: String? = null,
    val receiptInput: String = ""
)

class ElectionsViewModel(
    private val repository: ElectionsRepository? = null,
    private val role: String,
    private val receiptStore: ElectionReceiptStore? = null
) : ViewModel() {
    private val allowed = role in setOf("STUDENT", "FACULTY", "PARENT")
    private val _state = MutableStateFlow(
        ElectionsState(configured = repository != null && allowed)
    )
    val state: StateFlow<ElectionsState> = _state.asStateFlow()

    init {
        val savedReceipts = runCatching { receiptStore?.read().orEmpty() }.getOrDefault(emptyList())
        _state.value = _state.value.copy(
            receipts = savedReceipts,
            receipt = savedReceipts.lastOrNull()
        )
    }

    fun refresh() {
        if (!allowed) { _state.value = _state.value.copy(error = "Voting is available only to eligible student, faculty, or parent accounts."); return }
        val repo = repository ?: run {
            _state.value = _state.value.copy(configured = false, error = "Elections will appear after a secure, approved school API connection is configured.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.mine()
            _state.value = _state.value.copy(loading = false,
                elections = result.getOrNull().orEmpty(), error = result.exceptionOrNull()?.message)
        }
    }

    fun open(electionId: String) {
        if (_state.value.loading) return
        val repo = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, ballot = null, selections = emptyMap(), verified = null)
            val result = repo.ballot(electionId)
            _state.value = _state.value.copy(loading = false, ballot = result.getOrNull(),
                selections = result.getOrNull()?.positions?.associate { it.id to emptyList<String>() }.orEmpty(),
                error = result.exceptionOrNull()?.message)
        }
    }

    fun toggle(positionId: String, candidateId: String) {
        val ballot = _state.value.ballot ?: return
        if (!ballot.open || ballot.hasVoted || _state.value.loading) return
        val position = ballot.positions.firstOrNull { it.id == positionId } ?: return
        val current = _state.value.selections[positionId].orEmpty()
        val next = if (candidateId in current) current - candidateId
            else if (current.size < position.maxSelections) current + candidateId else current
        _state.value = _state.value.copy(selections = _state.value.selections + (positionId to next))
    }

    fun submitVote() {
        val current = _state.value
        if (current.loading) return
        val repo = repository ?: return
        val ballot = current.ballot ?: return
        if (!ballot.open || ballot.hasVoted) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.cast(ballot.id, _state.value.selections)
            val latest = _state.value
            val newReceipt = result.getOrNull()
            val updatedReceipts = if (newReceipt == null) {
                latest.receipts
            } else {
                (latest.receipts.filterNot { it.electionId == newReceipt.electionId } + newReceipt)
            }
            val receiptSaveFailure = if (newReceipt != null) {
                runCatching {
                    requireNotNull(receiptStore) { "Secure receipt storage is unavailable." }
                        .save(updatedReceipts)
                }.exceptionOrNull()
            } else {
                null
            }
            _state.value = latest.copy(
                loading = false,
                ballot = if (newReceipt != null) latest.ballot?.copy(hasVoted = true) else latest.ballot,
                receipt = newReceipt ?: latest.receipt,
                receipts = updatedReceipts,
                error = result.exceptionOrNull()?.message ?: if (receiptSaveFailure != null) {
                    "Your ballot was submitted, but the receipt could not be saved securely on this device. Copy it before leaving this screen."
                } else {
                    null
                }
            )
            if (result.isSuccess) {
                refresh()
            } else {
                // A network failure can happen after the server commits the ballot
                // but before the one-time receipt reaches the device. Re-read the
                // ballot status; never blindly retry a possibly committed vote.
                _state.value = _state.value.copy(loading = true)
                val reconciled = repo.ballot(ballot.id)
                val confirmed = reconciled.getOrNull()
                val latestState = _state.value
                _state.value = latestState.copy(
                    loading = false,
                    ballot = confirmed ?: latestState.ballot,
                    error = if (confirmed?.hasVoted == true) {
                        "The school server shows that your ballot is already recorded, but the one-time receipt was not received. Do not submit again. Contact the election commission for help."
                    } else {
                        latestState.error
                    }
                )
            }
        }
    }

    fun setReceipt(value: String) {
        _state.value = _state.value.copy(
            receiptInput = value,
            verified = null,
            verifiedElectionId = null
        )
    }

    fun verifySavedReceipt(receipt: ElectionReceipt) {
        if (_state.value.loading) return
        val repo = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.verify(receipt.electionId, receipt.code)
            _state.value = _state.value.copy(
                loading = false,
                verified = result.getOrNull(),
                verifiedElectionId = if (result.isSuccess) receipt.electionId else null,
                error = result.exceptionOrNull()?.message
            )
        }
    }

    fun verifyReceipt() {
        if (_state.value.loading) return
        val repo = repository ?: return
        val ballot = _state.value.ballot ?: return
        val receipt = _state.value.receiptInput.trim()
        if (receipt.isBlank()) { _state.value = _state.value.copy(error = "Enter your receipt code first."); return }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.verify(ballot.id, receipt)
            _state.value = _state.value.copy(
                loading = false,
                verified = result.getOrNull(),
                verifiedElectionId = if (result.isSuccess) ballot.id else null,
                error = result.exceptionOrNull()?.message
            )
        }
    }

    fun back() { _state.value = _state.value.copy(ballot = null, selections = emptyMap(), verified = null, verifiedElectionId = null, receiptInput = "", error = null) }
    fun clear() {
        runCatching { receiptStore?.clear() }
        _state.value = ElectionsState(configured = repository != null && allowed)
    }
}
