package com.riftwise.app.data.model

import com.squareup.moshi.JsonClass

enum class AppLanguage(val code: String, val displayLabel: String) {
  TH("th", "ไทย"),
  EN("en", "English"),
}

enum class Lane(val labelEn: String, val labelTh: String) {
  BARON("Baron Lane", "เลนบารอน"),
  JUNGLE("Jungle", "ป่า (Jungle)"),
  MID("Mid Lane", "เลนกลาง"),
  DRAGON("Dragon Lane", "เลนมังกร (ADC)"),
  SUPPORT("Support", "ซัพพอร์ต"),
}

enum class ChampionRole(val labelEn: String, val labelTh: String) {
  FIGHTER("Fighter", "ไฟต์เตอร์"),
  ASSASSIN("Assassin", "แอสซาซิน"),
  MAGE("Mage", "เมจ"),
  MARKSMAN("Marksman", "แครี่"),
  TANK("Tank", "แทงค์"),
  SUPPORT("Support", "ซัพพอร์ต"),
}

enum class DamageType(val labelEn: String, val labelTh: String) {
  AD("Physical (AD)", "กายภาพ (AD)"),
  AP("Magic (AP)", "เวท (AP)"),
  HYBRID("Hybrid", "ผสม (AD/AP)"),
  TRUE("True Damage", "ทรูดาเมจ"),
}

enum class TierRank(val label: String, val sortOrder: Int) {
  S_PLUS("S+", 0),
  S("S", 1),
  A("A", 2),
  B("B", 3),
}

enum class ItemCategory(val labelEn: String, val labelTh: String) {
  STARTER("Starter", "ไอเทมเริ่มต้น"),
  CORE("Core", "ไอเทมหลัก"),
  BOOTS("Boots", "รองเท้า"),
  ENCHANTMENT("Active Item", "ไอเทมกดใช้ (Active)"),
  DEFENSIVE("Defensive", "ป้องกัน"),
  OFFENSIVE("Offensive", "โจมตี / เจาะเกราะ"),
}

enum class ThreatTag(val labelEn: String, val labelTh: String) {
  HIGH_AP_BURST("High AP Burst", "เบิร์สเวทแรง"),
  HIGH_AD_DPS("High AD DPS", "ดาเมจกายภาพต่อเนื่อง"),
  HEAVY_HEALING("Heavy Healing", "ฮีล / ดูดเลือดหนัก"),
  HIGH_HP_TANK("High-HP Tank", "แทงค์เลือดและเกราะหนา"),
  HIGH_ATTACK_SPEED("High Attack Speed", "โจมตีไวต่อเนื่อง"),
  HEAVY_CC("Heavy CC", "CC ล็อกหนัก"),
  CRIT_HYPERCARRY("Crit Hypercarry", "แครี่คริท้ายเกม"),
  ASSASSIN_DIVE("Assassin Dive", "ตัวพุ่งล้วงแนวหลัง"),
  POKE_SIEGE("Long-Range Poke", "ตอดระยะไกล"),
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

enum class DataSourceType(val labelEn: String, val labelTh: String) {
  OFFICIAL_PATCH_NOTES("Official Patch Notes", "อ้างอิงแพตช์โน้ตทางการ"),
  CURATED_META_ESTIMATE("Curated Tactical Estimate", "การวิเคราะห์แทคติคเชิงระบบ"),
  CUSTOM_USER_PACK("Imported Patch Pack", "ข้อมูลจากแพ็กแพตช์ที่นำเข้า"),
}

enum class LaneDifficulty(val labelEn: String, val labelTh: String) {
  EASY("Favorable", "ได้เปรียบ"),
  EVEN("Even", "สูสี"),
  SKILL("Skill Matchup", "วัดฝีมือ"),
  HARD("Disadvantage", "เสียเปรียบ"),
}

enum class PatchChangeType(val labelEn: String, val labelTh: String) {
  NEW("NEW", "มาใหม่"),
  BUFF("BUFF", "บัฟ"),
  NERF("NERF", "เนิร์ฟ"),
  ADJUST("ADJUST", "ปรับสมดุล"),
}

@JsonClass(generateAdapter = true)
data class TextScalePreset(
  val id: String,
  val multiplier: Float,
  val labelEn: String,
  val labelTh: String,
) {
  companion object {
    val PRESETS =
      listOf(
        TextScalePreset("compact", 0.92f, "Compact", "กะทัดรัด"),
        TextScalePreset("standard", 1.0f, "Standard", "มาตรฐาน"),
        TextScalePreset("large", 1.12f, "Large", "ใหญ่ชัดเจน"),
        TextScalePreset("xlarge", 1.24f, "Extra Large", "ใหญ่พิเศษ"),
      )
  }
}

enum class AppDarkThemePreset(
  val id: String,
  val labelEn: String,
  val labelTh: String,
  val shortLabelEn: String,
  val shortLabelTh: String,
) {
  GRAPHITE("graphite", "Graphite", "กราไฟต์ (ดำ-เขียว)", "Graphite", "กราไฟต์"),
  VINTAGE_TERRACOTTA("vintage_terracotta", "Vintage Terracotta", "เรโทร ดินเผา & ทรายอุ่น", "Terracotta", "ดินเผา"),
  BASALT_SANDSTONE("basalt_sandstone", "Basalt & Sandstone", "หินบะซอลต์ & หินทราย", "Basalt", "บะซอลต์");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) labelTh else labelEn

