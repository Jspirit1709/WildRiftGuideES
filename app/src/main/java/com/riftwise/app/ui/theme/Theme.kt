package com.riftwise.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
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
  staticCompositionLocalOf { riftPaletteFor(AppDarkThemePreset.HEXTECH_OBSIDIAN) }
val LocalIconSizePreset = staticCompositionLocalOf { IconSizePreset.COMPACT }

/**
 * Returns null by default for borderless layered dark-gray surfaces, or a clean accessible outline
 * when the user explicitly enables High Contrast Cards.
 */
@Composable
fun minimalSurfaceBorder(
  accentColor: Color? = null,
  width: Dp = 1.dp,
): BorderStroke? {
  val highContrast = LocalUserPrefs.current.highContrastCards
  val palette = LocalRiftPalette.current
  if (!highContrast) {
    return if (palette.preset == AppDarkThemePreset.HEXTECH_OBSIDIAN) {
      BorderStroke(
        width = 0.8.dp,
        color = (accentColor ?: palette.outline).copy(alpha = if (accentColor != null) 0.42f else 0.55f),
      )
    } else {
      null
    }
  }
  return BorderStroke(
    width = width,
    color = accentColor?.copy(alpha = 0.78f) ?: palette.outlineHighContrast,
  )
}

private fun buildColorScheme(palette: RiftThemePalette, highContrast: Boolean) =
  darkColorScheme(
    primary = palette.primary,
    onPrimary = palette.onPrimary,
    primaryContainer = palette.primaryContainer,
    onPrimaryContainer = palette.primaryBright,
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
    onSurfaceVariant = palette.textMuted,
    surfaceContainerLow = palette.surfaceNavy,
    surfaceContainer = palette.surface,
    surfaceContainerHigh = palette.surfaceHigh,
    surfaceContainerHighest = palette.surfaceHighest,
    outline = if (highContrast) palette.outlineHighContrast else palette.outline,
    outlineVariant = if (highContrast) palette.primaryMuted else palette.outlineVariant,
    error = ThreatCrimson,
    onError = Color.White,
  )

private val HextechShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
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
      shapes = HextechShapes,
      content = content,
    )
  }
}
