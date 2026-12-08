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

private val NeoPrecisionDarkColorScheme =
  darkColorScheme(
    primary = VermilionPrimary,
    onPrimary = Color.White,
    primaryContainer = VermilionContainerDark,
    onPrimaryContainer = VermilionOnContainerDark,
    secondary = TealSecondaryDark,
    onSecondary = Color(0xFF002520),
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = TealOnContainerDark,
    tertiary = IvoryInk,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = IvoryInk,
    surface = ObsidianSurface,
    onSurface = IvoryInk,
    surfaceVariant = KeyDarkUtility,
    onSurfaceVariant = SlateMutedDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = KeyDarkDigit,
    surfaceContainer = DisplayDarkSurface,
    surfaceContainerHigh = KeyDarkUtility,
    surfaceContainerHighest = Color(0xFF353B47),
    outline = SlateMutedDark,
    outlineVariant = OutlineDark,
    error = ErrorDark,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFB4AB),
  )

private val NeoPrecisionLightColorScheme =
  lightColorScheme(
    primary = VermilionPrimary,
    onPrimary = Color.White,
    primaryContainer = VermilionContainerLight,
    onPrimaryContainer = VermilionOnContainerLight,
    secondary = TealSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = TealOnContainerLight,
    tertiary = CarbonInk,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = CarbonInk,
    surface = AlabasterSurface,
    onSurface = CarbonInk,
    surfaceVariant = KeyLightUtility,
    onSurfaceVariant = SlateMutedLight,
    surfaceContainerLowest = KeyLightDigit,
    surfaceContainerLow = KeyLightDigit,
    surfaceContainer = DisplayLightSurface,
    surfaceContainerHigh = KeyLightUtility,
    surfaceContainerHighest = Color(0xFFCCC6BA),
    outline = SlateMutedLight,
    outlineVariant = OutlineLight,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002),
  )

val CalculatorShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun CalculatorTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) NeoPrecisionDarkColorScheme else NeoPrecisionLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = CalculatorTypography,
    shapes = CalculatorShapes,
    content = content,
  )
}
