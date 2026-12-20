package com.riftwise.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.riftwise.app.data.model.AppDarkThemePreset

// Clean Drakewise Graphite Core Tokens (default)
val GraphiteObsidian = Color(0xFF0B0B0C)
val GraphiteSurfaceNav = Color(0xFF111113)
val GraphiteScale = Color(0xFF1C1C1E)
val GraphiteScaleHigh = Color(0xFF2C2C2E)
val GraphiteScaleHighest = Color(0xFF343437)
val GraphiteEmber = Color(0xFF2FBF71)
val GraphiteEmberBright = Color(0xFF4AD88B)
val GraphiteEmberDeep = Color(0xFF1F8F52)
val GraphiteOcean = Color(0xFF4C9BFF)
val GraphiteOceanSoft = Color(0xFF75B2FF)
val GraphiteHextech = Color(0xFF8E7CFF)

// Backward-Compatible Aliases (mapped to clean Drakewise Graphite tokens)
val HextechObsidian = GraphiteObsidian
val HextechNavy = GraphiteSurfaceNav
val HextechSurface = GraphiteScale
val HextechSurfaceHigh = GraphiteScaleHigh
val HextechSurfaceHighest = GraphiteScaleHighest
val HextechGold = GraphiteEmber
val HextechGoldBright = GraphiteEmberBright
val HextechGoldMuted = GraphiteEmberDeep
val ArcaneCyan = GraphiteOcean
val ArcaneCyanSoft = GraphiteOceanSoft
val RetroMagenta = Color(0xFFFF5A4F)

// Default Text Tokens (Graphite)
val TextPrimaryLight = Color(0xFFF5F5F7)
val TextSecondaryLight = Color(0xFFC7CCD6)
val TextMutedLight = Color(0xFF9A9AA0)

// Tactical Semantic Colors (Drakewise Clean)
val AdvantageEmerald = Color(0xFF2FBF71)
val ThreatCrimson = Color(0xFFFF5A4F)
val WarningAmber = Color(0xFFE9A825)
val SkillViolet = Color(0xFF8E7CFF)

// Subtle Hairline Neutral Outline Tokens
val HextechOutline = Color(0xFF3A3A3D)
val HextechOutlineHighContrast = Color(0xFF2FBF71)

data class RiftThemePalette(
  val preset: AppDarkThemePreset,
  val isLight: Boolean,
  val background: Color,
  val surfaceNavy: Color,
  val surface: Color,
  val surfaceHigh: Color,
  val surfaceHighest: Color,
  val heroTopTint: Color,
  val primary: Color,
  val primaryBright: Color,
  val primaryMuted: Color,
  val onPrimary: Color,
  val primaryContainer: Color,
  val onPrimaryContainer: Color,
  val secondary: Color,
  val secondarySoft: Color,
  val onSecondary: Color,
  val secondaryContainer: Color,
  val onSecondaryContainer: Color,
  val tertiary: Color,
  val onTertiary: Color,
  val outline: Color,
  val outlineVariant: Color,
  val outlineHighContrast: Color,
  val textPrimary: Color = TextPrimaryLight,
  val textSecondary: Color = TextSecondaryLight,
  val textMuted: Color = TextMutedLight,
  val win: Color = AdvantageEmerald,
  val loss: Color = ThreatCrimson,
)

