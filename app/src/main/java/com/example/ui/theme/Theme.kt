package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SignalHackDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = TextOnNeon,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = CoreEmerald,
    onSecondary = TextOnNeon,
    secondaryContainer = CoreEmeraldDim,
    onSecondaryContainer = TextPrimary,
    tertiary = CoreGold,
    onTertiary = TextOnNeon,
    tertiaryContainer = HazardAmberDim,
    onTertiaryContainer = TextPrimary,
    background = CyberVoid,
    onBackground = TextPrimary,
    surface = CyberSurface,
    onSurface = TextPrimary,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = HazardCrimson,
    onError = TextPrimary,
    errorContainer = HazardCrimsonDeep,
    onErrorContainer = TextPrimary,
    outline = CyberGridBorderBright,
    outlineVariant = CyberGridBorder,
)

private val SignalHackShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun SignalHackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SignalHackDarkScheme,
        typography = SignalHackTypography,
        shapes = SignalHackShapes,
        content = content,
    )
}
