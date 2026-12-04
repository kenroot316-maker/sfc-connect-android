package ph.edu.sfc.connect.ui.home

import ph.edu.sfc.connect.BuildConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ph.edu.sfc.connect.data.repository.canReadAcademicCatalogueRole
import ph.edu.sfc.connect.data.repository.canReadAdmissionsRole
import ph.edu.sfc.connect.data.security.EncryptedOfflineStore
import ph.edu.sfc.connect.data.security.ElectionReceiptStore
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.domain.model.HomeDestination
import ph.edu.sfc.connect.domain.model.destinationForRole
import ph.edu.sfc.connect.ui.academic.AcademicScreen
import ph.edu.sfc.connect.ui.academic.AcademicViewModel
import ph.edu.sfc.connect.ui.admissions.AdmissionAdminScreen
import ph.edu.sfc.connect.ui.admissions.AdmissionAdminViewModel
import ph.edu.sfc.connect.ui.communication.CommunicationScreen
import ph.edu.sfc.connect.ui.communication.CommunicationViewModel
import ph.edu.sfc.connect.ui.elections.ElectionAdminScreen
import ph.edu.sfc.connect.ui.elections.ElectionAdminViewModel
import ph.edu.sfc.connect.ui.elections.ElectionsScreen
import ph.edu.sfc.connect.ui.elections.ElectionsViewModel
import ph.edu.sfc.connect.ui.faculty.FacultyWorkspaceScreen
import ph.edu.sfc.connect.ui.faculty.FacultyWorkspaceViewModel
import ph.edu.sfc.connect.ui.parent.ParentWorkspaceScreen
import ph.edu.sfc.connect.ui.parent.ParentWorkspaceViewModel
import ph.edu.sfc.connect.ui.student.StudentWorkspaceScreen
import ph.edu.sfc.connect.ui.student.StudentWorkspaceViewModel
import ph.edu.sfc.connect.ui.tasks.TasksScreen
import ph.edu.sfc.connect.ui.tasks.TasksViewModel
import ph.edu.sfc.connect.ui.attendance.FacultyAttendanceScreen
import ph.edu.sfc.connect.ui.attendance.FacultyAttendanceViewModel
import ph.edu.sfc.connect.ui.attendance.StaffAttendanceScreen
import ph.edu.sfc.connect.ui.attendance.StaffAttendanceViewModel
import ph.edu.sfc.connect.ui.grading.FacultyGradebookScreen
import ph.edu.sfc.connect.ui.grading.FacultyGradebookViewModel
import ph.edu.sfc.connect.ui.excuses.ExcusesScreen
import ph.edu.sfc.connect.ui.excuses.ExcusesViewModel
import ph.edu.sfc.connect.ui.finance.FinanceScreen
import ph.edu.sfc.connect.ui.finance.FinanceViewModel
import ph.edu.sfc.connect.ui.finance.FinanceOperationsScreen
import ph.edu.sfc.connect.ui.finance.FinanceOperationsViewModel
import ph.edu.sfc.connect.ui.faith.FaithFormationScreen
import ph.edu.sfc.connect.ui.faith.FaithFormationViewModel
import ph.edu.sfc.connect.ui.audit.AuditScreen
import ph.edu.sfc.connect.ui.audit.AuditViewModel
import ph.edu.sfc.connect.ui.network.NetworkOverviewScreen
import ph.edu.sfc.connect.ui.network.NetworkViewModel
import ph.edu.sfc.connect.ui.enrollment.RegistrarScreen
import ph.edu.sfc.connect.ui.enrollment.RegistrarViewModel

private val SfcBrown = Color(0xFF3F2A20)
private val SfcBrownLight = Color(0xFF735541)
private val SfcIvory = Color(0xFFF8F5EF)
private val SfcGold = Color(0xFFB68D4E)
private val SfcMuted = Color(0xFF8A776B)

