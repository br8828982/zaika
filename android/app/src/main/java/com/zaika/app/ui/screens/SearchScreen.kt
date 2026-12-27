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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaika.app.data.MenuItemDto
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.AddStepper
import com.zaika.app.ui.components.EmptyState
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.LoadingState
import com.zaika.app.ui.components.RestaurantWideCard
import com.zaika.app.ui.components.SectionTitle
import com.zaika.app.ui.components.VegMark
import com.zaika.app.ui.components.ZaikaChip
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    state: UiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onRestaurantClick: (String) -> Unit,
    onCustomiseDish: (MenuItemDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
            // Focus is a nicety, never a crash.
        }
    }
    // Debounced live search.
    LaunchedEffect(query) {
        if (query.isBlank()) {
            viewModel.clearSearch()
        } else {
            delay(450)
            viewModel.search(query)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ZaikaSpacing.sm, end = ZaikaSpacing.screenPadding,
                    top = ZaikaSpacing.md, bottom = ZaikaSpacing.sm
                ),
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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Restaurant name or a dish…") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = tokens.primary)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close, contentDescription = "Clear search",
                            tint = tokens.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { query = "" }
                        )
                    } else {
                        Icon(
                            Icons.Filled.Mic, contentDescription = "Voice search (coming soon)",
                            tint = tokens.accent, modifier = Modifier.size(22.dp)
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.search(query) }),
                shape = RoundedCornerShape(ZaikaRadius.pill),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = tokens.surface,
                    unfocusedContainerColor = tokens.surface,
                    focusedBorderColor = tokens.primary,
                    unfocusedBorderColor = tokens.border,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )
        }

        when {
            query.isBlank() -> SearchHome(state, viewModel, onPick = { query = it })
            state.searchLoading -> LoadingState("Searching the menu…")
            state.searchError != null ->
                ErrorState(state.searchError, onRetry = { viewModel.search(query) })
            state.searchResult != null -> {
                val result = state.searchResult
                if (result.restaurants.isEmpty() && result.dishes.isEmpty()) {
                    EmptyState(
                        "Nothing found for \"${result.query}\"",
                        "Try a dish like biryani or momos, or a restaurant name."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (result.restaurants.isNotEmpty()) {
                            item { SectionTitle("Restaurants") }
                            items(result.restaurants, key = { "r-" + it.id }) { restaurant ->
                                RestaurantWideCard(
                                    restaurant = restaurant,
                                    onClick = { onRestaurantClick(restaurant.slug) },
                                    modifier = Modifier.padding(horizontal = ZaikaSpacing.screenPadding)
                                )
                            }
                        }
                        if (result.dishes.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(6.dp))
                                SectionTitle("Dishes")
                            }
                            items(result.dishes, key = { "d-" + it.id }) { dish ->
                                DishSearchRow(
                                    dish = dish,
                                    quantity = viewModel.cartQuantityFor(dish.id),
                                    onOpenRestaurant = {
                                        dish.restaurant?.slug?.let(onRestaurantClick)
                                    },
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
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHome(state: UiState, viewModel: AppViewModel, onPick: (String) -> Unit) {
    val tokens = LocalZaikaTokens.current
    LazyColumn(
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.recentSearches.isNotEmpty()) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZaikaSpacing.screenPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Your recent searches",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearRecentSearches() }) {
                        Text("Clear", color = tokens.primary)
                    }
                }
            }
            item {
                Column(
                    Modifier.padding(horizontal = ZaikaSpacing.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.recentSearches.forEach { recent ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ZaikaRadius.button))
                                .background(tokens.card)
                                .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.button))
                                .clickable { onPick(recent) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.History, contentDescription = null,
                                tint = tokens.textSecondary, modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                recent, style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }
        }
        if (state.categories.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                SectionTitle("What's on your mind?")
            }
            item {
                val rows = state.categories.chunked(3)
                Column(
                    Modifier.padding(horizontal = ZaikaSpacing.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { category ->
                                val image = state.restaurants.firstOrNull {
                                    it.cuisines.any { c ->
                                        c.equals(category.name, ignoreCase = true)
                                    }
                                }?.imageUrl
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(ZaikaRadius.card))
                                        .background(tokens.surfaceVariant)
                                        .clickable { onPick(category.name) }
                                ) {
                                    if (image != null) {
                                        AsyncImage(
                                            model = image,
                                            contentDescription = category.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.38f))
                                        )
                                    }
                                    Text(
                                        category.name.replaceFirstChar { it.uppercase() },
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                    )
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            SectionTitle("Popular right now")
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = ZaikaSpacing.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("biryani", "momos", "pizza").forEach { term ->
                    ZaikaChip(label = term.replaceFirstChar { it.uppercase() }) { onPick(term) }
                }
            }
        }
    }
}

@Composable
private fun DishSearchRow(
    dish: MenuItemDto,
    quantity: Int,
    onOpenRestaurant: () -> Unit,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = dish.imageUrl,
            contentDescription = dish.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.surfaceVariant)
                .clickable { onOpenRestaurant() }
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VegMark(dish.vegType)
                Spacer(Modifier.width(6.dp))
                Text(
                    dish.name, style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary, maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            dish.restaurant?.let {
                Text(
                    it.name, style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onOpenRestaurant() }
                )
            }
            Text(
                formatPaise(dish.pricePaise),
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary, fontWeight = FontWeight.Bold
            )
        }
        AddStepper(
            quantity = quantity,
            enabled = dish.isAvailable && (dish.restaurant?.isOpen ?: true),
            customisable = dish.isCustomisable,
            onAdd = onAdd,
            onIncrement = onIncrement,
            onDecrement = onDecrement
        )
    }
}
