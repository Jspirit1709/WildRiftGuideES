package com.riftwise.app.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AbilityInfo(
  val slot: String,
  val nameEn: String,
  val nameTh: String,
  val summaryEn: String,
  val summaryTh: String,
  val cooldownNote: String,
  val costNote: String = "",
  val iconUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class LaneBuildOverride(
  val lane: Lane,
  val starterItemId: String? = null,
  val coreItemIds: List<String> = emptyList(),
  val bootsId: String? = null,
  val enchantId: String? = null,
  val keystoneId: String? = null,
  val minorRuneIds: List<String> = emptyList(),
  val spellIds: List<String> = emptyList(),
  val skillOrder: String? = null,
  val laneNoteEn: String = "",
  val laneNoteTh: String = "",
)

data class ResolvedLaneLoadout(
  val lane: Lane,
  val isPrimaryOrListedLane: Boolean,
  val isOffMetaLane: Boolean,
  val starterItemId: String,
  val coreItemIds: List<String>,
  val bootsId: String,
  val enchantId: String,
  val keystoneId: String,
  val minorRuneIds: List<String>,
  val spellIds: List<String>,
  val skillOrder: String,
  val conditionNoteEn: String,
  val conditionNoteTh: String,
)

@JsonClass(generateAdapter = true)
data class ChampionData(
  val id: String,
  val nameEn: String,
  val nameTh: String,
  val titleEn: String,
  val titleTh: String,
  val roles: List<ChampionRole>,
  val lanes: List<Lane>,
  val damageType: DamageType,
  val difficulty: Int,
  val tierRank: TierRank,
  val winRatePct: Double = 50.0,
  val pickRatePct: Double = 5.0,
  val banRatePct: Double = 2.0,
  val portraitUrl: String = "",
  val earlyPower: Int,
  val midPower: Int,
  val latePower: Int,
  val burstRating: Int,
  val dpsRating: Int,
  val tankinessRating: Int,
  val ccRating: Int,
  val mobilityRating: Int,
  val sustainRating: Int,
  val abilities: List<AbilityInfo>,
  val strengthsEn: List<String>,
  val strengthsTh: List<String>,
  val weaknessesEn: List<String>,
  val weaknessesTh: List<String>,
  val threatTags: List<ThreatTag>,
  val starterItemId: String,
  val coreItemIds: List<String>,
  val defaultBootsId: String,
  val defaultEnchantId: String,
  val defaultKeystoneId: String,
  val defaultMinorRuneIds: List<String>,
  val defaultSpellIds: List<String>,
  val skillOrder: String,
  val counterChampionIds: List<String>,
  val favorableAgainstIds: List<String>,
  val earlyPlanEn: String,
  val earlyPlanTh: String,
  val midPlanEn: String,
  val midPlanTh: String,
  val latePlanEn: String,
  val latePlanTh: String,
  val patchVersion: String,
  val lastUpdated: String,
  val sourceType: DataSourceType,
  val laneOverrides: List<LaneBuildOverride> = emptyList(),
) {
  fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.TH) nameTh else nameEn

  fun displayTitle(lang: AppLanguage): String = if (lang == AppLanguage.TH) titleTh else titleEn

  fun strengths(lang: AppLanguage): List<String> =
    if (lang == AppLanguage.TH) strengthsTh else strengthsEn

  fun weaknesses(lang: AppLanguage): List<String> =
    if (lang == AppLanguage.TH) weaknessesTh else weaknessesEn

  fun earlyPlan(lang: AppLanguage): String = if (lang == AppLanguage.TH) earlyPlanTh else earlyPlanEn

  fun midPlan(lang: AppLanguage): String = if (lang == AppLanguage.TH) midPlanTh else midPlanEn

  fun latePlan(lang: AppLanguage): String = if (lang == AppLanguage.TH) latePlanTh else latePlanEn

  val primaryRole: ChampionRole
    get() = roles.firstOrNull() ?: ChampionRole.FIGHTER

  fun resolveForLane(lane: Lane): ResolvedLaneLoadout =
    OffLaneLoadoutResolver.resolve(this, lane)
}
