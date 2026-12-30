package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMix = androidx.compose.ui.graphics.Color(0xFF1C2332)

private val ExtremeDarkColorScheme = darkColorScheme(
    primary = AtmosCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = AtmosCyanContainer,
    onPrimaryContainer = AtmosCyan,
    secondary = DolbyGold,
    onSecondary = ObsidianVoid,
    secondaryContainer = DolbyGoldContainer,
    onSecondaryContainer = DolbyGold,
    tertiary = CinemaPlatinum,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = CinemaPlatinum,
    surface = ObsidianSurface,
    onSurface = CinemaPlatinum,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = CinemaSilver,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ColorMix,
    outline = ObsidianBorderStrong,
    outlineVariant = ObsidianBorder,
    error = CinemaError,
    onError = ObsidianVoid,
)

val ExtremeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ExtremePlayerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ExtremeDarkColorScheme,
        typography = ExtremeTypography,
        shapes = ExtremeShapes,
        content = content,
    )
}
