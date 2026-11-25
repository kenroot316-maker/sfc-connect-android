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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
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
import ph.edu.sfc.connect.ui.home.RoleWorkspaceRepositories
import ph.edu.sfc.connect.ui.admissions.ApplicantAdmissionsScreen
import ph.edu.sfc.connect.ui.home.RoleHomeScreen
import ph.edu.sfc.connect.ui.session.SessionUiState
import ph.edu.sfc.connect.ui.session.SessionViewModel

const val APP_NAME = "SFC Connect"

private val SfcBrown = Color(0xFF4A3024)
private val SfcBrownLight = Color(0xFF6B4938)
private val SfcIvory = Color(0xFFF7F2E9)
private val SfcGold = Color(0xFFC6A15B)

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
        // The debug APK is pinned to the separate SFC Connect QA API.
        // Release builds deliberately receive an empty API URL and stay disconnected.
        val qaApiBaseUrl = BuildConfig.API_BASE_URL
        val qaApiEnabled = BuildConfig.DEBUG && qaApiBaseUrl.isNotBlank()
        val sessionTokenStore = KeystoreTokenStore(applicationContext)
        val offlineStore = EncryptedOfflineStore(applicationContext)
        val offlineSessionStore = OfflineSessionStore(offlineStore)
        val authRepository = if (qaApiEnabled) {
            AuthRepositoryImpl(
                api = ApiClientFactory.createAuthApi(qaApiBaseUrl),
                tokenStore = sessionTokenStore,
                offlineSessionStore = offlineSessionStore
            )
        } else {
            null
        }
        val admissionsRepository = if (qaApiEnabled) {
            ApplicantAdmissionsRepositoryImpl(
                api = ApiClientFactory.createAdmissionsApi(qaApiBaseUrl),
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
                    apiBaseUrl = qaApiBaseUrl,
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
    if (baseUrl.isBlank() || user.isOfflineSession) return null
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
            )
        )
    }.getOrNull()
}

@Composable
private fun SfcConnectTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = SfcBrown,
            onPrimary = SfcIvory,
            secondary = SfcGold,
            onSecondary = SfcBrown,
            background = SfcIvory,
            onBackground = SfcBrown,
            surface = Color.White,
            onSurface = SfcBrown,
            primaryContainer = SfcBrownLight,
            onPrimaryContainer = Color.White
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
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                enabled = !uiState.isSubmitting
            )
            Spacer(Modifier.height(18.dp))
            Text(
                uiState.errorMessage ?: if (viewModel.isSignInConfigured) {
                    "Connected to the isolated SFC Connect QA environment. Use a QA test account; actions here affect test records only."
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
