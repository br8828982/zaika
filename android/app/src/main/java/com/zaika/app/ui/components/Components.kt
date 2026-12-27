package com.zaika.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zaika.app.data.RestaurantCard
import com.zaika.app.data.formatPaise
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaColors
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing

/** Indian veg / non-veg / egg mark: bordered square with a dot (or triangle). */
@Composable
fun VegMark(vegType: String, modifier: Modifier = Modifier) {
    val color = when (vegType.uppercase()) {
        "VEG" -> ZaikaColors.VegGreen
        "EGG" -> ZaikaColors.EggAmber
        else -> ZaikaColors.NonVegBrown
    }
    Box(
        modifier = modifier
            .size(16.dp)
            .border(1.5.dp, color, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun RatingPill(rating: Double, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ZaikaColors.RatingGreen)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (rating > 0) String.format("%.1f", rating) else "New",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(2.dp))
        Icon(
            Icons.Filled.Star, contentDescription = null,
            tint = Color.White, modifier = Modifier.size(11.dp)
        )
    }
}

/** ADD button that morphs into a − qty + stepper. */
@Composable
fun AddStepper(
    quantity: Int,
    enabled: Boolean = true,
    customisable: Boolean = false,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    AnimatedContent(
        targetState = quantity > 0,
        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
        label = "addStepper",
        modifier = modifier
    ) { inCart ->
        if (!inCart) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .width(84.dp)
                        .clip(RoundedCornerShape(ZaikaRadius.button))
                        .background(if (enabled) tokens.primary else tokens.surfaceVariant)
                        .clickable(enabled = enabled) { onAdd() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "ADD", color = tokens.onPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Icon(
                            Icons.Filled.Add, contentDescription = null,
                            tint = tokens.onPrimary, modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (customisable) {
                    Text(
                        "Customisable", color = tokens.textSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .width(96.dp)
                    .clip(RoundedCornerShape(ZaikaRadius.button))
                    .background(tokens.primary),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StepperButton(Icons.Filled.Remove, "Remove one", onDecrement)
                Text(
                    quantity.toString(), color = tokens.onPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
                StepperButton(Icons.Filled.Add, "Add one more", onIncrement)
            }
        }
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 36.dp)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun ZaikaChip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(ZaikaRadius.pill))
            .background(if (selected) tokens.primary else tokens.chipBackground)
            .border(
                1.dp,
                if (selected) tokens.primary else tokens.border,
                RoundedCornerShape(ZaikaRadius.pill)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) tokens.onPrimary else tokens.textPrimary,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.45f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "shimmerAlpha"
    )
    Box(
        modifier = modifier
            .alpha(alpha)
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.skeleton)
    )
}

@Composable
fun RestaurantGridSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = ZaikaSpacing.screenPadding)) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    Column(Modifier.weight(1f)) {
                        ShimmerBox(Modifier.fillMaxWidth().aspectRatio(1.05f))
                        Spacer(Modifier.height(8.dp))
                        ShimmerBox(Modifier.fillMaxWidth(0.85f).height(14.dp))
                        Spacer(Modifier.height(6.dp))
                        ShimmerBox(Modifier.fillMaxWidth(0.55f).height(12.dp))
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            message, style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Something's not cooking",
            style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
        Spacer(Modifier.height(14.dp))
        Button(onClick = onRetry) { Text("Retry") }
    }
}

@Composable
fun LoadingState(message: String = "Warming up the tandoor…", modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = tokens.accent)
        Spacer(Modifier.height(14.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
    }
}

/** Compact card used in the 3-column recommended grid. */
@Composable
fun RestaurantGridCard(
    restaurant: RestaurantCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    Column(
        modifier = modifier.clickable { onClick() }
    ) {
        Box {
            AsyncImage(
                model = restaurant.imageUrl,
                contentDescription = restaurant.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .clip(RoundedCornerShape(ZaikaRadius.card))
                    .background(tokens.surfaceVariant)
            )
            // Offer overlay on a top scrim.
            if (!restaurant.offerText.isNullOrBlank()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(topStart = ZaikaRadius.card, topEnd = ZaikaRadius.card))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        restaurant.offerText,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!restaurant.isOpen) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Closed", color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            RatingPill(
                rating = restaurant.ratingAvg,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 6.dp, y = 8.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            restaurant.name,
            style = MaterialTheme.typography.titleSmall,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            val fast = restaurant.etaMinutes <= 35
            Icon(
                if (fast) Icons.Filled.Bolt else Icons.Filled.Schedule,
                contentDescription = null,
                tint = if (fast) ZaikaColors.VegGreen else tokens.textSecondary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                "${restaurant.etaMinutes} mins",
                style = MaterialTheme.typography.bodySmall,
                color = if (fast) ZaikaColors.VegGreen else tokens.textSecondary
            )
        }
        Text(
            restaurant.cuisines.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } },
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (restaurant.isDemo) {
            Text(
                "Demo", style = MaterialTheme.typography.labelSmall,
                color = tokens.accent
            )
        }
    }
}

/** Wide card used in search results / all-restaurants list. */
@Composable
fun RestaurantWideCard(
    restaurant: RestaurantCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalZaikaTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ZaikaRadius.card))
            .background(tokens.card)
            .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = restaurant.imageUrl,
            contentDescription = restaurant.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.surfaceVariant)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    restaurant.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (restaurant.isPureVeg) {
                    Spacer(Modifier.width(6.dp))
                    VegMark("VEG")
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingPill(restaurant.ratingAvg)
                Spacer(Modifier.width(6.dp))
                Text(
                    "(${restaurant.ratingCount}) · ${restaurant.etaMinutes} mins",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                "${restaurant.cuisines.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }} · ${restaurant.area}",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${formatPaise(restaurant.costForTwoPaise)} for two" +
                    if (restaurant.isOpen) "" else " · Closed",
                style = MaterialTheme.typography.bodySmall,
                color = if (restaurant.isOpen) tokens.textSecondary else MaterialTheme.colorScheme.error
            )
            if (!restaurant.offerText.isNullOrBlank()) {
                Text(
                    restaurant.offerText,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    val tokens = LocalZaikaTokens.current
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        color = tokens.textPrimary,
        modifier = modifier.padding(horizontal = ZaikaSpacing.screenPadding)
    )
}
