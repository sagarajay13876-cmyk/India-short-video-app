package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AppDarkColorScheme = darkColorScheme(
    primary = SaffronFlame,
    onPrimary = CrispWhite,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = CrispWhite,
    secondary = ElectricCoral,
    onSecondary = CrispWhite,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = CrispWhite,
    tertiary = PeacockCyan,
    onTertiary = ObsidianBg,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = CrispWhite,
    background = ObsidianBg,
    onBackground = CrispWhite,
    surface = MidnightSurface,
    onSurface = CrispWhite,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = MutedLavender,
    outline = MidnightBorder,
    outlineVariant = SubtleSlate,
    error = ErrorCrimson,
    onError = CrispWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IndiaShortVideoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AppDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
