package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = SoftIndigo,
    onSecondary = SlateText,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = OnIndigoContainer,
    tertiary = CoralPower,
    onTertiary = OnCoralPower,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = OnCoralContainer,
    background = ObsidianBg,
    onBackground = SlateText,
    surface = ObsidianSurface,
    onSurface = SlateText,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianSurfaceVariant,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = OceanCyan,
    onPrimary = AlabasterSurface,
    primaryContainer = OceanCyanContainer,
    onPrimaryContainer = DeepSlateText,
    secondary = SoftIndigo,
    onSecondary = AlabasterSurface,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = OnIndigoContainer,
    tertiary = LightCoralPower,
    onTertiary = AlabasterSurface,
    tertiaryContainer = LightCoralContainer,
    onTertiaryContainer = DeepSlateText,
    background = AlabasterBg,
    onBackground = DeepSlateText,
    surface = AlabasterSurface,
    onSurface = DeepSlateText,
    surfaceVariant = AlabasterVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLow = AlabasterSurface,
    surfaceContainer = AlabasterBg,
    surfaceContainerHigh = AlabasterVariant,
    outline = LightOutline,
    outlineVariant = AlabasterVariant,
  )

val TouchVolShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun TouchVolTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = TouchVolTypography,
    shapes = TouchVolShapes,
    content = content,
  )
}
