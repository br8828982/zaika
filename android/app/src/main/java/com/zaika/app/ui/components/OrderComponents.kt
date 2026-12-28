package com.zaika.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zaika.app.data.OrderBill
import com.zaika.app.data.OrderStatus
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing

/** Standard back header for pushed screens (checkout, tracking, modes…). */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {}
) {
    val tokens = LocalZaikaTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = ZaikaSpacing.sm, end = ZaikaSpacing.screenPadding, top = ZaikaSpacing.md, bottom = ZaikaSpacing.sm),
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
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
        }
        action()
    }
}

/** Bordered card container matching the app surface style. */
@Composable
fun ZaikaCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    val (bg, fg) = when {
        OrderStatus.isDelivered(status) -> ZaikaColors.RatingGreen to Color.White
        OrderStatus.isCancelledOrRejected(status) ->
            MaterialTheme.colorScheme.error to Color.White
        status.uppercase() == OrderStatus.PLACED -> ZaikaColors.Amber to Color(0xFF3B2503)
        else -> tokens.primary to tokens.onPrimary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(ZaikaRadius.pill))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            OrderStatus.label(status),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StarRating(
    rating: Int,
    onRate: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    Row(modifier = modifier) {
        for (star in 1..5) {
            val filled = star <= rating
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .then(if (onRate != null) Modifier.clickable { onRate(star) } else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (filled) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = "$star star${if (star == 1) "" else "s"}",
                    tint = if (filled) ZaikaColors.Amber else tokens.textSecondary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
fun ZaikaTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    placeholder: String? = null
) {
    val tokens = LocalZaikaTokens.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(ZaikaRadius.button),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = tokens.primary,
            unfocusedBorderColor = tokens.border,
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary,
            focusedLabelColor = tokens.primary,
            unfocusedLabelColor = tokens.textSecondary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val tokens = LocalZaikaTokens.current
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        colors = ButtonDefaults.buttonColors(
            containerColor = tokens.primary,
            contentColor = tokens.onPrimary,
            disabledContainerColor = tokens.surfaceVariant,
            disabledContentColor = tokens.textSecondary
        ),
        shape = RoundedCornerShape(ZaikaRadius.button),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(color = tokens.onPrimary, modifier = Modifier.size(22.dp))
        } else {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/** Real phone call via the dialler — no fake in-app calling. */
@Composable
fun CallButton(mobile: String, label: String, modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    val context = LocalContext.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(ZaikaRadius.pill))
            .background(tokens.surfaceVariant)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.pill))
            .clickable {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$mobile"))
                context.startActivity(intent)
            }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Call, contentDescription = null,
            tint = tokens.primary, modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label, style = MaterialTheme.typography.labelLarge,
            color = tokens.textPrimary, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun BillLine(label: String, paise: Int, highlight: Boolean = false, bold: Boolean = false) {
    val tokens = LocalZaikaTokens.current
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) tokens.textPrimary else tokens.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (paise < 0) "− " + formatPaise(-paise) else formatPaise(paise),
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (highlight) tokens.accent else tokens.textPrimary,
            fontWeight = if (highlight || bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** Full bill breakdown from an order's server-priced bill. */
@Composable
fun OrderBillRows(bill: OrderBill, couponCode: String? = null) {
    val tokens = LocalZaikaTokens.current
    BillLine("Item total", bill.itemsTotalPaise)
    if (bill.discountPaise > 0) {
        BillLine(
            "Coupon discount" + (couponCode?.let { " ($it)" } ?: ""),
            -bill.discountPaise, highlight = true
        )
    }
    BillLine("Delivery fee", bill.deliveryFeePaise)
    if (bill.packagingPaise > 0) BillLine("Packaging", bill.packagingPaise)
    if (bill.platformFeePaise > 0) BillLine("Platform fee", bill.platformFeePaise)
    if (bill.taxPaise > 0) BillLine("Taxes (GST)", bill.taxPaise)
    if (bill.tipPaise > 0) BillLine("Rider tip", bill.tipPaise)
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(tokens.border)
    )
    Spacer(Modifier.height(8.dp))
    BillLine("Grand total", bill.grandTotalPaise, bold = true)
}
