package ph.edu.sfc.connect.ui.admissions

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.Calendar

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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ph.edu.sfc.connect.domain.model.AdmissionDocument
import ph.edu.sfc.connect.domain.model.ApplicantReviewGroup
import ph.edu.sfc.connect.domain.model.ApplicantReviewSummaryBuilder
import ph.edu.sfc.connect.domain.model.ApplicantDraftDifference
import ph.edu.sfc.connect.domain.model.ApplicantDraftDifferenceBuilder
import ph.edu.sfc.connect.domain.model.ApplicantDocumentReadinessCalculator
import ph.edu.sfc.connect.domain.validation.ApplicantDocumentValidator
import ph.edu.sfc.connect.domain.validation.ApplicantDraftStepValidator

private val Brown = Color(0xFF4A3024)
private val BrownLight = Color(0xFF6B4938)
private val Ivory = Color(0xFFF7F2E9)
private val Gold = Color(0xFFC6A15B)

@Composable
private fun rememberNetworkAvailable(context: Context): Boolean {
    val manager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    fun isValidated(network: Network?): Boolean {
        val capabilities = network?.let(manager::getNetworkCapabilities) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    var available by remember(manager) { mutableStateOf(isValidated(manager.activeNetwork)) }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                available = isValidated(network)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                available = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            override fun onLost(network: Network) {
                available = isValidated(manager.activeNetwork)
            }
        }
        runCatching { manager.registerDefaultNetworkCallback(callback) }
        onDispose {
            runCatching { manager.unregisterNetworkCallback(callback) }
        }
    }
    return available
}

