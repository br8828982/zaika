package com.zaika.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zaika.app.data.addressLabelDisplay
import com.zaika.app.data.AddressDto
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.AddressFormFields
import com.zaika.app.ui.components.BillLine
import com.zaika.app.ui.components.PrimaryButton
import com.zaika.app.ui.components.ScreenHeader
import com.zaika.app.ui.components.ZaikaCard
import com.zaika.app.ui.components.ZaikaTextField
import com.zaika.app.ui.components.rememberAddressForm
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import java.util.UUID

@Composable
fun CheckoutScreen(
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onTrackOrder: (String) -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Success state replaces the form once the server confirms the order.
    val placed = state.placedOrder
    if (placed != null) {
        OrderSuccessContent(
            orderNumber = placed.orderNumber,
            restaurantName = placed.restaurant.name,
            grandTotalPaise = placed.grandTotalPaise,
            codAmountPaise = placed.codAmountPaise,
            onTrack = {
                viewModel.clearPlacedOrder()
                onTrackOrder(placed.id)
            },
            onBackHome = {
                viewModel.clearPlacedOrder()
                onBackHome()
            },
            modifier = modifier
        )
        return
    }

    val tokens = LocalZaikaTokens.current
    // One idempotency key per checkout attempt; reused on every retry.
    val idempotencyKey = remember { UUID.randomUUID().toString() }
    var selectedAddressId by remember { mutableStateOf<String?>(null) }
    var addingNew by remember { mutableStateOf(false) }
    var saveNewAddress by remember { mutableStateOf(true) }
    var instructions by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    val newAddressForm = rememberAddressForm()

    LaunchedEffect(Unit) {
        viewModel.loadAddresses()
        viewModel.loadQuote(state.couponCode.ifBlank { null }, state.tipPaise)
    }
    // Only auto-open the new-address form after the first load completes
    // with zero saved addresses (never while still loading).
    var sawAddressLoading by remember { mutableStateOf(false) }
    var addressLoadDone by remember { mutableStateOf(false) }
    LaunchedEffect(state.addressesLoading) {
        if (state.addressesLoading) {
            sawAddressLoading = true
        } else if (sawAddressLoading) {
            addressLoadDone = true
        }
    }
    // Preselect the default (or first) saved address once loaded.
    LaunchedEffect(state.addresses, addressLoadDone) {
        if (selectedAddressId == null && !addingNew && state.addresses.isNotEmpty()) {
            selectedAddressId =
                (state.addresses.firstOrNull { it.isDefault } ?: state.addresses.first()).id
        }
        if (addressLoadDone && state.addresses.isEmpty() &&
            state.addressesError == null
        ) {
            addingNew = true
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Checkout",
            subtitle = state.cart?.restaurant?.name ?: "Review and place your order",
            onBack = onBack
        )

        if (!state.isLoggedIn) {
            ZaikaCard(
                Modifier.padding(horizontal = ZaikaSpacing.screenPadding)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Lock, contentDescription = null,
                        tint = tokens.primary, modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Login to place your order",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "A quick OTP login keeps your order, addresses and tracking together.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                    Text("Login with OTP")
                }
            }
            return@Column
        }

        val cart = state.cart
        if (cart == null || cart.items.isEmpty()) {
            ZaikaCard(Modifier.padding(horizontal = ZaikaSpacing.screenPadding)) {
                Text(
                    "Your cart is empty",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Add something tasty first, then come back to checkout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = onBackHome, modifier = Modifier.fillMaxWidth()) {
                    Text("Browse restaurants")
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                bottom = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    "Delivery address",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
            }
            if (state.addressesLoading && state.addresses.isEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = tokens.accent, modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Loading saved addresses…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
            state.addressesError?.let { error ->
                item {
                    Text(
                        error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            state.addresses.forEach { address ->
                item(key = "addr-" + address.id) {
                    AddressSelectCard(
                        address = address,
                        selected = !addingNew && selectedAddressId == address.id,
                        onClick = {
                            addingNew = false
                            selectedAddressId = address.id
                            formError = null
                        }
                    )
                }
            }
            item {
                ZaikaCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                addingNew = !addingNew
                                formError = null
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        RadioButton(
                            selected = addingNew,
                            onClick = { addingNew = true },
                            colors = RadioButtonDefaults.colors(selectedColor = tokens.primary)
                        )
                        Text(
                            "Deliver to a new address",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                    if (addingNew) {
                        Spacer(Modifier.height(ZaikaSpacing.md))
                        AddressFormFields(form = newAddressForm, initialLocation = state.pickedLocation)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = saveNewAddress,
                                onCheckedChange = { saveNewAddress = it },
                                colors = CheckboxDefaults.colors(checkedColor = tokens.primary)
                            )
                            Text(
                                "Save this address for next time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }
            item {
                ZaikaCard {
                    Text(
                        "Delivery instructions",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    ZaikaTextField(
                        label = "e.g. Ring the bell, leave at gate",
                        value = instructions,
                        onValueChange = { instructions = it },
                        singleLine = false
                    )
                }
            }
            item {
                Text(
                    "Payment",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                PaymentCard(
                    icon = Icons.Filled.Payments,
                    title = "Cash on delivery",
                    subtitle = "Pay the rider when your food arrives",
                    selected = true,
                    enabled = true,
                    badge = null
                )
                Spacer(Modifier.height(10.dp))
                PaymentCard(
                    icon = Icons.Filled.Payments,
                    title = "UPI / Cards (Razorpay)",
                    subtitle = "Online payment is not connected yet",
                    selected = false,
                    enabled = false,
                    badge = "Awaiting credentials"
                )
            }
            item {
                ZaikaCard {
                    Text(
                        "Bill details",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    when {
                        state.quoteLoading && state.quote == null -> Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = tokens.accent, modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Getting server quote…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                        state.quoteError != null -> Text(
                            state.quoteError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        state.quote != null -> {
                            val q = state.quote
                            BillLine("Item total", q.itemsTotalPaise)
                            if (q.discountPaise > 0) {
                                BillLine("Coupon discount", -q.discountPaise, highlight = true)
                            }
                            BillLine("Delivery fee", q.deliveryFeePaise)
                            if (q.packagingPaise > 0) BillLine("Packaging", q.packagingPaise)
                            if (q.platformFeePaise > 0) BillLine("Platform fee", q.platformFeePaise)
                            if (q.taxPaise > 0) BillLine("GST (${q.gstPercent}%)", q.taxPaise)
                            if (q.tipPaise > 0) BillLine("Rider tip", q.tipPaise)
                            Spacer(Modifier.height(8.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(tokens.border)
                            )
                            Spacer(Modifier.height(8.dp))
                            BillLine("To pay (COD)", q.grandTotalPaise, bold = true)
                            q.coupon?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${it.code} applied — ${it.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.accent
                                )
                            }
                        }
                        else -> BillLine("Item total", cart.itemsTotalPaise)
                    }
                }
            }
            (formError ?: state.checkoutError)?.let { error ->
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ZaikaRadius.card))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                RoundedCornerShape(ZaikaRadius.card)
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Sticky place-order bar.
        Box(
            Modifier
                .fillMaxWidth()
                .background(tokens.surface)
                .border(1.dp, tokens.border)
                .padding(horizontal = ZaikaSpacing.screenPadding, vertical = 12.dp)
        ) {
            val total = state.quote?.grandTotalPaise ?: cart.itemsTotalPaise
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        formatPaise(total),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Cash on delivery",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Spacer(Modifier.width(14.dp))
                PrimaryButton(
                    text = "Place order",
                    loading = state.checkoutBusy,
                    enabled = state.quote != null,
                    onClick = {
                        formError = null
                        viewModel.clearCheckoutError()
                        if (addingNew) {
                            val problem = newAddressForm.validationMessage()
                            if (problem != null) {
                                formError = problem
                            } else {
                                viewModel.placeOrder(
                                    addressId = null,
                                    newAddress = newAddressForm.toCheckoutBody(saveNewAddress),
                                    instructions = instructions,
                                    idempotencyKey = idempotencyKey
                                )
                            }
                        } else if (selectedAddressId != null) {
                            viewModel.placeOrder(
                                addressId = selectedAddressId,
                                newAddress = null,
                                instructions = instructions,
                                idempotencyKey = idempotencyKey
                            )
                        } else {
                            formError = "Choose a delivery address"
                        }
                    },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@Composable
private fun AddressSelectCard(
    address: AddressDto,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) tokens.primary else tokens.border,
                RoundedCornerShape(ZaikaRadius.card)
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = tokens.primary)
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    when (address.label.lowercase()) {
                        "home" -> Icons.Filled.Home
                        "work" -> Icons.Filled.Work
                        else -> Icons.Filled.Place
                    },
                    contentDescription = null,
                    tint = tokens.primary, modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    addressLabelDisplay(address.label),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (address.isDefault) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(ZaikaRadius.pill))
                            .background(tokens.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "Default",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accent
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${address.receiverName} · ${address.receiverMobile}",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary
            )
            Text(
                address.summaryLine(),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            address.instructions?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
private fun PaymentCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    badge: String?
) {
    val tokens = LocalZaikaTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) tokens.primary else tokens.border,
                RoundedCornerShape(ZaikaRadius.card)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = tokens.primary)
        )
        Icon(
            icon, contentDescription = null,
            tint = if (enabled) tokens.primary else tokens.textSecondary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) tokens.textPrimary else tokens.textSecondary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }
        badge?.let {
            Box(
                Modifier
                    .clip(RoundedCornerShape(ZaikaRadius.pill))
                    .background(ZaikaColors.Amber.copy(alpha = 0.18f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OrderSuccessContent(
    orderNumber: String,
    restaurantName: String,
    grandTotalPaise: Int,
    codAmountPaise: Int,
    onTrack: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.4f,
        animationSpec = tween(450),
        label = "successCheck"
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(96.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(ZaikaColors.RatingGreen.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.CheckCircle, contentDescription = null,
                tint = ZaikaColors.RatingGreen, modifier = Modifier.size(64.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "Order placed!",
            style = MaterialTheme.typography.headlineSmall,
            color = tokens.textPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Order $orderNumber from $restaurantName",
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.textSecondary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (codAmountPaise > 0) {
                "Keep ${formatPaise(codAmountPaise)} ready for the rider (COD)"
            } else {
                "Total ${formatPaise(grandTotalPaise)}"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.accent,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(30.dp))
        PrimaryButton(text = "Track order", onClick = onTrack)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(ZaikaRadius.button))
                .clickable { onBackHome() }
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Text(
                "Back to home",
                color = tokens.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
