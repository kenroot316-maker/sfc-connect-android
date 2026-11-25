package ph.edu.sfc.connect.ui.admissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AdmissionLanding
import ph.edu.sfc.connect.domain.model.AdmissionStatus
import ph.edu.sfc.connect.domain.model.ApplicantDraft
import ph.edu.sfc.connect.domain.model.ApplicantDraftValues
import ph.edu.sfc.connect.domain.repository.ApplicantAdmissionsRepository

data class ApplicantAdmissionsUiState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val campusCode: String = "",
    val landing: AdmissionLanding? = null,
    val draftReference: String? = null,
    val draftToken: String? = null,
    val statusReference: String = "",
    val trackingCode: String = "",
    val draft: ApplicantDraft? = null,
    val draftValues: ApplicantDraftValues = ApplicantDraftValues(),
    val applicationStatus: AdmissionStatus? = null,
    val message: String? = null
)

class ApplicantAdmissionsViewModel(
    private val repository: ApplicantAdmissionsRepository?
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ApplicantAdmissionsUiState(isConfigured = repository != null)
    )
    val uiState: StateFlow<ApplicantAdmissionsUiState> = _uiState.asStateFlow()

    fun updateCampusCode(value: String) {
        _uiState.value = _uiState.value.copy(campusCode = value, message = null)
    }

    fun updateStatusReference(value: String) {
        _uiState.value = _uiState.value.copy(statusReference = value, message = null)
    }

    fun updateTrackingCode(value: String) {
        _uiState.value = _uiState.value.copy(trackingCode = value, message = null)
    }

    fun resolveCampus() = perform({ it.resolveCampus(_uiState.value.campusCode) }) { landing ->
        _uiState.value = _uiState.value.copy(landing = landing, message = "Campus information loaded.")
    }

    fun startApplication() {
        perform({ it.startApplication(_uiState.value.campusCode) }) { created ->
            _uiState.value = _uiState.value.copy(
                draftReference = created.reference,
                draftToken = created.draftToken,
                message = "Your draft was created. Keep the draft access key private; it is needed to resume."
            )
        }
    }

    fun resumeSavedDraft() = perform({ it.resumeSavedDraft() }) { draft ->
        _uiState.value = _uiState.value.copy(
            draft = draft,
            draftValues = draft.values,
            statusReference = draft.reference,
            message = "Saved draft loaded securely from this device."
        )
    }

    fun updateDraftField(field: String, value: String) {
        val v = _uiState.value.draftValues
        val updated = when (field) {
            "applicantType" -> v.copy(applicantType = value)
            "levelType" -> v.copy(levelType = value)
            "gradeLevel" -> v.copy(gradeLevel = value)
            "program" -> v.copy(program = value)
            "track" -> v.copy(track = value)
            "alternateProgram" -> v.copy(alternateProgram = value)
            "department" -> v.copy(department = value)
            "priorStrand" -> v.copy(priorStrand = value)
            "firstName" -> v.copy(firstName = value)
            "middleName" -> v.copy(middleName = value)
            "lastName" -> v.copy(lastName = value)
            "sex" -> v.copy(sex = value)
            "birthDate" -> v.copy(birthDate = value)
            "birthPlace" -> v.copy(birthPlace = value)
            "nationality" -> v.copy(nationality = value)
            "religion" -> v.copy(religion = value)
            "lrn" -> v.copy(lrn = value)
            "addressStreet" -> v.copy(addressStreet = value)
            "addressBarangay" -> v.copy(addressBarangay = value)
            "addressCity" -> v.copy(addressCity = value)
            "addressProvince" -> v.copy(addressProvince = value)
            "guardianName" -> v.copy(guardianName = value)
            "guardianRelation" -> v.copy(guardianRelation = value)
            "guardianPhone" -> v.copy(guardianPhone = value)
            "guardianEmail" -> v.copy(guardianEmail = value)
            "previousSchool" -> v.copy(previousSchool = value)
            "previousSchoolAddress" -> v.copy(previousSchoolAddress = value)
            "lastGradeCompleted" -> v.copy(lastGradeCompleted = value)
            else -> v
        }
        _uiState.value = _uiState.value.copy(draftValues = updated, message = null)
    }

    fun saveDraft() = perform({ it.saveDraft(_uiState.value.draftValues) }) { draft ->
        _uiState.value = _uiState.value.copy(
            draft = draft,
            draftValues = draft.values,
            message = "Draft saved securely to the school admissions service."
        )
    }

    fun checkStatus() = perform({
        it.checkStatus(_uiState.value.statusReference, _uiState.value.trackingCode)
    }) { status ->
        _uiState.value = _uiState.value.copy(applicationStatus = status, message = "Application status loaded.")
    }

    fun checkSavedStatus() = perform({ it.checkSavedStatus() }) { status ->
        _uiState.value = _uiState.value.copy(
            applicationStatus = status,
            statusReference = status.reference,
            message = "Saved application status loaded."
        )
    }

    private fun <T> perform(
        call: suspend (ApplicantAdmissionsRepository) -> Result<T>,
        onSuccess: (T) -> Unit
    ) {
        val source = repository
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                message = "Admissions is not connected to an approved test API yet. No application data has been sent."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, message = null)
            val result = try { call(source) } catch (_: Exception) {
                Result.failure(Exception("The admissions request could not be completed."))
            }
            result.onSuccess(onSuccess).onFailure { error ->
                _uiState.value = _uiState.value.copy(message = error.message ?: "The request could not be completed.")
            }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun clearSensitiveDisplay() {
        _uiState.value = _uiState.value.copy(draftToken = null, trackingCode = "", message = null)
    }
}
