package ph.edu.sfc.connect.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.domain.model.HomeDestination
import ph.edu.sfc.connect.domain.model.destinationForRole
import ph.edu.sfc.connect.data.repository.canReadAcademicCatalogueRole
import ph.edu.sfc.connect.ui.academic.AcademicScreen
import ph.edu.sfc.connect.ui.academic.AcademicViewModel
import ph.edu.sfc.connect.ui.communication.CommunicationScreen
import ph.edu.sfc.connect.ui.communication.CommunicationViewModel
import ph.edu.sfc.connect.ui.faculty.FacultyWorkspaceScreen
import ph.edu.sfc.connect.ui.faculty.FacultyWorkspaceViewModel
import ph.edu.sfc.connect.ui.student.StudentWorkspaceScreen
import ph.edu.sfc.connect.ui.student.StudentWorkspaceViewModel
import ph.edu.sfc.connect.ui.parent.ParentWorkspaceScreen
import ph.edu.sfc.connect.ui.parent.ParentWorkspaceViewModel
import ph.edu.sfc.connect.ui.elections.ElectionsScreen
import ph.edu.sfc.connect.ui.elections.ElectionsViewModel
import ph.edu.sfc.connect.ui.elections.ElectionAdminScreen
import ph.edu.sfc.connect.ui.elections.ElectionAdminViewModel
import ph.edu.sfc.connect.ui.admissions.AdmissionAdminScreen
import ph.edu.sfc.connect.ui.admissions.AdmissionAdminViewModel
import ph.edu.sfc.connect.data.repository.canReadAdmissionsRole

private val SfcBrown = Color(0xFF4A3024)
private val SfcBrownLight = Color(0xFF6B4938)
private val SfcIvory = Color(0xFFF7F2E9)
private val SfcGold = Color(0xFFC6A15B)

