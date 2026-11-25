package ph.edu.sfc.connect.ui.elections

import com.google.gson.JsonObject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.ElectionAdminOverview
import ph.edu.sfc.connect.domain.model.ElectionAdminSummary
import ph.edu.sfc.connect.domain.model.ElectionAuditOverview
import ph.edu.sfc.connect.domain.model.ElectionRollOverview
import ph.edu.sfc.connect.domain.model.ElectionReportingOverview
import ph.edu.sfc.connect.domain.repository.ElectionAdminRepository

data class ElectionAdminState(
    val configured: Boolean = false, val loading: Boolean = false, val error: String? = null,
    val elections: List<ElectionAdminSummary> = emptyList(), val selected: ElectionAdminOverview? = null,
    val roll: ElectionRollOverview? = null, val audit: ElectionAuditOverview? = null,
    val liveTurnout: String? = null, val pendingAction: String? = null,
    val reporting: ElectionReportingOverview? = null
)

class ElectionAdminViewModel(private val repository: ElectionAdminRepository? = null) : ViewModel() {
    private val _state = MutableStateFlow(ElectionAdminState(configured = repository != null))
    val state: StateFlow<ElectionAdminState> = _state.asStateFlow()

    fun refresh() {
        val repo = repository ?: run {
            _state.value = _state.value.copy(configured = false,
                error = "Assigned election management work will appear after a secure, approved school API connection is configured.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.list()
            _state.value = _state.value.copy(loading = false, elections = result.getOrNull().orEmpty(),
                error = result.exceptionOrNull()?.message)
        }
    }

    fun open(id: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, selected = null, roll = null, audit = null, reporting = null)
            val result = repo.detail(id)
            _state.value = _state.value.copy(loading = false, selected = result.getOrNull(),
                error = result.exceptionOrNull()?.message)
        }
    }

    fun inspect() {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val roll = repo.roll(id)
            val audit = repo.audit(id)
            _state.value = _state.value.copy(loading = false, roll = roll.getOrNull(), audit = audit.getOrNull(),
                error = roll.exceptionOrNull()?.message ?: audit.exceptionOrNull()?.message)
        }
    }

    fun refreshReporting() {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.reporting(id)
            _state.value = _state.value.copy(loading = false, reporting = result.getOrNull(),
                error = result.exceptionOrNull()?.message)
        }
    }

    fun refreshTurnout() {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            val result = repo.detail(id)
            _state.value = _state.value.copy(selected = result.getOrNull() ?: _state.value.selected,
                error = result.exceptionOrNull()?.message)
        }
    }

    fun runAction(action: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        if (action !in setOf("open", "close", "publish", "cancel")) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, pendingAction = action)
            val result = repo.lifecycle(id, action)
            _state.value = _state.value.copy(loading = false, pendingAction = null,
                selected = result.getOrNull() ?: _state.value.selected,
                error = result.exceptionOrNull()?.message)
            if (result.isSuccess) { inspect(); refreshReporting() }
        }
    }

    fun createElection(title: String, startsAt: String, endsAt: String, description: String, roles: String = "STUDENT", levels: String = "", grades: String = "", programs: String = "", visibility: String = "AFTER_CLOSE") {
        val repo = repository ?: return
        val body = JsonObject().apply {
            addProperty("title", title.trim())
            addProperty("startsAt", startsAt.trim())
            addProperty("endsAt", endsAt.trim())
            if (description.isNotBlank()) addProperty("description", description.trim())
            addProperty("kind", "SSG")
            addProperty("resultsVisibility", visibility)
            fun values(raw: String) = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            add("eligibleRoles", com.google.gson.JsonArray().apply { values(roles).forEach { value -> add(value) } })
            add("eligibleLevelTypes", com.google.gson.JsonArray().apply { values(levels).forEach { value -> add(value) } })
            add("eligibleGradeLevels", com.google.gson.JsonArray().apply { values(grades).forEach { value -> add(value) } })
            add("eligiblePrograms", com.google.gson.JsonArray().apply { values(programs).forEach { value -> add(value) } })
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.create(body)
            _state.value = _state.value.copy(loading = false, selected = result.getOrNull(),
                error = result.exceptionOrNull()?.message)
            if (result.isSuccess) refresh()
        }
    }

    fun updateElectionConfig(title: String, description: String, startsAt: String, endsAt: String,
        visibility: String, roles: String, levels: String, grades: String, programs: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        fun values(raw: String) = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val body = JsonObject().apply {
            if (title.isNotBlank()) addProperty("title", title.trim())
            addProperty("description", description.trim())
            if (startsAt.isNotBlank()) addProperty("startsAt", startsAt.trim())
            if (endsAt.isNotBlank()) addProperty("endsAt", endsAt.trim())
            addProperty("resultsVisibility", visibility)
            add("eligibleRoles", com.google.gson.JsonArray().apply { values(roles).forEach { value -> add(value) } })
            add("eligibleLevelTypes", com.google.gson.JsonArray().apply { values(levels).forEach { value -> add(value) } })
            add("eligibleGradeLevels", com.google.gson.JsonArray().apply { values(grades).forEach { value -> add(value) } })
            add("eligiblePrograms", com.google.gson.JsonArray().apply { values(programs).forEach { value -> add(value) } })
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = repo.updateConfig(id, body)
            _state.value = _state.value.copy(loading = false, selected = result.getOrNull() ?: _state.value.selected,
                error = result.exceptionOrNull()?.message)
            if (result.isSuccess) inspect()
        }
    }

    fun addScopedPosition(title: String, description: String, scope: String, maxSelections: Int,
        levelType: String, gradeLevel: String, program: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        val body = JsonObject().apply {
            addProperty("title", title.trim()); addProperty("description", description.trim())
            addProperty("scope", scope); addProperty("maxSelections", maxSelections)
            if (levelType.isNotBlank()) addProperty("levelType", levelType.trim())
            if (gradeLevel.isNotBlank()) addProperty("gradeLevel", gradeLevel.trim())
            if (program.isNotBlank()) addProperty("program", program.trim())
        }
        viewModelScope.launch {
            val result = repo.addPosition(id, body)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun updatePosition(positionId: String, title: String, description: String, scope: String,
        maxSelections: Int, levelType: String, gradeLevel: String, program: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        val body = JsonObject().apply {
            addProperty("title", title.trim()); addProperty("description", description.trim())
            addProperty("scope", scope); addProperty("maxSelections", maxSelections)
            addProperty("levelType", levelType.trim()); addProperty("gradeLevel", gradeLevel.trim())
            addProperty("program", program.trim())
        }
        viewModelScope.launch {
            val result = repo.updatePosition(id, positionId, body)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun deletePosition(positionId: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            val result = repo.deletePosition(id, positionId)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun updateCandidate(candidateId: String, displayName: String, party: String, slogan: String, bio: String, status: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        val body = JsonObject().apply {
            addProperty("displayName", displayName.trim())
            if (party.isNotBlank()) addProperty("party", party.trim())
            if (slogan.isNotBlank()) addProperty("slogan", slogan.trim())
            if (bio.isNotBlank()) addProperty("bio", bio.trim())
            addProperty("status", status)
        }
        viewModelScope.launch {
            val result = repo.updateCandidate(id, candidateId, body)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun deleteCandidate(candidateId: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            val result = repo.deleteCandidate(id, candidateId)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun addPosition(title: String, maxSelections: Int) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        val body = JsonObject().apply { addProperty("title", title.trim()); addProperty("scope", "CAMPUS"); addProperty("maxSelections", maxSelections) }
        viewModelScope.launch {
            val result = repo.addPosition(id, body)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun addCandidate(positionId: String, displayName: String, identityId: String, identityIsUser: Boolean, party: String = "", slogan: String = "", bio: String = "") {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        val body = JsonObject().apply {
            addProperty("positionId", positionId); addProperty("displayName", displayName.trim())
            if (identityIsUser) addProperty("userId", identityId.trim()) else addProperty("personId", identityId.trim())
            if (party.isNotBlank()) addProperty("party", party.trim())
            if (slogan.isNotBlank()) addProperty("slogan", slogan.trim())
            if (bio.isNotBlank()) addProperty("bio", bio.trim())
        }
        viewModelScope.launch {
            val result = repo.addCandidate(id, body)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun updateCandidateStatus(candidateId: String, status: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        val body = JsonObject().apply { addProperty("status", status) }
        viewModelScope.launch {
            val result = repo.updateCandidate(id, candidateId, body)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun addOfficer(userId: String, role: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        val body = JsonObject().apply { addProperty("userId", userId.trim()); addProperty("role", role) }
        viewModelScope.launch {
            val result = repo.addOfficer(id, body)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun removeOfficer(officerId: String) {
        val repo = repository ?: return
        val id = _state.value.selected?.id ?: return
        viewModelScope.launch {
            val result = repo.removeOfficer(id, officerId)
            if (result.isSuccess) open(id) else _state.value = _state.value.copy(error = result.exceptionOrNull()?.message)
        }
    }

    fun back() { _state.value = _state.value.copy(selected = null, roll = null, audit = null, reporting = null, error = null) }
    fun clear() { _state.value = ElectionAdminState(configured = repository != null) }
}
