package com.zaika.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zaika.app.data.NotificationDto
import com.zaika.app.data.timeAgo
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.EmptyState
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.ScreenHeader
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing

@Composable
fun NotificationsScreen(
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current

    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Notifications",
            subtitle = if (state.unreadCount > 0) {
                "${state.unreadCount} unread"
            } else {
                "Order updates land here"
            },
            onBack = onBack,
            action = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.unreadCount > 0) {
                        TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                            Text("Mark all read")
                        }
                    }
                    Box(
                        Modifier
                            .size(ZaikaSpacing.minTouchTarget)
                            .clip(CircleShape)
                            .clickable { viewModel.loadNotifications() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Refresh, contentDescription = "Refresh notifications",
                            tint = tokens.textPrimary
                        )
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                bottom = 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "This inbox is live. Push notifications are awaiting " +
                        "credentials (FCM), so check here for order updates for now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            when {
                state.notificationsLoading && state.notifications.isEmpty() ->
                    item { LoadingState("Loading notifications…") }
                state.notificationsError != null && state.notifications.isEmpty() ->
                    item {
                        ErrorState(
                            state.notificationsError,
                            onRetry = { viewModel.loadNotifications() }
                        )
                    }
                state.notifications.isEmpty() ->
                    item {
                        EmptyState(
                            "Nothing here yet",
                            "Order confirmations and delivery updates will appear here."
                        )
                    }
                else -> {
                    state.notifications.forEach { notification ->
                        item(key = "notif-" + notification.id) {
                            NotificationCard(
                                notification = notification,
                                onClick = {
                                    if (!notification.isRead) {
                                        viewModel.markNotificationRead(notification.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(notification: NotificationDto, onClick: () -> Unit) {
    val tokens = LocalZaikaTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(if (notification.isRead) tokens.card else tokens.surfaceVariant)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(tokens.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Notifications, contentDescription = null,
                tint = tokens.primary, modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                notification.title.ifBlank { "Zaika update" },
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary,
                fontWeight = if (notification.isRead) FontWeight.SemiBold else FontWeight.ExtraBold
            )
            if (notification.body.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    notification.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
            val ago = timeAgo(notification.createdAt)
            if (ago.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    ago,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }
        if (!notification.isRead) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(tokens.accent)
            )
        }
    }
}
