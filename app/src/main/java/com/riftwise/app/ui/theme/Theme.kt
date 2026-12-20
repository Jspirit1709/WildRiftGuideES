package com.riftwise.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.riftwise.app.core.AppStrings
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.IconSizePreset

val LocalUserPrefs = staticCompositionLocalOf { UserPreferences() }
val LocalUiStrings = staticCompositionLocalOf { AppStrings.get(AppLanguage.TH) }
val LocalInGameMiniMode = staticCompositionLocalOf { false }
val LocalRiftPalette =
  staticCompositionLocalOf { riftPaletteFor(AppDarkThemePreset.GRAPHITE) }
val LocalIconSizePreset = staticCompositionLocalOf { IconSizePreset.COMPACT }

/**
 * Clean Drakewise-style subtle border: soft accent hairline by default, or stronger outline when
 * High Contrast Cards is enabled.
 */
@Composable
fun minimalSurfaceBorder(
  accentColor: Color? = null,
  width: Dp = 1.dp,
): BorderStroke {
  val highContrast = LocalUserPrefs.current.highContrastCards
  val palette = LocalRiftPalette.current
  if (!highContrast) {
    return BorderStroke(
      width = 1.dp,
      color = (accentColor ?: palette.outline).copy(alpha = if (accentColor != null) 0.28f else 0.45f),
    )
  }
  return BorderStroke(
    width = width,
    color = accentColor?.copy(alpha = 0.78f) ?: palette.outlineHighContrast,
  )
}

private fun buildColorScheme(palette: RiftThemePalette, highContrast: Boolean) =
  if (palette.isLight) {
    lightColorScheme(
      primary = palette.primary,
      onPrimary = palette.onPrimary,
      primaryContainer = palette.primaryContainer,
      onPrimaryContainer = palette.onPrimaryContainer,
      secondary = palette.secondary,
      onSecondary = palette.onSecondary,
      secondaryContainer = palette.secondaryContainer,
      onSecondaryContainer = palette.onSecondaryContainer,
      tertiary = palette.tertiary,
      onTertiary = palette.onTertiary,
      background = palette.background,
      onBackground = palette.textPrimary,
      surface = palette.surfaceNavy,
      onSurface = palette.textPrimary,
      surfaceVariant = palette.surfaceHigh,
      onSurfaceVariant = palette.textSecondary,
      surfaceContainerLow = palette.surfaceNavy,
      surfaceContainer = palette.surface,
      surfaceContainerHigh = palette.surfaceHigh,
      surfaceContainerHighest = palette.surfaceHighest,
      outline = if (highContrast) palette.outlineHighContrast else palette.outline,
      outlineVariant = if (highContrast) palette.primaryMuted else palette.outlineVariant,
      error = palette.loss,
      onError = Color.White,
    )
  } else {
    darkColorScheme(
      primary = palette.primary,
      onPrimary = palette.onPrimary,
      primaryContainer = palette.primaryContainer,
      onPrimaryContainer = palette.onPrimaryContainer,
      secondary = palette.secondary,
      onSecondary = palette.onSecondary,
      secondaryContainer = palette.secondaryContainer,
      onSecondaryContainer = palette.onSecondaryContainer,
      tertiary = palette.tertiary,
      onTertiary = palette.onTertiary,
      background = palette.background,
      onBackground = palette.textPrimary,
      surface = palette.surfaceNavy,
      onSurface = palette.textPrimary,
      surfaceVariant = palette.surface,
      onSurfaceVariant = palette.textSecondary,
      surfaceContainerLow = palette.surfaceNavy,
      surfaceContainer = palette.surface,
      surfaceContainerHigh = palette.surfaceHigh,
      surfaceContainerHighest = palette.surfaceHighest,
      outline = if (highContrast) palette.outlineHighContrast else palette.outline,
      outlineVariant = if (highContrast) palette.primaryMuted else palette.outlineVariant,
      error = palette.loss,
      onError = Color.White,
    )
  }

private val DrakewiseShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
  )

@Composable
fun RiftCompanionTheme(
  preferences: UserPreferences = UserPreferences(),
  inGameMiniMode: Boolean = preferences.inGameMiniMode,
  content: @Composable () -> Unit,
) {
  val strings = AppStrings.get(preferences.language)
  val palette = riftPaletteFor(preferences.darkThemePreset)
  val colorScheme = buildColorScheme(palette, preferences.highContrastCards)
  val typography = createScaledTypography(preferences.fontScaleMultiplier, preferences.fontPreset)

  CompositionLocalProvider(
    LocalUserPrefs provides preferences,
    LocalUiStrings provides strings,
    LocalInGameMiniMode provides inGameMiniMode,
    LocalRiftPalette provides palette,
    LocalIconSizePreset provides preferences.iconSizePreset,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = DrakewiseShapes,
      content = content,
    )
  }
}
