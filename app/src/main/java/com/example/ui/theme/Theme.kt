package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = NavyDeep,
    secondary = NavyDeep,
    onSecondary = PureWhite,
    secondaryContainer = IceBlue,
    onSecondaryContainer = NavyMid,
    tertiary = SkyBlue,
    onTertiary = NavyDeep,
    tertiaryContainer = IceBlue,
    onTertiaryContainer = NavyDeep,
    background = CanvasWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = IceBlue,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = ColorSurfaceLow,
    surfaceContainer = IceBlue,
    surfaceContainerHigh = SkyBlueSoft,
    surfaceContainerHighest = OutlineLight,
    outline = OutlineLight,
    outlineVariant = OutlineSubtle,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorCrimson
)

private val ColorSurfaceLow get() = androidx.compose.ui.graphics.Color(0xFFF8FAFE)

private val DarkColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = NavyDeep,
    primaryContainer = RoyalBlueDark,
    onPrimaryContainer = PureWhite,
    secondary = RoyalBlue,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = SkyBlueSoft,
    onTertiary = NavyDeep,
    background = DarkSurface,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceElevated,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurfaceElevated,
    surfaceContainer = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceHigh,
    error = androidx.compose.ui.graphics.Color(0xFFFF8A80),
    onError = DarkSurface,
    errorContainer = androidx.compose.ui.graphics.Color(0xFF5A1616),
    onErrorContainer = PureWhite
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FikirdenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
