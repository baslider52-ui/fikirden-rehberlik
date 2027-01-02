package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LocalIsDarkTheme = compositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = NavyDeep,
    secondary = RoyalBlue,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFEFF6FF),
    onSecondaryContainer = RoyalBlueDark,
    tertiary = TealAccent,
    onTertiary = PureWhite,
    tertiaryContainer = TealSoft,
    onTertiaryContainer = TealDark,
    background = IceBlue,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = IceBlue,
    surfaceContainerHigh = SurfaceMuted,
    surfaceContainerHighest = OutlineSubtle,
    outline = OutlineLight,
    outlineVariant = OutlineSubtle,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0A1D37),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0A192F),
    secondaryContainer = Color(0xFF172B46),
    onSecondaryContainer = Color(0xFFD6E6FA),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF134E4A),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF111B2E),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1B2840),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF080E1A),
    surfaceContainerLow = Color(0xFF0F1828),
    surfaceContainer = Color(0xFF142033),
    surfaceContainerHigh = Color(0xFF1B2A42),
    surfaceContainerHighest = Color(0xFF243652),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E2D45),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

object SemanticColors {
    @Composable
    fun successContent(): Color = if (LocalIsDarkTheme.current) Color(0xFF4ADE80) else SuccessGreen

    @Composable
    fun successContainer(): Color = if (LocalIsDarkTheme.current) Color(0xFF14532D) else SuccessContainer

    @Composable
    fun onSuccessContainer(): Color = if (LocalIsDarkTheme.current) Color(0xFFDCFCE7) else OnSuccessContainer

    @Composable
    fun warningContent(): Color = if (LocalIsDarkTheme.current) Color(0xFFFBBF24) else WarningAmber

    @Composable
    fun warningContainer(): Color = if (LocalIsDarkTheme.current) Color(0xFF451A03) else WarningContainer

    @Composable
    fun onWarningContainer(): Color = if (LocalIsDarkTheme.current) Color(0xFFFEF3C7) else OnWarningContainer
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FikirdenTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
