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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaika.app.data.OrderStatus
import com.zaika.app.data.OrderSummary
import com.zaika.app.data.formatOrderTime
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.EmptyState
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.SectionTitle
import com.zaika.app.ui.components.StatusChip
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.delay

@Composable
fun OrdersScreen(
    state: UiState,
    viewModel: AppViewModel,
    onLoginClick: () -> Unit,
    onBrowse: () -> Unit,
    onOrderClick: (String) -> Unit,
    onViewCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current

    // Refresh on enter, then poll active orders every 10s while visible.
    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) {
            viewModel.loadOrders()
            while (true) {
                delay(10_000)
                viewModel.loadOrders(silent = true)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(ZaikaSpacing.md))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(end = ZaikaSpacing.screenPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) { SectionTitle("Your orders") }
                if (state.isLoggedIn) {
                    Box(
                        Modifier
                            .size(ZaikaSpacing.minTouchTarget)
                            .clip(CircleShape)
                            .clickable { viewModel.loadOrders() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Refresh, contentDescription = "Refresh orders",
                            tint = tokens.textPrimary
                        )
                    }
                }
            }
        }

        if (!state.isLoggedIn) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZaikaSpacing.screenPadding)
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.card)
                        .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Login to see your orders",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Live tracking, order history and reorder live here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = onLoginClick) { Text("Login with OTP") }
                }
            }
            return@LazyColumn
        }

        when {
            state.ordersLoading && state.activeOrders.isEmpty() && state.pastOrders.isEmpty() ->
                item { LoadingState("Fetching your orders…") }
            state.ordersError != null && state.activeOrders.isEmpty() && state.pastOrders.isEmpty() ->
                item {
                    ErrorState(state.ordersError, onRetry = { viewModel.loadOrders() })
                }
            else -> {
                if (state.activeOrders.isNotEmpty()) {
                    item {
                        Text(
                            "Active",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = ZaikaSpacing.screenPadding)
                        )
                    }
                    state.activeOrders.forEach { order ->
                        item(key = "active-" + order.id) {
                            OrderCard(
                                order = order,
                                isActive = true,
                                busy = state.orderActionBusy,
                                onClick = { onOrderClick(order.id) },
                                onTrack = { onOrderClick(order.id) },
                                onReorder = null,
                                onRate = null
                            )
                        }
                    }
                }
                if (state.pastOrders.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Past orders",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = ZaikaSpacing.screenPadding)
                        )
                    }
                    state.pastOrders.forEach { order ->
                        item(key = "past-" + order.id) {
                            OrderCard(
                                order = order,
                                isActive = false,
                                busy = state.orderActionBusy,
                                onClick = { onOrderClick(order.id) },
                                onTrack = null,
                                onReorder = {
                                    viewModel.reorder(order.id) { added ->
                                        if (added) onViewCart()
                                    }
                                },
                                onRate = if (OrderStatus.isDelivered(order.status)) {
                                    { onOrderClick(order.id) }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
                if (state.activeOrders.isEmpty() && state.pastOrders.isEmpty()) {
                    item {
                        EmptyState(
                            "No orders yet",
                            "When you order, live tracking and history will show up here."
                        )
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Button(onClick = onBrowse) { Text("Browse restaurants") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: OrderSummary,
    isActive: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    onTrack: (() -> Unit)?,
    onReorder: (() -> Unit)?,
    onRate: (() -> Unit)?
) {
    val tokens = LocalZaikaTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = order.restaurant.imageUrl,
                contentDescription = order.restaurant.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.surfaceVariant)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    order.restaurant.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOfNotNull(
                        order.orderNumber.takeIf { it.isNotBlank() }?.let { "#$it" },
                        formatOrderTime(order.placedAt).takeIf { it.isNotBlank() },
                        order.restaurant.area.takeIf { it.isNotBlank() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            StatusChip(order.status)
        }
        if (order.itemsSummary.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                order.itemsSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatPaise(order.grandTotalPaise),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            if (order.paymentMethod.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    order.paymentMethod,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
            }
            Spacer(Modifier.weight(1f))
            if (isActive && order.etaMinutes != null && order.etaMinutes > 0) {
                Icon(
                    Icons.Filled.Schedule, contentDescription = null,
                    tint = tokens.accent, modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "~${order.etaMinutes} min",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (onTrack != null || onReorder != null || onRate != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onTrack != null) {
                    Button(onClick = onTrack, modifier = Modifier.weight(1f)) {
                        Text("Track order")
                    }
                }
                if (onReorder != null) {
                    OutlinedButton(
                        onClick = onReorder,
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Reorder") }
                }
                if (onRate != null) {
                    OutlinedButton(onClick = onRate, modifier = Modifier.weight(1f)) {
                        Text("Rate")
                    }
                }
            }
        }
    }
}