  fun shortLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) shortLabelTh else shortLabelEn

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

enum class AppFontPreset(val id: String, val labelEn: String, val labelTh: String) {
  NOTO_SANS_THAI("noto_sans_thai", "Noto Sans Thai", "Noto Sans Thai"),
  KANIT("kanit", "Kanit", "Kanit (คมชัดทันสมัย)"),
  SARABUN("sarabun", "Sarabun", "Sarabun (อ่านสบายตา)"),
  SYSTEM("system", "System Default", "ฟอนต์ระบบ");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) labelTh else labelEn

  companion object {
    fun fromId(id: String?): AppFontPreset =
      entries.firstOrNull { it.id == id } ?: NOTO_SANS_THAI
  }
}

enum class IconSizePreset(
  val id: String,
  val scale: Float,
  val labelEn: String,
  val labelTh: String,
) {
  COMPACT("compact", 0.78f, "Compact (Recommended)", "กะทัดรัด (แนะนำ)"),
  STANDARD("standard", 1.0f, "Standard", "ปกติ");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) labelTh else labelEn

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
  val labelTh: String,
  val shortLabel: String,
) {
  AUTO("auto", 0f, 0f, "Auto (Per Mode)", "อัตโนมัติ (ตามโหมด)", "Auto"),
  COMPACT_WIDE("compact_wide", 16f, 10f, "Compact 16:10", "กะทัดรัด 16:10", "16:10"),
  BALANCED("balanced", 4f, 3f, "Balanced 4:3", "สมดุล 4:3", "4:3"),
  READER_TALL("reader_tall", 3f, 4f, "Reader 3:4", "อ่านยาว 3:4", "3:4");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) labelTh else labelEn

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
  val labelTh: String,
  val shortLabel: String,
) {
  SMALL("small", 0.86f, "Compact (S)", "เล็ก (S)", "S"),
  MEDIUM("medium", 1.0f, "Balanced (M)", "กลาง (M)", "M"),
  LARGE("large", 1.15f, "Spacious (L)", "ใหญ่ (L)", "L");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) labelTh else labelEn

  fun next(): OverlaySizePreset = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String?): OverlaySizePreset =
      entries.firstOrNull { it.id == id } ?: MEDIUM
  }
}

enum class OverlayCornerAnchor(
  val id: String,
  val labelEn: String,
  val labelTh: String,
  val shortTh: String,
  val shortEn: String,
) {
  TOP_RIGHT("top_right", "Top-Right", "ขวาบน (แนะนำ)", "ขวาบน", "TR"),
  TOP_LEFT("top_left", "Top-Left", "ซ้ายบน", "ซ้ายบน", "TL"),
  BOTTOM_RIGHT("bottom_right", "Bottom-Right", "ขวาล่าง", "ขวาล่าง", "BR"),
  BOTTOM_LEFT("bottom_left", "Bottom-Left", "ซ้ายล่าง", "ซ้ายล่าง", "BL");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) labelTh else labelEn

  fun shortLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) shortTh else shortEn

  fun next(): OverlayCornerAnchor = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String?): OverlayCornerAnchor =
      entries.firstOrNull { it.id == id } ?: TOP_RIGHT
  }
}

enum class OverlayHubTab(val id: String, val labelEn: String, val labelTh: String) {
  SCAN("scan", "Scan", "สแกน"),
  COACH("coach", "AI Coach", "AI โค้ช"),
  COUNTER_BUILD("counter_build", "Counter", "แก้ทาง/ของ");

  fun displayLabel(lang: AppLanguage): String = if (lang == AppLanguage.TH) labelTh else labelEn
}
