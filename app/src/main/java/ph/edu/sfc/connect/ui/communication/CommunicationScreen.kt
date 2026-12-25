package ph.edu.sfc.connect.ui.communication

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date
import ph.edu.sfc.connect.domain.model.Announcement
import ph.edu.sfc.connect.domain.model.NotificationItem

private val Brown = Color(0xFF3F2A20)
private val BrownLight = Color(0xFF735541)
private val Ivory = Color(0xFFF8F5EF)
private val Gold = Color(0xFFB68D4E)

@Composable
fun CommunicationScreen(
    viewModel: CommunicationViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAnnouncementComposer by remember { mutableStateOf(false) }
    var showSuspensionComposer by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.refresh() }

    Surface(Modifier.fillMaxSize(), color = Ivory) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("COMMUNITY", color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                    Text("Updates & inbox", color = Brown, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("${state.unreadCount} unread notifications", color = BrownLight, fontSize = 13.sp)
                }
                OutlinedButton(onClick = onBack) { Text("Back", color = Brown) }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = viewModel::refresh,
                    enabled = !state.isLoading && state.isConfigured,
                    colors = ButtonDefaults.buttonColors(containerColor = Brown)
                ) { Text("Refresh") }
                OutlinedButton(
                    onClick = viewModel::markAllRead,
                    enabled = state.isConfigured && state.unreadCount > 0
                ) { Text("Mark all read", color = Brown) }
            }
            if (state.canPublishAnnouncement || state.canBroadcastSuspension) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.canPublishAnnouncement) {
                        Button(
                            onClick = {
                                viewModel.dismissPublicationFeedback()
                                showAnnouncementComposer = true
                            },
                            enabled = state.isConfigured && !state.isPublishingAnnouncement && !state.isPublishingSuspension,
                            colors = ButtonDefaults.buttonColors(containerColor = Brown),
                            modifier = Modifier.weight(1f)
                        ) { Text("New announcement") }
                    }
                    if (state.canBroadcastSuspension) {
                        OutlinedButton(
                            onClick = {
                                viewModel.dismissPublicationFeedback()
                                showSuspensionComposer = true
                            },
                            enabled = state.isConfigured && !state.isPublishingAnnouncement && !state.isPublishingSuspension,
                            modifier = Modifier.weight(1f)
                        ) { Text("Class suspension", color = Brown) }
                    }
                }
            }
            state.publicationSuccessMessage?.takeIf {
                !showAnnouncementComposer && !showSuspensionComposer
            }?.let {
                Surface(Modifier.fillMaxWidth(), color = Color(0xFFE8F1E8), shape = RoundedCornerShape(12.dp)) {
                    Text(it, Modifier.padding(12.dp), color = Color(0xFF315B39), fontSize = 12.sp)
                }
            }
            if (state.isCached) {
                val savedAt = state.lastSyncedAtMillis?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                } ?: "an earlier session"
                Surface(
                    Modifier.fillMaxWidth(),
                    color = Color(0xFFEFE8D9),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("OFFLINE COPY • SAVED ON THIS DEVICE", color = Brown, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Last synced $savedAt. Reconnect to refresh your inbox.", color = BrownLight, fontSize = 12.sp)
                    }
                }
            }
            if (state.isLoading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(color = Gold)
            }
            state.errorMessage?.let {
                Spacer(Modifier.height(12.dp))
                Surface(color = Color(0xFFFFF4E2), shape = RoundedCornerShape(12.dp)) {
                    Text(it, Modifier.padding(12.dp), color = Brown, fontSize = 13.sp)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("ANNOUNCEMENTS", color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                }
                if (state.announcements.isEmpty()) {
                    item { EmptyCard(if (state.isConfigured) "No announcements are available." else "Announcements will appear here when the approved school API is connected.") }
                }
                items(state.announcements, key = { it.id }) { notice -> AnnouncementCard(notice) }
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("NOTIFICATIONS", color = BrownLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                }
                if (state.notifications.isEmpty()) {
                    item { EmptyCard(if (state.isConfigured) "Your inbox is clear." else "Your personal school inbox will appear here after secure API setup.") }
                }
                items(state.notifications, key = { it.id }) { notification ->
                    NotificationCard(notification, enabled = state.isConfigured, onMarkRead = { viewModel.markRead(notification.id) })
                }
            }
        }
    }

    if (showAnnouncementComposer) {
        AnnouncementComposerDialog(
            isPublishing = state.isPublishingAnnouncement,
            errorMessage = state.publicationErrorMessage,
            successMessage = state.publicationSuccessMessage,
            onDismiss = {
                if (!state.isPublishingAnnouncement) {
                    showAnnouncementComposer = false
                    viewModel.dismissPublicationFeedback()
                }
            },
            onPublish = { title, body, audiences, pinned ->
                viewModel.publishAnnouncement(title, body, audiences, pinned)
            },
            onDone = {
                showAnnouncementComposer = false
                viewModel.dismissPublicationFeedback()
            }
        )
    }

    if (showSuspensionComposer) {
        SuspensionComposerDialog(
            isPublishing = state.isPublishingSuspension,
            errorMessage = state.publicationErrorMessage,
            successMessage = state.publicationSuccessMessage,
            onDismiss = {
                if (!state.isPublishingSuspension) {
                    showSuspensionComposer = false
                    viewModel.dismissPublicationFeedback()
                }
            },
            onPublish = { date, reason, levels ->
                viewModel.publishSuspension(date, reason, levels)
            },
            onDone = {
                showSuspensionComposer = false
                viewModel.dismissPublicationFeedback()
            }
        )
    }
}

