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
  primary = HeritageTeal,
  onPrimary = Color.White,
  primaryContainer = HeritageTealContainer,
  onPrimaryContainer = OnHeritageTealContainer,
  secondary = NusantaraTerracotta,
  onSecondary = Color.White,
  secondaryContainer = NusantaraTerracottaContainer,
  onSecondaryContainer = OnNusantaraTerracottaContainer,
  tertiary = CivicEmerald,
  onTertiary = Color.White,
  tertiaryContainer = CivicEmeraldContainer,
  onTertiaryContainer = OnCivicEmeraldContainer,
  error = CivicCrimson,
  onError = Color.White,
  errorContainer = CivicCrimsonContainer,
  onErrorContainer = OnCivicCrimsonContainer,
  background = WarmSandBackground,
  onBackground = WarmInk,
  surface = WarmCardSurface,
  onSurface = WarmInk,
  surfaceVariant = WarmSubtleSurface,
  onSurfaceVariant = WarmMutedInk,
  outline = WarmOutline,
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = HeritageTealContainer,
  secondary = DarkSecondary,
  onSecondary = DarkOnSecondary,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = NusantaraTerracottaContainer,
  tertiary = DarkTertiary,
  onTertiary = DarkOnTertiary,
  tertiaryContainer = Color(0xFF005136),
  onTertiaryContainer = CivicEmeraldContainer,
  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
  errorContainer = Color(0xFF93000A),
  onErrorContainer = Color(0xFFFFDAD6),
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
)

val WargaRtShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun WargaRtTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = WargaRtShapes,
    content = content,
  )
}
