package ph.edu.sfc.connect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.data.remote.ApiClientFactory
import ph.edu.sfc.connect.data.repository.AuthRepositoryImpl
import ph.edu.sfc.connect.data.repository.ApplicantAdmissionsRepositoryImpl
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.data.security.EncryptedOfflineStore
import ph.edu.sfc.connect.data.security.OfflineSessionStore
import ph.edu.sfc.connect.data.security.canUseAuthenticatedWorkspaceApi
import ph.edu.sfc.connect.data.security.ApplicantCredentialStore
import ph.edu.sfc.connect.ui.auth.SignInViewModel
import ph.edu.sfc.connect.ui.admissions.ApplicantAdmissionsViewModel
import ph.edu.sfc.connect.data.security.ApplicantDraftEditsStore
import ph.edu.sfc.connect.data.repository.CommunicationRepositoryImpl
import ph.edu.sfc.connect.data.repository.AcademicRepositoryImpl
import ph.edu.sfc.connect.data.repository.StudentPortalRepositoryImpl
import ph.edu.sfc.connect.data.repository.ParentPortalRepositoryImpl
import ph.edu.sfc.connect.data.repository.ElectionsRepositoryImpl
import ph.edu.sfc.connect.data.repository.ElectionAdminRepositoryImpl
import ph.edu.sfc.connect.data.repository.AdmissionAdminRepositoryImpl
import ph.edu.sfc.connect.data.repository.TasksRepositoryImpl
import ph.edu.sfc.connect.data.repository.AttendanceRepositoryImpl
import ph.edu.sfc.connect.data.repository.StaffAttendanceRepositoryImpl
import ph.edu.sfc.connect.data.repository.GradingRepositoryImpl
import ph.edu.sfc.connect.data.repository.ExcusesRepositoryImpl
import ph.edu.sfc.connect.data.repository.MediaRepositoryImpl
import ph.edu.sfc.connect.data.repository.FinanceRepositoryImpl
import ph.edu.sfc.connect.data.repository.FaithFormationRepositoryImpl
import ph.edu.sfc.connect.data.repository.AuditRepositoryImpl
import ph.edu.sfc.connect.data.repository.NetworkRepositoryImpl
import ph.edu.sfc.connect.data.repository.EnrollmentRepositoryImpl
import ph.edu.sfc.connect.ui.home.RoleWorkspaceRepositories
import ph.edu.sfc.connect.ui.admissions.ApplicantAdmissionsScreen
import ph.edu.sfc.connect.ui.home.RoleHomeScreen
import ph.edu.sfc.connect.ui.session.SessionUiState
import ph.edu.sfc.connect.ui.session.SessionViewModel

const val APP_NAME = "SFC Connect"

private val SfcBrown = Color(0xFF3F2A20)
private val SfcBrownLight = Color(0xFF735541)
private val SfcIvory = Color(0xFFF8F5EF)
private val SfcGold = Color(0xFFB68D4E)

private object AppRoute {
    const val Welcome = "welcome"
    const val SignIn = "sign-in"
    const val Admissions = "admissions"
}

class MainActivity : ComponentActivity() {
    private lateinit var sessionViewModel: SessionViewModel
    private lateinit var signInViewModel: SignInViewModel
    private lateinit var applicantAdmissionsViewModel: ApplicantAdmissionsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The selected product flavor is the only API environment this APK can reach.
        // QA uses an isolated database; Live connects to the verified I-LEARN school API.
        val apiBaseUrl = BuildConfig.API_BASE_URL
        val apiEnabled = apiBaseUrl.isNotBlank()
        val sessionTokenStore = KeystoreTokenStore(applicationContext)
        val offlineStore = EncryptedOfflineStore(applicationContext)
        val offlineSessionStore = OfflineSessionStore(offlineStore)
        val authRepository = if (apiEnabled) {
            AuthRepositoryImpl(
                api = ApiClientFactory.createAuthApi(apiBaseUrl),
                tokenStore = sessionTokenStore,
                offlineSessionStore = offlineSessionStore
            )
        } else {
            null
        }
        val admissionsRepository = if (apiEnabled) {
            ApplicantAdmissionsRepositoryImpl(
                api = ApiClientFactory.createAdmissionsApi(apiBaseUrl),
                credentialStore = ApplicantCredentialStore(applicationContext)
            )
        } else {
            null
        }

