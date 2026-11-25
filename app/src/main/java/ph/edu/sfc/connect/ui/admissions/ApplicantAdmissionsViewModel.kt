package ph.edu.sfc.connect.ui.admissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ph.edu.sfc.connect.domain.model.AdmissionLanding
import ph.edu.sfc.connect.domain.model.AdmissionDocument
import ph.edu.sfc.connect.domain.model.AdmissionStatus
import ph.edu.sfc.connect.domain.model.ApplicantDraft
import ph.edu.sfc.connect.domain.model.ApplicantDraftValues
import ph.edu.sfc.connect.domain.repository.ApplicantAdmissionsRepository
import ph.edu.sfc.connect.data.security.ApplicantDraftEditsStore
import ph.edu.sfc.connect.data.security.ApplicantDraftEditsSnapshot

data class ApplicantAdmissionsUiState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val uploadProgress: Float? = null,
    val uploadLabel: String? = null,
    val campusCode: String = "",
    val landing: AdmissionLanding? = null,
    val draftReference: String? = null,
    val draftToken: String? = null,
    val statusReference: String = "",
    val trackingCode: String = "",
    val draft: ApplicantDraft? = null,
    val draftValues: ApplicantDraftValues = ApplicantDraftValues(),
    val applicationStatus: AdmissionStatus? = null,
    val hasPendingLocalEdits: Boolean = false,
    val message: String? = null
)

