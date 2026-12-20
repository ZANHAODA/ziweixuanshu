package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val CelestialDarkColorScheme = darkColorScheme(
    primary = ImperialGold,
    onPrimary = OnImperialGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = OnGoldContainer,
    secondary = CeladonJade,
    onSecondary = OnCeladon,
    secondaryContainer = CeladonContainer,
    onSecondaryContainer = OnCeladonContainer,
    tertiary = CinnabarRed,
    onTertiary = OnCinnabar,
    tertiaryContainer = CinnabarContainer,
    onTertiaryContainer = OnCinnabarContainer,
    background = ObsidianVoid,
    onBackground = XuanParchmentText,
    surface = ObsidianSurface,
    onSurface = XuanParchmentText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = XuanMutedText,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CinnabarRed,
    onError = OnCinnabar,
    errorContainer = CinnabarContainer,
    onErrorContainer = OnCinnabarContainer,
)

private val CelestialShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZiWeiXuanShuTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalAstroColors provides AstroColorPalette()
    ) {
        MaterialTheme(
            colorScheme = CelestialDarkColorScheme,
            typography = AppTypography,
            shapes = CelestialShapes,
            content = content
        )
    }
}