@Composable
private fun AnnouncementComposerDialog(
    isPublishing: Boolean,
    errorMessage: String?,
    successMessage: String?,
    onDismiss: () -> Unit,
    onPublish: (String, String, List<String>, Boolean) -> Unit,
    onDone: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(false) }
    val audiences = remember { mutableStateListOf("ALL") }
    val roles = listOf(
        "STUDENT", "PARENT", "FACULTY", "REGISTRAR", "PRINCIPAL",
        "DEAN", "ACCOUNTING", "FFC", "HR_OFFICER", "CAMPUS_ADMIN", "SUPER_ADMIN"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish school announcement", color = Brown, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "Campus administrators publish to their own campus. Super administrators publish network-wide from this form. The school service applies audience permissions.",
                    color = BrownLight,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(200) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Title (up to 200 characters)") },
                    singleLine = true,
                    enabled = !isPublishing && successMessage == null
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(4000) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Announcement") },
                    minLines = 4,
                    maxLines = 7,
                    enabled = !isPublishing && successMessage == null
                )
                Text("Audience", color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(
                        checked = "ALL" in audiences,
                        onCheckedChange = { checked ->
                            audiences.clear()
                            if (checked) audiences.add("ALL")
                        },
                        enabled = !isPublishing && successMessage == null
                    )
                    Text("Everyone at the selected school scope", color = BrownLight, fontSize = 12.sp)
                }
                roles.forEach { role ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(
                            checked = role in audiences,
                            onCheckedChange = { checked ->
                                audiences.remove("ALL")
                                if (checked) {
                                    audiences.add(role)
                                } else {
                                    audiences.remove(role)
                                }
                                if (audiences.isEmpty()) audiences.add("ALL")
                            },
                            enabled = !isPublishing && successMessage == null
                        )
                        Text(role.replace('_', ' '), color = BrownLight, fontSize = 12.sp)
                    }
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Switch(
                        checked = pinned,
                        onCheckedChange = { pinned = it },
                        enabled = !isPublishing && successMessage == null
                    )
                    Column {
                        Text("Pin this announcement", color = Brown, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text("Pinned notices appear before regular announcements.", color = BrownLight, fontSize = 11.sp)
                    }
                }
                if (errorMessage != null) {
                    Surface(color = Color(0xFFFFF0EA), shape = RoundedCornerShape(10.dp)) {
                        Text(errorMessage, Modifier.padding(10.dp), color = Color(0xFF8E3B2F), fontSize = 12.sp)
                    }
                }
                if (successMessage != null) {
                    Surface(color = Color(0xFFE8F1E8), shape = RoundedCornerShape(10.dp)) {
                        Text(successMessage, Modifier.padding(10.dp), color = Color(0xFF315B39), fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (successMessage != null) {
                TextButton(onClick = onDone) { Text("Done", color = Brown, fontWeight = FontWeight.Bold) }
            } else {
                TextButton(
                    onClick = { onPublish(title, body, audiences.toList(), pinned) },
                    enabled = !isPublishing && title.isNotBlank() && body.isNotBlank()
                ) { Text(if (isPublishing) "Publishing…" else "Publish", color = Brown, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            if (successMessage == null) TextButton(onClick = onDismiss, enabled = !isPublishing) {
                Text("Cancel", color = BrownLight)
            }
        },
        containerColor = Color.White
    )
}

@Composable
private fun SuspensionComposerDialog(
    isPublishing: Boolean,
    errorMessage: String?,
    successMessage: String?,
    onDismiss: () -> Unit,
    onPublish: (String, String, List<String>) -> Unit,
    onDone: () -> Unit
) {
    var date by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var levels by remember { mutableStateOf("JHS, SHS, COLLEGE") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Broadcast class suspension", color = Brown, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "This creates a pinned, all-audience school notice. Campus roles are restricted to their own campus. A super administrator publishes network-wide from this form.",
                    color = BrownLight,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it.take(10) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Suspended date (YYYY-MM-DD)") },
                    singleLine = true,
                    enabled = !isPublishing && successMessage == null
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(2000) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Reason / details") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isPublishing && successMessage == null
                )
                OutlinedTextField(
                    value = levels,
                    onValueChange = { levels = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Academic levels (comma-separated)") },
                    singleLine = true,
                    enabled = !isPublishing && successMessage == null
                )
                if (errorMessage != null) {
                    Surface(color = Color(0xFFFFF0EA), shape = RoundedCornerShape(10.dp)) {
                        Text(errorMessage, Modifier.padding(10.dp), color = Color(0xFF8E3B2F), fontSize = 12.sp)
                    }
                }
                if (successMessage != null) {
                    Surface(color = Color(0xFFE8F1E8), shape = RoundedCornerShape(10.dp)) {
                        Text(successMessage, Modifier.padding(10.dp), color = Color(0xFF315B39), fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (successMessage != null) {
                TextButton(onClick = onDone) { Text("Done", color = Brown, fontWeight = FontWeight.Bold) }
            } else {
                TextButton(
                    onClick = {
                        onPublish(date, reason, levels.split(',').map(String::trim).filter(String::isNotEmpty))
                    },
                    enabled = !isPublishing && date.isNotBlank() && reason.isNotBlank()
                ) { Text(if (isPublishing) "Publishing…" else "Publish suspension", color = Brown, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            if (successMessage == null) TextButton(onClick = onDismiss, enabled = !isPublishing) {
                Text("Cancel", color = BrownLight)
            }
        },
        containerColor = Color.White
    )
}

@Composable
private fun AnnouncementCard(item: Announcement) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(15.dp), shadowElevation = 1.dp) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.pinned) Text("PINNED", color = Brown, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(item.scope.uppercase(), color = BrownLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(item.title, color = Brown, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(item.body, color = BrownLight, fontSize = 13.sp, lineHeight = 19.sp)
            Text("Posted by ${item.authorName} • ${item.publishedAt}", color = BrownLight, fontSize = 10.sp)
            Spacer(Modifier.height(2.dp))
            Spacer(Modifier.fillMaxWidth().height(2.dp).background(Gold))
        }
    }
}

@Composable
private fun NotificationCard(item: NotificationItem, enabled: Boolean, onMarkRead: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = if (item.isRead) Color.White else Color(0xFFFFF9ED), shape = RoundedCornerShape(15.dp), shadowElevation = 1.dp) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (item.isRead) item.type else "NEW • ${item.type}", color = BrownLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(item.title, color = Brown, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            item.body?.takeIf { it.isNotBlank() }?.let { Text(it, color = BrownLight, fontSize = 13.sp, lineHeight = 19.sp) }
            Text(item.createdAt, color = BrownLight, fontSize = 10.sp)
            if (!item.isRead) {
                OutlinedButton(onClick = onMarkRead, enabled = enabled) { Text("Mark as read", color = Brown) }
            }
        }
    }
}

@Composable
private fun EmptyCard(message: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(14.dp)) {
        Text(message, Modifier.padding(16.dp), color = BrownLight, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
