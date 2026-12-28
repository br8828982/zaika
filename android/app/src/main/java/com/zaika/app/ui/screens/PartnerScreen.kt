package com.zaika.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaika.app.data.OrderStatus
import com.zaika.app.data.PartnerMenuItem
import com.zaika.app.data.PartnerOrderDto
import com.zaika.app.data.formatOrderTime
import com.zaika.app.data.formatPaise
import com.zaika.app.data.timeAgo
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.CallButton
import com.zaika.app.ui.components.EmptyState
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.ScreenHeader
import com.zaika.app.ui.components.StatusChip
import com.zaika.app.ui.components.VegMark
import com.zaika.app.ui.components.ZaikaCard
import com.zaika.app.ui.components.ZaikaChip
import com.zaika.app.ui.components.ZaikaTextField
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.delay

private enum class PartnerTab(val label: String) {
    ORDERS("Live orders"),
    MENU("Menu"),
    PAST("Past orders")
}

@Composable
fun PartnerScreen(
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    var tab by remember { mutableStateOf(PartnerTab.ORDERS) }

    // Poll the live queue every 8s while partner mode is open.
    LaunchedEffect(Unit) {
        viewModel.loadPartner()
        while (true) {
            delay(8_000)
            viewModel.loadPartner(silent = true)
        }
    }

    val restaurant = state.partnerRestaurants
        .firstOrNull { it.id == state.partnerRestaurantId }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Partner mode",
            subtitle = restaurant?.name ?: "Your restaurant",
            onBack = onBack,
            action = {
                Box(
                    Modifier
                        .size(ZaikaSpacing.minTouchTarget)
                        .clip(RoundedCornerShape(ZaikaRadius.pill))
                        .clickable { viewModel.loadPartner() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Refresh, contentDescription = "Refresh partner data",
                        tint = tokens.textPrimary
                    )
                }
            }
        )

        when {
            state.partnerLoading && state.partnerRestaurants.isEmpty() ->
                LoadingState("Loading partner dashboard…")
            state.partnerError != null && state.partnerRestaurants.isEmpty() ->
                ErrorState(state.partnerError, onRetry = { viewModel.loadPartner() })
            state.partnerRestaurants.isEmpty() ->
                EmptyState(
                    "No restaurant linked",
                    "This account has no restaurant attached yet. " +
                        "Ask the Zaika admin to link your restaurant."
                )
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                        bottom = 40.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.partnerRestaurants.size > 1) {
                        item {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.partnerRestaurants.forEach { option ->
                                    ZaikaChip(
                                        label = option.name,
                                        selected = option.id == state.partnerRestaurantId
                                    ) { viewModel.selectPartnerRestaurant(option.id) }
                                }
                            }
                        }
                    }

                    restaurant?.let { current ->
                        item {
                            ZaikaCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.Storefront, contentDescription = null,
                                        tint = tokens.primary, modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            current.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = tokens.textPrimary
                                        )
                                        Text(
                                            listOfNotNull(
                                                current.area.takeIf { it.isNotBlank() },
                                                current.city.takeIf { it.isNotBlank() },
                                                if (current.isDemo) "Demo restaurant" else null
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Switch(
                                            checked = current.isOpen,
                                            onCheckedChange = { open ->
                                                viewModel.partnerSetOpen(current.id, open)
                                            },
                                            enabled = !state.partnerBusy,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = tokens.primary
                                            )
                                        )
                                        Text(
                                            if (current.isOpen) "Open" else "Closed",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (current.isOpen) {
                                                tokens.accent
                                            } else {
                                                tokens.textSecondary
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    state.partnerStats?.let { stats ->
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatCard("Today orders", stats.todayOrders.toString(), Modifier.weight(1f))
                                StatCard(
                                    "Today revenue",
                                    formatPaise(stats.todayRevenuePaise),
                                    Modifier.weight(1f)
                                )
                                StatCard("Active", stats.activeOrders.toString(), Modifier.weight(1f))
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartnerTab.entries.forEach { option ->
                                ZaikaChip(
                                    label = option.label +
                                        if (option == PartnerTab.ORDERS &&
                                            state.partnerActiveOrders.isNotEmpty()
                                        ) {
                                            " (${state.partnerActiveOrders.size})"
                                        } else {
                                            ""
                                        },
                                    selected = tab == option
                                ) { tab = option }
                            }
                        }
                    }

                    when (tab) {
                        PartnerTab.ORDERS -> {
                            if (state.partnerActiveOrders.isEmpty()) {
                                item {
                                    EmptyState(
                                        "No live orders",
                                        "New orders will appear here automatically."
                                    )
                                }
                            }
                            state.partnerActiveOrders.forEach { order ->
                                item(key = "partner-active-" + order.id) {
                                    PartnerOrderCard(order, state, viewModel, showActions = true)
                                }
                            }
                        }
                        PartnerTab.MENU -> {
                            if (state.partnerMenu.isEmpty()) {
                                item {
                                    EmptyState(
                                        "Menu is empty",
                                        "No menu items found for this restaurant yet."
                                    )
                                }
                            }
                            state.partnerMenu.forEach { category ->
                                item(key = "partner-cat-" + category.id) {
                                    Text(
                                        category.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                                category.items.forEach { menuItem ->
                                    item(key = "partner-item-" + menuItem.id) {
                                        PartnerMenuItemRow(menuItem, state, viewModel)
                                    }
                                }
                            }
                        }
                        PartnerTab.PAST -> {
                            if (state.partnerPastOrders.isEmpty()) {
                                item {
                                    EmptyState(
                                        "No past orders",
                                        "Delivered and cancelled orders will show here."
                                    )
                                }
                            }
                            state.partnerPastOrders.forEach { order ->
                                item(key = "partner-past-" + order.id) {
                                    PartnerOrderCard(order, state, viewModel, showActions = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textSecondary
        )
    }
}

@Composable
private fun PartnerOrderCard(
    order: PartnerOrderDto,
    state: UiState,
    viewModel: AppViewModel,
    showActions: Boolean
) {
    val tokens = LocalZaikaTokens.current
    var prepMinutes by remember(order.id) { mutableIntStateOf(20) }
    var showRejectDialog by remember(order.id) { mutableStateOf(false) }

    ZaikaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Order #${order.orderNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    listOfNotNull(
                        formatOrderTime(order.placedAt).takeIf { it.isNotBlank() },
                        timeAgo(order.placedAt).takeIf { it.isNotBlank() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            StatusChip(order.status)
        }
        if (order.itemsSummary.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                order.itemsSummary,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary
            )
        }
        Spacer(Modifier.height(8.dp))
        order.customer?.let { customer ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        customer.name ?: "Customer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textPrimary
                    )
                    customer.mobile?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
                customer.mobile?.takeIf { it.isNotBlank() }?.let { mobile ->
                    CallButton(mobile = mobile, label = "Call")
                }
            }
        }
        order.address?.let { address ->
            Spacer(Modifier.height(6.dp))
            Text(
                "Deliver: ${address.summaryLine()}",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            address.instructions?.takeIf { it.isNotBlank() }?.let {
                Text(
                    "Note: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatPaise(order.grandTotalPaise),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (order.paymentMethod.equals("COD", ignoreCase = true)) {
                    "COD — rider collects"
                } else {
                    order.paymentMethod
                },
                style = MaterialTheme.typography.labelMedium,
                color = tokens.accent,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${order.itemsCount} item${if (order.itemsCount == 1) "" else "s"}",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }

        if (showActions) {
            Spacer(Modifier.height(14.dp))
            when (order.status.uppercase()) {
                OrderStatus.PLACED -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Schedule, contentDescription = null,
                            tint = tokens.textSecondary, modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Prep time",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                        listOf(15, 20, 30).forEach { minutes ->
                            ZaikaChip(
                                label = "$minutes min",
                                selected = prepMinutes == minutes
                            ) { prepMinutes = minutes }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showRejectDialog = true },
                            enabled = !state.partnerBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Reject", color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            onClick = { viewModel.partnerAccept(order.id, prepMinutes) },
                            enabled = !state.partnerBusy,
                            modifier = Modifier.weight(1.4f)
                        ) { Text("Accept order") }
                    }
                }
                OrderStatus.RESTAURANT_ACCEPTED -> {
                    Button(
                        onClick = { viewModel.partnerPreparing(order.id) },
                        enabled = !state.partnerBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Start preparing") }
                }
                OrderStatus.PREPARING -> {
                    Button(
                        onClick = { viewModel.partnerReady(order.id) },
                        enabled = !state.partnerBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Mark ready for pickup") }
                }
                OrderStatus.READY_FOR_PICKUP, OrderStatus.RIDER_ASSIGNED -> {
                    Text(
                        "Waiting for the rider to pick up.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                else -> {
                    Text(
                        OrderStatus.waitingMessage(order.status, hasRider = true, hasRiderLocation = true),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            }
        }
    }

    if (showRejectDialog) {
        RejectOrderDialog(
            busy = state.partnerBusy,
            onDismiss = { showRejectDialog = false },
            onConfirm = { reason ->
                viewModel.partnerReject(order.id, reason)
                showRejectDialog = false
            }
        )
    }
}

@Composable
private fun RejectOrderDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val quickReasons = listOf("Kitchen closed", "Item out of stock", "Too many orders")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reject this order?") },
        text = {
            Column {
                Text("The customer will be informed. A reason is required.")
                Spacer(Modifier.height(12.dp))
                quickReasons.forEach { option ->
                    ZaikaChip(
                        label = option,
                        selected = reason == option,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) { reason = option }
                }
                ZaikaTextField(
                    label = "Reason",
                    value = reason,
                    onValueChange = { reason = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                enabled = !busy && reason.isNotBlank()
            ) { Text("Reject order") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep order") }
        }
    )
}

@Composable
private fun PartnerMenuItemRow(
    item: PartnerMenuItem,
    state: UiState,
    viewModel: AppViewModel
) {
    val tokens = LocalZaikaTokens.current
    var showPriceDialog by remember(item.id) { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.imageUrl,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.surfaceVariant)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VegMark(item.vegType)
                Spacer(Modifier.width(6.dp))
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatPaise(item.pricePaise),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Edit price",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(ZaikaRadius.pill))
                        .clickable { showPriceDialog = true }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
            Text(
                if (item.isAvailable) "Available" else "Out of stock",
                style = MaterialTheme.typography.bodySmall,
                color = if (item.isAvailable) tokens.accent else MaterialTheme.colorScheme.error
            )
        }
        Switch(
            checked = item.isAvailable,
            onCheckedChange = { available -> viewModel.partnerToggleItem(item, available) },
            enabled = !state.partnerBusy,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.primary
            )
        )
    }

    if (showPriceDialog) {
        EditPriceDialog(
            item = item,
            busy = state.partnerBusy,
            onDismiss = { showPriceDialog = false },
            onConfirm = { pricePaise ->
                viewModel.partnerSetItemPrice(item, pricePaise)
                showPriceDialog = false
            }
        )
    }
}

@Composable
private fun EditPriceDialog(
    item: PartnerMenuItem,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var rupees by remember(item.id) {
        mutableStateOf(
            if (item.pricePaise % 100 == 0) {
                (item.pricePaise / 100).toString()
            } else {
                String.format("%.2f", item.pricePaise / 100.0)
            }
        )
    }
    val parsedPaise = rupees.toDoubleOrNull()?.let { (it * 100).toInt() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit price") },
        text = {
            Column {
                Text(item.name)
                Spacer(Modifier.height(12.dp))
                ZaikaTextField(
                    label = "Price (₹)",
                    value = rupees,
                    onValueChange = { input ->
                        rupees = input.filter { it.isDigit() || it == '.' }.take(9)
                    },
                    keyboardType = KeyboardType.Decimal
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedPaise?.let(onConfirm) },
                enabled = !busy && parsedPaise != null && parsedPaise > 0
            ) { Text("Save price") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
