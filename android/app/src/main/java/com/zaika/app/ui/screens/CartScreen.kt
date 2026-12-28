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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.AddStepper
import com.zaika.app.ui.components.EmptyState
import com.zaika.app.ui.components.PrimaryButton
import com.zaika.app.ui.components.VegMark
import com.zaika.app.ui.components.ZaikaChip
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing

@Composable
fun CartScreen(
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onBrowse: () -> Unit,
    onCheckout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    // Coupon/tip live in the ViewModel so checkout uses exactly these.
    var coupon by remember(state.couponCode) { mutableStateOf(state.couponCode) }
    var tipPaise by remember(state.tipPaise) { mutableIntStateOf(state.tipPaise) }

    LaunchedEffect(state.cart?.itemCount) {
        if ((state.cart?.itemCount ?: 0) > 0) {
            viewModel.loadQuote(coupon.ifBlank { null }, tipPaise)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = ZaikaSpacing.sm, top = ZaikaSpacing.md, bottom = ZaikaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(ZaikaSpacing.minTouchTarget)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back",
                    tint = tokens.textPrimary
                )
            }
            Column {
                Text(
                    state.cart?.restaurant?.name ?: "Your cart",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
                Text(
                    "Review items and bill",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        val cart = state.cart
        if (cart == null || cart.items.isEmpty()) {
            EmptyState(
                "Your cart is empty",
                "Add something tasty from a restaurant near you."
            )
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Button(onClick = onBrowse) { Text("Browse restaurants") }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cart.items, key = { it.id }) { line ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZaikaSpacing.screenPadding)
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.card)
                        .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = line.item.imageUrl,
                        contentDescription = line.item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.surfaceVariant)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VegMark(line.item.vegType)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                line.item.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.textPrimary
                            )
                        }
                        line.variant?.let {
                            Text(
                                it.name, style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Text(
                            formatPaise(line.unitPricePaise * line.quantity),
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textPrimary, fontWeight = FontWeight.Bold
                        )
                    }
                    AddStepper(
                        quantity = line.quantity,
                        onAdd = { viewModel.changeLineQuantity(line.id, 1) },
                        onIncrement = { viewModel.changeLineQuantity(line.id, line.quantity + 1) },
                        onDecrement = { viewModel.changeLineQuantity(line.id, line.quantity - 1) }
                    )
                }
            }

            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZaikaSpacing.screenPadding)
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.card)
                        .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
                        .padding(16.dp)
                ) {
                    Text(
                        "Coupon", style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Demo coupons: ZAIKA50, FREEDEL",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = coupon,
                            onValueChange = { coupon = it.uppercase() },
                            placeholder = { Text("Enter code") },
                            singleLine = true,
                            shape = RoundedCornerShape(ZaikaRadius.button),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tokens.primary,
                                unfocusedBorderColor = tokens.border,
                                focusedTextColor = tokens.textPrimary,
                                unfocusedTextColor = tokens.textPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Button(onClick = {
                            viewModel.setCouponTip(coupon, tipPaise)
                            viewModel.loadQuote(coupon.ifBlank { null }, tipPaise)
                        }) {
                            Text("Apply")
                        }
                    }
                    Spacer(Modifier.height(ZaikaSpacing.md))
                    Text(
                        "Tip your rider (100% to rider)",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 1000, 1500, 2000).forEach { tip ->
                            ZaikaChip(
                                label = if (tip == 0) "No tip" else formatPaise(tip),
                                selected = tipPaise == tip
                            ) {
                                tipPaise = tip
                                viewModel.setCouponTip(coupon, tip)
                                viewModel.loadQuote(coupon.ifBlank { null }, tip)
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZaikaSpacing.screenPadding)
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.card)
                        .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
                        .padding(16.dp)
                ) {
                    Text(
                        "Bill details", style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    when {
                        state.quoteLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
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
                            BillRow("Item total", q.itemsTotalPaise)
                            if (q.discountPaise > 0) {
                                BillRow("Coupon discount", -q.discountPaise, highlight = true)
                            }
                            BillRow("Delivery fee", q.deliveryFeePaise)
                            BillRow("Packaging", q.packagingPaise)
                            BillRow("Platform fee", q.platformFeePaise)
                            BillRow("GST (${q.gstPercent}%)", q.taxPaise)
                            if (q.tipPaise > 0) BillRow("Rider tip", q.tipPaise)
                            Spacer(Modifier.height(8.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(tokens.border)
                            )
                            Spacer(Modifier.height(8.dp))
                            Row {
                                Text(
                                    "To pay", style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary, modifier = Modifier.weight(1f)
                                )
                                Text(
                                    formatPaise(q.grandTotalPaise),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary, fontWeight = FontWeight.ExtraBold
                                )
                            }
                            q.coupon?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${it.code} applied — ${it.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.accent
                                )
                            }
                        }
                        else -> BillRow("Item total", cart.itemsTotalPaise)
                    }
                }
            }

            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZaikaSpacing.screenPadding)
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.surfaceVariant)
                        .padding(16.dp)
                ) {
                    Text(
                        "Cash on delivery",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Pay the rider when your food arrives. UPI / Razorpay " +
                            "is awaiting credentials and will appear here once connected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        // Sticky checkout bar.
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
                    text = "Proceed to checkout",
                    enabled = state.quote != null && !state.cartBusy,
                    onClick = {
                        viewModel.setCouponTip(coupon, tipPaise)
                        onCheckout()
                    },
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

@Composable
private fun BillRow(label: String, paise: Int, highlight: Boolean = false) {
    val tokens = LocalZaikaTokens.current
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(
            label, style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary, modifier = Modifier.weight(1f)
        )
        Text(
            if (paise < 0) "− " + formatPaise(-paise) else formatPaise(paise),
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) tokens.accent else tokens.textPrimary,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
    }
}
