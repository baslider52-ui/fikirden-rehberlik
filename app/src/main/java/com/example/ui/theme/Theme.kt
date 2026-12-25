package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = RoyalBlueDark,
    secondary = NavyDeep,
    onSecondary = PureWhite,
    secondaryContainer = IceBlue,
    onSecondaryContainer = NavyDeep,
    tertiary = IndigoAccent,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFEEF2FF),
    onTertiaryContainer = IndigoAccent,
    background = CanvasWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = IceBlue,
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

object SemanticColors {
    @Composable
    fun successContent(): Color = SuccessGreen

    @Composable
    fun successContainer(): Color = SuccessContainer

    @Composable
    fun onSuccessContainer(): Color = OnSuccessContainer

    @Composable
    fun warningContent(): Color = WarningAmber

    @Composable
    fun warningContainer(): Color = WarningContainer

    @Composable
    fun onWarningContainer(): Color = OnWarningContainer
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Her zaman parlak, temiz beyaz açık tema kullanır; cihaz karanlık modda olsa bile
 * uygulamanın arka planı beyaz ve yüksek okunabilirlikte kalır.
 */
@Composable
fun FikirdenTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
