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

private val LightColorScheme = lightColorScheme(
    primary = GalleryBlue,
    onPrimary = Color.White,
    primaryContainer = GalleryBlueContainer,
    onPrimaryContainer = DeepSlateInk,
    secondary = WarmBrassGold,
    onSecondary = GalleryNight,
    secondaryContainer = Color(0xFFFFF3D6),
    onSecondaryContainer = Color(0xFF2B1D00),
    tertiary = WarmWalnut,
    onTertiary = Color.White,
    background = CanvasAlabaster,
    onBackground = DeepSlateInk,
    surface = StudioCardWhite,
    onSurface = DeepSlateInk,
    surfaceVariant = Color(0xFFE7ECEB),
    onSurfaceVariant = MutedSlate,
    outline = SoftStoneBorder,
    outlineVariant = Color(0xFFE5EAE9),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF64B5F6),
    onPrimary = GalleryNight,
    primaryContainer = Color(0xFF0E3E61),
    onPrimaryContainer = GalleryBlueContainer,
    secondary = WarmBrassGold,
    onSecondary = GalleryNight,
    secondaryContainer = BrassGoldContainer,
    onSecondaryContainer = Color(0xFFFFE09E),
    tertiary = Color(0xFFD3A888),
    onTertiary = GalleryNight,
    background = GalleryObsidian,
    onBackground = Color(0xFFECEFF1),
    surface = Color(0xFF151A24),
    onSurface = Color(0xFFECEFF1),
    surfaceVariant = Color(0xFF202736),
    onSurfaceVariant = Color(0xFF9FB0B5),
    outline = Color(0xFF2E384A),
    outlineVariant = Color(0xFF232B3A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val FrameShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FrameMemoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FrameShapes,
        content = content
    )
}