class ApplicantAdmissionsViewModel(
    private val repository: ApplicantAdmissionsRepository?,
    private val editsStore: ApplicantDraftEditsStore? = null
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
        val source = repository
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                message = "Admissions is not connected to an approved test API yet. No application data has been sent."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, message = null)
            val created = try { source.startApplication(_uiState.value.campusCode) } catch (error: Exception) {
                Result.failure(error)
            }
            created.onSuccess { start ->
                val resumed = try { source.resumeSavedDraft() } catch (error: Exception) {
                    Result.failure(error)
                }
                resumed.onSuccess { draft ->
                    _uiState.value = _uiState.value.copy(
                        draftReference = start.reference,
                        draftToken = start.draftToken,
                        statusReference = start.reference,
                        draft = draft,
                        draftValues = draft.values,
                        message = "Draft created. Your access key is stored encrypted on this device."
                    )
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        draftReference = start.reference,
                        draftToken = start.draftToken,
                        message = error.message ?: "Draft created. Resume it from this device."
                    )
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    message = error.message ?: "The application draft could not be created."
                )
            }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun resumeSavedDraft() = perform({ it.resumeSavedDraft() }) { draft ->
        val local = runCatching { editsStore?.read() }.getOrNull()
        val keepLocal = local?.reference == draft.reference
        if (local != null && !keepLocal) runCatching { editsStore?.clear() }
        _uiState.value = _uiState.value.copy(
            draft = draft,
            draftValues = if (keepLocal) local!!.values else draft.values,
            statusReference = draft.reference,
            hasPendingLocalEdits = keepLocal,
            message = if (keepLocal) {
                "Your unsent edits were recovered from encrypted device storage. Review them and save when the connection is available."
            } else {
                "Saved draft loaded securely from this device."
            }
        )
    }

    fun discardOfflineEdits() {
        runCatching { editsStore?.clear() }
        _uiState.value = _uiState.value.copy(
            draftValues = _uiState.value.draft?.values ?: ApplicantDraftValues(),
            hasPendingLocalEdits = false,
            message = "Unsent local edits discarded. The last server-saved draft is shown."
        )
    }

    fun updateDraftField(field: String, value: String) {
        val v = _uiState.value.draftValues
        val updated = when (field) {
            "applicantType" -> v.copy(applicantType = value)
            "levelType" -> v.copy(
                levelType = value,
                gradeLevel = "",
                program = "",
                track = "",
                department = "",
                priorStrand = ""
            )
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
        val reference = _uiState.value.draft?.reference ?: _uiState.value.draftReference
        val hasStore = editsStore != null
        if (!reference.isNullOrBlank() && hasStore) {
            val saved = runCatching {
                editsStore.write(ApplicantDraftEditsSnapshot(reference, updated))
            }.isSuccess
            _uiState.value = _uiState.value.copy(
                draftValues = updated,
                hasPendingLocalEdits = true,
                message = if (saved) null else "Your edit is visible, but encrypted offline recovery could not save it. Keep this screen open and retry when storage is available."
            )
        } else {
            _uiState.value = _uiState.value.copy(draftValues = updated, message = null)
        }
    }

    fun saveDraft() = perform({ it.saveDraft(_uiState.value.draftValues) }) { draft ->
        _uiState.value = _uiState.value.copy(
            draft = draft,
            draftValues = draft.values,
            hasPendingLocalEdits = false,
            message = "Draft saved securely to the school admissions service."
        )
    }

    fun saveDraftThen(onSaved: () -> Unit) {
        val source = repository
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                message = "Admissions is not connected to an approved test API yet. No application data has been sent."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, message = null)
            val result = try {
                source.saveDraft(_uiState.value.draftValues)
            } catch (_: Exception) {
                Result.failure(Exception("The draft could not be saved."))
            }
            result.onSuccess { draft ->
                runCatching { editsStore?.clear() }
                _uiState.value = _uiState.value.copy(
                    draft = draft,
                    draftValues = draft.values,
                    hasPendingLocalEdits = false,
                    message = "Section saved to your application draft."
                )
                onSaved()
            }.onFailure { error ->
                val fallback = when (error) {
                    is ph.edu.sfc.connect.data.repository.ApplicantAdmissionsFailure.NetworkUnavailable ->
                        "No connection. Your edits remain saved on this device; reconnect and choose Save pending edits."
                    is ph.edu.sfc.connect.data.repository.ApplicantAdmissionsFailure.ServiceUnavailable ->
                        "The admissions service is temporarily unavailable. Your edits remain saved on this device."
                    else -> error.message ?: "The draft could not be saved."
                }
                _uiState.value = _uiState.value.copy(message = fallback)
            }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun uploadDocument(
        requirementCode: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray
    ) {
        val source = repository
        if (source == null) {
            bytes.fill(0)
            _uiState.value = _uiState.value.copy(
                message = "Admissions is not connected to an approved test API yet. No application data has been sent."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                uploadProgress = 0f,
                uploadLabel = fileName,
                message = null
            )
            val result: Result<AdmissionDocument> = try {
                source.uploadDocument(
                    requirementCode,
                    fileName,
                    contentType,
                    bytes
                ) { sentBytes, totalBytes ->
                    val progress = if (totalBytes > 0L) {
                        (sentBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    _uiState.value = _uiState.value.copy(uploadProgress = progress)
                }
            } catch (error: Exception) {
                bytes.fill(0)
                Result.failure(error)
            }
            result.onSuccess { uploadedDocument ->
                applyDocumentUpdate(uploadedDocument)
                _uiState.value = _uiState.value.copy(
                    message = uploadedDocument.label + " upload was confirmed by the admissions service."
                )
            }.onFailure { error ->
                if (error is ph.edu.sfc.connect.data.repository.ApplicantAdmissionsFailure.UploadOutcomeUnknown) {
                    val refreshed = try {
                        source.refreshDocumentChecklist()
                    } catch (_: Exception) {
                        Result.failure(Exception("Checklist refresh failed."))
                    }
                    refreshed.onSuccess { documents ->
                        _uiState.value = _uiState.value.copy(
                            draft = _uiState.value.draft?.copy(documents = documents),
                            applicationStatus = _uiState.value.applicationStatus?.copy(documents = documents),
                            message = if (documents.any { it.code == requirementCode && it.status == "UPLOADED" }) {
                                "The upload response was interrupted, but the refreshed checklist shows this document was recorded. Do not upload it again unless the school asks you to."
                            } else {
                                "The upload response was interrupted. The refreshed checklist does not confirm receipt. Keep your original file and contact admissions before retrying."
                            }
                        )
                    }.onFailure {
                        _uiState.value = _uiState.value.copy(
                            message = "The upload result is unknown and the checklist could not be refreshed. Do not retry immediately; resume this draft or check application status first to avoid duplicate uploads."
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        message = error.message ?: "The document could not be uploaded."
                    )
                }
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                uploadProgress = null,
                uploadLabel = null
            )
        }
    }

    fun deferDocument(requirementCode: String) = perform({
        it.deferDocument(requirementCode)
    }) { document ->
        applyDocumentUpdate(document)
        _uiState.value = _uiState.value.copy(message = "${document.label} marked to be provided later.")
    }

    fun declareDocument(requirementCode: String) = perform({
        it.declareDocument(requirementCode)
    }) { document ->
        applyDocumentUpdate(document)
        _uiState.value = _uiState.value.copy(message = "${document.label} declaration recorded.")
    }

    private fun applyDocumentUpdate(document: AdmissionDocument) {
        val draft = _uiState.value.draft
        val status = _uiState.value.applicationStatus
        _uiState.value = _uiState.value.copy(
            draft = draft?.copy(documents = replaceDocument(draft.documents, document)),
            applicationStatus = status?.copy(documents = replaceDocument(status.documents, document))
        )
    }

    private fun replaceDocument(
        documents: List<AdmissionDocument>,
        updated: AdmissionDocument
    ): List<AdmissionDocument> = documents.map { existing ->
        if (existing.code == updated.code) updated else existing
    }.let { rows ->
        if (rows.any { it.code == updated.code }) rows
        else rows + updated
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
            result.onSuccess { value ->
                onSuccess(value)
                if (value is ApplicantDraft) {
                    runCatching { editsStore?.clear() }
                    _uiState.value = _uiState.value.copy(hasPendingLocalEdits = false)
                }
            }.onFailure { error ->
                val fallback = when (error) {
                    is ph.edu.sfc.connect.data.repository.ApplicantAdmissionsFailure.NetworkUnavailable ->
                        "No connection. Your latest form edits remain saved on this device; reconnect and save the draft."
                    is ph.edu.sfc.connect.data.repository.ApplicantAdmissionsFailure.ServiceUnavailable ->
                        "The admissions service is temporarily unavailable. Your latest form edits remain saved on this device."
                    else -> error.message ?: "The request could not be completed."
                }
                _uiState.value = _uiState.value.copy(message = fallback)
            }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun clearSensitiveDisplay() {
        _uiState.value = _uiState.value.copy(draftToken = null, trackingCode = "", message = null)
    }
}
