package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CatrinDarkColorScheme = darkColorScheme(
    primary = CatrinGoldBright,
    onPrimary = CatrinInk,
    primaryContainer = CatrinPanelElevated,
    onPrimaryContainer = CatrinGoldLight,
    secondary = CatrinGold,
    onSecondary = CatrinInk,
    secondaryContainer = CatrinCharcoal,
    onSecondaryContainer = CatrinGoldLight,
    tertiary = CatrinWarmGray,
    onTertiary = CatrinInk,
    background = CatrinInk,
    onBackground = CatrinCream,
    surface = CatrinPanel,
    onSurface = CatrinCream,
    surfaceVariant = CatrinPanelElevated,
    onSurfaceVariant = CatrinMuted,
    outline = CatrinLine,
    outlineVariant = CatrinLineSubtle,
    error = CatrinError,
    onError = CatrinInk
)

val CatrinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CatrinBarberTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CatrinDarkColorScheme,
        typography = CatrinTypography,
        shapes = CatrinShapes,
        content = content
    )
}
