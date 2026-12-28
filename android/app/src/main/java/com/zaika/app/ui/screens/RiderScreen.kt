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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zaika.app.data.OrderDetail
import com.zaika.app.data.OrderStatus
import com.zaika.app.data.RiderDeliveryDto
import com.zaika.app.data.formatDistanceKm
import com.zaika.app.data.formatOrderTime
import com.zaika.app.data.formatPaise
import com.zaika.app.data.haversineKm
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.CallButton
import com.zaika.app.ui.components.EmptyState
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LatLng
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.MapMarker
import com.zaika.app.ui.components.MarkerKind
import com.zaika.app.ui.components.ZaikaMap
import com.zaika.app.ui.components.PrimaryButton
import com.zaika.app.ui.components.ScreenHeader
import com.zaika.app.ui.components.StatusChip
import com.zaika.app.ui.components.ZaikaCard
import com.zaika.app.ui.components.ZaikaTextField
import com.zaika.app.ui.components.rememberDeviceLocation
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.delay

@Composable
fun RiderScreen(
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    val rider = state.riderMe
    val isOnline = rider?.isOnline == true

    // GPS runs only while this screen is open and the rider is online.
    val location = rememberDeviceLocation(active = isOnline)

    // Poll deliveries/earnings every 8s while rider mode is open.
    LaunchedEffect(Unit) {
        viewModel.loadRider()
        while (true) {
            delay(8_000)
            viewModel.loadRider(silent = true)
        }
    }

    // Real GPS pings every 8s while online (with order id when delivering).
    val latestFix by rememberUpdatedState(location.fix)
    val latestOrderId by rememberUpdatedState(state.riderActive?.id)
    LaunchedEffect(isOnline) {
        if (!isOnline) return@LaunchedEffect
        while (true) {
            val fix = latestFix
            if (fix != null) {
                viewModel.riderPingLocation(fix.lat, fix.lng, latestOrderId)
            }
            delay(8_000)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Rider mode",
            subtitle = rider?.name ?: "Deliver with Zaika",
            onBack = onBack,
            action = {
                Box(
                    Modifier
                        .size(ZaikaSpacing.minTouchTarget)
                        .clip(RoundedCornerShape(ZaikaRadius.pill))
                        .clickable { viewModel.loadRider() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Refresh, contentDescription = "Refresh rider data",
                        tint = tokens.textPrimary
                    )
                }
            }
        )

        when {
            state.riderLoading && rider == null ->
                LoadingState("Loading rider dashboard…")
            state.riderError != null && rider == null ->
                ErrorState(state.riderError, onRetry = { viewModel.loadRider() })
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                        bottom = 40.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ZaikaCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.TwoWheeler, contentDescription = null,
                                    tint = tokens.primary, modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (isOnline) "You are online" else "You are offline",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        listOfNotNull(
                                            rider?.vehicleType?.takeIf { it.isNotBlank() },
                                            rider?.vehicleNumber?.takeIf { it.isNotBlank() },
                                            rider?.ratingAvg?.takeIf { it > 0 }
                                                ?.let { String.format("%.1f ★", it) }
                                        ).joinToString(" · ").ifBlank {
                                            "Go online to receive deliveries"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = isOnline,
                                    onCheckedChange = { online ->
                                        if (online && !location.permissionGranted) {
                                            location.requestPermission()
                                        }
                                        viewModel.riderSetOnline(online)
                                    },
                                    enabled = !state.riderBusy,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = tokens.primary
                                    )
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (location.fix != null) {
                                        Icons.Filled.GpsFixed
                                    } else {
                                        Icons.Filled.GpsOff
                                    },
                                    contentDescription = null,
                                    tint = if (location.fix != null) {
                                        tokens.accent
                                    } else {
                                        tokens.textSecondary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isOnline) {
                                        location.statusText
                                    } else {
                                        "GPS sharing starts when you go online"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                            if (isOnline && location.permissionDenied) {
                                Spacer(Modifier.height(8.dp))
                                TextButton(onClick = { location.requestPermission() }) {
                                    Text("Grant location permission")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Keep the app open while delivering — location is " +
                                    "shared only from this screen, there is no " +
                                    "background tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }

                    state.riderEarnings?.let { earnings ->
                        item {
                            ZaikaCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = tokens.primary, modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Earnings",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    EarningsStat(
                                        "Today",
                                        formatPaise(earnings.todayEarningsPaise),
                                        Modifier.weight(1f)
                                    )
                                    EarningsStat(
                                        "Total",
                                        formatPaise(earnings.earningsPaise),
                                        Modifier.weight(1f)
                                    )
                                    EarningsStat(
                                        "Delivered",
                                        earnings.deliveredCount.toString(),
                                        Modifier.weight(1f)
                                    )
                                }
                                if (earnings.recent.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    earnings.recent.take(5).forEach { earning ->
                                        Row(Modifier.padding(vertical = 3.dp)) {
                                            Text(
                                                "Order #${earning.orderNumber}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.textSecondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                formatOrderTime(earning.deliveredAt),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textSecondary
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                formatPaise(earning.amountPaise),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val active = state.riderActive
                    if (active != null) {
                        item {
                            Text(
                                "Active delivery",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.textPrimary
                            )
                        }
                        item {
                            ActiveDeliveryCard(
                                order = active,
                                myFix = location.fix,
                                busy = state.riderBusy,
                                viewModel = viewModel
                            )
                        }
                    } else if (isOnline) {
                        item {
                            Text(
                                "Available deliveries",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.textPrimary
                            )
                        }
                        if (state.riderAvailable.isEmpty()) {
                            item {
                                EmptyState(
                                    "No deliveries right now",
                                    "Stay online — new orders appear here automatically."
                                )
                            }
                        }
                        state.riderAvailable.forEach { delivery ->
                            item(key = "rider-avail-" + delivery.id) {
                                AvailableDeliveryCard(
                                    delivery = delivery,
                                    myFix = location.fix,
                                    busy = state.riderBusy,
                                    onAccept = { viewModel.riderAccept(delivery.id) }
                                )
                            }
                        }
                    } else {
                        item {
                            EmptyState(
                                "You are offline",
                                "Turn the switch on to start receiving deliveries."
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EarningsStat(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.surfaceVariant)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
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
private fun AvailableDeliveryCard(
    delivery: RiderDeliveryDto,
    myFix: LatLng?,
    busy: Boolean,
    onAccept: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    val restaurantPos = delivery.restaurant.latitude?.let { lat ->
        delivery.restaurant.longitude?.let { lng -> LatLng(lat, lng) }
    }
    ZaikaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Order #${delivery.orderNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    formatOrderTime(delivery.placedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            StatusChip(delivery.status)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Filled.Restaurant, contentDescription = null,
                tint = tokens.primary, modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    delivery.restaurant.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    listOfNotNull(
                        delivery.restaurant.addressLine.takeIf { it.isNotBlank() },
                        delivery.restaurant.area.takeIf { it.isNotBlank() }
                    ).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                if (myFix != null && restaurantPos != null) {
                    Text(
                        formatDistanceKm(
                            haversineKm(
                                myFix.lat, myFix.lng,
                                restaurantPos.lat, restaurantPos.lng
                            )
                        ) + " to pickup",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        delivery.address?.let { address ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.Place, contentDescription = null,
                    tint = tokens.accent, modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Drop: ${address.area.ifBlank { address.city }}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        address.summaryLine(),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }
        if (delivery.itemsSummary.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                delivery.itemsSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (delivery.codAmountPaise > 0) {
                        "Collect ${formatPaise(delivery.codAmountPaise)} COD"
                    } else {
                        "Prepaid — no cash to collect"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Order total ${formatPaise(delivery.grandTotalPaise)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Button(onClick = onAccept, enabled = !busy) {
                Text("Accept")
            }
        }
    }
}

@Composable
private fun ActiveDeliveryCard(
    order: OrderDetail,
    myFix: LatLng?,
    busy: Boolean,
    viewModel: AppViewModel
) {
    val tokens = LocalZaikaTokens.current
    var showDeliveredDialog by remember(order.id) { mutableStateOf(false) }

    val restaurantPos = order.restaurant.latitude?.let { lat ->
        order.restaurant.longitude?.let { lng -> LatLng(lat, lng) }
    }
    val customerPos = order.address?.latitude?.let { lat ->
        order.address.longitude?.let { lng -> LatLng(lat, lng) }
    }
    val pickedUp = OrderStatus.isPickedUpOrLater(order.status)
    val markers = buildList {
        myFix?.let { add(MapMarker(it, "You", MarkerKind.RIDER)) }
        restaurantPos?.let { add(MapMarker(it, order.restaurant.name, MarkerKind.RESTAURANT)) }
        customerPos?.let { add(MapMarker(it, "Customer", MarkerKind.CUSTOMER)) }
    }

    Column {
        if (markers.isNotEmpty()) {
            ZaikaMap(
                markers = markers,
                routeFrom = myFix,
                routeTo = if (pickedUp) customerPos else restaurantPos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(ZaikaRadius.card))
                    .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            )
            Spacer(Modifier.height(12.dp))
        }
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
                        if (pickedUp) "Deliver to customer" else "Pick up from restaurant",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusChip(order.status)
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.Restaurant, contentDescription = null,
                    tint = tokens.primary, modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        order.restaurant.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        listOfNotNull(
                            order.restaurant.addressLine.takeIf { it.isNotBlank() },
                            order.restaurant.area.takeIf { it.isNotBlank() }
                        ).joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                // Only shown if the backend actually sends a restaurant number.
                order.restaurant.mobile?.takeIf { it.isNotBlank() }?.let { mobile ->
                    CallButton(mobile = mobile, label = "Call")
                }
            }

            order.address?.let { address ->
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Filled.Place, contentDescription = null,
                        tint = tokens.accent, modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            address.receiverName.ifBlank {
                                order.customer?.name ?: "Customer"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            address.summaryLine(),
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
                        order.instructions?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                "Order note: $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    val customerMobile = address.receiverMobile.ifBlank {
                        order.customer?.mobile ?: ""
                    }
                    if (customerMobile.isNotBlank()) {
                        CallButton(mobile = customerMobile, label = "Call")
                    }
                }
            }

            if (order.items.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Items",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary
                )
                order.items.forEach { item ->
                    Text(
                        "${item.quantity} × ${item.name}" +
                            (item.variant?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            } else if (order.itemsSummary.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    order.itemsSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.DeliveryDining, contentDescription = null,
                    tint = tokens.accent, modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (order.codAmountPaise > 0) {
                        "Collect ${formatPaise(order.codAmountPaise)} cash from customer"
                    } else {
                        "Prepaid order — nothing to collect"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.accent,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(14.dp))
            if (!pickedUp) {
                PrimaryButton(
                    text = "Picked up from restaurant",
                    loading = busy,
                    onClick = { viewModel.riderPickedUp(order.id) }
                )
            } else {
                PrimaryButton(
                    text = "Delivered",
                    loading = busy,
                    onClick = { showDeliveredDialog = true }
                )
            }
        }
    }

    if (showDeliveredDialog) {
        DeliveredDialog(
            codAmountPaise = order.codAmountPaise,
            busy = busy,
            onDismiss = { showDeliveredDialog = false },
            onConfirm = { collectedPaise ->
                viewModel.riderDelivered(order.id, collectedPaise)
                showDeliveredDialog = false
            }
        )
    }
}

@Composable
private fun DeliveredDialog(
    codAmountPaise: Int,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var rupees by remember(codAmountPaise) {
        mutableStateOf(
            if (codAmountPaise % 100 == 0) {
                (codAmountPaise / 100).toString()
            } else {
                String.format("%.2f", codAmountPaise / 100.0)
            }
        )
    }
    val collectedPaise = rupees.toDoubleOrNull()?.let { (it * 100).toInt() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm delivery") },
        text = {
            Column {
                if (codAmountPaise > 0) {
                    Text(
                        "Collect ${formatPaise(codAmountPaise)} cash from the customer, " +
                            "then confirm the amount actually collected."
                    )
                    Spacer(Modifier.height(12.dp))
                    ZaikaTextField(
                        label = "Cash collected (₹)",
                        value = rupees,
                        onValueChange = { input ->
                            rupees = input.filter { it.isDigit() || it == '.' }.take(9)
                        },
                        keyboardType = KeyboardType.Decimal
                    )
                } else {
                    Text("This is a prepaid order. Mark it delivered?")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(collectedPaise ?: 0) },
                enabled = !busy && (codAmountPaise == 0 || collectedPaise != null)
            ) { Text("Delivered") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not yet") }
        }
    )
}
