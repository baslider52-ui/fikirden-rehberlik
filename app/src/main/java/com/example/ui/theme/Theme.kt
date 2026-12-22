package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ColorSurfaceLow = Color(0xFFF8FAFE)
private val DarkPrimaryBlue = Color(0xFF74AEFF)
private val DarkPrimaryContainer = Color(0xFF1A3A73)
private val DarkOnPrimaryContainer = Color(0xFFEAF2FF)
private val DarkSecondaryContainer = Color(0xFF142A52)
private val DarkOnSecondaryContainer = Color(0xFFE2ECFF)
private val DarkErrorColor = Color(0xFFFF8A80)
private val DarkErrorContainer = Color(0xFF5A1616)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = NavyDeep,
    secondary = NavyDeep,
    onSecondary = PureWhite,
    secondaryContainer = IceBlue,
    onSecondaryContainer = NavyDeep,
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

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryBlue,
    onPrimary = NavyDeep,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkPrimaryBlue,
    onSecondary = NavyDeep,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = SkyBlueSoft,
    onTertiary = NavyDeep,
    tertiaryContainer = DarkSecondaryContainer,
    onTertiaryContainer = DarkOnSecondaryContainer,
    background = DarkSurface,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceElevated,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurfaceElevated,
    surfaceContainer = DarkSurfaceHigh,
    surfaceContainerHigh = DarkPrimaryContainer,
    surfaceContainerHighest = DarkOutline,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceHigh,
    error = DarkErrorColor,
    onError = DarkSurface,
    errorContainer = DarkErrorContainer,
    onErrorContainer = PureWhite
)

object SemanticColors {
    @Composable
    fun successContent(): Color =
        if (isSystemInDarkTheme()) Color(0xFF6EE7B7) else SuccessGreen

    @Composable
    fun successContainer(): Color =
        if (isSystemInDarkTheme()) Color(0xFF0E3B2B) else SuccessContainer

    @Composable
    fun onSuccessContainer(): Color =
        if (isSystemInDarkTheme()) Color(0xFFD1FAE5) else Color(0xFF064E3B)

    @Composable
    fun warningContent(): Color =
        if (isSystemInDarkTheme()) Color(0xFFFCD34D) else WarningAmber

    @Composable
    fun warningContainer(): Color =
        if (isSystemInDarkTheme()) Color(0xFF422C06) else WarningContainer

    @Composable
    fun onWarningContainer(): Color =
        if (isSystemInDarkTheme()) Color(0xFFFEF3C7) else Color(0xFF78350F)
}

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
