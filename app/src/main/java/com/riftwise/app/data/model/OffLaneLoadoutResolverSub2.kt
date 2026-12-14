package com.riftwise.app.data.model


internal val LEGACY_RUNE_ALIASES = mapOf(
  "aftershock" to "ice_overlord",
  "glacial_augment" to "ice_overlord",
  "giant_slayer" to "cut_down",
  "bloodline" to "legend_bloodline",
  "alacrity" to "legend_alacrity",
  "legend_tenacity" to "legend_haste",
  "sweet_tooth" to "botanist",
  "pathfinder" to "relentless_hunter",
  "loyalty" to "unshakeable",
  "psychic_wave" to "empowered_attack",
  "ingenious_hunter" to "relentless_hunter",
  "press_the_attack" to "empowerment",
  "kraken_slayer" to "empowerment",
)

fun resolveLegacyRuneId(id: String): String = LEGACY_RUNE_ALIASES[id] ?: id

internal val LEGACY_ITEM_ALIASES = mapOf(
  "crown_shattered_queen" to "banshees_veil",
  "awakened_soulstealer" to "malignance",
  "solari_chargeblade" to "navori_quickblades",
  "spirit_visage" to "warmogs_armor",
  "ancient_coin" to "spectral_sickle",
)

fun resolveLegacyItemId(id: String): String = LEGACY_ITEM_ALIASES[id] ?: id

val TIER3_BOOT_UPGRADE_MAP = mapOf(
  "plated_steelcaps" to "armored_advance",
  "mercurys_treads" to "chainlaced_crushers",
  "berserkers_greaves" to "gunmetal_greaves",
  "boots_of_mana" to "spellslingers_shoes",
  "boots_of_dynamism" to "armorcrusher_boots",
  "ionian_boots" to "crimson_lucidity",
  "gluttonous_greaves" to "immortal_treads",
)

val TIER2_BOOT_BASE_MAP = TIER3_BOOT_UPGRADE_MAP.entries.associate { (t2, t3) -> t3 to t2 }

fun tier3BootUpgradeId(tier2BootId: String): String? = TIER3_BOOT_UPGRADE_MAP[tier2BootId]

fun tier2BootBaseId(tier3BootId: String): String? = TIER2_BOOT_BASE_MAP[tier3BootId]

fun isTier3Boot(itemId: String): Boolean = itemId in TIER2_BOOT_BASE_MAP