@Composable
fun RoleHomeScreen(
    user: AuthenticatedUser,
    onSignOut: () -> Unit,
    repositories: RoleWorkspaceRepositories? = null
) {
    var showCommunication by remember { mutableStateOf(false) }
    var showAcademics by remember { mutableStateOf(false) }
    var showFacultyWorkspace by remember { mutableStateOf(false) }
    var showStudentWorkspace by remember { mutableStateOf(false) }
    var showParentWorkspace by remember { mutableStateOf(false) }
    var showElections by remember { mutableStateOf(false) }
    var showElectionAdmin by remember { mutableStateOf(false) }
    var showAdmissionsAdmin by remember { mutableStateOf(false) }
    val communicationViewModel = remember(user.userId, user.role) {
        CommunicationViewModel(repository = repositories?.communication)
    }
    val electionAdminViewModel = remember(user.userId, user.role) {
        ElectionAdminViewModel(repository = repositories?.electionAdmin)
    }
    val admissionAdminViewModel = remember(user.userId, user.role) {
        AdmissionAdminViewModel(repository = repositories?.admissionsAdmin, role = user.role)
    }
    val electionsViewModel = remember(user.userId, user.role) {
        ElectionsViewModel(repository = repositories?.elections, role = user.role)
    }
    val parentViewModel = remember(user.userId, user.role) {
        ParentWorkspaceViewModel(repository = repositories?.parent, role = user.role)
    }
    val studentViewModel = remember(user.userId, user.role) {
        StudentWorkspaceViewModel(repository = repositories?.student, role = user.role)
    }
    val facultyViewModel = remember(user.userId, user.role) {
        FacultyWorkspaceViewModel(repository = repositories?.academic, role = user.role)
    }
    val academicViewModel = remember(user.userId, user.role) {
        AcademicViewModel(repository = repositories?.academic, role = user.role)
    }
    LaunchedEffect(user.userId) {
        communicationViewModel.clearForSessionChange()
        academicViewModel.clear()
        facultyViewModel.clear()
        studentViewModel.clear()
        parentViewModel.clear()
        electionsViewModel.clear()
        electionAdminViewModel.clear()
        admissionAdminViewModel.clear()
        showAdmissionsAdmin = false
        showElectionAdmin = false
        showElections = false
        showParentWorkspace = false
        showCommunication = false
        showAcademics = false
        showFacultyWorkspace = false
        showStudentWorkspace = false
    }
    if (showAdmissionsAdmin) {
        AdmissionAdminScreen(viewModel = admissionAdminViewModel, onBack = { showAdmissionsAdmin = false })
        return
    }
    if (showStudentWorkspace) {
        StudentWorkspaceScreen(viewModel = studentViewModel, onBack = { showStudentWorkspace = false })
        return
    }
    if (showParentWorkspace) {
        ParentWorkspaceScreen(viewModel = parentViewModel, onBack = { showParentWorkspace = false })
        return
    }
    if (showElections) {
        ElectionsScreen(viewModel = electionsViewModel, onBack = { showElections = false })
        return
    }
    if (showElectionAdmin) {
        ElectionAdminScreen(viewModel = electionAdminViewModel, onBack = { showElectionAdmin = false }, userRole = user.role)
        return
    }
    if (showFacultyWorkspace) {
        FacultyWorkspaceScreen(viewModel = facultyViewModel, onBack = { showFacultyWorkspace = false })
        return
    }
    if (showAcademics) {
        AcademicScreen(viewModel = academicViewModel, onBack = { showAcademics = false })
        return
    }
    if (showCommunication) {
        CommunicationScreen(viewModel = communicationViewModel, onBack = { showCommunication = false })
        return
    }
    val destination = destinationForRole(user.role)
    val heading = when (destination) {
        HomeDestination.STUDENT -> "Student space"
        HomeDestination.FACULTY -> "Faculty space"
        HomeDestination.PARENT -> "Family space"
        HomeDestination.ADMINISTRATION -> "School operations"
        HomeDestination.ACCESS_PENDING -> "Access review"
    }
    val subtitle = when (destination) {
        HomeDestination.STUDENT -> "Your learning and campus companion."
        HomeDestination.FACULTY -> "Your teaching and campus workspace."
        HomeDestination.PARENT -> "Your school-family connection."
        HomeDestination.ADMINISTRATION -> "Your school administration workspace."
        HomeDestination.ACCESS_PENDING -> "Your account needs an access review."
    }

    Surface(modifier = Modifier.fillMaxSize(), color = SfcIvory) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                "SAINT FRANCIS COLLEGE",
                color = SfcBrownLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            )
            Text(heading, color = SfcBrown, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = SfcBrownLight, fontSize = 15.sp)
            if (canReadAdmissionsRole(user.role)) {
                OutlinedButton(
                    onClick = { showAdmissionsAdmin = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Admissions desk", color = SfcBrown, fontWeight = FontWeight.SemiBold)
                }
            }
            OutlinedButton(
                onClick = { showElectionAdmin = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Election commission", color = SfcBrown, fontWeight = FontWeight.SemiBold)
            }
            if (destination == HomeDestination.STUDENT || destination == HomeDestination.FACULTY || destination == HomeDestination.PARENT) {
                OutlinedButton(
                    onClick = { showElections = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Elections & voting", color = SfcBrown, fontWeight = FontWeight.SemiBold)
                }
            }
            if (destination == HomeDestination.PARENT) {
                OutlinedButton(
                    onClick = { showParentWorkspace = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("My family workspace", color = SfcBrown, fontWeight = FontWeight.SemiBold)
                }
            }
            if (destination == HomeDestination.STUDENT) {
                OutlinedButton(
                    onClick = { showStudentWorkspace = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("My learning hub", color = SfcBrown, fontWeight = FontWeight.SemiBold)
                }
            }
            if (destination == HomeDestination.FACULTY) {
                OutlinedButton(
                    onClick = { showFacultyWorkspace = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("My teaching workspace", color = SfcBrown, fontWeight = FontWeight.SemiBold)
                }
            }
            if (canReadAcademicCatalogueRole(user.role)) {
                OutlinedButton(
                    onClick = { showAcademics = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Academic information", color = SfcBrown, fontWeight = FontWeight.SemiBold)
                }
            }
            OutlinedButton(
                onClick = { showCommunication = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Updates & inbox", color = SfcBrown, fontWeight = FontWeight.SemiBold)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 1.dp
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        user.displayName?.takeIf { it.isNotBlank() } ?: "Welcome",
                        color = SfcBrown,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(user.email, color = SfcBrownLight, fontSize = 13.sp)
                    Text(
                        "ACCOUNT ROLE  •  ${user.role}",
                        color = SfcBrown,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    user.campusId?.let {
                        Text("Campus ID  •  $it", color = SfcBrownLight, fontSize = 12.sp)
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFFFF9ED),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (destination == HomeDestination.ACCESS_PENDING) "No dashboard assigned" else "Your workspace is being prepared",
                        color = SfcBrown,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                    Text(
                        if (destination == HomeDestination.ACCESS_PENDING)
                            "The school account service returned a role this app does not recognize. Please contact your school administrator. No extra access has been assumed."
                        else
                            "School services and records will appear here when the approved API supplies them. This screen does not create or grant permissions; the school system remains in control of access.",
                        color = SfcBrownLight,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxWidth().height(3.dp).background(SfcGold, RoundedCornerShape(50))
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = {
                    communicationViewModel.clearForSessionChange()
                    academicViewModel.clear()
                    facultyViewModel.clear()
                    studentViewModel.clear()
                    parentViewModel.clear()
                    electionsViewModel.clear()
                    electionAdminViewModel.clear()
                    admissionAdminViewModel.clear()
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Sign out", color = SfcBrown, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "SFC Connect • One community. Connected.",
                modifier = Modifier.fillMaxWidth(),
                color = SfcBrownLight,
                fontSize = 11.sp
            )
        }
    }
}