        val safeFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(SessionViewModel::class.java) ->
                        SessionViewModel(authRepository = authRepository) as T
                    modelClass.isAssignableFrom(SignInViewModel::class.java) ->
                        SignInViewModel(authRepository = authRepository, signInEnabled = authRepository != null) as T
                    modelClass.isAssignableFrom(ApplicantAdmissionsViewModel::class.java) ->
                        ApplicantAdmissionsViewModel(repository = admissionsRepository, editsStore = ApplicantDraftEditsStore(applicationContext)) as T
                    else -> throw IllegalArgumentException("Unknown ViewModel: " + modelClass.name)
                }
            }
        }
        sessionViewModel = ViewModelProvider(this, safeFactory)[SessionViewModel::class.java]
        signInViewModel = ViewModelProvider(this, safeFactory)[SignInViewModel::class.java]
        applicantAdmissionsViewModel = ViewModelProvider(this, safeFactory)[ApplicantAdmissionsViewModel::class.java]
        sessionViewModel.restoreSession()

        setContent {
            SfcConnectTheme {
                val sessionState by sessionViewModel.uiState.collectAsStateWithLifecycle()
                SessionRoot(
                    state = sessionState,
                    signInViewModel = signInViewModel,
                    applicantAdmissionsViewModel = applicantAdmissionsViewModel,
                    onRetry = sessionViewModel::retryRestore,
                    onSignOut = sessionViewModel::signOut,
                    onAuthenticated = sessionViewModel::acceptAuthenticatedUser,
                    apiBaseUrl = apiBaseUrl,
                    sessionTokenStore = sessionTokenStore
                )
            }
        }
    }
}