fun riftPaletteFor(preset: AppDarkThemePreset): RiftThemePalette =
  when (preset) {
    // 1. Clean Graphite (Drakewise default: near-black, graphite cards, emerald accent)
    AppDarkThemePreset.GRAPHITE ->
      RiftThemePalette(
        preset = preset,
        isLight = false,
        background = GraphiteObsidian,
        surfaceNavy = GraphiteSurfaceNav,
        surface = GraphiteScale,
        surfaceHigh = GraphiteScaleHigh,
        surfaceHighest = GraphiteScaleHighest,
        heroTopTint = Color(0xFF1A221E),
        primary = GraphiteEmber,
        primaryBright = GraphiteEmberBright,
        primaryMuted = GraphiteEmberDeep,
        onPrimary = Color.White,
        primaryContainer = Color(0xFF173D2A),
        onPrimaryContainer = Color(0xFFBFF3D4),
        secondary = GraphiteOcean,
        secondarySoft = GraphiteOceanSoft,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF172B47),
        onSecondaryContainer = Color(0xFFCFE4FF),
        tertiary = GraphiteHextech,
        onTertiary = Color.White,
        outline = HextechOutline,
        outlineVariant = Color(0xFF2A2A2D),
        outlineHighContrast = HextechOutlineHighContrast,
        textPrimary = Color(0xFFF5F5F7),
        textSecondary = Color(0xFFC7CCD6),
        textMuted = Color(0xFF9A9AA0),
        win = Color(0xFF2FBF71),
        loss = Color(0xFFFF5A4F),
      )

    // 2. Vintage Terracotta (Earth-Tone Clay, Sand & Deep Charcoal)
    AppDarkThemePreset.VINTAGE_TERRACOTTA ->
      RiftThemePalette(
        preset = preset,
        isLight = false,
        background = Color(0xFF13110F),
        surfaceNavy = Color(0xFF1A1714),
        surface = Color(0xFF221F1A),
        surfaceHigh = Color(0xFF2C2722),
        surfaceHighest = Color(0xFF38322B),
        heroTopTint = Color(0xFF28211B),
        primary = Color(0xFFE09F3E),
        primaryBright = Color(0xFFF4A261),
        primaryMuted = Color(0xFFA86F2D),
        onPrimary = Color(0xFF1C1103),
        primaryContainer = Color(0xFF2E2012),
        onPrimaryContainer = Color(0xFFFFE5B8),
        secondary = Color(0xFFC85A32),
        secondarySoft = Color(0xFFDD7853),
        onSecondary = Color(0xFF1A0A04),
        secondaryContainer = Color(0xFF331B12),
        onSecondaryContainer = Color(0xFFFFDBCF),
        tertiary = Color(0xFFD4A373),
        onTertiary = Color(0xFF241505),
        outline = Color(0xFF3D352D),
        outlineVariant = Color(0xFF29231D),
        outlineHighContrast = Color(0xFFE09F3E),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFECEEF2),
        textMuted = Color(0xFFC5CBD4),
        win = Color(0xFF52B788),
        loss = Color(0xFFD9534F),
      )

    // 3. Basalt & Sandstone (True Basalt Charcoal, Desert Bone & Weathered Bronze)
    AppDarkThemePreset.BASALT_SANDSTONE ->
      RiftThemePalette(
        preset = preset,
        isLight = false,
        background = Color(0xFF0A0A0C),
        surfaceNavy = Color(0xFF111215),
        surface = Color(0xFF181A1F),
        surfaceHigh = Color(0xFF22242B),
        surfaceHighest = Color(0xFF2D3039),
        heroTopTint = Color(0xFF191B22),
        primary = Color(0xFFD4C7B0),
        primaryBright = Color(0xFFEDE4D3),
        primaryMuted = Color(0xFF9E927D),
        onPrimary = Color(0xFF141310),
        primaryContainer = Color(0xFF2A261F),
        onPrimaryContainer = Color(0xFFF5EFE3),
        secondary = Color(0xFFA67C52),
        secondarySoft = Color(0xFFC49669),
        onSecondary = Color(0xFF170F06),
        secondaryContainer = Color(0xFF2E1F11),
        onSecondaryContainer = Color(0xFFFFDEBF),
        tertiary = Color(0xFFCBD5E1),
        onTertiary = Color(0xFF0D1117),
        outline = Color(0xFF2F323B),
        outlineVariant = Color(0xFF1E2026),
        outlineHighContrast = Color(0xFFD4C7B0),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFECEEF2),
        textMuted = Color(0xFFC5CBD4),
        win = Color(0xFF52B788),
        loss = Color(0xFFD9534F),
      )
  }
