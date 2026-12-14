package com.riftwise.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.riftwise.app.data.model.AbilityInfo
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.DataSourceType
import com.riftwise.app.data.model.ItemCategory
import com.riftwise.app.data.model.ItemCounterTag
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.LaneBuildOverride
import com.riftwise.app.data.model.LaneDifficulty
import com.riftwise.app.data.model.MatchupRuleData
import com.riftwise.app.data.model.PatchChangeEntry
import com.riftwise.app.data.model.PatchNoteData
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.ThreatTag
import com.riftwise.app.data.model.TierRank

@Entity(tableName = "champions")
data class ChampionEntity(
  @PrimaryKey val id: String,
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
)

@Entity(tableName = "items")
data class ItemEntity(
  @PrimaryKey val id: String,
  val nameEn: String,
  val nameTh: String,
  val category: ItemCategory,
  val cost: Int,
  val statsSummaryEn: String,
  val statsSummaryTh: String,
  val passiveNameEn: String,
  val passiveNameTh: String,
  val passiveDescEn: String,
  val passiveDescTh: String,
  val counterTags: List<ItemCounterTag>,
  val damageAffinity: String,
  val patchVersion: String,
  val sourceType: DataSourceType,
  val iconUrl: String = "",
)

@Entity(tableName = "runes")
data class RuneEntity(
  @PrimaryKey val id: String,
  val nameEn: String,
  val nameTh: String,
  val slotType: String,
  val descEn: String,
  val descTh: String,
  val patchVersion: String,
  val sourceType: DataSourceType,
  val iconUrl: String = "",
  val tree: String = "",
)

@Entity(tableName = "spells")
data class SpellEntity(
  @PrimaryKey val id: String,
  val nameEn: String,
  val nameTh: String,
  val descEn: String,
  val descTh: String,
  val patchVersion: String,
  val sourceType: DataSourceType,
  val iconUrl: String = "",
  val cooldownNote: String = "",
)

@Entity(tableName = "matchup_rules")
data class MatchupRuleEntity(
  @PrimaryKey val id: String,
  val champAId: String,
  val champBId: String,
  val advantageScore: Int,
  val laneDifficulty: LaneDifficulty,
  val dangerAbilitiesEn: String,
  val dangerAbilitiesTh: String,
  val tipEn: String,
  val tipTh: String,
  val keySpikeEn: String,
  val keySpikeTh: String,
  val patchVersion: String,
  val sourceType: DataSourceType,
)

@Entity(tableName = "patch_notes")
data class PatchNoteEntity(
  @PrimaryKey val version: String,
  val releaseDate: String,
  val headlineEn: String,
  val headlineTh: String,
  val summaryEn: String,
  val summaryTh: String,
  val sourceLabel: String,
  val isActive: Boolean,
  val changes: List<PatchChangeEntry>,
)

fun ChampionEntity.toDomain() =
  ChampionData(
    id, nameEn, nameTh, titleEn, titleTh, roles, lanes, damageType, difficulty, tierRank,
    winRatePct, pickRatePct, banRatePct, portraitUrl, earlyPower, midPower, latePower,
    burstRating, dpsRating, tankinessRating, ccRating, mobilityRating, sustainRating,
    abilities, strengthsEn, strengthsTh, weaknessesEn, weaknessesTh, threatTags,
    starterItemId, coreItemIds, defaultBootsId, defaultEnchantId, defaultKeystoneId,
    defaultMinorRuneIds, defaultSpellIds, skillOrder, counterChampionIds, favorableAgainstIds,
    earlyPlanEn, earlyPlanTh, midPlanEn, midPlanTh, latePlanEn, latePlanTh,
    patchVersion, lastUpdated, sourceType, laneOverrides,
  )

fun ChampionData.toEntity() =
  ChampionEntity(
    id, nameEn, nameTh, titleEn, titleTh, roles, lanes, damageType, difficulty, tierRank,
    winRatePct, pickRatePct, banRatePct, portraitUrl, earlyPower, midPower, latePower,
    burstRating, dpsRating, tankinessRating, ccRating, mobilityRating, sustainRating,
    abilities, strengthsEn, strengthsTh, weaknessesEn, weaknessesTh, threatTags,
    starterItemId, coreItemIds, defaultBootsId, defaultEnchantId, defaultKeystoneId,
    defaultMinorRuneIds, defaultSpellIds, skillOrder, counterChampionIds, favorableAgainstIds,
    earlyPlanEn, earlyPlanTh, midPlanEn, midPlanTh, latePlanEn, latePlanTh,
    patchVersion, lastUpdated, sourceType, laneOverrides,
  )

fun ItemEntity.toDomain() =
  ItemData(
    id, nameEn, nameTh, category, cost, statsSummaryEn, statsSummaryTh,
    passiveNameEn, passiveNameTh, passiveDescEn, passiveDescTh,
    counterTags, damageAffinity, patchVersion, sourceType, iconUrl,
  )

fun ItemData.toEntity() =
  ItemEntity(
    id, nameEn, nameTh, category, cost, statsSummaryEn, statsSummaryTh,
    passiveNameEn, passiveNameTh, passiveDescEn, passiveDescTh,
    counterTags, damageAffinity, patchVersion, sourceType, iconUrl,
  )

fun RuneEntity.toDomain() =
  RuneData(id, nameEn, nameTh, slotType, descEn, descTh, patchVersion, sourceType, iconUrl, tree)

fun RuneData.toEntity() =
  RuneEntity(id, nameEn, nameTh, slotType, descEn, descTh, patchVersion, sourceType, iconUrl, tree)

fun SpellEntity.toDomain() =
  SpellData(id, nameEn, nameTh, descEn, descTh, patchVersion, sourceType, iconUrl, cooldownNote)

fun SpellData.toEntity() =
  SpellEntity(id, nameEn, nameTh, descEn, descTh, patchVersion, sourceType, iconUrl, cooldownNote)

fun MatchupRuleEntity.toDomain() =
  MatchupRuleData(
    id, champAId, champBId, advantageScore, laneDifficulty,
    dangerAbilitiesEn, dangerAbilitiesTh, tipEn, tipTh, keySpikeEn, keySpikeTh,
    patchVersion, sourceType,
  )

fun MatchupRuleData.toEntity() =
  MatchupRuleEntity(
    id, champAId, champBId, advantageScore, laneDifficulty,
    dangerAbilitiesEn, dangerAbilitiesTh, tipEn, tipTh, keySpikeEn, keySpikeTh,
    patchVersion, sourceType,
  )

fun PatchNoteEntity.toDomain() =
  PatchNoteData(version, releaseDate, headlineEn, headlineTh, summaryEn, summaryTh, sourceLabel, isActive, changes)

fun PatchNoteData.toEntity() =
  PatchNoteEntity(version, releaseDate, headlineEn, headlineTh, summaryEn, summaryTh, sourceLabel, isActive, changes)
