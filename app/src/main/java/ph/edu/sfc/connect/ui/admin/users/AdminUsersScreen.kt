package ph.edu.sfc.connect.ui.admin.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ph.edu.sfc.connect.domain.model.AdminCampus
import ph.edu.sfc.connect.domain.model.AdminUser

private val UsersBrown = Color(0xFF3F2A20)
private val UsersLight = Color(0xFF735541)
private val UsersGold = Color(0xFFB68D4E)
private val UsersIvory = Color(0xFFF8F5EF)
private val UsersMuted = Color(0xFF8A776B)
private val UsersDanger = Color(0xFF9A332B)

@Composable
fun AdminUsersScreen(
    viewModel: AdminUsersViewModel,
    actorRole: String,
    currentUserId: String,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<AdminUser?>(null) }
    var resetTarget by remember { mutableStateOf<AdminUser?>(null) }

    DisposableEffect(viewModel) {
        viewModel.refresh()
        onDispose { viewModel.clearSensitiveState() }
    }

    Surface(Modifier.fillMaxSize(), color = UsersIvory) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item {
                OutlinedButton(onClick = onBack) { Text("Back", color = UsersBrown) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SCHOOL ADMINISTRATION", color = UsersMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Text("User accounts", color = UsersBrown, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        when (actorRole) {
                            "SUPER_ADMIN" -> "Network-wide account directory and access control."
                            "HR_OFFICER" -> "Read the account directory and issue permitted password resets."
                            else -> "Manage accounts assigned to your campus."
                        },
                        color = UsersLight,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::updateQuery,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search name or email") },
                            singleLine = true
                        )
                        AdminPicker(
                            label = "Role filter",
                            value = state.roleFilter.ifBlank { "All roles" },
                            options = listOf("" to "All roles") + ALL_ROLES.map { it to it.replace('_', ' ') },
                            onSelected = viewModel::updateRoleFilter
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = state.activeFilter == "ALL",
                                onClick = { viewModel.updateActiveFilter("ALL") },
                                label = { Text("All") }
                            )
                            FilterChip(
                                selected = state.activeFilter == "ACTIVE",
                                onClick = { viewModel.updateActiveFilter("ACTIVE") },
                                label = { Text("Active") }
                            )
                            FilterChip(
                                selected = state.activeFilter == "INACTIVE",
                                onClick = { viewModel.updateActiveFilter("INACTIVE") },
                                label = { Text("Inactive") }
                            )
                            Spacer(Modifier.weight(1f))
                            Button(onClick = viewModel::search, enabled = !state.isLoading) {
                                Text("Search")
                            }
                        }
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Directory", color = UsersBrown, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${state.users.size} account(s) in this result", color = UsersMuted, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        TextButton(onClick = viewModel::refresh, enabled = !state.isLoading) {
                            Text("Refresh", color = UsersBrown)
                        }
                        if (viewModel.canCreateOrUpdate) {
                            Button(
                                onClick = { showCreate = true },
                                enabled = state.isConfigured && !state.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = UsersBrown)
                            ) { Text("Add user") }
                        }
                    }
                }
            }
            state.errorMessage?.let { message ->
                item {
                    Surface(
                        Modifier.fillMaxWidth(),
                        color = Color(0xFFFFEEE9),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                    ) {
                        Text(message, Modifier.padding(12.dp), color = UsersDanger, fontSize = 12.sp)
                    }
                }
            }
            state.actionMessage?.let { message ->
                item {
                    Surface(
                        Modifier.fillMaxWidth(),
                        color = Color(0xFFE9F1E8),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                    ) {
                        Text(message, Modifier.padding(12.dp), color = Color(0xFF315B39), fontSize = 12.sp)
                    }
                }
            }
            if (state.isLoading && state.users.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = UsersGold)
                    }
                }
            } else if (state.users.isEmpty()) {
                item {
                    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("No accounts found", color = UsersBrown, fontWeight = FontWeight.Bold)
                            Text("Try a different search or filter. The directory does not create sample accounts.", color = UsersMuted, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(state.users, key = { it.id }) { user ->
                    AdminUserCard(
                        user = user,
                        isCurrentUser = user.id == currentUserId,
                        canEdit = viewModel.canCreateOrUpdate && user.id != currentUserId,
                        canReset = viewModel.canResetPasswords && user.id != currentUserId &&
                            (actorRole == "SUPER_ADMIN" || user.role !in NETWORK_ROLES),
                        isResetting = state.busyUserId == user.id,
                        onEdit = { editingUser = user },
                        onReset = { resetTarget = user }
                    )
                }
            }
            if (state.hasMore || state.isLoadingMore) {
                item {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OutlinedButton(
                            onClick = viewModel::loadNextPage,
                            enabled = !state.isLoadingMore
                        ) {
                            if (state.isLoadingMore) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = UsersGold
                                )
                                Text(" Loading accounts…", color = UsersBrown)
                            } else {
                                Text("Load next 300 accounts", color = UsersBrown)
                            }
                        }
                        Text(
                            "More records are requested from the server in bounded pages. If the API is older, the app detects a repeated page instead of duplicating users.",
                            color = UsersMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }
            item {
                Text(
                    "Account changes are audited by the school service. Campus boundaries, allowed roles, self-protection and password rules are enforced again by the API.",
                    color = UsersMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }

    if (showCreate) {
        AdminCreateUserDialog(
            actorRole = actorRole,
            assignableRoles = viewModel.assignableRoles,
            campuses = state.campuses,
            isSaving = state.isSaving,
            errorMessage = state.errorMessage,
            onDismiss = { if (!state.isSaving) { showCreate = false } },
            onCreate = { email, name, role, campus ->
                viewModel.createUser(email, name, role, campus)
                showCreate = false
            }
        )
    }

    editingUser?.let { selected ->
        AdminEditUserDialog(
            user = selected,
            actorRole = actorRole,
            assignableRoles = viewModel.assignableRoles,
            campuses = state.campuses,
            isSaving = state.isSaving,
            errorMessage = state.errorMessage,
            onDismiss = { if (!state.isSaving) editingUser = null },
            onSave = { name, role, campus, active ->
                viewModel.updateUser(selected, name, role, campus, active)
                editingUser = null
            }
        )
    }

    resetTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (state.busyUserId == null) resetTarget = null },
            title = { Text("Generate a new password?", color = UsersBrown, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This will replace the current password for ${target.email}. The old password stops working. The new generated password is shown once; copy it and deliver it through your school's approved secure process.",
                    color = UsersMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetPassword(target)
                        resetTarget = null
                    },
                    enabled = state.busyUserId == null
                ) { Text(if (state.busyUserId == target.id) "Resetting…" else "Generate password", color = UsersDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { resetTarget = null }, enabled = state.busyUserId == null) {
                    Text("Cancel", color = UsersBrown)
                }
            },
            containerColor = Color.White
        )
    }

    state.oneTimeSecret?.let { secret ->
        OneTimePasswordDialog(secret = secret, onDismiss = viewModel::clearOneTimeSecret)
    }
}

