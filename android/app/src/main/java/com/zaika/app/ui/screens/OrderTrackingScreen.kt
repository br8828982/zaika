package com.zaika.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zaika.app.data.OrderDetail
import com.zaika.app.data.OrderStatus
import com.zaika.app.data.formatOrderTime
import com.zaika.app.data.formatPaise
import com.zaika.app.data.timeAgo
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.CallButton
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LatLng
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.MapMarker
import com.zaika.app.ui.components.MarkerKind
import com.zaika.app.ui.components.OrderBillRows
import com.zaika.app.ui.components.ZaikaMap
import com.zaika.app.ui.components.PrimaryButton
import com.zaika.app.ui.components.ScreenHeader
import com.zaika.app.ui.components.StarRating
import com.zaika.app.ui.components.StatusChip
import com.zaika.app.ui.components.ZaikaCard
import com.zaika.app.ui.components.ZaikaChip
import com.zaika.app.ui.components.ZaikaTextField
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.delay

@Composable
fun OrderTrackingScreen(
    orderId: String,
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current

    // Poll every 5s while this screen is open.
    LaunchedEffect(orderId) {
        viewModel.loadOrderDetail(orderId)
        while (true) {
            delay(5_000)
            viewModel.loadOrderDetail(orderId, silent = true)
        }
    }
    DisposableEffect(orderId) {
        onDispose { viewModel.clearOrderDetail() }
    }

    val order = state.orderDetail?.takeIf { it.id == orderId }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = order?.let { "Order #${it.orderNumber}" } ?: "Order details",
            subtitle = order?.restaurant?.name,
            onBack = onBack
        )

        when {
            order == null && state.orderDetailLoading ->
                LoadingState("Loading your order…")
            order == null && state.orderDetailError != null ->
                ErrorState(state.orderDetailError, onRetry = { viewModel.loadOrderDetail(orderId) })
            order != null -> OrderDetailContent(order, state, viewModel)
            else -> LoadingState("Loading your order…")
        }
    }
}