private object AppDestination {
    const val Home = "home"
    const val Services = "services"
    const val Inbox = "inbox"
    const val Profile = "profile"
    const val Student = "student"
    const val Faculty = "faculty"
    const val Parent = "parent"
    const val Academics = "academics"
    const val Elections = "elections"
    const val ElectionAdmin = "election-admin"
    const val AdmissionsAdmin = "admissions-admin"
    const val Tasks = "tasks"
    const val Attendance = "attendance"
    const val StaffAttendance = "staff-attendance"
    const val Gradebook = "gradebook"
    const val Excuses = "excuses"
    const val Finance = "finance"
    const val FinanceOperations = "finance-operations"
    const val FaithFormation = "faith-formation"
    const val Audit = "audit"
    const val Network = "network"
    const val Registrar = "registrar"
}

private data class ServiceItem(
    val title: String,
    val description: String,
    val route: String,
    val icon: ImageVector
)

private data class PrimaryTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val primaryTabs = listOf(
    PrimaryTab(AppDestination.Home, "Home", Icons.Outlined.Home),
    PrimaryTab(AppDestination.Services, "Services", Icons.Outlined.Apps),
    PrimaryTab(AppDestination.Inbox, "Inbox", Icons.Outlined.Notifications),
    PrimaryTab(AppDestination.Profile, "Profile", Icons.Outlined.Person)
)

