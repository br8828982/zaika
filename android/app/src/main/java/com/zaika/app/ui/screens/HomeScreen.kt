package com.zaika.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaika.app.data.BannerDto
import com.zaika.app.ui.AppViewModel
import com.zaika.app.ui.SortOption
import com.zaika.app.ui.UiState
import com.zaika.app.ui.components.ErrorState
import com.zaika.app.ui.components.RestaurantGridCard
import com.zaika.app.ui.components.RestaurantGridSkeleton
import com.zaika.app.ui.components.SectionTitle
import com.zaika.app.ui.components.ZaikaChip
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.delay

private val SearchHints = listOf("biryani", "momos", "pizza", "thali", "rolls", "desserts")

@Composable
fun HomeScreen(
    state: UiState,
    viewModel: AppViewModel,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onRestaurantClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 150.dp)
    ) {
        item {
            HomeHeader(state, onProfileClick)
            SearchBarRow(state, viewModel, onSearchClick)
            Spacer(Modifier.height(ZaikaSpacing.md))
        }
        if (state.banners.isNotEmpty()) {
            item {
                BannerCarousel(state.banners) { slug ->
                    if (slug != null) onRestaurantClick(slug)
                }
                Spacer(Modifier.height(ZaikaSpacing.lg))
            }
        }
        if (state.categories.isNotEmpty()) {
            item {
                SectionTitle("What's on your mind?")
                Spacer(Modifier.height(ZaikaSpacing.sm))
                CategoryRow(state, viewModel)
                Spacer(Modifier.height(ZaikaSpacing.lg))
            }
        }
        item {
            FilterRow(state, viewModel)
            Spacer(Modifier.height(ZaikaSpacing.lg))
            SectionTitle(
                when {
                    state.selectedCategory != null ->
                        state.selectedCategory.replaceFirstChar { it.uppercase() } + " near you"
                    state.vegMode -> "Pure veg near you"
                    else -> "Recommended for you"
                }
            )
            Spacer(Modifier.height(ZaikaSpacing.md))
        }
        item {
            when {
                state.homeLoading && state.restaurants.isEmpty() -> RestaurantGridSkeleton()
                state.homeError != null && state.restaurants.isEmpty() ->
                    ErrorState(state.homeError, onRetry = { viewModel.loadHome() })
                state.restaurants.isEmpty() -> Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZaikaSpacing.screenPadding)
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.card)
                        .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
                        .padding(20.dp)
                ) {
                    Text(
                        "No restaurants match right now. Try clearing filters or Veg Mode.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                else -> {
                    val rows = state.restaurants.chunked(3)
                    Column(
                        modifier = Modifier.padding(horizontal = ZaikaSpacing.screenPadding),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { restaurant ->
                                    RestaurantGridCard(
                                        restaurant = restaurant,
                                        onClick = { onRestaurantClick(restaurant.slug) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(state: UiState, onProfileClick: () -> Unit) {
    val tokens = LocalZaikaTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = ZaikaSpacing.screenPadding, end = ZaikaSpacing.screenPadding,
                top = ZaikaSpacing.md, bottom = ZaikaSpacing.sm
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.LocationOn, contentDescription = null,
            tint = tokens.primary, modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Deliver to",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    Icons.Filled.KeyboardArrowDown, contentDescription = null,
                    tint = tokens.textPrimary, modifier = Modifier.size(20.dp)
                )
            }
            Text(
                "Set your location at checkout",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(ZaikaSpacing.minTouchTarget)
                .clip(CircleShape)
                .background(tokens.surfaceVariant)
                .clickable { onProfileClick() },
            contentAlignment = Alignment.Center
        ) {
            if (state.isLoggedIn && !state.userName.isNullOrBlank()) {
                Text(
                    (state.userName.firstOrNull()?.uppercase() ?: "?"),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.primary, fontWeight = FontWeight.ExtraBold
                )
            } else {
                Icon(
                    Icons.Filled.AccountCircle, contentDescription = "Profile",
                    tint = tokens.textSecondary, modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchBarRow(state: UiState, viewModel: AppViewModel, onSearchClick: () -> Unit) {
    val tokens = LocalZaikaTokens.current
    var hintIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2600)
            hintIndex = (hintIndex + 1) % SearchHints.size
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ZaikaSpacing.screenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(ZaikaRadius.pill))
                .background(tokens.surface)
                .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.pill))
                .clickable { onSearchClick() }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Search, contentDescription = null,
                tint = tokens.primary, modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            AnimatedContent(
                targetState = SearchHints[hintIndex],
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "searchHint"
            ) { hint ->
                Text(
                    "Search \"$hint\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.textSecondary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Filled.Mic, contentDescription = "Voice search (coming soon)",
                tint = tokens.accent, modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "VEG", style = MaterialTheme.typography.labelSmall,
                color = ZaikaColors.VegGreen, fontWeight = FontWeight.ExtraBold
            )
            Switch(
                checked = state.vegMode,
                onCheckedChange = { viewModel.setVegMode(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ZaikaColors.VegGreen,
                    uncheckedThumbColor = tokens.textSecondary,
                    uncheckedTrackColor = tokens.surfaceVariant
                )
            )
        }
    }
}

@Composable
private fun BannerCarousel(banners: List<BannerDto>, onBannerClick: (String?) -> Unit) {
    val tokens = LocalZaikaTokens.current
    var index by remember(banners.size) { mutableIntStateOf(0) }
    LaunchedEffect(banners.size) {
        if (banners.size > 1) {
            while (true) {
                delay(4000)
                index = (index + 1) % banners.size
            }
        }
    }
    val banner = banners[index.coerceIn(0, banners.lastIndex)]
    Column(Modifier.padding(horizontal = ZaikaSpacing.screenPadding)) {
        AnimatedContent(
            targetState = banner,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "banner"
        ) { current ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.6f)
                    .clip(RoundedCornerShape(ZaikaRadius.card))
                    .background(tokens.surfaceVariant)
                    .clickable { onBannerClick(current.restaurant?.slug) }
            ) {
                AsyncImage(
                    model = current.imageUrl,
                    contentDescription = current.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                )
                Column(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp)
                        .fillMaxWidth(0.72f)
                ) {
                    Text(
                        current.title, color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold, maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (current.subtitle.isNotBlank()) {
                        Text(
                            current.subtitle, color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(ZaikaRadius.pill))
                            .background(ZaikaColors.Amber)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "Order now", color = Color(0xFF3B2503),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        if (banners.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                banners.forEachIndexed { i, _ ->
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (i == index) 18.dp else 7.dp, 7.dp)
                            .clip(RoundedCornerShape(ZaikaRadius.pill))
                            .background(if (i == index) tokens.primary else tokens.border)
                            .clickable { index = i }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(state: UiState, viewModel: AppViewModel) {
    val tokens = LocalZaikaTokens.current
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ZaikaSpacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CategoryTile(
            label = "All",
            selected = state.selectedCategory == null,
            imageUrl = null
        ) { viewModel.selectCategory(null) }
        state.categories.forEach { category ->
            // Tile image comes from a matching restaurant when available.
            val image = state.restaurants.firstOrNull {
                it.cuisines.any { c -> c.equals(category.name, ignoreCase = true) }
            }?.imageUrl
            CategoryTile(
                label = category.name.replaceFirstChar { it.uppercase() },
                selected = state.selectedCategory == category.name,
                imageUrl = image
            ) {
                viewModel.selectCategory(
                    if (state.selectedCategory == category.name) null else category.name
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    label: String,
    selected: Boolean,
    imageUrl: String?,
    onClick: () -> Unit
) {
    val tokens = LocalZaikaTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable { onClick() }
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(tokens.surfaceVariant)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) tokens.primary else tokens.border,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl, contentDescription = label,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    (label.firstOrNull()?.uppercase() ?: "?"),
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.primary, fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) tokens.primary else tokens.textPrimary,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .width(28.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(ZaikaRadius.pill))
                .background(if (selected) tokens.primary else Color.Transparent)
        )
    }
}

@Composable
private fun FilterRow(state: UiState, viewModel: AppViewModel) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ZaikaSpacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SortOption.entries.forEach { option ->
            ZaikaChip(
                label = option.label,
                selected = state.sort == option,
                onClick = { viewModel.selectSort(option) }
            )
        }
        ZaikaChip(
            label = "Pure Veg",
            selected = state.vegMode,
            onClick = { viewModel.setVegMode(!state.vegMode) }
        )
    }
}
