package com.riftwise.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.riftwise.app.data.model.AppDarkThemePreset

// OnePlus Games 10.32 Inspired Dark Tokens (Deep Carbon Slate & Cyber Neon Blue)
val HextechObsidian = Color(0xFF0A0D12)
val HextechNavy = Color(0xFF10151E)
val HextechSurface = Color(0xFF161C28)
val HextechSurfaceHigh = Color(0xFF1E2636)
val HextechSurfaceHighest = Color(0xFF283246)

// OnePlus Cyber Neon Blue Accents + Muted Champion Gold (retained for mastery badges)
val HextechGold = Color(0xFFD8B979)
val HextechGoldBright = Color(0xFFEFE0BA)
val HextechGoldMuted = Color(0xFF9B8352)
val ArcaneCyan = Color(0xFF00D4FF)
val ArcaneCyanSoft = Color(0xFF14B8E8)

// Clean High-Readability Text Tokens
val TextPrimaryLight = Color(0xFFF3F6FA)
val TextSecondaryLight = Color(0xFFCBD5E1)
val TextMutedLight = Color(0xFF8C9AB0)

// Clean OxygenOS Tactical Semantic Colors
val AdvantageEmerald = Color(0xFF34D399)
val ThreatCrimson = Color(0xFFF87171)
val WarningAmber = Color(0xFFFBBF24)
val SkillViolet = Color(0xFFA78BFA)

// Hairline Neutral Outline Tokens (used sparingly or in High Contrast mode)
val HextechOutline = Color(0xFF273144)
val HextechOutlineHighContrast = Color(0xFF56C8EC)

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
    // 1. OnePlus Cyber Neon Blue + Deep Carbon Slate (Default Clean Gaming Hub)
    AppDarkThemePreset.HEXTECH_OBSIDIAN ->
      RiftThemePalette(
        preset = preset,
        background = HextechObsidian,
        surfaceNavy = HextechNavy,
        surface = HextechSurface,
        surfaceHigh = HextechSurfaceHigh,
        surfaceHighest = HextechSurfaceHighest,
        heroTopTint = Color(0xFF111C2B),
        primary = ArcaneCyanSoft,
        primaryBright = ArcaneCyan,
        primaryMuted = Color(0xFF0B89AB),
        onPrimary = Color(0xFF04131A),
        primaryContainer = Color(0xFF102A3B),
        secondary = Color(0xFF93C5FD),
        secondarySoft = Color(0xFF60A5FA),
        onSecondary = Color(0xFF071524),
        secondaryContainer = Color(0xFF192436),
        onSecondaryContainer = Color(0xFFE0ECFF),
        tertiary = SkillViolet,
        onTertiary = Color(0xFF121024),
        outline = HextechOutline,
        outlineVariant = Color(0xFF1B2332),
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