private fun serviceItems(user: AuthenticatedUser): List<ServiceItem> {
    val destination = destinationForRole(user.role)
    return buildList {
        when (destination) {
            HomeDestination.STUDENT -> add(
                ServiceItem("My learning hub", "Classes, grades and attendance", AppDestination.Student, Icons.Outlined.MenuBook)
            )
            HomeDestination.FACULTY -> add(
                ServiceItem("Teaching workspace", "Assigned classes and academic load", AppDestination.Faculty, Icons.Outlined.School)
            )
            HomeDestination.PARENT -> add(
                ServiceItem("Family workspace", "Linked learners and school updates", AppDestination.Parent, Icons.Outlined.Groups)
            )
            HomeDestination.ADMINISTRATION -> Unit
            HomeDestination.ACCESS_PENDING -> Unit
        }

        if (
            destination == HomeDestination.STUDENT ||
            user.role in setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")
        ) {
            add(
                ServiceItem(
                    if (user.role == "STUDENT") "Assignments & tasks" else "Task centre",
                    if (user.role == "STUDENT") "View coursework, quizzes and due dates"
                    else "Manage tasks for your own assigned teaching loads",
                    AppDestination.Tasks,
                    Icons.Outlined.Assignment
                )
            )
        }
        if (destination == HomeDestination.FACULTY) {
            add(ServiceItem("Class attendance", "Open rosters and record daily roll call", AppDestination.Attendance, Icons.Outlined.FactCheck))
        }
        if (user.role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY", "ACCOUNTING", "FFC", "HR_OFFICER")) {
            add(ServiceItem("Staff attendance", "Your monthly record, check-in/out and authorized campus overview", AppDestination.StaffAttendance, Icons.Outlined.Schedule))
        }
        if (user.role in setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")) {
            add(ServiceItem("Gradebook", "School grading, class records and finalization", AppDestination.Gradebook, Icons.Outlined.Assessment))
        }
        if (user.role == "PARENT") {
            add(ServiceItem("Excuse letters", "File and track absence explanations for linked children", AppDestination.Excuses, Icons.Outlined.Description))
        } else if (user.role in setOf("FACULTY", "SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")) {
            add(ServiceItem("Excuse review", "Review and decide parent absence letters", AppDestination.Excuses, Icons.Outlined.Description))
        }

        if (destination in setOf(HomeDestination.STUDENT, HomeDestination.FACULTY, HomeDestination.PARENT)) {
            add(ServiceItem("Elections & voting", "View eligible elections and ballots", AppDestination.Elections, Icons.Outlined.HowToVote))
        }
        if (canReadAcademicCatalogueRole(user.role)) {
            add(ServiceItem("Academic information", "Academic years, sections and subjects", AppDestination.Academics, Icons.Outlined.MenuBook))
        }
        if (canReadAdmissionsRole(user.role)) {
            add(ServiceItem("Admissions desk", "Review applications assigned to your role", AppDestination.AdmissionsAdmin, Icons.Outlined.FactCheck))
        }
        if (user.role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR")) {
            add(ServiceItem("Election commission", "Campus election lifecycle and integrity controls", AppDestination.ElectionAdmin, Icons.Outlined.AdminPanelSettings))
        } else if (canReadAssignedElectionDuties(user.role)) {
            // The API returns only elections this account is appointed to manage.
            // Explicit client-side visibility prevents unrelated office roles
            // from seeing this entry; the API remains the authorization boundary.
            add(ServiceItem("Assigned election duties", "Manage elections where the commission appointed your account", AppDestination.ElectionAdmin, Icons.Outlined.AdminPanelSettings))
        }
        if (user.role in setOf("ACCOUNTING", "SUPER_ADMIN", "CAMPUS_ADMIN")) {
            add(ServiceItem("Finance office", "Read campus collections and receivables", AppDestination.Finance, Icons.Outlined.AccountBalance))
        }
        if (user.role in setOf("FFC", "SUPER_ADMIN", "CAMPUS_ADMIN")) {
            add(ServiceItem("Faith Formation", "Formation events, sacraments and service-hour overview", AppDestination.FaithFormation, Icons.Outlined.School))
        }
        if (user.role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "HR_OFFICER", "PRINCIPAL")) {
            add(ServiceItem("Governance audit", "Review searchable administrative activity", AppDestination.Audit, Icons.Outlined.Assessment))
        }
        if (user.role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN")) {
            add(ServiceItem("Registrar & SIS", "Learner directory, enrollment history, learner profiles and DepEd SF1", AppDestination.Registrar, Icons.Outlined.Assessment))
        }
        if (user.role in setOf("SUPER_ADMIN", "HR_OFFICER")) {
            add(ServiceItem("Network overview", "Cross-campus enrolment, collections, attendance and learner risk", AppDestination.Network, Icons.Outlined.Assessment))
        }
        add(ServiceItem("Updates & inbox", "Announcements and personal notifications", AppDestination.Inbox, Icons.Outlined.Campaign))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleHomeScreen(
    user: AuthenticatedUser,
    onSignOut: () -> Unit,
    repositories: RoleWorkspaceRepositories? = null
) {
    val context = LocalContext.current.applicationContext
    val offlineStore = remember { EncryptedOfflineStore(context) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Home
    val selectedTab = when (currentRoute) {
        AppDestination.Home -> AppDestination.Home
        AppDestination.Inbox -> AppDestination.Inbox
        AppDestination.Profile -> AppDestination.Profile
        else -> AppDestination.Services
    }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    val communicationViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        CommunicationViewModel(
            repository = repositories?.communication,
            offlineStore = offlineStore,
            cacheNamespace = "account:${user.userId}:communication"
        )
    }
    val electionAdminViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        ElectionAdminViewModel(repository = repositories?.electionAdmin)
    }
    val admissionAdminViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        AdmissionAdminViewModel(repository = repositories?.admissionsAdmin, role = user.role)
    }
    val electionsViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        ElectionsViewModel(
            repository = repositories?.elections,
            role = user.role,
            receiptStore = ElectionReceiptStore(offlineStore, user.userId)
        )
    }
    val parentViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        ParentWorkspaceViewModel(
            repository = repositories?.parent,
            role = user.role,
            offlineStore = offlineStore,
            cacheNamespace = "account:${user.userId}:parent-workspace",
            financeRepository = repositories?.finance
        )
    }
    val studentViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        StudentWorkspaceViewModel(
            repository = repositories?.student,
            role = user.role,
            offlineStore = offlineStore,
            cacheNamespace = "account:${user.userId}:student-workspace",
            financeRepository = repositories?.finance
        )
    }
    val facultyViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        FacultyWorkspaceViewModel(
            repository = repositories?.academic,
            role = user.role,
            offlineStore = offlineStore,
            cacheNamespace = "account:${user.userId}:faculty-workspace"
        )
    }
    val academicViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        AcademicViewModel(
            repository = repositories?.academic,
            role = user.role,
            offlineStore = offlineStore,
            cacheNamespace = "account:${user.userId}:academic-catalogue"
        )
    }
    val tasksViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        TasksViewModel(
            repository = repositories?.tasks,
            role = user.role,
            mediaRepository = repositories?.media
        )
    }
    val attendanceViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        FacultyAttendanceViewModel(
            academicRepository = repositories?.academic,
            attendanceRepository = repositories?.attendance,
            role = user.role
        )
    }
    val staffAttendanceViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        StaffAttendanceViewModel(
            repository = repositories?.staffAttendance,
            role = user.role
        )
    }
    val gradebookViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        FacultyGradebookViewModel(
            academicRepository = repositories?.academic,
            gradingRepository = repositories?.grading,
            role = user.role
        )
    }
    val excusesViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        ExcusesViewModel(
            repository = repositories?.excuses,
            parentRepository = repositories?.parent,
            role = user.role
        )
    }
    val financeViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        FinanceViewModel(repository = repositories?.finance)
    }
    val financeOperationsViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        FinanceOperationsViewModel(repository = repositories?.finance)
    }
    val faithFormationViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        FaithFormationViewModel(repository = repositories?.faith)
    }
    val auditViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        AuditViewModel(repository = repositories?.audit)
    }
    val networkViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        NetworkViewModel(repository = repositories?.network)
    }
    val registrarViewModel = remember(user.userId, user.role, user.isOfflineSession) {
        RegistrarViewModel(repository = repositories?.enrollment, academicRepository = repositories?.academic, role = user.role)
    }
    val services = remember(user.userId, user.role) { serviceItems(user) }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = SfcIvory,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = "Saint Francis College",
                            tint = SfcGold,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Text("SFC Connect", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("SAINT FRANCIS COLLEGE", color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp, letterSpacing = 1.3.sp)
                        }
                    }
                },
                actions = {
                    if (user.isOfflineSession) {
                        Icon(
                            Icons.Outlined.WifiOff,
                            contentDescription = "Offline mode",
                            tint = SfcGold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SfcBrown,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFFFFFEFC), tonalElevation = 1.dp, contentColor = SfcBrown) {
                primaryTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab.route,
                        onClick = { navigateTopLevel(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label, fontSize = 11.sp) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Home,
            modifier = Modifier.padding(padding)
        ) {
            composable(AppDestination.Home) {
                HomeDashboard(
                    user = user,
                    services = services,
                    onOpenServices = { navigateTopLevel(AppDestination.Services) },
                    onOpenFeature = { route -> navController.navigate(route) }
                )
            }
            composable(AppDestination.Services) {
                ServiceCatalogScreen(services = services) { route -> navController.navigate(route) }
            }
            composable(AppDestination.Inbox) {
                CommunicationScreen(communicationViewModel) { navigateTopLevel(AppDestination.Home) }
            }
            composable(AppDestination.Profile) {
                AccountScreen(
                    user = user,
                    onSignOut = { showSignOutDialog = true }
                )
            }
            composable(AppDestination.Student) {
                StudentWorkspaceScreen(
                    studentViewModel,
                    demoPaymentEnabled = BuildConfig.FLAVOR == "qa" && !user.isOfflineSession
                ) { navController.popBackStack() }
            }
            composable(AppDestination.Faculty) {
                FacultyWorkspaceScreen(facultyViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.Parent) {
                ParentWorkspaceScreen(
                    parentViewModel,
                    demoPaymentEnabled = BuildConfig.FLAVOR == "qa" && !user.isOfflineSession
                ) { navController.popBackStack() }
            }
            composable(AppDestination.Academics) {
                AcademicScreen(academicViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.Elections) {
                ElectionsScreen(electionsViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.ElectionAdmin) {
                ElectionAdminScreen(
                    viewModel = electionAdminViewModel,
                    onBack = { navController.popBackStack() },
                    userRole = user.role
                )
            }
            composable(AppDestination.AdmissionsAdmin) {
                AdmissionAdminScreen(admissionAdminViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.Tasks) {
                TasksScreen(viewModel = tasksViewModel, role = user.role)
            }
            composable(AppDestination.Attendance) {
                FacultyAttendanceScreen(
                    viewModel = attendanceViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppDestination.StaffAttendance) {
                StaffAttendanceScreen(
                    viewModel = staffAttendanceViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppDestination.Gradebook) {
                FacultyGradebookScreen(
                    viewModel = gradebookViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppDestination.Finance) {
                FinanceScreen(
                    viewModel = financeViewModel,
                    onBack = { navController.popBackStack() },
                    onManage = { navController.navigate(AppDestination.FinanceOperations) }
                )
            }
            composable(AppDestination.FinanceOperations) {
                FinanceOperationsScreen(financeOperationsViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.FaithFormation) {
                FaithFormationScreen(faithFormationViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.Audit) {
                AuditScreen(auditViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.Registrar) {
                RegistrarScreen(registrarViewModel) { navController.popBackStack() }
            }
            composable(AppDestination.Network) {
                if (user.role in setOf("SUPER_ADMIN", "HR_OFFICER")) {
                    NetworkOverviewScreen(networkViewModel)
                } else {
                    Text("This workspace is restricted to authorized network roles.")
                }
            }
            composable(AppDestination.Excuses) {
                ExcusesScreen(
                    viewModel = excusesViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign out of SFC Connect", color = SfcBrown, fontWeight = FontWeight.Bold) },
            text = { Text("Your saved offline school data and local session will be cleared from this device.", color = SfcBrownLight) },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutDialog = false
                    communicationViewModel.clearForSessionChange()
                    academicViewModel.clear()
                    facultyViewModel.clear()
                    studentViewModel.clear()
                    parentViewModel.clear()
                    electionsViewModel.clear()
                    electionAdminViewModel.clear()
                    admissionAdminViewModel.clear()
                    onSignOut()
                }) {
                    Text("Sign out", color = Color(0xFF9A2D24), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = SfcBrown)
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
private fun HomeDashboard(
    user: AuthenticatedUser,
    services: List<ServiceItem>,
    onOpenServices: () -> Unit,
    onOpenFeature: (String) -> Unit
) {
    val destination = destinationForRole(user.role)
    val name = user.displayName?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Franciscan"
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("WELCOME BACK", color = SfcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Hello, $name", color = SfcBrown, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                Text("Your school community, connected.", color = SfcBrownLight, fontSize = 14.sp)
            }
        }
        if (user.isOfflineSession) {
            item { OfflineModeCard() }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SfcBrown
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.linearGradient(listOf(Color(0xFF3F2A20), Color(0xFF735541), Color(0xFF3F2A20)))
                    ).padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("YOUR CAMPUS. YOUR COMMUNITY.", color = Color(0xFFE7D3A5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Text("One community. Connected.", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 29.sp)
                        Text(
                            "Learning, communication and campus life in one place.",
                            color = Color(0xFFF2E9DD),
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = Color(0x33FFFFFF), shape = RoundedCornerShape(50)) {
                                Text(
                                    user.role.replace('_', ' '),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (user.campusId != null) {
                                Text("Campus account", color = Color(0xFFE7D3A5), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("QUICK ACCESS", color = SfcBrown, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text("Your most relevant school spaces", color = SfcMuted, fontSize = 11.sp)
                }
                TextButton(onClick = onOpenServices) { Text("View all", color = SfcBrown, fontWeight = FontWeight.Bold) }
            }
        }
        if (services.isEmpty()) {
            item {
                EmptyServiceCard("Your account is awaiting a school access assignment.")
            }
        } else {
            items(services.take(2)) { service ->
                ServiceRowCard(service = service, onClick = { onOpenFeature(service.route) })
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onOpenFeature(AppDestination.Inbox) },
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Icon(Icons.Outlined.Campaign, contentDescription = null, tint = SfcGold, modifier = Modifier.size(24.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("School announcements & inbox", color = SfcBrown, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Stay up to date with your school community.", color = SfcMuted, fontSize = 11.sp)
                    }
                    Text("›", color = SfcGold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFFFFBF5),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("MADE FOR YOUR SCHOOL ROLE", color = SfcBrown, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text(
                        when (destination) {
                            HomeDestination.STUDENT -> "Your learning hub brings together the school information shared with your student account."
                            HomeDestination.FACULTY -> "Your teaching space gives you a focused view of the academic services available to your faculty account."
                            HomeDestination.PARENT -> "Your family space connects you with information made available for your linked learner accounts."
                            HomeDestination.ADMINISTRATION -> "Your school operations tools are organized around the permissions assigned to your administrator account."
                            HomeDestination.ACCESS_PENDING -> "Your account needs a school access assignment before a role-specific workspace can be shown."
                        },
                        color = SfcBrownLight,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ServiceCatalogScreen(
    services: List<ServiceItem>,
    onOpenFeature: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("YOUR SFC CONNECT", color = SfcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text("Services", color = SfcBrown, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                Text("Choose a workspace available to your school account.", color = SfcBrownLight, fontSize = 13.sp)
            }
        }
        if (services.isEmpty()) {
            item { EmptyServiceCard("No role-specific services are assigned to this account yet.") }
        } else {
            items(services) { service ->
                ServiceRowCard(service = service, onClick = { onOpenFeature(service.route) })
            }
        }
        item {
            Text(
                "Available services are determined by your signed-in role and the permissions enforced by the school API.",
                color = SfcMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ServiceRowCard(service: ServiceItem, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                service.icon,
                contentDescription = null,
                tint = SfcGold,
                modifier = Modifier.size(27.dp)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(service.title, color = SfcBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(service.description, color = SfcMuted, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Text("›", color = SfcGold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AccountScreen(
    user: AuthenticatedUser,
    onSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("ACCOUNT", color = SfcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("Your profile", color = SfcBrown, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        }
        if (user.isOfflineSession) {
            item { OfflineModeCard() }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 1.dp
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = Color(0xFFF1E8D8), shape = CircleShape, modifier = Modifier.size(58.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = SfcBrown, modifier = Modifier.size(36.dp))
                        }
                    }
                    Text(user.displayName?.takeIf { it.isNotBlank() } ?: "SFC Connect account", color = SfcBrown, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(user.email, color = SfcBrownLight, fontSize = 13.sp)
                    Surface(color = Color(0xFFF7F2E9), shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("SCHOOL ROLE", color = SfcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(user.role.replace('_', ' '), color = SfcBrown, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text("Your access is managed by Saint Francis College through the school account service.", color = SfcMuted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("App information", color = SfcBrown, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("SFC Connect • One community. Connected.", color = SfcBrownLight, fontSize = 12.sp)
                    Text("School data is provided by the connected I-LEARN services. Offline copies are encrypted on this device and shown as read-only.", color = SfcMuted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        item {
            TextButton(onClick = onSignOut) {
                Text("Sign out", color = Color(0xFF9A2D24), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun OfflineModeCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFFFF2D9),
        shape = RoundedCornerShape(15.dp)
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.WifiOff, contentDescription = null, tint = SfcBrown)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Offline viewing mode", color = SfcBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Showing saved information only. Sign-in and school transactions require a live connection.", color = SfcBrownLight, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
private fun EmptyServiceCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(message, modifier = Modifier.padding(16.dp), color = SfcBrownLight, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
