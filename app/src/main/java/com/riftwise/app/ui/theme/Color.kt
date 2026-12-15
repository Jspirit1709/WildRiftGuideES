package com.riftwise.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.riftwise.app.data.model.AppDarkThemePreset

// Earth-Tone Retro Core Tokens (Warm Umber, Charcoal, Terracotta, Desert Sand)
val VintageTerracottaBg = Color(0xFF13110F)
val VintageTerracottaSurfaceNavy = Color(0xFF1A1714)
val VintageTerracottaSurface = Color(0xFF221F1A)
val VintageTerracottaSurfaceHigh = Color(0xFF2C2722)
val VintageTerracottaSurfaceHighest = Color(0xFF38322B)

// Antique Vintage Amber & Warm Terracotta Clay
val VintageAmber = Color(0xFFE09F3E)
val VintageAmberSoft = Color(0xFFF4A261)
val VintageTerracottaClay = Color(0xFFC85A32)
val VintageTerracottaSoft = Color(0xFFDD7853)

// Backward-Compatible Aliases (Toned Down to Earth-Tone Retro)
val HextechObsidian = VintageTerracottaBg
val HextechNavy = VintageTerracottaSurfaceNavy
val HextechSurface = VintageTerracottaSurface
val HextechSurfaceHigh = VintageTerracottaSurfaceHigh
val HextechSurfaceHighest = VintageTerracottaSurfaceHighest
val HextechGold = VintageAmber
val HextechGoldBright = VintageAmberSoft
val HextechGoldMuted = Color(0xFFA86F2D)
val ArcaneCyan = Color(0xFF84A98C) // Subdued Sage Green/Cyan
val ArcaneCyanSoft = Color(0xFFA3C9A8)
val RetroMagenta = VintageTerracottaClay

// Clean High-Readability Warm Text Tokens (Warm Cream, Linen, Subdued Ash)
val TextPrimaryLight = Color(0xFFF7F2E7)
val TextSecondaryLight = Color(0xFFC7BFAF)
val TextMutedLight = Color(0xFF918877)

// Tactical Semantic Colors (Muted High-Contrast Earth Tones)
val AdvantageEmerald = Color(0xFF52B788) // Warm Sage Emerald
val ThreatCrimson = Color(0xFFD9534F)    // Terracotta Crimson
val WarningAmber = Color(0xFFE9A825)     // Vintage Amber
val SkillViolet = Color(0xFFB07D98)      // Dusty Mauve / Plum

// Subtle Hairline Neutral Outline Tokens
val HextechOutline = Color(0xFF3D352D)
val HextechOutlineHighContrast = Color(0xFFE09F3E)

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
    // 1. Vintage Terracotta (Earth-Tone Clay, Sand & Deep Charcoal)
    AppDarkThemePreset.HEXTECH_OBSIDIAN ->
      RiftThemePalette(
        preset = preset,
        background = VintageTerracottaBg,
        surfaceNavy = VintageTerracottaSurfaceNavy,
        surface = VintageTerracottaSurface,
        surfaceHigh = VintageTerracottaSurfaceHigh,
        surfaceHighest = VintageTerracottaSurfaceHighest,
        heroTopTint = Color(0xFF28211B),
        primary = VintageAmber,
        primaryBright = VintageAmberSoft,
        primaryMuted = Color(0xFFA86F2D),
        onPrimary = Color(0xFF1C1103),
        primaryContainer = Color(0xFF2E2012),
        secondary = VintageTerracottaClay,
        secondarySoft = VintageTerracottaSoft,
        onSecondary = Color(0xFF1A0A04),
        secondaryContainer = Color(0xFF331B12),
        onSecondaryContainer = Color(0xFFFFDBCF),
        tertiary = Color(0xFFD4A373),
        onTertiary = Color(0xFF241505),
        outline = HextechOutline,
        outlineVariant = Color(0xFF29231D),
        outlineHighContrast = HextechOutlineHighContrast,
        textPrimary = Color(0xFFF7F2E7),
        textSecondary = Color(0xFFC7BFAF),
        textMuted = Color(0xFF918877),
      )

    // 2. Sepia Espresso (Roasted Coffee, Antique Wheat & Cinnamon Copper)
    AppDarkThemePreset.VOID_ABYSS ->
      RiftThemePalette(
        preset = preset,
        background = Color(0xFF0F0D0B),
        surfaceNavy = Color(0xFF171411),
        surface = Color(0xFF201B17),
        surfaceHigh = Color(0xFF2B2520),
        surfaceHighest = Color(0xFF38302A),
        heroTopTint = Color(0xFF241D17),
        primary = Color(0xFFE9C46A),
        primaryBright = Color(0xFFF4E2BD),
        primaryMuted = Color(0xFFA6873B),
        onPrimary = Color(0xFF1A1404),
        primaryContainer = Color(0xFF2C2310),
        secondary = Color(0xFFC47B47),
        secondarySoft = Color(0xFFDC9666),
        onSecondary = Color(0xFF1C0D05),
        secondaryContainer = Color(0xFF331C10),
        onSecondaryContainer = Color(0xFFFFDFCE),
        tertiary = Color(0xFFBFAFA0),
        onTertiary = Color(0xFF1E1712),
        outline = Color(0xFF3B332B),
        outlineVariant = Color(0xFF26201A),
        outlineHighContrast = Color(0xFFE9C46A),
        textPrimary = Color(0xFFFAF5EE),
        textSecondary = Color(0xFFC9BDB0),
        textMuted = Color(0xFF8F8275),
      )

    // 3. Sage Olive (Forest Slate, Botanical Sage & Muted Khaki)
    AppDarkThemePreset.SHADOW_EMERALD ->
      RiftThemePalette(
        preset = preset,
        background = Color(0xFF0E1311),
        surfaceNavy = Color(0xFF141B18),
        surface = Color(0xFF1C2521),
        surfaceHigh = Color(0xFF25312C),
        surfaceHighest = Color(0xFF303E38),
        heroTopTint = Color(0xFF1B2822),
        primary = Color(0xFF84A98C),
        primaryBright = Color(0xFFA3C9A8),
        primaryMuted = Color(0xFF5A7E62),
        onPrimary = Color(0xFF0C1710),
        primaryContainer = Color(0xFF182A1F),
        secondary = Color(0xFFD4A373),
        secondarySoft = Color(0xFFE2BA8F),
        onSecondary = Color(0xFF1E1205),
        secondaryContainer = Color(0xFF322110),
        onSecondaryContainer = Color(0xFFFFECCF),
        tertiary = Color(0xFFCAD2C5),
        onTertiary = Color(0xFF131711),
        outline = Color(0xFF2F3C35),
        outlineVariant = Color(0xFF1F2924),
        outlineHighContrast = Color(0xFF84A98C),
        textPrimary = Color(0xFFF1F5F2),
        textSecondary = Color(0xFFB5C4B9),
        textMuted = Color(0xFF7B8D81),
      )

    // 4. Basalt & Sandstone (True Basalt Charcoal, Desert Bone & Weathered Bronze)
    AppDarkThemePreset.TACTICAL_CARBON ->
      RiftThemePalette(
        preset = preset,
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
        textPrimary = Color(0xFFF5F5F7),
        textSecondary = Color(0xFFB8B8C2),
        textMuted = Color(0xFF787882),
      )
  }
