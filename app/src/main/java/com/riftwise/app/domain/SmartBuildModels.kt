package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.ItemCategory
import com.riftwise.app.data.model.ItemCounterTag
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.ThreatTag


data class ItemRecommendationEntry(
  val item: ItemData,
  val priorityLabelEn: String,
  val priorityLabelTh: String,
  val isAdapted: Boolean,
  val replacedStandardItemName: String?,
  val reasonEn: String,
  val reasonTh: String,
  val targetThreatEn: String,
  val targetThreatTh: String,
  val buyTimingEn: String,
  val buyTimingTh: String,
  val tacticalBenefitEn: String,
  val tacticalBenefitTh: String,
) {
  fun priorityLabel(lang: AppLanguage) =
    if (lang == AppLanguage.TH) priorityLabelTh else priorityLabelEn

  fun reason(lang: AppLanguage) = if (lang == AppLanguage.TH) reasonTh else reasonEn

  fun targetThreat(lang: AppLanguage) =
    if (lang == AppLanguage.TH) targetThreatTh else targetThreatEn

  fun buyTiming(lang: AppLanguage) = if (lang == AppLanguage.TH) buyTimingTh else buyTimingEn

  fun tacticalBenefit(lang: AppLanguage) =
    if (lang == AppLanguage.TH) tacticalBenefitTh else tacticalBenefitEn
}

data class BuildDiffSummary(
  val standardCoreItems: List<ItemData>,
  val adaptedCoreItems: List<ItemData>,
  val swappedInItems: List<ItemData>,
  val swappedOutItems: List<ItemData>,
  val adaptationHeadlineEn: String,
  val adaptationHeadlineTh: String,
)

data class SmartBuildRecommendation(
  val starterItem: ItemData?,
  val firstRushRecommendation: ItemRecommendationEntry,
  val prioritizedItems: List<ItemRecommendationEntry>,
  val recommendedBoots: ItemRecommendationEntry,
  val recommendedTier3Boots: ItemRecommendationEntry? = null,
  val recommendedEnchant: ItemRecommendationEntry,
  val buildDiff: BuildDiffSummary,
  val keystone: RuneData?,
  val minorRunes: List<RuneData>,
  val spells: List<SpellData>,
  val runeSpellReasonEn: String,
  val runeSpellReasonTh: String,
  val earlyGamePlanEn: String,
  val earlyGamePlanTh: String,
  val midGamePlanEn: String,
  val midGamePlanTh: String,
  val lateGamePlanEn: String,
  val lateGamePlanTh: String,
  val skillOrder: String = "",
  val laneConditionNoteEn: String = "",
  val laneConditionNoteTh: String = "",
)
