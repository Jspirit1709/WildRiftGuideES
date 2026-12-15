package com.riftwise.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.riftwise.app.data.model.AppDarkThemePreset

// Modern Retro Hextech Arcade Dark Tokens (Deep Cyber Slate + Arcade Grid)
val HextechObsidian = Color(0xFF090D16)
val HextechNavy = Color(0xFF0D1424)
val HextechSurface = Color(0xFF121B30)
val HextechSurfaceHigh = Color(0xFF1A2642)
val HextechSurfaceHighest = Color(0xFF223254)

// Arcade Sunfire Gold & Neon Hextech Cyan + Retro Synth Magenta
val HextechGold = Color(0xFFF59E0B)
val HextechGoldBright = Color(0xFFFDE047)
val HextechGoldMuted = Color(0xFFB45309)
val ArcaneCyan = Color(0xFF00F0FF)
val ArcaneCyanSoft = Color(0xFF0AC8E8)
val RetroMagenta = Color(0xFFFF007F)

// Clean High-Readability Text Tokens
val TextPrimaryLight = Color(0xFFF3F6FA)
val TextSecondaryLight = Color(0xFFCBD5E1)
val TextMutedLight = Color(0xFF8E9DB5)

// Tactical Semantic Colors (High-Contrast Retro Arcade)
val AdvantageEmerald = Color(0xFF34D399)
val ThreatCrimson = Color(0xFFFF4D6D)
val WarningAmber = Color(0xFFFBBF24)
val SkillViolet = Color(0xFFFF3D9A)

// Hairline Neutral & Neon Outline Tokens
val HextechOutline = Color(0xFF243456)
val HextechOutlineHighContrast = Color(0xFF00F0FF)

data class RiftThemePalette(
  val preset: AppDarkThemePreset,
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
)

fun riftPaletteFor(preset: AppDarkThemePreset): RiftThemePalette =
  when (preset) {
    // 1. Modern Retro Hextech Arcade (Neon Cyan + Arcade Gold + Synth Magenta on Deep Cyber Slate)
    AppDarkThemePreset.HEXTECH_OBSIDIAN ->
      RiftThemePalette(
        preset = preset,
        background = HextechObsidian,
        surfaceNavy = HextechNavy,
        surface = HextechSurface,
        surfaceHigh = HextechSurfaceHigh,
        surfaceHighest = HextechSurfaceHighest,
        heroTopTint = Color(0xFF13203B),
        primary = ArcaneCyanSoft,
        primaryBright = ArcaneCyan,
        primaryMuted = Color(0xFF0891B2),
        onPrimary = Color(0xFF04131A),
        primaryContainer = Color(0xFF0E293D),
        secondary = HextechGold,
        secondarySoft = HextechGoldBright,
        onSecondary = Color(0xFF1A1002),
        secondaryContainer = Color(0xFF2B200B),
        onSecondaryContainer = Color(0xFFFEF3C7),
        tertiary = SkillViolet,
        onTertiary = Color(0xFF240615),
        outline = HextechOutline,
        outlineVariant = Color(0xFF1A2540),
        outlineHighContrast = HextechOutlineHighContrast,
      )

    // 2. Matte Dusk Slate + Soft Periwinkle
    AppDarkThemePreset.VOID_ABYSS ->
      RiftThemePalette(
        preset = preset,
        background = Color(0xFF09090E),
        surfaceNavy = Color(0xFF101119),
        surface = Color(0xFF161824),
        surfaceHigh = Color(0xFF1F2232),
        surfaceHighest = Color(0xFF292D42),
        heroTopTint = Color(0xFF181A2A),
        primary = Color(0xFFA799E8),
        primaryBright = Color(0xFFD9D2FF),
        primaryMuted = Color(0xFF7B6DC4),
        onPrimary = Color(0xFF120D26),
        primaryContainer = Color(0xFF23203A),
        secondary = Color(0xFF67D4EF),
        secondarySoft = Color(0xFF4BB4CF),
        onSecondary = Color(0xFF061921),
        secondaryContainer = Color(0xFF172733),
        onSecondaryContainer = Color(0xFFD8F3FB),
        tertiary = Color(0xFFD6A8C4),
        onTertiary = Color(0xFF210E19),
        outline = Color(0xFF2C2F44),
        outlineVariant = Color(0xFF1E2030),
        outlineHighContrast = Color(0xFF8C7EE0),
      )

    // 3. Matte Forest Charcoal + Soft Mint Emerald
    AppDarkThemePreset.SHADOW_EMERALD ->
      RiftThemePalette(
        preset = preset,
        background = Color(0xFF070B0A),
        surfaceNavy = Color(0xFF0D1311),
        surface = Color(0xFF131C19),
        surfaceHigh = Color(0xFF1B2622),
        surfaceHighest = Color(0xFF24322D),
        heroTopTint = Color(0xFF12211C),
        primary = Color(0xFF4CD49A),
        primaryBright = Color(0xFF9DF0CB),
        primaryMuted = Color(0xFF349F72),
        onPrimary = Color(0xFF051C12),
        primaryContainer = Color(0xFF142C23),
        secondary = Color(0xFF67D4EF),
        secondarySoft = Color(0xFF47B1CC),
        onSecondary = Color(0xFF061A20),
        secondaryContainer = Color(0xFF16272E),
        onSecondaryContainer = Color(0xFFD9F3FA),
        tertiary = Color(0xFFD6BA7A),
        onTertiary = Color(0xFF1A1406),
        outline = Color(0xFF273731),
        outlineVariant = Color(0xFF1A2621),
        outlineHighContrast = Color(0xFF5CE0A8),
      )

    // 4. Pure OLED Black + Refined Brushed Gold
    AppDarkThemePreset.TACTICAL_CARBON ->
      RiftThemePalette(
        preset = preset,
        background = Color(0xFF000000),
        surfaceNavy = Color(0xFF0A0B0F),
        surface = Color(0xFF12141B),
        surfaceHigh = Color(0xFF1B1E27),
        surfaceHighest = Color(0xFF242834),
        heroTopTint = Color(0xFF151820),
        primary = Color(0xFFE2C27D),
        primaryBright = Color(0xFFF5E5B8),
        primaryMuted = Color(0xFFA38A53),
        onPrimary = Color(0xFF140F05),
        primaryContainer = Color(0xFF292317),
        secondary = Color(0xFF38BDF8),
        secondarySoft = Color(0xFF0EA5E9),
        onSecondary = Color(0xFF061621),
        secondaryContainer = Color(0xFF142330),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = Color(0xFFCBD5E1),
        onTertiary = Color(0xFF0D1117),
        outline = Color(0xFF2A2E39),
        outlineVariant = Color(0xFF1B1E26),
        outlineHighContrast = Color(0xFFE2C27D),
      )
  }
