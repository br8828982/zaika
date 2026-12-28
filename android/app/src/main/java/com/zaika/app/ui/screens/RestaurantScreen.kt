package com.zaika.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaika.app.data.MenuItemDto
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.AddStepper
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.RatingPill
import com.zaika.app.ui.components.VegMark
import com.zaika.app.ui.components.ZaikaChip
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing

@Composable
fun RestaurantScreen(
    slug: String,
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onCustomiseDish: (MenuItemDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    var vegOnly by remember(slug) { mutableStateOf(false) }
    var eggOnly by remember(slug) { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.detailLoading -> LoadingState("Opening the menu…")
            state.detailError != null ->
                ErrorState(state.detailError, onRetry = { viewModel.loadRestaurant(slug) })
            state.detail != null -> {
                val detail = state.detail
                val restaurant = detail.restaurant
                LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
                    item {
                        Box {
                            AsyncImage(
                                model = restaurant.imageUrl,
                                contentDescription = restaurant.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.9f)
                                    .background(tokens.surfaceVariant)
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.9f)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
                                        )
                                    )
                            )
                            if (!restaurant.isOpen) {
                                Box(
                                    Modifier
                                        .matchParentSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Closed right now", color = Color.White,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Column(
                            Modifier.padding(
                                horizontal = ZaikaSpacing.screenPadding,
                                vertical = ZaikaSpacing.md
                            )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    restaurant.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (restaurant.isPureVeg) VegMark("VEG")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                restaurant.cuisines.joinToString(", ") {
                                    it.replaceFirstChar { c -> c.uppercase() }
                                } + " · " + restaurant.area + ", " + restaurant.city,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RatingPill(restaurant.ratingAvg)
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        "${restaurant.ratingCount} ratings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.Schedule, contentDescription = null,
                                        tint = tokens.textSecondary, modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${restaurant.etaMinutes} mins",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Text(
                                    "${formatPaise(restaurant.costForTwoPaise)} for two",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            if (restaurant.openingTime.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Open ${restaurant.openingTime} – ${restaurant.closingTime}" +
                                        (restaurant.fssaiNumber?.let { " · FSSAI $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            if (!restaurant.offerText.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(ZaikaRadius.button))
                                        .background(tokens.surfaceVariant)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.LocalOffer, contentDescription = null,
                                        tint = tokens.accent, modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        restaurant.offerText,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.textPrimary
                                    )
                                }
                            }
                            if (restaurant.isDemo) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Demo restaurant — labelled demo data, not a real business.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.accent
                                )
                            }
                            Spacer(Modifier.height(ZaikaSpacing.md))
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ZaikaChip("Veg only", selected = vegOnly) {
                                    vegOnly = !vegOnly
                                    if (vegOnly) eggOnly = false
                                }
                                ZaikaChip("Egg", selected = eggOnly) {
                                    eggOnly = !eggOnly
                                    if (eggOnly) vegOnly = false
                                }
                                ZaikaChip("Bestsellers", selected = false) { }
                            }
                        }
                    }
                    detail.categories.forEach { category ->
                        val dishes = category.items.filter { dish ->
                            when {
                                vegOnly -> dish.vegType.equals("VEG", ignoreCase = true)
                                eggOnly -> dish.vegType.equals("EGG", ignoreCase = true)
                                else -> true
                            }
                        }
                        if (dishes.isNotEmpty()) {
                            item(key = "cat-" + category.id) {
                                Text(
                                    category.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.padding(
                                        start = ZaikaSpacing.screenPadding,
                                        end = ZaikaSpacing.screenPadding,
                                        top = ZaikaSpacing.lg, bottom = ZaikaSpacing.sm
                                    )
                                )
                            }
                            items(dishes, key = { dish -> "dish-" + category.id + "-" + dish.id }) { dish ->
                                DishRow(
                                    dish = dish,
                                    quantity = viewModel.cartQuantityFor(dish.id),
                                    restaurantOpen = restaurant.isOpen,
                                    onAdd = {
                                        if (dish.isCustomisable) onCustomiseDish(dish)
                                        else viewModel.addToCart(dish)
                                    },
                                    onIncrement = {
                                        if (dish.isCustomisable) onCustomiseDish(dish)
                                        else viewModel.changeDishQuantity(dish.id, 1)
                                    },
                                    onDecrement = { viewModel.changeDishQuantity(dish.id, -1) }
                                )
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ZaikaSpacing.screenPadding)
                                        .height(1.dp)
                                        .background(tokens.border)
                                )
                            }
                        }
                    }
                }
            }
        }
        // Floating back button over hero / content.
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 12.dp)
                .size(ZaikaSpacing.minTouchTarget)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun DishRow(
    dish: MenuItemDto,
    quantity: Int,
    restaurantOpen: Boolean,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding, vertical = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VegMark(dish.vegType)
                if (dish.isBestseller) {
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Bolt, contentDescription = null,
                            tint = tokens.accent, modifier = Modifier.size(13.dp)
                        )
                        Text(
                            "Bestseller", style = MaterialTheme.typography.labelMedium,
                            color = tokens.accent, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                dish.name, style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            if (dish.ratingAvg > 0) {
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Star, contentDescription = null,
                        tint = ZaikaColors.RatingGreen, modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        "${String.format("%.1f", dish.ratingAvg)} (${dish.ratingCount})",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZaikaColors.RatingGreen
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatPaise(dish.pricePaise),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary, fontWeight = FontWeight.Bold
                )
                if (dish.mrpPaise != null && dish.mrpPaise > dish.pricePaise) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        formatPaise(dish.mrpPaise),
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = tokens.textSecondary
                    )
                }
            }
            if (dish.description.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    dish.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            if (!dish.isAvailable) {
                Spacer(Modifier.height(5.dp))
                Text(
                    "Out of stock", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                AsyncImage(
                    model = dish.imageUrl,
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 128.dp, height = 112.dp)
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.surfaceVariant)
                )
                AddStepper(
                    quantity = quantity,
                    enabled = dish.isAvailable && restaurantOpen,
                    customisable = dish.isCustomisable,
                    onAdd = onAdd,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 16.dp)
                )
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

