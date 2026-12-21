package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RoyalColorScheme = darkColorScheme(
    primary = BrassPrimary,
    onPrimary = VelvetDeep,
    primaryContainer = BrassDeep,
    onPrimaryContainer = IvoryText,
    secondary = LudoGreenBase,
    onSecondary = IvoryText,
    secondaryContainer = VelvetCardElevated,
    onSecondaryContainer = IvoryText,
    tertiary = InfoSky,
    onTertiary = VelvetDeep,
    background = VelvetDeep,
    onBackground = IvoryText,
    surface = VelvetSurface,
    onSurface = IvoryText,
    surfaceVariant = VelvetCard,
    onSurfaceVariant = IvoryMuted,
    outline = VelvetOutline,
    outlineVariant = VelvetCardElevated,
    error = DangerCoral,
    onError = VelvetDeep,
)

private val RoyalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RoyalLudoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RoyalColorScheme,
        typography = AppTypography,
        shapes = RoyalShapes,
        content = content,
    )
}
