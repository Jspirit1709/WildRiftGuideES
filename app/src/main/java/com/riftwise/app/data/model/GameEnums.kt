package com.riftwise.app.data.model

import com.squareup.moshi.JsonClass

enum class AppLanguage(val code: String, val displayLabel: String) {
  ES("es", "Español"),
}

enum class Lane(val labelEn: String, val labelES: String) {
  BARON("Baron Lane", "Carril del Baron"),
  JUNGLE("Jungle", "Jungla (Jungle)"),
  MID("Mid Lane", "Carril central"),
  DRAGON("Dragon Lane", "Carril del Dragón (ADC)"),
  SUPPORT("Support", "Soporte"),
}

enum class ChampionRole(val labelEn: String, val labelES: String) {
  FIGHTER("Fighter", "Luchador"),
  ASSASSIN("Assassin", "Asesino"),
  MAGE("Mage", "Mago"),
  MARKSMAN("Marksman", "ADC"),
  TANK("Tank", "Tanque"),
  SUPPORT("Support", "Soporte"),
}

enum class DamageType(val labelEn: String, val labelES: String) {
  AD("Physical (AD)", "Físico (AD)"),
  AP("Magic (AP)", "Mágico (AP)"),
  HYBRID("Hybrid", "Mixto (AD/AP)"),
  TRUE("True Damage", "Daño verdadero"),
}

enum class TierRank(val label: String, val sortOrder: Int) {
  S_PLUS("S+", 0),
  S("S", 1),
  A("A", 2),
  B("B", 3),
}

enum class ItemCategory(val labelEn: String, val labelES: String) {
  STARTER("Starter", "Objeto inicial"),
  CORE("Core", "Objeto principal"),
  BOOTS("Boots", "Botas"),
  ENCHANTMENT("Active Item", "Objeto activo (Active)"),
  DEFENSIVE("Defensive", "Defensivo"),
  OFFENSIVE("Offensive", "Ofensivo / Penetración de armadura"),
}

enum class ThreatTag(val labelEn: String, val labelES: String) {
  HIGH_AP_BURST("High AP Burst", "Alto burst mágico"),
  HIGH_AD_DPS("High AD DPS", "DPS físico alto"),
  HEAVY_HEALING("Heavy Healing", "Curación / robo de vida intensos"),
  HIGH_HP_TANK("High-HP Tank", "Tanque con mucha vida y armadura"),
  HIGH_ATTACK_SPEED("High Attack Speed", "Alta velocidad de ataque"),
  HEAVY_CC("Heavy CC", "CC intenso"),
  CRIT_HYPERCARRY("Crit Hypercarry", "Carry de críticos en late"),
  ASSASSIN_DIVE("Assassin Dive", "Asesino que salta a la retaguardia"),
  POKE_SIEGE("Long-Range Poke", "Acoso de larga distancia"),
}

enum class ItemCounterTag {
  ANTI_AP_BURST,
  ANTI_AD_ARMOR,
  ANTI_HEAL,
  ANTI_TANK_PCT_HP,
  ARMOR_PEN,
  MAGIC_PEN,
  ANTI_ATTACK_SPEED,
  ANTI_CRIT,
  ANTI_CC_QSS,
  STASIS_SURVIVAL,
  TENACITY,
  BURST_SHIELD,
  ENGAGE_MOBILITY,
}

enum class DataSourceType(val labelEn: String, val labelES: String) {
  OFFICIAL_PATCH_NOTES("Official Patch Notes", "Notas de parche oficiales"),
  CURATED_META_ESTIMATE("Curated Tactical Estimate", "Estimación táctica curada"),
  CUSTOM_USER_PACK("Imported Patch Pack", "Datos de paquete de parche importado"),
}

enum class LaneDifficulty(val labelEn: String, val labelES: String) {
  EASY("Favorable", "Ventajoso"),
  EVEN("Even", "Parejo"),
  SKILL("Skill Matchup", "Depende de la habilidad"),
  HARD("Disadvantage", "Desventaja"),
}

enum class PatchChangeType(val labelEn: String, val labelES: String) {
  NEW("NEW", "Nuevo"),
  BUFF("BUFF", "Buff"),
  NERF("NERF", "Nerf"),
  ADJUST("ADJUST", "Ajuste de equilibrio"),
}

@JsonClass(generateAdapter = true)
data class TextScalePreset(
  val id: String,
  val multiplier: Float,
  val labelEn: String,
  val labelES: String,
) {
  companion object {
    val PRESETS =
      listOf(
        TextScalePreset("compact", 0.92f, "Compact", "Compacto"),
        TextScalePreset("standard", 1.0f, "Standard", "Estándar"),
        TextScalePreset("large", 1.12f, "Large", "Grande, legible"),
        TextScalePreset("xlarge", 1.24f, "Extra Large", "Extra grande"),
      )
  }
}