/** Variant + add-on picker sheet for customisable dishes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomiseDishSheet(
    dish: MenuItemDto,
    onDismiss: () -> Unit,
    onConfirm: (variantId: String?, addonIds: List<String>) -> Unit
) {
    val tokens = LocalZaikaTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedVariant by remember(dish.id) {
        mutableStateOf(dish.variants.firstOrNull()?.id)
    }
    var selectedAddons by remember(dish.id) { mutableStateOf<Set<String>>(emptySet()) }

    val variantDelta = dish.variants.firstOrNull { it.id == selectedVariant }?.priceDeltaPaise ?: 0
    val addonsTotal = dish.addonGroups.flatMap { it.addons }
        .filter { it.id in selectedAddons }.sumOf { it.pricePaise }
    val total = dish.pricePaise + variantDelta + addonsTotal

    val valid = dish.addonGroups.all { group ->
        val chosen = group.addons.count { it.id in selectedAddons }
        val min = if (group.isRequired) maxOf(group.minSelect, 1) else group.minSelect
        chosen in min..group.maxSelect
    } && (dish.variants.isEmpty() || selectedVariant != null)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        shape = RoundedCornerShape(topStart = ZaikaRadius.sheet, topEnd = ZaikaRadius.sheet)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VegMark(dish.vegType)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        dish.name, style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary, modifier = Modifier.weight(1f)
                    )
                    Text(
                        formatPaise(dish.pricePaise),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                }
                if (dish.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        dish.description, style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                Spacer(Modifier.height(ZaikaSpacing.md))
            }
            if (dish.variants.isNotEmpty()) {
                item {
                    Text(
                        "Choose a variant",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                }
                items(dish.variants, key = { "variant-" + it.id }) { variant ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ZaikaRadius.button))
                            .clickable { selectedVariant = variant.id }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedVariant == variant.id,
                            onClick = { selectedVariant = variant.id },
                            colors = RadioButtonDefaults.colors(selectedColor = tokens.primary)
                        )
                        Text(
                            variant.name, style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary, modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (variant.priceDeltaPaise == 0) formatPaise(dish.pricePaise)
                            else "+ " + formatPaise(variant.priceDeltaPaise),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
            dish.addonGroups.forEach { group ->
                item(key = "group-" + group.id) {
                    Spacer(Modifier.height(ZaikaSpacing.sm))
                    Text(
                        group.name + when {
                            group.isRequired -> " (required)"
                            group.maxSelect > 1 -> " (up to ${group.maxSelect})"
                            else -> ""
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                }
                items(group.addons, key = { addon -> "addon-" + group.id + "-" + addon.id }) { addon ->
                    val checked = addon.id in selectedAddons
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ZaikaRadius.button))
                            .clickable {
                                selectedAddons = if (checked) {
                                    selectedAddons - addon.id
                                } else {
                                    val chosenInGroup = group.addons.count { it.id in selectedAddons }
                                    if (group.maxSelect == 1) {
                                        (selectedAddons - group.addons.map { it.id }.toSet()) + addon.id
                                    } else if (chosenInGroup < group.maxSelect) {
                                        selectedAddons + addon.id
                                    } else {
                                        selectedAddons
                                    }
                                }
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = tokens.primary)
                        )
                        VegMark(addon.vegType)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            addon.name, style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary, modifier = Modifier.weight(1f)
                        )
                        Text(
                            "+ " + formatPaise(addon.pricePaise),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(ZaikaSpacing.lg))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(ZaikaRadius.button))
                        .background(if (valid) tokens.primary else tokens.surfaceVariant)
                        .clickable(enabled = valid) {
                            onConfirm(selectedVariant, selectedAddons.toList())
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Add item · ${formatPaise(total)}",
                        color = if (valid) tokens.onPrimary else tokens.textSecondary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
