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
import ph.edu.sfc.connect.domain.model.ApplicantDraftSaveReconciliation
import ph.edu.sfc.connect.domain.model.ApplicantDraftSaveReconciler
import ph.edu.sfc.connect.domain.repository.ApplicantAdmissionsRepository
import ph.edu.sfc.connect.data.security.ApplicantDraftEditsStore
import ph.edu.sfc.connect.data.security.ApplicantDraftEditsSnapshot

enum class ApplicantDraftSaveStatus {
    IDLE,
    LOCAL_RECOVERY_SAVED,
    LOCAL_RECOVERY_UNAVAILABLE,
    SAVING_TO_SERVER,
    SERVER_CONFIRMED,
    SERVER_CONFIRMED_WITH_LOCAL_CHANGES,
    SERVER_SAVE_FAILED
}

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
    val draftSaveStatus: ApplicantDraftSaveStatus = ApplicantDraftSaveStatus.IDLE,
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
        val read = runCatching { editsStore?.read() }
        val local = read.getOrNull()
        val sameReference = local?.reference == draft.reference
        val localMatchesServer = sameReference && local?.values == draft.values

        // A matching local snapshot is already reflected by the server copy.
        // Clear it when possible; never clear a different, unsent local version.
        if (local != null && (!sameReference || localMatchesServer)) {
            runCatching { editsStore?.clear() }
        }

        val keepLocal = sameReference && !localMatchesServer
        _uiState.value = _uiState.value.copy(
            draft = draft,
            draftValues = if (keepLocal) local!!.values else draft.values,
            statusReference = draft.reference,
            hasPendingLocalEdits = keepLocal,
            draftSaveStatus = when {
                keepLocal -> ApplicantDraftSaveStatus.LOCAL_RECOVERY_SAVED
                read.isFailure -> ApplicantDraftSaveStatus.LOCAL_RECOVERY_UNAVAILABLE
                localMatchesServer -> ApplicantDraftSaveStatus.SERVER_CONFIRMED
                else -> ApplicantDraftSaveStatus.IDLE
            },
            message = when {
                keepLocal ->
                    "Your unsent edits were recovered from encrypted device storage. They differ from the server copy; review and save them before continuing."
                read.isFailure ->
                    "The server draft loaded, but local recovery data could not be checked. Review the server copy before making more edits."
                localMatchesServer ->
                    "Your server-saved draft was restored. The local recovery copy matched it."
                else ->
                    "Saved draft loaded from the admissions service."
            }
        )
    }

    fun discardOfflineEdits() {
        val cleared = runCatching {
            editsStore?.clear()
            true
        }.getOrDefault(false)
        if (!cleared) {
            _uiState.value = _uiState.value.copy(
                message = "The encrypted recovery copy could not be cleared. No edits were discarded; try again when device storage is available."
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            draftValues = _uiState.value.draft?.values ?: ApplicantDraftValues(),
            hasPendingLocalEdits = false,
            draftSaveStatus = ApplicantDraftSaveStatus.IDLE,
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
        val store = editsStore
        val recoverySaved = if (!reference.isNullOrBlank() && store != null) {
            runCatching {
                store.write(ApplicantDraftEditsSnapshot(reference, updated))
            }.isSuccess
        } else {
            false
        }
        _uiState.value = _uiState.value.copy(
            draftValues = updated,
            hasPendingLocalEdits = recoverySaved,
            draftSaveStatus = if (recoverySaved) {
                ApplicantDraftSaveStatus.LOCAL_RECOVERY_SAVED
            } else {
                ApplicantDraftSaveStatus.LOCAL_RECOVERY_UNAVAILABLE
            },
            message = if (recoverySaved) {
                null
            } else {
                "Your latest edit is visible on this screen but could not be saved to encrypted device recovery. Keep the app open; do not assume this edit will survive closing the app."
            }
        )
    }

    fun saveDraft() = saveDraftInternal(onServerMatch = {})

    fun saveDraftThen(onSaved: () -> Unit) = saveDraftInternal(onServerMatch = onSaved)

    private fun saveDraftInternal(onServerMatch: () -> Unit) {
        val source = repository
        if (source == null) {
            _uiState.value = _uiState.value.copy(
                message = "Admissions is not connected to an approved test API yet. No application data has been sent."
            )
            return
        }
        val submittedValues = _uiState.value.draftValues
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                draftSaveStatus = ApplicantDraftSaveStatus.SAVING_TO_SERVER,
                message = null
            )
            val result = try {
                source.saveDraft(submittedValues)
            } catch (_: Exception) {
                Result.failure(Exception("The draft could not be saved."))
            }

            result.onSuccess { draft ->
                // The fields are disabled while saving, and this comparison is a
                // second guard against overwriting edits made during the request.
                val latestLocalValues = _uiState.value.draftValues
                val reconciliation = ApplicantDraftSaveReconciler.reconcile(
                    submittedValues = submittedValues,
                    serverValues = draft.values,
                    latestLocalValues = latestLocalValues
                )
                if (reconciliation == ApplicantDraftSaveReconciliation.SERVER_MATCHES_SUBMITTED_VALUES) {
                    val cleanupSucceeded = runCatching {
                        editsStore?.clear()
                        true
                    }.getOrDefault(false)
                    _uiState.value = _uiState.value.copy(
                        draft = draft,
                        draftValues = draft.values,
                        hasPendingLocalEdits = false,
                        draftSaveStatus = ApplicantDraftSaveStatus.SERVER_CONFIRMED,
                        message = if (cleanupSucceeded) {
                            "The admissions service confirmed your draft save."
                        } else {
                            "The admissions service confirmed your draft save. The matching local recovery copy could not be cleared; it will be checked against the server copy when you resume."
                        }
                    )
                    onServerMatch()
                } else {
                    val store = editsStore
                    val localCopySaved = if (draft.reference.isNotBlank() && store != null) {
                        runCatching {
                            store.write(ApplicantDraftEditsSnapshot(draft.reference, latestLocalValues))
                        }.isSuccess
                    } else {
                        false
                    }
                    val responseDiffers = draft.values != submittedValues
                    _uiState.value = _uiState.value.copy(
                        draft = draft,
                        draftValues = latestLocalValues,
                        hasPendingLocalEdits = localCopySaved,
                        draftSaveStatus = if (localCopySaved) {
                            ApplicantDraftSaveStatus.SERVER_CONFIRMED_WITH_LOCAL_CHANGES
                        } else {
                            ApplicantDraftSaveStatus.LOCAL_RECOVERY_UNAVAILABLE
                        },
                        message = when {
                            !localCopySaved ->
                                "The server replied, but your latest edits could not be protected in encrypted device recovery. Keep this screen open and review before continuing."
                            !responseDiffers ->
                                "The admissions service confirmed the version sent, but newer edits remain unsent. Those newer edits are preserved in encrypted device storage."
                            else ->
                                "The admissions service responded, but its returned draft differs from what you entered. The current API treats blank answers as not answered, so a previously saved value may remain on the server. Your latest entered version is preserved in encrypted device storage. Review it before continuing."
                        }
                    )
                }
            }.onFailure { error ->
                val recoveryAvailable = _uiState.value.hasPendingLocalEdits
                val message = when {
                    error is ph.edu.sfc.connect.data.repository.ApplicantAdmissionsFailure.NetworkUnavailable && recoveryAvailable ->
                        "The school did not confirm this save because the device is offline. Your latest edits remain in encrypted device recovery; reconnect and try again."
                    error is ph.edu.sfc.connect.data.repository.ApplicantAdmissionsFailure.ServiceUnavailable && recoveryAvailable ->
                        "The admissions service is temporarily unavailable. The school has not confirmed this save; your latest edits remain in encrypted device recovery."
                    recoveryAvailable ->
                        "The school did not confirm this save. Your latest edits remain in encrypted device recovery; check the message and try again."
                    else ->
                        "The school did not confirm this save, and encrypted device recovery is unavailable for the latest edits. Keep this screen open and do not assume the changes are saved."
                }
                _uiState.value = _uiState.value.copy(
                    draftSaveStatus = if (recoveryAvailable) {
                        ApplicantDraftSaveStatus.SERVER_SAVE_FAILED
                    } else {
                        ApplicantDraftSaveStatus.LOCAL_RECOVERY_UNAVAILABLE
                    },
                    message = message
                )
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