@Composable
private fun OrderDetailContent(
    order: OrderDetail,
    state: UiState,
    viewModel: AppViewModel
) {
    val tokens = LocalZaikaTokens.current
    var showCancelDialog by remember { mutableStateOf(false) }

    val restaurantPos = order.restaurant.latitude?.let { lat ->
        order.restaurant.longitude?.let { lng -> LatLng(lat, lng) }
    }
    val customerPos = order.address?.latitude?.let { lat ->
        order.address.longitude?.let { lng -> LatLng(lat, lng) }
    }
    val riderTarget = order.rider?.latitude?.let { lat ->
        order.rider.longitude?.let { lng -> LatLng(lat, lng) }
    }

    // Smoothly animate the rider marker between real reported positions.
    var riderDisplay by remember(order.id) { mutableStateOf<LatLng?>(null) }
    LaunchedEffect(riderTarget) {
        val target = riderTarget
        if (target == null) {
            riderDisplay = null
            return@LaunchedEffect
        }
        val start = riderDisplay
        if (start == null || start == target) {
            riderDisplay = target
            return@LaunchedEffect
        }
        val durationMs = 900L
        var startTime = -1L
        while (true) {
            val frame = withFrameMillis { it }
            if (startTime < 0) startTime = frame
            val fraction = ((frame - startTime).toFloat() / durationMs).coerceIn(0f, 1f)
            riderDisplay = LatLng(
                lat = start.lat + (target.lat - start.lat) * fraction,
                lng = start.lng + (target.lng - start.lng) * fraction
            )
            if (fraction >= 1f) break
        }
    }

    val markers = buildList {
        restaurantPos?.let {
            add(MapMarker(it, order.restaurant.name, MarkerKind.RESTAURANT))
        }
        customerPos?.let {
            add(MapMarker(it, "Delivery address", MarkerKind.CUSTOMER))
        }
        riderDisplay?.let {
            add(
                MapMarker(
                    it,
                    order.rider?.name ?: "Your rider",
                    MarkerKind.RIDER
                )
            )
        }
    }
    val pickedUp = OrderStatus.isPickedUpOrLater(order.status)
    val routeFrom = if (pickedUp) riderTarget else restaurantPos
    val routeTo = customerPos

    Column(Modifier.fillMaxSize()) {
        if (markers.isNotEmpty()) {
            ZaikaMap(
                markers = markers,
                routeFrom = routeFrom,
                routeTo = routeTo,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(tokens.surfaceVariant)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Map unavailable — this order has no saved coordinates. " +
                        "Add GPS coordinates to your address for live map tracking.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                top = 14.dp, bottom = 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ZaikaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(order.status)
                        Spacer(Modifier.weight(1f))
                        if (OrderStatus.isActive(order.status) &&
                            order.etaMinutes != null && order.etaMinutes > 0
                        ) {
                            Icon(
                                Icons.Filled.Schedule, contentDescription = null,
                                tint = tokens.accent, modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "ETA ~${order.etaMinutes} min",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        OrderStatus.waitingMessage(
                            order.status,
                            hasRider = order.rider != null,
                            hasRiderLocation = riderTarget != null
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    val placed = formatOrderTime(order.placedAt)
                    if (placed.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Placed $placed",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            if (!OrderStatus.isCancelledOrRejected(order.status)) {
                item { StatusTimeline(order) }
            }

            // Rider card / honest waiting state.
            item {
                val rider = order.rider
                ZaikaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(tokens.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.DeliveryDining, contentDescription = null,
                                tint = tokens.primary, modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (rider == null) {
                                Text(
                                    "Rider not assigned yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    "We will assign a rider as your food gets ready.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            } else {
                                Text(
                                    rider.name ?: "Your rider",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                                val vehicle = listOfNotNull(
                                    rider.vehicleType?.takeIf { it.isNotBlank() },
                                    rider.vehicleNumber?.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (vehicle.isNotBlank()) {
                                    Text(
                                        vehicle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Text(
                                    when {
                                        riderTarget == null -> "Waiting for rider location…"
                                        rider.locationUpdatedAt != null ->
                                            "Location updated ${timeAgo(rider.locationUpdatedAt)}"
                                        else -> "Live location on map"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.accent
                                )
                            }
                        }
                        rider?.mobile?.takeIf { it.isNotBlank() }?.let { mobile ->
                            CallButton(mobile = mobile, label = "Call")
                        }
                    }
                }
            }

            // Items + bill.
            item {
                ZaikaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Restaurant, contentDescription = null,
                            tint = tokens.primary, modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            order.restaurant.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    order.items.forEach { item ->
                        Row(Modifier.padding(vertical = 4.dp)) {
                            Text(
                                "${item.quantity} × ${item.name}" +
                                    (item.variant?.let { " ($it)" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                formatPaise(item.totalPaise),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                        }
                        item.addons.forEach { addon ->
                            Row(Modifier.padding(start = 18.dp, top = 1.dp, bottom = 1.dp)) {
                                Text(
                                    "+ ${addon.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    formatPaise(addon.pricePaise),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                    if (order.items.isEmpty() && order.itemsSummary.isNotBlank()) {
                        Text(
                            order.itemsSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OrderBillRows(order.bill, order.couponCode)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            order.codAmountPaise > 0 ->
                                "Cash on delivery — pay ${formatPaise(order.codAmountPaise)} to the rider"
                            order.paymentMethod.isNotBlank() ->
                                "Payment: ${order.paymentMethod}" +
                                    if (order.paymentStatus.isNotBlank()) {
                                        " (${order.paymentStatus.lowercase()})"
                                    } else {
                                        ""
                                    }
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Delivery address.
            order.address?.let { address ->
                item {
                    ZaikaCard {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Filled.Place, contentDescription = null,
                                tint = tokens.primary, modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Deliver to ${address.receiverName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    address.summaryLine(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                                address.instructions?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        it,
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
                        }
                    }
                }
            }

            // Rate card / existing review.
            if (OrderStatus.isDelivered(order.status)) {
                item {
                    if (order.review != null) {
                        ZaikaCard {
                            Text(
                                "Your rating",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Food",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                    modifier = Modifier.width(80.dp)
                                )
                                StarRating(rating = order.review.foodRating)
                            }
                            order.review.deliveryRating?.let { delivery ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Delivery",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textSecondary,
                                        modifier = Modifier.width(80.dp)
                                    )
                                    StarRating(rating = delivery)
                                }
                            }
                            order.review.text?.takeIf { it.isNotBlank() }?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    } else {
                        RateOrderCard(order, state, viewModel)
                    }
                }
            }

            if (OrderStatus.canCancel(order.status)) {
                item {
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        enabled = !state.orderActionBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Cancel order",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        CancelOrderDialog(
            busy = state.orderActionBusy,
            onDismiss = { showCancelDialog = false },
            onConfirm = { reason ->
                viewModel.cancelOrder(order.id, reason) { showCancelDialog = false }
            }
        )
    }
}

@Composable
private fun StatusTimeline(order: OrderDetail) {
    val tokens = LocalZaikaTokens.current
    val currentStep = OrderStatus.timelineStep(order.status)
    ZaikaCard {
        Text(
            "Order progress",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary
        )
        Spacer(Modifier.height(14.dp))
        OrderStatus.timelineLabels.forEachIndexed { step, label ->
            val done = currentStep >= step
            val isCurrent = currentStep == step &&
                !OrderStatus.isDelivered(order.status)
            val eventTime = order.events.firstOrNull { event ->
                event.toStatus.uppercase() in OrderStatus.eventStatusesForStep(step)
            }?.createdAt
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    done && !isCurrent -> ZaikaColors.RatingGreen
                                    isCurrent -> tokens.primary
                                    else -> tokens.surfaceVariant
                                }
                            )
                            .border(
                                1.dp,
                                if (done) Color.Transparent else tokens.border,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (done && !isCurrent) {
                            Icon(
                                Icons.Filled.Check, contentDescription = null,
                                tint = Color.White, modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) tokens.onPrimary else tokens.textSecondary
                                    )
                            )
                        }
                    }
                    if (step < OrderStatus.timelineLabels.lastIndex) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(26.dp)
                                .background(
                                    if (currentStep > step) {
                                        ZaikaColors.RatingGreen
                                    } else {
                                        tokens.border
                                    }
                                )
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.padding(top = 2.dp, bottom = 10.dp)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (done) tokens.textPrimary else tokens.textSecondary,
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Normal
                    )
                    val timeText = formatOrderTime(eventTime)
                    if (timeText.isNotBlank()) {
                        Text(
                            timeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RateOrderCard(
    order: OrderDetail,
    state: UiState,
    viewModel: AppViewModel
) {
    val tokens = LocalZaikaTokens.current
    var foodRating by remember(order.id) { mutableIntStateOf(0) }
    var deliveryRating by remember(order.id) { mutableIntStateOf(0) }
    var text by remember(order.id) { mutableStateOf("") }

    ZaikaCard {
        Text(
            "Rate your order",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Food",
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
                modifier = Modifier.width(80.dp)
            )
            StarRating(rating = foodRating, onRate = { foodRating = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Delivery",
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
                modifier = Modifier.width(80.dp)
            )
            StarRating(rating = deliveryRating, onRate = { deliveryRating = it })
        }
        Spacer(Modifier.height(10.dp))
        ZaikaTextField(
            label = "Tell us more (optional)",
            value = text,
            onValueChange = { text = it },
            singleLine = false
        )
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = "Submit rating",
            enabled = foodRating > 0,
            loading = state.orderActionBusy,
            onClick = {
                viewModel.reviewOrder(
                    id = order.id,
                    foodRating = foodRating,
                    deliveryRating = deliveryRating.takeIf { it > 0 },
                    text = text
                ) { }
            }
        )
    }
}

@Composable
private fun CancelOrderDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val quickReasons = listOf("Ordered by mistake", "Taking too long", "Changed my mind")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cancel this order?") },
        text = {
            Column {
                Text("The restaurant will be informed right away.")
                Spacer(Modifier.height(12.dp))
                quickReasons.forEach { option ->
                    ZaikaChip(
                        label = option,
                        selected = reason == option,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) { reason = option }
                }
                ZaikaTextField(
                    label = "Reason (optional)",
                    value = reason,
                    onValueChange = { reason = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.ifBlank { null }) },
                enabled = !busy
            ) { Text("Cancel order") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep order") }
        }
    )
}