@Composable
private fun AdminUserCard(
    user: AdminUser,
    isCurrentUser: Boolean,
    canEdit: Boolean,
    canReset: Boolean,
    isResetting: Boolean,
    onEdit: () -> Unit,
    onReset: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(user.name, color = UsersBrown, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(user.email, color = UsersLight, fontSize = 12.sp)
                }
                Surface(
                    color = if (user.active) Color(0xFFE9F1E8) else Color(0xFFF4E8E5),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
                ) {
                    Text(
                        if (user.active) "ACTIVE" else "INACTIVE",
                        Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        color = if (user.active) Color(0xFF315B39) else UsersDanger,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
            }
            Text(user.role.replace('_', ' '), color = UsersBrown, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            Text(user.campusName ?: if (user.campusId == null) "Network account" else "Campus account", color = UsersMuted, fontSize = 11.sp)
            if (isCurrentUser) {
                Text("This is your signed-in account. Self-role changes and self-deactivation are disabled.", color = UsersMuted, fontSize = 11.sp)
            }
            if (canEdit || canReset) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canEdit) OutlinedButton(onClick = onEdit) { Text("Edit access", color = UsersBrown) }
                    if (canReset) TextButton(onClick = onReset, enabled = !isResetting) {
                        Text(if (isResetting) "Resetting…" else "Reset password", color = UsersDanger)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCreateUserDialog(
    actorRole: String,
    assignableRoles: List<String>,
    campuses: List<AdminCampus>,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String?) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(if ("STUDENT" in assignableRoles) "STUDENT" else assignableRoles.firstOrNull() ?: "STUDENT") }
    var campusId by remember { mutableStateOf("") }
    val networkRole = role in NETWORK_ROLES
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create school account", color = UsersBrown, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "The school service generates a strong password and returns it once. It will not be recoverable from this screen later.",
                    color = UsersMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                OutlinedTextField(email, { email = it.take(254) }, Modifier.fillMaxWidth(), label = { Text("Email address") }, singleLine = true, enabled = !isSaving)
                OutlinedTextField(name, { name = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true, enabled = !isSaving)
                AdminPicker("Account role", role, assignableRoles.map { it to it.replace('_', ' ') }, { role = it }, !isSaving)
                if (actorRole == "SUPER_ADMIN" && !networkRole) {
                    AdminPicker(
                        "Campus",
                        campuses.firstOrNull { it.id == campusId }?.name ?: "Select campus",
                        campuses.map { it.id to it.name },
                        { campusId = it },
                        !isSaving
                    )
                }
                if (actorRole == "CAMPUS_ADMIN") {
                    Text("This account will be assigned to your campus. The API ignores any attempt to move it elsewhere.", color = UsersMuted, fontSize = 11.sp)
                }
                if (networkRole) {
                    Text("Network-level accounts are not tied to one campus.", color = UsersMuted, fontSize = 11.sp)
                }
                errorMessage?.let { Text(it, color = UsersDanger, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(email, name, role, campusId.takeIf(String::isNotBlank)) },
                enabled = !isSaving && email.isNotBlank() && name.isNotBlank() &&
                    (actorRole != "SUPER_ADMIN" || networkRole || campusId.isNotBlank())
            ) { Text(if (isSaving) "Creating…" else "Create account", color = UsersBrown, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel", color = UsersMuted) } },
        containerColor = Color.White
    )
}

@Composable
private fun AdminEditUserDialog(
    user: AdminUser,
    actorRole: String,
    assignableRoles: List<String>,
    campuses: List<AdminCampus>,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, Boolean) -> Unit
) {
    var name by remember(user.id) { mutableStateOf(user.name) }
    var role by remember(user.id) { mutableStateOf(user.role) }
    var campusId by remember(user.id) { mutableStateOf(user.campusId.orEmpty()) }
    var active by remember(user.id) { mutableStateOf(user.active) }
    var confirmDeactivation by remember(user.id) { mutableStateOf(false) }
    val networkRole = role in NETWORK_ROLES
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit account access", color = UsersBrown, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(user.email, color = UsersMuted, fontSize = 12.sp)
                OutlinedTextField(name, { name = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true, enabled = !isSaving)
                AdminPicker("Role", role, assignableRoles.map { it to it.replace('_', ' ') }, { role = it }, !isSaving)
                if (actorRole == "SUPER_ADMIN" && !networkRole) {
                    AdminPicker(
                        "Campus",
                        campuses.firstOrNull { it.id == campusId }?.name ?: "Select campus",
                        campuses.map { it.id to it.name },
                        { campusId = it },
                        !isSaving
                    )
                }
                if (networkRole) Text("Network role: the API clears its campus binding.", color = UsersMuted, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Account active", color = UsersBrown, fontWeight = FontWeight.SemiBold)
                        Text("Deactivation revokes existing sessions.", color = UsersMuted, fontSize = 11.sp)
                    }
                    Switch(checked = active, onCheckedChange = { active = it }, enabled = !isSaving)
                }
                errorMessage?.let { Text(it, color = UsersDanger, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (user.active && !active) confirmDeactivation = true
                    else onSave(name, role, campusId.takeIf(String::isNotBlank), active)
                },
                enabled = !isSaving && name.isNotBlank() &&
                    (actorRole != "SUPER_ADMIN" || networkRole || campusId.isNotBlank())
            ) {
                Text(
                    when {
                        isSaving -> "Saving…"
                        user.active && !active -> "Continue to deactivate"
                        else -> "Save changes"
                    },
                    color = if (user.active && !active) UsersDanger else UsersBrown,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel", color = UsersMuted) } },
        containerColor = Color.White
    )
    if (confirmDeactivation) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) confirmDeactivation = false },
            title = { Text("Deactivate this account?", color = UsersDanger, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This blocks future sign-ins and revokes existing sessions. The account and its school records are retained; no data is deleted.",
                    color = UsersMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeactivation = false
                        onSave(name, role, campusId.takeIf(String::isNotBlank), false)
                    },
                    enabled = !isSaving
                ) { Text("Deactivate account", color = UsersDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeactivation = false }, enabled = !isSaving) {
                    Text("Keep active", color = UsersBrown)
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
private fun OneTimePasswordDialog(
    secret: AdminOneTimeSecret,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(secret.heading, color = UsersBrown, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Account: ${secret.accountLabel}", color = UsersMuted, fontSize = 12.sp)
                Text("Copy this password now. It is shown only once in this app session.", color = UsersDanger, fontSize = 12.sp)
                Surface(
                    Modifier.fillMaxWidth(),
                    color = UsersIvory,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                ) {
                    SelectionContainer {
                        Text(
                            secret.value,
                            Modifier.padding(14.dp),
                            color = UsersBrown,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                }
                Text("Deliver it using the school's approved secure channel. Do not send it in a public group or ordinary announcement.", color = UsersMuted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                clipboard.setText(AnnotatedString(secret.value))
                onDismiss()
            }) { Text("Copy & close", color = UsersBrown, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = UsersMuted) } },
        containerColor = Color.White
    )
}

@Composable
private fun AdminPicker(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelected: (String) -> Unit,
    enabled: Boolean = true
) {
    var expanded by remember(label, value) { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$label: $value", color = UsersBrown, fontSize = 12.sp)
                Text("⌄", color = UsersGold)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (key, title) ->
                DropdownMenuItem(
                    text = { Text(title, color = UsersBrown) },
                    onClick = {
                        onSelected(key)
                        expanded = false
                    }
                )
            }
        }
    }
}

private val ALL_ROLES = listOf(
    "SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL",
    "DEAN", "FACULTY", "STUDENT", "PARENT", "ACCOUNTING", "FFC"
)
private val NETWORK_ROLES = setOf("SUPER_ADMIN", "HR_OFFICER")
