package ph.edu.sfc.connect.ui.communication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
                    enabled = !state.isLoading && !state.isLoadingMoreNotifications && state.isConfigured,
                    colors = ButtonDefaults.buttonColors(containerColor = Brown)
                ) { Text("Refresh") }
                OutlinedButton(
                    onClick = viewModel::markAllRead,
                    enabled = state.isConfigured && !state.isLoadingMoreNotifications && state.unreadCount > 0
                ) { Text("Mark all read", color = Brown) }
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
                    NotificationCard(notification, enabled = state.isConfigured && !state.isLoadingMoreNotifications, onMarkRead = { viewModel.markRead(notification.id) })
                }
                if (state.notificationTotal > 0) {
                    item {
                        Text(
                            "Showing ${state.notifications.size} of ${state.notificationTotal} notifications",
                            color = BrownLight,
                            fontSize = 11.sp
                        )
                    }
                }
                if (state.hasMoreNotifications) {
                    item {
                        OutlinedButton(
                            onClick = viewModel::loadMoreNotifications,
                            enabled = !state.isLoading && !state.isLoadingMoreNotifications,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (state.isLoadingMoreNotifications) "Loading more…" else "Load more notifications",
                                color = Brown
                            )
                        }
                    }
                }
            }
        }
    }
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