enum class AppDarkThemePreset(
  val id: String,
  val labelEn: String,
  val labelES: String,
  val shortLabelEn: String,
  val shortLabelES: String,
) {
  GRAPHITE("graphite", "Graphite", "Grafito (negro-verde)", "Graphite", "Grafito"),
  VINTAGE_TERRACOTTA("vintage_terracotta", "Vintage Terracotta", "Retro terracota y arena cálida", "Terracotta", "Terracota"),
  BASALT_SANDSTONE("basalt_sandstone", "Basalt & Sandstone", "Basalto y arenisca", "Basalt", "Basalto");

  fun displayLabel(): String = labelES

  fun shortLabel(): String = shortLabelES

  fun next(): AppDarkThemePreset = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String?): AppDarkThemePreset =
      when (id) {
        "graphite" -> GRAPHITE
        "vintage_terracotta", "hextech_obsidian", "midnight", "void_abyss" -> VINTAGE_TERRACOTTA
        "basalt_sandstone", "tactical_carbon", "pearl", "shadow_emerald" -> BASALT_SANDSTONE
        else -> entries.firstOrNull { it.id == id } ?: GRAPHITE
      }
  }
}

enum class AppFontPreset(val id: String, val labelEn: String, val labelES: String) {
  SYSTEM("system", "System Default", "Fuente del sistema"),
  KANIT("kanit", "Kanit", "Kanit (nítida y moderna)"),
  SARABUN("sarabun", "Sarabun", "Sarabun (cómoda de leer)"),
  NOTO_SANS_THAI("noto_sans_thai", "Noto Sans Thai", "Noto Sans Thai");

  fun displayLabel(): String = labelES

  companion object {
    fun fromId(id: String?): AppFontPreset =
      entries.firstOrNull { it.id == id } ?: SYSTEM
  }
}

enum class IconSizePreset(
  val id: String,
  val scale: Float,
  val labelEn: String,
  val labelES: String,
) {
  COMPACT("compact", 0.78f, "Compact (Recommended)", "Compacto (recomendado)"),
  STANDARD("standard", 1.0f, "Standard", "Normal");

  fun displayLabel(): String = labelES

  companion object {
    fun fromId(id: String?): IconSizePreset =
      entries.firstOrNull { it.id == id } ?: COMPACT
  }
}

enum class OverlayWindowRatioPreset(
  val id: String,
  val aspectWidth: Float,
  val aspectHeight: Float,
  val labelEn: String,
  val labelES: String,
  val shortLabel: String,
) {
  AUTO("auto", 0f, 0f, "Auto (Per Mode)", "Automático (según modo)", "Auto"),
  COMPACT_WIDE("compact_wide", 16f, 10f, "Compact 16:10", "Compacto 16:10", "16:10"),
  BALANCED("balanced", 4f, 3f, "Balanced 4:3", "Equilibrado 4:3", "4:3"),
  READER_TALL("reader_tall", 3f, 4f, "Reader 3:4", "Lectura larga 3:4", "3:4");

  fun displayLabel(): String = labelES

  fun next(): OverlayWindowRatioPreset = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String?): OverlayWindowRatioPreset =
      entries.firstOrNull { it.id == id } ?: AUTO
  }
}

enum class OverlaySizePreset(
  val id: String,
  val scaleFactor: Float,
  val labelEn: String,
  val labelES: String,
  val shortLabel: String,
) {
  SMALL("small", 0.86f, "Compact (S)", "Pequeño (S)", "S"),
  MEDIUM("medium", 1.0f, "Balanced (M)", "Mediano (M)", "M"),
  LARGE("large", 1.15f, "Spacious (L)", "Grande (L)", "L");

  fun displayLabel(): String = labelES

  fun next(): OverlaySizePreset = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String?): OverlaySizePreset =
      entries.firstOrNull { it.id == id } ?: MEDIUM
  }
}

enum class OverlayCornerAnchor(
  val id: String,
  val labelEn: String,
  val labelES: String,
  val shortES: String,
  val shortEn: String,
) {
  TOP_RIGHT("top_right", "Top-Right", "Arriba a la derecha (recomendado)", "Sup. der.", "TR"),
  TOP_LEFT("top_left", "Top-Left", "Arriba a la izquierda", "Sup. izq.", "TL"),
  BOTTOM_RIGHT("bottom_right", "Bottom-Right", "Abajo a la derecha", "Inf. der.", "BR"),
  BOTTOM_LEFT("bottom_left", "Bottom-Left", "Abajo a la izquierda", "Inf. izq.", "BL");

  fun displayLabel(): String = labelES

  fun shortLabel(): String = shortES

  fun next(): OverlayCornerAnchor = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String?): OverlayCornerAnchor =
      entries.firstOrNull { it.id == id } ?: TOP_RIGHT
  }
}

enum class OverlayHubTab(val id: String, val labelEn: String, val labelES: String) {
  SCAN("scan", "Scan", "Escanear"),
  COACH("coach", "AI Coach", "Coach IA"),
  COUNTER_BUILD("counter_build", "Counter", "Counter/objetos");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.ES) labelES else labelEn
}
