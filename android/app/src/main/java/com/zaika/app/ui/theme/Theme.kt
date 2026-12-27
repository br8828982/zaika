package com.zaika.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Zaika design tokens. Brand: deep maroon + amber on cream (light) /
 * near-black warm charcoal (dark, first-class). Original identity,
 * matching the backend admin palette.
 */
object ZaikaColors {
    val Maroon = Color(0xFF7F1D2D)
    val MaroonDark = Color(0xFF5F1421)
    val MaroonBright = Color(0xFFA62B3F)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0xFFFBBF24)
    val Cream = Color(0xFFFFF8F0)
    val VegGreen = Color(0xFF1E8E3E)
    val RatingGreen = Color(0xFF24963F)
    val NonVegBrown = Color(0xFF8D3B2F)
    val EggAmber = Color(0xFFD97706)
}

data class ZaikaTokens(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val card: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val chipBackground: Color,
    val skeleton: Color
)

private val DarkTokens = ZaikaTokens(
    isDark = true,
    background = Color(0xFF14100E),
    surface = Color(0xFF1D1815),
    surfaceVariant = Color(0xFF2A2320),
    card = Color(0xFF211B18),
    border = Color(0xFF38302B),
    textPrimary = Color(0xFFF7F0E8),
    textSecondary = Color(0xFFB8ABA0),
    primary = ZaikaColors.MaroonBright,
    onPrimary = Color.White,
    accent = ZaikaColors.Amber,
    chipBackground = Color(0xFF2A2320),
    skeleton = Color(0xFF2E2723)
)

private val LightTokens = ZaikaTokens(
    isDark = false,
    background = ZaikaColors.Cream,
    surface = Color.White,
    surfaceVariant = Color(0xFFF5EAD9),
    card = Color.White,
    border = Color(0xFFE8DCC8),
    textPrimary = Color(0xFF1C1917),
    textSecondary = Color(0xFF6B5D52),
    primary = ZaikaColors.Maroon,
    onPrimary = Color.White,
    accent = Color(0xFFB45309),
    chipBackground = Color.White,
    skeleton = Color(0xFFEFE3D2)
)

val LocalZaikaTokens = staticCompositionLocalOf { DarkTokens }

object ZaikaSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screenPadding = 16.dp
    val minTouchTarget = 48.dp
}

object ZaikaRadius {
    val chip = 10.dp
    val button = 12.dp
    val card = 16.dp
    val sheet = 24.dp
    val pill = 999.dp
}

private val ZaikaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp, lineHeight = 38.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 14.sp, lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp, lineHeight = 14.sp
    )
)

@Composable
fun ZaikaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val tokens = if (darkTheme) DarkTokens else LightTokens
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            secondary = tokens.accent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceVariant,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.border,
            error = Color(0xFFF87171)
        )
    } else {
        lightColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            secondary = tokens.accent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceVariant,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.border,
            error = Color(0xFFB3261E)
        )
    }
    CompositionLocalProvider(LocalZaikaTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, typography = ZaikaTypography, content = content)
    }
}