private fun buildRoleWorkspaceRepositories(
    baseUrl: String,
    tokenStore: KeystoreTokenStore,
    user: AuthenticatedUser
): RoleWorkspaceRepositories? {
    if (!canUseAuthenticatedWorkspaceApi(baseUrl, user.isOfflineSession)) return null
    return runCatching {
        RoleWorkspaceRepositories(
            communication = CommunicationRepositoryImpl(
                api = ApiClientFactory.createCommunicationApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId
            ),
            academic = AcademicRepositoryImpl(
                api = ApiClientFactory.createAcademicApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            student = StudentPortalRepositoryImpl(
                api = ApiClientFactory.createStudentPortalApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            parent = ParentPortalRepositoryImpl(
                api = ApiClientFactory.createParentPortalApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            elections = ElectionsRepositoryImpl(
                api = ApiClientFactory.createElectionsApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            electionAdmin = ElectionAdminRepositoryImpl(
                api = ApiClientFactory.createElectionAdminApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId
            ),
            admissionsAdmin = AdmissionAdminRepositoryImpl(
                api = ApiClientFactory.createAdmissionsAdminApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            tasks = TasksRepositoryImpl(
                api = ApiClientFactory.createTasksApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            attendance = AttendanceRepositoryImpl(
                api = ApiClientFactory.createAttendanceApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            staffAttendance = StaffAttendanceRepositoryImpl(
                api = ApiClientFactory.createAttendanceApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            grading = GradingRepositoryImpl(
                api = ApiClientFactory.createGradingApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            excuses = ExcusesRepositoryImpl(
                api = ApiClientFactory.createExcusesApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            media = MediaRepositoryImpl(
                api = ApiClientFactory.createMediaApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            finance = FinanceRepositoryImpl(
                api = ApiClientFactory.createFinanceApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            faith = FaithFormationRepositoryImpl(
                api = ApiClientFactory.createFaithApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            audit = AuditRepositoryImpl(
                api = ApiClientFactory.createAuditApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            ),
            network = NetworkRepositoryImpl(
                api = ApiClientFactory.createNetworkApi(baseUrl),
                tokenStore = tokenStore,
                role = user.role
            ),
            enrollment = EnrollmentRepositoryImpl(
                api = ApiClientFactory.createEnrollmentApi(baseUrl),
                tokenStore = tokenStore,
                campusId = user.campusId,
                role = user.role
            )
        )
    }.getOrNull()
}

@Composable
private fun SfcConnectTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = SfcBrown,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEDE3D6),
            onPrimaryContainer = Color(0xFF38241B),
            secondary = SfcGold,
            onSecondary = Color(0xFF2C1C14),
            secondaryContainer = Color(0xFFF1E5CF),
            onSecondaryContainer = Color(0xFF3F2A20),
            background = SfcIvory,
            onBackground = SfcBrown,
            surface = Color(0xFFFFFEFC),
            onSurface = SfcBrown,
            surfaceVariant = Color(0xFFF0EAE2),
            onSurfaceVariant = Color(0xFF69574B),
            outline = Color(0xFFD8CBBE),
            error = Color(0xFF9E3B32),
            onError = Color.White
        ),
        typography = Typography(
            displayLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                letterSpacing = (-0.7).sp
            ),
            headlineLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.35).sp
            ),
            headlineMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 30.sp
            ),
            titleLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 24.sp
            ),
            bodyLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 16.sp,
                lineHeight = 24.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.sp,
                lineHeight = 21.sp
            ),
            labelLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        ),
        content = content
    )
}

@Composable
private fun SessionRoot(
    state: SessionUiState,
    signInViewModel: SignInViewModel,
    apiBaseUrl: String,
    sessionTokenStore: KeystoreTokenStore,
    applicantAdmissionsViewModel: ApplicantAdmissionsViewModel,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
    onAuthenticated: (AuthenticatedUser) -> Unit
) {
    when (state) {
        SessionUiState.Loading, SessionUiState.SigningOut -> StatusScreen(
            title = if (state == SessionUiState.Loading) "Checking your session" else "Signing out",
            message = "Please wait…"
        )
        SessionUiState.SignedOut -> {
            val navController = rememberNavController()
            SignedOutNavHost(navController, signInViewModel, applicantAdmissionsViewModel, onAuthenticated)
        }
        is SessionUiState.SignedIn -> {
            val repositories = remember(state.user.userId, state.user.role, apiBaseUrl, state.user.isOfflineSession) {
                buildRoleWorkspaceRepositories(apiBaseUrl, sessionTokenStore, state.user)
            }
            RoleHomeScreen(
                user = state.user,
                onSignOut = onSignOut,
                repositories = repositories
            )
        }
        is SessionUiState.Unavailable -> StatusScreen(
            title = "Unable to verify session",
            message = state.message,
            actionLabel = "Try again",
            onAction = onRetry
        )
        is SessionUiState.SignOutFailed -> StatusScreen(
            title = "Sign-out needs attention",
            message = state.message,
            actionLabel = "Retry sign out",
            onAction = onSignOut
        )
    }
}

@Composable
private fun SignedOutNavHost(
    navController: NavHostController,
    signInViewModel: SignInViewModel,
    applicantAdmissionsViewModel: ApplicantAdmissionsViewModel,
    onAuthenticated: (AuthenticatedUser) -> Unit
) {
    NavHost(navController = navController, startDestination = AppRoute.Welcome) {
        composable(AppRoute.Welcome) {
            WelcomeScreen(
                onContinue = { navController.navigate(AppRoute.SignIn) },
                onAdmissions = { navController.navigate(AppRoute.Admissions) }
            )
        }
        composable(AppRoute.Admissions) {
            ApplicantAdmissionsScreen(
                viewModel = applicantAdmissionsViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(AppRoute.SignIn) {
            SignInFoundationScreen(
                viewModel = signInViewModel,
                onBack = { navController.popBackStack() },
                onAuthenticated = onAuthenticated
            )
        }
    }
}

@Composable
private fun StatusScreen(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(modifier = Modifier.fillMaxSize(), color = SfcIvory) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, color = SfcBrown, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(message, color = SfcBrownLight, fontSize = 14.sp, lineHeight = 21.sp)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SfcBrown),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun WelcomeScreen(onContinue: () -> Unit, onAdmissions: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = SfcIvory) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier.width(58.dp).height(5.dp)
                    .background(SfcGold, RoundedCornerShape(50))
            )
            Spacer(Modifier.height(28.dp))
            Icon(
                imageVector = Icons.Outlined.MenuBook,
                contentDescription = "Saint Francis College",
                tint = SfcGold,
                modifier = Modifier.width(70.dp).height(58.dp)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "SAINT FRANCIS COLLEGE",
                color = SfcBrownLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(12.dp))
            Text(APP_NAME, color = SfcBrown, fontSize = 38.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text("One community. Connected.", color = SfcBrownLight, fontSize = 18.sp)
            Spacer(Modifier.height(28.dp))
            Text(
                "Your school companion for learning, communication, and campus life.",
                color = SfcBrown,
                fontSize = 15.sp,
                lineHeight = 23.sp
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SfcBrown)
            ) {
                Text("Continue", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onAdmissions,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Admissions & application status", color = SfcBrown, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "For students, faculty, families, and school teams.",
                color = SfcBrownLight,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SignInFoundationScreen(
    viewModel: SignInViewModel,
    onBack: () -> Unit,
    onAuthenticated: (AuthenticatedUser) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(uiState.authenticatedUser) {
        viewModel.consumeAuthenticatedUser()?.let(onAuthenticated)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = SfcIvory) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Welcome to SFC Connect", color = SfcBrown, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(
                "Use your existing school account. Your access and dashboard will be determined by the I-LEARN account service.",
                color = SfcBrownLight,
                fontSize = 15.sp,
                lineHeight = 23.sp
            )
            Spacer(Modifier.height(26.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("School email") },
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = SfcBrownLight) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                enabled = !uiState.isSubmitting
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = SfcBrownLight) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                enabled = !uiState.isSubmitting
            )
            Spacer(Modifier.height(18.dp))
            Text(
                uiState.errorMessage ?: if (viewModel.isSignInConfigured) {
                    if (BuildConfig.FLAVOR == "live") {
                        "Connected to the live Saint Francis College I-LEARN service. Your school account and server-assigned permissions control what you can access."
                    } else {
                        "Connected to the isolated SFC Connect QA environment. Use a QA test account; actions here affect test records only."
                    }
                } else {
                    "Secure connection setup is in progress. Sign-in will remain disabled until an approved non-production API is connected and tested."
                },
                color = SfcBrownLight,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    viewModel.signIn(email, password.toCharArray())
                    password = ""
                },
                enabled = viewModel.isSignInConfigured && !uiState.isSubmitting && email.isNotBlank() && password.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SfcBrown,
                    disabledContainerColor = SfcBrownLight.copy(alpha = 0.35f),
                    disabledContentColor = SfcBrown
                )
            ) {
                Text(if (uiState.isSubmitting) "Signing in…" else "Sign in")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBack,
                enabled = !uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Back")
            }
        }
    }
}
