package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EsportsDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = Color(0xFF003642),
    onPrimaryContainer = Color(0xFFB3F7FF),
    secondary = NeonPurple,
    onSecondary = IceWhite,
    secondaryContainer = Color(0xFF331552),
    onSecondaryContainer = Color(0xFFEBD6FF),
    tertiary = AmberGold,
    onTertiary = ObsidianBlack,
    tertiaryContainer = Color(0xFF3E2A00),
    onTertiaryContainer = Color(0xFFFFE08A),
    background = ObsidianBlack,
    onBackground = IceWhite,
    surface = CarbonSurface,
    onSurface = IceWhite,
    surfaceVariant = TacticalCard,
    onSurfaceVariant = SlateText,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = TacticalCard,
    surfaceContainerHigh = TacticalCardElevated,
    outline = TacticalBorder,
    outlineVariant = Color(0xFF1D253B),
    error = CrimsonAlert,
    onError = ObsidianBlack,
    errorContainer = Color(0xFF470B1A),
    onErrorContainer = Color(0xFFFFD6DD)
)

val EsportsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BgmiProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EsportsDarkColorScheme,
        typography = Typography,
        shapes = EsportsShapes,
        content = content
    )
}