@Composable
fun ApplicantAdmissionsScreen(
    viewModel: ApplicantAdmissionsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val networkAvailable = rememberNetworkAvailable(context)
    var pendingRequirementCode by remember { mutableStateOf<String?>(null) }
    var activeStep by remember { mutableStateOf(0) }
    var consentReviewed by remember { mutableStateOf(false) }
    val stepErrors = remember(state.draftValues, activeStep) {
        ApplicantDraftStepValidator.validate(state.draftValues, activeStep)
    }
    var cameraOutputUri by remember { mutableStateOf<Uri?>(null) }
    var cameraOutputFile by remember { mutableStateOf<File?>(null) }
    var fileMessage by remember { mutableStateOf<String?>(null) }
    val uploadSelectedDocument: (Uri, String) -> Unit = { uri, requirementCode ->
        try {
            val selected = readApplicantDocument(context, uri)
            viewModel.uploadDocument(
                requirementCode = requirementCode,
                fileName = selected.fileName,
                contentType = selected.contentType,
                bytes = selected.bytes
            )
            fileMessage = null
        } catch (error: Exception) {
            fileMessage = error.message ?: "The selected document could not be read."
        }
    }
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val requirementCode = pendingRequirementCode
        pendingRequirementCode = null
        if (uri != null && requirementCode != null) {
            uploadSelectedDocument(uri, requirementCode)
        }
    }
    val cameraCapture = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = cameraOutputUri
        val requirementCode = pendingRequirementCode
        if (captured && uri != null && requirementCode != null) {
            uploadSelectedDocument(uri, requirementCode)
        } else {
            fileMessage = "The photo was not captured. You can try again or choose a file."
        }
        cameraOutputFile?.delete()
        cameraOutputFile = null
        cameraOutputUri = null
        pendingRequirementCode = null
    }
    val onChooseDocument: (String) -> Unit = { code ->
        pendingRequirementCode = code
        documentPicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp"))
    }
    val onCaptureDocument: (String) -> Unit = { code ->
        try {
            val directory = File(context.cacheDir, "applicant-capture").apply { mkdirs() }
            val photo = File.createTempFile("sfc-admission-", ".jpg", directory)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photo
            )
            pendingRequirementCode = code
            cameraOutputFile = photo
            cameraOutputUri = uri
            cameraCapture.launch(uri)
        } catch (error: Exception) {
            pendingRequirementCode = null
            fileMessage = error.message ?: "The camera could not be opened on this device."
        }
    }
    Surface(Modifier.fillMaxSize(), color = Ivory) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ADMISSIONS", color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            Text("Start your SFC journey", color = Brown, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(
                "Find the current intake information, begin an application, or securely check an application you already submitted.",
                color = BrownLight, fontSize = 14.sp, lineHeight = 21.sp
            )
            if (!networkAvailable) {
                val offlineMessage = when {
                    state.hasPendingLocalEdits ->
                        "You appear to be offline. Your latest unsent edits are encrypted on this device, but have not reached the school."
                    state.draftSaveStatus == ApplicantDraftSaveStatus.LOCAL_RECOVERY_UNAVAILABLE ->
                        "You appear to be offline. The latest edit could not be saved to encrypted device recovery; keep this screen open."
                    else ->
                        "You appear to be offline. Online admissions actions are unavailable until the connection returns. Check the draft recovery status before leaving this screen."
                }
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFFFF1D8), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        offlineMessage,
                        Modifier.padding(12.dp), color = Brown, fontSize = 12.sp, lineHeight = 17.sp
                    )
                }
            } else if (state.hasPendingLocalEdits) {
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFEAF2E7), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "Unsent changes are saved in encrypted device storage. Save them to update the school's copy.",
                        Modifier.padding(12.dp), color = Brown, fontSize = 12.sp, lineHeight = 17.sp
                    )
                }
            }
            Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("FIND YOUR CAMPUS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    OutlinedTextField(
                        value = state.campusCode,
                        onValueChange = viewModel::updateCampusCode,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Admission code") },
                        singleLine = true,
                        enabled = state.isConfigured && !state.isLoading
                    )
                    Button(
                        onClick = viewModel::resolveCampus,
                        enabled = state.isConfigured && !state.isLoading && state.campusCode.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Brown)
                    ) { Text("View intake information") }
                    state.landing?.let { landing ->
                        Text(landing.campus.name, color = Brown, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Levels: " + landing.campus.levelTypes.joinToString(), color = BrownLight, fontSize = 12.sp)
                        landing.window?.let { window ->
                            Text(window.name, color = Brown, fontWeight = FontWeight.SemiBold)
                            Text("Intake: " + window.state.replace('_', ' '), color = BrownLight, fontSize = 12.sp)
                            Text("Opens: ${window.opensAt}", color = BrownLight, fontSize = 12.sp)
                            Text("Closes: ${window.closesAt}", color = BrownLight, fontSize = 12.sp)
                            window.blurb?.takeIf(String::isNotBlank)?.let { Text(it, color = BrownLight, fontSize = 13.sp) }
                            if (window.state == "OPEN") {
                                Button(
                                    onClick = viewModel::startApplication,
                                    enabled = state.isConfigured && !state.isLoading,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Brown)
                                ) { Text("Start application") }
                            }
                        } ?: Text("There is no intake window to display right now.", color = BrownLight, fontSize = 13.sp)
                        if (landing.requirements.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text("APPLICATION REQUIREMENTS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            landing.requirements.forEach { requirement ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Text(requirement.label + if (requirement.required) " • Required" else " • Optional", color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    requirement.description?.takeIf(String::isNotBlank)?.let { Text(it, color = BrownLight, fontSize = 12.sp) }
                                    requirement.guidance?.takeIf(String::isNotBlank)?.let { Text(it, color = BrownLight, fontSize = 12.sp) }
                                    val levels = requirement.levelTypes.joinToString().ifBlank { "All levels" }
                                    val applicantTypes = requirement.applicantTypes.joinToString().ifBlank { "All applicant types" }
                                    Text("Applies to: $levels • $applicantTypes", color = BrownLight, fontSize = 10.sp)
                                    Text(requirement.mode.replace('_', ' '), color = BrownLight, fontSize = 10.sp)
                                }
                            }
                        }
                        landing.nextWindowName?.let { next ->
                            Text("Next intake: $next • ${landing.nextWindowOpensAt.orEmpty()}", color = BrownLight, fontSize = 12.sp)
                        }
                    }
                }
            }
            state.draftReference?.let { reference ->
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFFFF8E9), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("DRAFT CREATED", color = Brown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Reference: $reference", color = Brown, fontWeight = FontWeight.SemiBold)
                        state.draftToken?.let { token ->
                            Text("Draft access key (keep private):", color = BrownLight, fontSize = 12.sp)
                            Text(token, color = Brown, fontSize = 11.sp)
                        }
                        Text("The access key is stored encrypted on this device. Do not share it with anyone.", color = BrownLight, fontSize = 11.sp)
                        OutlinedButton(onClick = viewModel::clearSensitiveDisplay, modifier = Modifier.fillMaxWidth()) {
                            Text("Hide access key", color = Brown)
                        }
                    }
                }
            }

            Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("RESUME AN APPLICATION", color = Brown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Your draft access key is encrypted with Android Keystore. After reopening the app or restarting your phone, use Resume saved draft to reload the latest server copy.", color = BrownLight, fontSize = 12.sp, lineHeight = 17.sp)
                    OutlinedButton(
                        onClick = viewModel::resumeSavedDraft,
                        enabled = state.isConfigured && !state.isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Resume saved draft", color = Brown) }
                    state.draft?.let { draft ->
                        Text("${draft.campusName} • ${draft.windowName}", color = BrownLight, fontSize = 12.sp)
                        Text("Reference: ${draft.reference} • ${draft.status}", color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        DraftSaveStatusNotice(state.draftSaveStatus)
                        if (state.hasPendingLocalEdits) {
                            val differences = ApplicantDraftDifferenceBuilder.build(
                                localValues = state.draftValues,
                                serverValues = draft.values
                            )
                            ApplicantDraftDifferenceCard(differences)
                        }
                        if (state.hasPendingLocalEdits) {
                            Surface(Modifier.fillMaxWidth(), color = Color(0xFFFFF1D8), shape = RoundedCornerShape(10.dp)) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(
                                        "Unsent changes are saved in encrypted device storage. They are not yet in the school's admissions system.",
                                        color = Brown, fontSize = 11.sp, lineHeight = 16.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = viewModel::saveDraft,
                                            enabled = state.isConfigured && networkAvailable && !state.isLoading,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = Brown)
                                        ) { Text("Save pending edits", fontSize = 11.sp) }
                                        OutlinedButton(
                                            onClick = viewModel::discardOfflineEdits,
                                            enabled = !state.isLoading,
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Discard", color = Brown, fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                        val wizardTitles = listOf(
                            "Academic placement",
                            "Learner details",
                            "Home address",
                            "Guardian & previous school",
                            "Documents & review"
                        )
                        Text(
                            "STEP " + (activeStep + 1) + " OF " + wizardTitles.size + " • " + wizardTitles[activeStep],
                            color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp
                        )
                        LinearProgressIndicator(
                            progress = (activeStep + 1) / wizardTitles.size.toFloat(),
                            modifier = Modifier.fillMaxWidth(),
                            color = Gold
                        )
                        if (activeStep == 0) {
                        Text("APPLICANT DETAILS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(
                            "Choose the options that match your application. Fields marked optional may be left blank unless the school later requests them.",
                            color = BrownLight, fontSize = 11.sp, lineHeight = 16.sp
                        )
                        DraftChoice(
                            label = "Applicant type",
                            value = state.draftValues.applicantType,
                            options = listOf("NEW_STUDENT", "TRANSFEREE", "RETURNING"),
                            enabled = state.isConfigured && !state.isLoading,
                            onSelected = { viewModel.updateDraftField("applicantType", it) }
                        )
                        DraftChoice(
                            label = "School level",
                            value = state.draftValues.levelType,
                            options = listOf("JHS", "SHS", "COLLEGE"),
                            enabled = state.isConfigured && !state.isLoading,
                            onSelected = { viewModel.updateDraftField("levelType", it) }
                        )
                        val selectedLevel = state.draftValues.levelType
                        val gradeOptions = when (selectedLevel) {
                            "JHS" -> listOf("G7", "G8", "G9", "G10")
                            "SHS" -> listOf("G11", "G12")
                            "COLLEGE" -> listOf("1st Year", "2nd Year", "3rd Year", "4th Year")
                            else -> emptyList()
                        }
                        if (gradeOptions.isNotEmpty()) {
                            DraftChoice(
                                label = if (selectedLevel == "COLLEGE") "College year" else "Grade level",
                                value = state.draftValues.gradeLevel,
                                options = gradeOptions,
                                enabled = state.isConfigured && !state.isLoading,
                                onSelected = { viewModel.updateDraftField("gradeLevel", it) }
                            )
                        }
                        when (selectedLevel) {
                            "SHS" -> {
                                DraftField("track", "SHS track (as advised by the school)", state.draftValues.track, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                                DraftField("program", "SHS strand", state.draftValues.program, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                            }
                            "COLLEGE" -> {
                                DraftField("program", "College program", state.draftValues.program, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                                DraftField("department", "College department", state.draftValues.department, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                                DraftField("priorStrand", "Previous SHS strand (optional)", state.draftValues.priorStrand, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                            }
                        }
                        }
                        if (activeStep == 1) {
                        Text("LEARNER INFORMATION", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        DraftField("firstName", "First name", state.draftValues.firstName, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("middleName", "Middle name (optional)", state.draftValues.middleName, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("lastName", "Last name", state.draftValues.lastName, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftChoice(
                            label = "Sex",
                            value = state.draftValues.sex,
                            options = listOf("Male", "Female"),
                            enabled = state.isConfigured && !state.isLoading,
                            onSelected = { viewModel.updateDraftField("sex", it) }
                        )
                        DraftDateField(
                            value = state.draftValues.birthDate,
                            enabled = state.isConfigured && !state.isLoading,
                            onSelected = { viewModel.updateDraftField("birthDate", it) }
                        )
                        DraftField("birthPlace", "Birth place (optional)", state.draftValues.birthPlace, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("nationality", "Nationality (optional)", state.draftValues.nationality, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("religion", "Religion (optional)", state.draftValues.religion, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        Text(
                            "Religion is optional personal information. Leave it blank if you prefer not to provide it.",
                            color = BrownLight, fontSize = 10.sp, lineHeight = 15.sp
                        )
                        DraftField("lrn", "Learner reference number (if applicable)", state.draftValues.lrn, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        }
                        if (activeStep == 2) {
                        Text("HOME ADDRESS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        DraftField("addressStreet", "Street / sitio (optional)", state.draftValues.addressStreet, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("addressBarangay", "Barangay (optional)", state.draftValues.addressBarangay, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("addressCity", "City / municipality (optional)", state.draftValues.addressCity, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("addressProvince", "Province (optional)", state.draftValues.addressProvince, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        }
                        if (activeStep == 3) {
                        Text("PARENT / GUARDIAN", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        DraftField("guardianName", "Parent / guardian name", state.draftValues.guardianName, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("guardianRelation", "Relationship to learner", state.draftValues.guardianRelation, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("guardianPhone", "Guardian phone", state.draftValues.guardianPhone, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("guardianEmail", "Guardian email (optional)", state.draftValues.guardianEmail, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        }
                        if (activeStep == 3) {
                        Text("PREVIOUS SCHOOL", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        DraftField("previousSchool", "Previous school (optional)", state.draftValues.previousSchool, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("previousSchoolAddress", "Previous school address (optional)", state.draftValues.previousSchoolAddress, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        DraftField("lastGradeCompleted", "Last grade completed (optional)", state.draftValues.lastGradeCompleted, viewModel::updateDraftField, enabled = state.isConfigured && !state.isLoading)
                        }
                        if (activeStep == 4) {
                            Text("DOCUMENT CHECKLIST", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                "Complete the requirements that apply to your applicant type and school level. The admissions office confirms final acceptance of documents.",
                                color = BrownLight, fontSize = 11.sp, lineHeight = 16.sp
                            )
                            if (draft.documents.isEmpty()) {
                                Text(
                                    "The school has not published a document checklist for this draft yet.",
                                    color = BrownLight, fontSize = 11.sp
                                )
                            }
                            val readiness = ApplicantDocumentReadinessCalculator.calculate(draft.documents)
                            Surface(
                                Modifier.fillMaxWidth(),
                                color = Color(0xFFFFF8E9),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("REQUIRED DOCUMENT PROGRESS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(
                                        "${readiness.actionRecordedCount + readiness.schoolHandledCount} of ${readiness.requiredCount} required items have an applicant action recorded or are school-managed",
                                        color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                                    )
                                    if (readiness.requiredCount > 0) {
                                        LinearProgressIndicator(
                                            progress = (readiness.actionRecordedCount + readiness.schoolHandledCount).toFloat() / readiness.requiredCount.toFloat(),
                                            modifier = Modifier.fillMaxWidth(),
                                            color = Gold
                                        )
                                    }
                                    Text(
                                        "Action recorded: ${readiness.actionRecordedCount} • Needs action: ${readiness.actionNeededCount} • Deferred: ${readiness.deferredCount} • School-managed: ${readiness.schoolHandledCount} • Unknown: ${readiness.awaitingConfirmationCount}",
                                        color = BrownLight, fontSize = 11.sp, lineHeight = 16.sp
                                    )
                                    Text(
                                        if (readiness.requiredCount == 0)
                                            "No required document items are listed for this draft. Confirm the school's requirements before proceeding."
                                        else
                                            "Uploaded means the file or declaration was recorded; it does not mean the school approved it. This checklist is not confirmation that your application is eligible for submission. The admissions office makes the final document decision.",
                                        color = BrownLight, fontSize = 10.sp, lineHeight = 15.sp
                                    )
                                }
                            }
                            draft.documents.forEach { document ->
                                AdmissionDocumentRow(
                                    document = document,
                                    enabled = state.isConfigured && !state.isLoading,
                                    onUpload = { onChooseDocument(document.code) },
                                    onDefer = { viewModel.deferDocument(document.code) },
                                    onDeclare = { viewModel.declareDocument(document.code) },
                                    onCamera = { onCaptureDocument(document.code) }
                                )
                            }
                            Text("REVIEW YOUR APPLICATION", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                "Check each section below. Every field is shown, including answers you left blank.",
                                color = BrownLight, fontSize = 11.sp, lineHeight = 16.sp
                            )
                            Surface(
                                Modifier.fillMaxWidth(),
                                color = Color(0xFFFFF8E9),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("DRAFT APPLICATION", color = Brown, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("Reference: ${draft.reference}", color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    Text("${draft.campusName} • ${draft.windowName}", color = BrownLight, fontSize = 11.sp)
                                    Text(
                                        "This is still a draft. It has not been submitted to the school.",
                                        color = BrownLight, fontSize = 10.sp, lineHeight = 15.sp
                                    )
                                }
                            }
                            ApplicantReviewSummaryBuilder.build(state.draftValues).forEach { group ->
                                ApplicantReviewGroupCard(group)
                            }
                            Text(
                                "Religion is optional. Blank answers are shown as Not provided; the review does not decide admission eligibility.",
                                color = BrownLight, fontSize = 10.sp, lineHeight = 15.sp
                            )
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(
                                    checked = consentReviewed,
                                    onCheckedChange = { consentReviewed = it },
                                    enabled = state.isConfigured && !state.isLoading
                                )
                                Text(
                                    "I have reviewed the details shown above. This is only a review acknowledgement.",
                                    color = BrownLight, fontSize = 11.sp
                                )
                            }
                            Text(
                                "Online submission is not enabled in this app yet. This review checkbox does not submit your application or provide legal consent. Save your draft and contact the admissions office for the approved submission process.",
                                color = BrownLight, fontSize = 11.sp, lineHeight = 17.sp
                            )
                            Button(
                                onClick = viewModel::saveDraft,
                                enabled = state.isConfigured && !state.isLoading && consentReviewed,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Brown)
                            ) {
                                Text(
                                    if (state.draftSaveStatus == ApplicantDraftSaveStatus.SAVING_TO_SERVER) {
                                        "Saving draft…"
                                    } else {
                                        "Save reviewed draft"
                                    }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { activeStep = (activeStep - 1).coerceAtLeast(0) },
                                enabled = activeStep > 0 && !state.isLoading,
                                modifier = Modifier.weight(1f)
                            ) { Text("Previous", color = Brown) }
                            Button(
                                onClick = {
                                    if (activeStep < 4 && stepErrors.isEmpty()) {
                                        viewModel.saveDraftThen { activeStep += 1 }
                                    }
                                },
                                enabled = state.isConfigured && !state.isLoading && activeStep < 4,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Brown)
                            ) { Text(if (activeStep == 3) "Save & review" else "Save & continue") }
                        }
                        if (activeStep < 4 && stepErrors.isNotEmpty()) {
                            Surface(
                                Modifier.fillMaxWidth(),
                                color = Color(0xFFFFF1D8),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Please review this step", color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    stepErrors.forEach { error ->
                                        Text("• $error", color = BrownLight, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CHECK APPLICATION STATUS", color = Brown, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    OutlinedTextField(
                        value = state.statusReference,
                        onValueChange = viewModel::updateStatusReference,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Application reference") },
                        singleLine = true,
                        enabled = state.isConfigured && !state.isLoading
                    )
                    OutlinedTextField(
                        value = state.trackingCode,
                        onValueChange = viewModel::updateTrackingCode,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tracking code") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = state.isConfigured && !state.isLoading
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = viewModel::checkStatus,
                            enabled = state.isConfigured && !state.isLoading &&
                                state.statusReference.isNotBlank() && state.trackingCode.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Brown)
                        ) { Text("Check status") }
                        OutlinedButton(
                            onClick = viewModel::checkSavedStatus,
                            enabled = state.isConfigured && !state.isLoading
                        ) { Text("Use saved code", color = Brown) }
                    }
                    state.applicationStatus?.let { status ->
                        Text(status.learnerName, color = Brown, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(status.status.replace('_', ' '), color = Brown, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(status.nextAction, color = BrownLight, fontSize = 13.sp, lineHeight = 19.sp)
                        status.decisionNote?.takeIf(String::isNotBlank)?.let { Text("School note: $it", color = BrownLight, fontSize = 12.sp) }
                        Text("Campus: ${status.campusName}", color = BrownLight, fontSize = 11.sp)
                        status.documents.forEach { document ->
                            AdmissionDocumentRow(
                                document = document,
                                enabled = state.isConfigured && !state.isLoading,
                                onUpload = { onChooseDocument(document.code) },
                                onDefer = { viewModel.deferDocument(document.code) },
                                onDeclare = { viewModel.declareDocument(document.code) },
                                onCamera = { onCaptureDocument(document.code) }
                            )
                        }
                    }
                }
            }
            state.uploadProgress?.let { progress ->
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth(),
                        color = Gold
                    )
                    Text(
                        "Sending " + state.uploadLabel.orEmpty() + " — " +
                            (progress * 100).toInt().coerceIn(0, 100) + "% sent. Receipt is confirmed only after the admissions service responds.",
                        color = BrownLight,
                        fontSize = 11.sp
                    )
                }
            }
            state.message?.let { Text(it, color = BrownLight, fontSize = 12.sp, lineHeight = 18.sp) }
            fileMessage?.let {
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFFFF4E2), shape = RoundedCornerShape(10.dp)) {
                    Text(it, Modifier.padding(12.dp), color = Brown, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
            if (!state.isConfigured) {
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFFFF4E2), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "Admissions is prepared for integration but is not connected to a verified staging service. Actions are disabled and no personal information is transmitted.",
                        Modifier.padding(13.dp), color = Brown, fontSize = 12.sp, lineHeight = 18.sp
                    )
                }
            }
            if (state.isLoading && state.uploadProgress == null) CircularProgressIndicator(color = Gold)
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to welcome", color = Brown) }
        }
    }
}


@Composable
private fun ApplicantDraftDifferenceCard(differences: List<ApplicantDraftDifference>) {
    if (differences.isEmpty()) return
    Surface(
        Modifier.fillMaxWidth(),
        color = Color(0xFFFFF8E9),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                "CHANGES TO REVIEW",
                color = Brown,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            )
            Text(
                "These fields differ between this device and the last server-saved copy. Your device version has not yet been confirmed by the school.",
                color = BrownLight,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            differences.forEach { difference ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        difference.label,
                        color = Brown,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "This device: " + difference.localValue.ifBlank { "Not provided" },
                        color = Brown,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Text(
                        "Server copy: " + difference.serverValue.ifBlank { "Not provided" },
                        color = BrownLight,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftSaveStatusNotice(status: ApplicantDraftSaveStatus) {
    if (status == ApplicantDraftSaveStatus.IDLE) return

    val (heading, detail, background) = when (status) {
        ApplicantDraftSaveStatus.IDLE -> return
        ApplicantDraftSaveStatus.LOCAL_RECOVERY_SAVED -> Triple(
            "Saved on this device",
            "Your latest edits are encrypted on this device. They have not yet been confirmed by the school.",
            Color(0xFFEAF2E7)
        )
        ApplicantDraftSaveStatus.LOCAL_RECOVERY_UNAVAILABLE -> Triple(
            "Device recovery unavailable",
            "The latest edit is only in this open session. Keep the app open; it may not survive closing the app.",
            Color(0xFFFFF1D8)
        )
        ApplicantDraftSaveStatus.SAVING_TO_SERVER -> Triple(
            "Saving to admissions",
            "Waiting for the admissions service to confirm the draft save.",
            Color(0xFFFFF8E9)
        )
        ApplicantDraftSaveStatus.SERVER_CONFIRMED -> Triple(
            "Draft save confirmed",
            "The admissions service returned the same values you entered.",
            Color(0xFFEAF2E7)
        )
        ApplicantDraftSaveStatus.SERVER_CONFIRMED_WITH_LOCAL_CHANGES -> Triple(
            "Server response needs review",
            "The server returned values different from your latest edits. Your entered version is preserved on this device and has not all been confirmed by the server.",
            Color(0xFFFFF1D8)
        )
        ApplicantDraftSaveStatus.SERVER_SAVE_FAILED -> Triple(
            "Not confirmed by the school",
            "The save was not confirmed. Your latest edits remain available in encrypted device recovery.",
            Color(0xFFFFF1D8)
        )
    }

    Surface(
        Modifier.fillMaxWidth(),
        color = background,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(heading, color = Brown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(detail, color = BrownLight, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun ApplicantReviewGroupCard(group: ApplicantReviewGroup) {
    Surface(
        Modifier.fillMaxWidth(),
        color = Ivory,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                group.title.uppercase(),
                color = Brown,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            )
            group.fields.forEach { field ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        field.label,
                        color = BrownLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        field.value.ifBlank { "Not provided" },
                        color = if (field.value.isBlank()) Color(0xFF8A8178) else Brown,
                        fontSize = 13.sp,
                        fontWeight = if (field.value.isBlank()) FontWeight.Normal else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftChoice(
    label: String,
    value: String,
    options: List<String>,
    enabled: Boolean,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                value.ifBlank { "Select $label" },
                modifier = Modifier.weight(1f),
                color = Brown
            )
            Text("⌄", color = Brown)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.replace('_', ' ')) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun DraftDateField(
    value: String,
    enabled: Boolean,
    onSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val today = LocalDate.now()
    val initial = runCatching { LocalDate.parse(value) }.getOrNull() ?: today
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Birth date", color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        OutlinedButton(
            onClick = {
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        onSelected(
                            "%04d-%02d-%02d".format(year, month + 1, day)
                        )
                    },
                    initial.year,
                    initial.monthValue - 1,
                    initial.dayOfMonth
                ).apply {
                    datePicker.maxDate = Calendar.getInstance().timeInMillis
                }.show()
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(value.ifBlank { "Choose birth date" }, color = Brown)
        }
    }
}

@Composable
private fun DraftField(
    field: String,
    label: String,
    value: String,
    onValueChange: (String, String) -> Unit,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(field, it) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        enabled = enabled
    )
}

@Composable
private fun AdmissionDocumentRow(
    document: AdmissionDocument,
    enabled: Boolean,
    onUpload: () -> Unit,
    onDefer: () -> Unit,
    onDeclare: () -> Unit,
    onCamera: () -> Unit
) {
    Surface(Modifier.fillMaxWidth(), color = Ivory, shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                document.label + if (document.required) " • Required" else " • Optional",
                color = Brown,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            val normalizedStatus = document.status.trim().uppercase()
            val statusExplanation = when (normalizedStatus) {
                "UPLOADED" -> "Upload or declaration recorded • not school approval"
                "DECLARED" -> "Declaration still needs to be recorded"
                "EXPECTED" -> "Action needed • provide the required document"
                "DEFERRED" -> "Marked to provide later • still outstanding"
                "REQUESTED" -> "School-managed request • no applicant upload action"
                else -> "Status needs confirmation from the admissions office"
            }
            Text(document.status.replace('_', ' '), color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(statusExplanation, color = BrownLight, fontSize = 10.sp, lineHeight = 14.sp)
            document.fileName?.let { Text("Uploaded: $it", color = BrownLight, fontSize = 11.sp) }
            document.uploadedAt?.let { Text("Received: $it", color = BrownLight, fontSize = 10.sp) }
            document.deferredUntil?.let { Text("Deferred until: $it", color = BrownLight, fontSize = 10.sp) }
            document.reviewerNote?.takeIf(String::isNotBlank)?.let {
                Text("School note: $it", color = BrownLight, fontSize = 11.sp, lineHeight = 16.sp)
            }
            when (document.mode) {
                "UPLOAD" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onUpload,
                            enabled = enabled,
                            modifier = Modifier.weight(1f)
                        ) { Text("Choose file", color = Brown, fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = onCamera,
                            enabled = enabled,
                            modifier = Modifier.weight(1f)
                        ) { Text("Take photo", color = Brown, fontSize = 11.sp) }
                    }
                    OutlinedButton(
                        onClick = onDefer,
                        enabled = enabled && document.status != "DEFERRED" && document.status != "UPLOADED",
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Provide later", color = Brown, fontSize = 11.sp) }
                }
                "DECLARE" -> OutlinedButton(
                    onClick = onDeclare,
                    enabled = enabled && document.status != "UPLOADED",
                    modifier = Modifier.fillMaxWidth()
                ) { Text("I have presented this document", color = Brown, fontSize = 11.sp) }
                else -> Text(
                    "This item is handled by the school. No upload is required here.",
                    color = BrownLight,
                    fontSize = 10.sp
                )
            }
        }
    }
}

private data class SelectedApplicantDocument(
    val fileName: String,
    val contentType: String,
    val bytes: ByteArray
)

private fun readApplicantDocument(context: Context, uri: Uri): SelectedApplicantDocument {
    val resolver = context.contentResolver
    val fileName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        }?.takeIf(String::isNotBlank) ?: "applicant-document"

    val output = ByteArrayOutputStream()
    val input = resolver.openInputStream(uri)
        ?: throw IllegalArgumentException("The selected document could not be opened.")
    input.use { stream ->
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            if (total > ApplicantDocumentValidator.MAX_BYTES) {
                throw IllegalArgumentException("The document must be 5 MiB or smaller.")
            }
            output.write(buffer, 0, count)
        }
    }
    val bytes = output.toByteArray()
    return try {
        val validated = ApplicantDocumentValidator.validate(fileName, bytes)
        SelectedApplicantDocument(validated.fileName, validated.contentType, bytes)
    } catch (error: Exception) {
        bytes.fill(0)
        throw error
    }
}