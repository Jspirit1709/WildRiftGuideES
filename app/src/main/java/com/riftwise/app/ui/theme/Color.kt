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

    // 2. Midnight Blue (Drakewise: deep navy, blue accent, cyan for allies)
    AppDarkThemePreset.MIDNIGHT ->
      RiftThemePalette(
        preset = preset,
        isLight = false,
        background = Color(0xFF0A0E17),
        surfaceNavy = Color(0xFF0F1522),
        surface = Color(0xFF141B2A),
        surfaceHigh = Color(0xFF1E2738),
        surfaceHighest = Color(0xFF28334A),
        heroTopTint = Color(0xFF162238),
        primary = Color(0xFF3D8BFF),
        primaryBright = Color(0xFF69A6FF),
        primaryMuted = Color(0xFF2A62B8),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF15305A),
        onPrimaryContainer = Color(0xFFCFE1FF),
        secondary = Color(0xFF34C6D6),
        secondarySoft = Color(0xFF66D8E4),
        onSecondary = Color(0xFF062126),
        secondaryContainer = Color(0xFF12333A),
        onSecondaryContainer = Color(0xFFC8F3F7),
        tertiary = Color(0xFFA48BFF),
        onTertiary = Color.White,
        outline = Color(0xFF33405A),
        outlineVariant = Color(0xFF222B3C),
        outlineHighContrast = Color(0xFF3D8BFF),
        textPrimary = Color(0xFFEEF2F8),
        textSecondary = Color(0xFFC3CEE3),
        textMuted = Color(0xFF8D97AB),
        win = Color(0xFF3CCB7F),
        loss = Color(0xFFFF5D6C),
      )

    // 3. Pearl Light (Drakewise: light grey background, white cards, green accent)
    AppDarkThemePreset.PEARL ->
      RiftThemePalette(
        preset = preset,
        isLight = true,
        background = Color(0xFFF2F3F5),
        surfaceNavy = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFE8EAEE),
        surfaceHighest = Color(0xFFDDE0E6),
        heroTopTint = Color(0xFFEAF7EF),
        primary = Color(0xFF12A150),
        primaryBright = Color(0xFF0B7A3B),
        primaryMuted = Color(0xFF0B7A3B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD3F2DF),
        onPrimaryContainer = Color(0xFF0B3D20),
        secondary = Color(0xFF1A73E8),
        secondarySoft = Color(0xFF4285F4),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDCE8FC),
        onSecondaryContainer = Color(0xFF0F3A75),
        tertiary = Color(0xFF6A4BE0),
        onTertiary = Color.White,
        outline = Color(0xFFC9CDD3),
        outlineVariant = Color(0xFFE1E3E7),
        outlineHighContrast = Color(0xFF12A150),
        textPrimary = Color(0xFF15171A),
        textSecondary = Color(0xFF3C4043),
        textMuted = Color(0xFF5F6368),
        win = Color(0xFF12A150),
        loss = Color(0xFFD93025),
      )
  }
