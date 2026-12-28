package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SightlineDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = InkOnCyan,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = ElectricCyan,
    secondary = DeepSapphire,
    onSecondary = InkPrimary,
    secondaryContainer = SlateSurfaceElevated,
    onSecondaryContainer = InkPrimary,
    tertiary = AmberNotice,
    onTertiary = InkOnAmber,
    tertiaryContainer = AmberNoticeDim,
    onTertiaryContainer = AmberNotice,
    background = ObsidianCanvas,
    onBackground = InkPrimary,
    surface = ObsidianCanvas,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianCanvas,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceElevated,
    surfaceContainerHighest = SlateSurfaceHighest,
    outline = SlateBorder,
    outlineVariant = SlateBorderSoft,
    error = CoralAlert,
    onError = ObsidianDeep,
    errorContainer = CoralAlertDim,
    onErrorContainer = CoralAlert,
)

val SightlineShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SightlineTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SightlineDarkColorScheme,
        typography = SightlineTypography,
        shapes = SightlineShapes,
        content = content,
    )
}
