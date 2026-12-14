package com.riftwise.app.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ItemData(
  val id: String,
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
) {
  fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.TH) nameTh else nameEn

  fun statsSummary(lang: AppLanguage): String =
    if (lang == AppLanguage.TH) statsSummaryTh else statsSummaryEn

  fun passiveDesc(lang: AppLanguage): String =
    if (lang == AppLanguage.TH) passiveDescTh else passiveDescEn
}

@JsonClass(generateAdapter = true)
data class RuneData(
  val id: String,
  val nameEn: String,
  val nameTh: String,
  val slotType: String,
  val descEn: String,
  val descTh: String,
  val patchVersion: String,
  val sourceType: DataSourceType,
  val iconUrl: String = "",
  val tree: String = "",
) {
  fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.TH) nameTh else nameEn

  fun desc(lang: AppLanguage): String = if (lang == AppLanguage.TH) descTh else descEn
}

@JsonClass(generateAdapter = true)
data class SpellData(
  val id: String,
  val nameEn: String,
  val nameTh: String,
  val descEn: String,
  val descTh: String,
  val patchVersion: String,
  val sourceType: DataSourceType,
  val iconUrl: String = "",
  val cooldownNote: String = "",
) {
  fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.TH) nameTh else nameEn

  fun desc(lang: AppLanguage): String = if (lang == AppLanguage.TH) descTh else descEn
}

@JsonClass(generateAdapter = true)
data class MatchupRuleData(
  val id: String,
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

@JsonClass(generateAdapter = true)
data class PatchChangeEntry(
  val targetName: String,
  val changeType: PatchChangeType,
  val detailEn: String,
  val detailTh: String,
)

@JsonClass(generateAdapter = true)
data class PatchNoteData(
  val version: String,
  val releaseDate: String,
  val headlineEn: String,
  val headlineTh: String,
  val summaryEn: String,
  val summaryTh: String,
  val sourceLabel: String,
  val isActive: Boolean,
  val changes: List<PatchChangeEntry>,
)

@JsonClass(generateAdapter = true)
data class PatchPackPayload(
  val packVersion: Int,
  val patchVersion: String,
  val lastUpdated: String,
  val sourceLabel: String,
  val champions: List<ChampionData> = emptyList(),
  val items: List<ItemData> = emptyList(),
  val runes: List<RuneData> = emptyList(),
  val spells: List<SpellData> = emptyList(),
  val matchupRules: List<MatchupRuleData> = emptyList(),
  val patchNotes: List<PatchNoteData> = emptyList(),
  val championUpdates: List<ChampionPatchDelta> = emptyList(),
  val itemUpdates: List<ItemPatchDelta> = emptyList(),
  val runeUpdates: List<RunePatchDelta> = emptyList(),
  val spellUpdates: List<SpellPatchDelta> = emptyList(),
  val matchupUpdates: List<MatchupPatchDelta> = emptyList(),
)

data class CustomBuildData(
  val id: Long = 0,
  val name: String,
  val championId: String,
  val lane: Lane,
  val starterItemId: String,
  val coreItemIds: List<String>,
  val bootsId: String,
  val enchantId: String,
  val keystoneId: String,
  val minorRuneIds: List<String>,
  val spellIds: List<String>,
  val notes: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

data class MatchJournalEntryData(
  val id: Long = 0,
  val playedAt: Long = System.currentTimeMillis(),
  val championId: String,
  val lane: Lane,
  val isWin: Boolean,
  val kills: Int,
  val deaths: Int,
  val assists: Int,
  val goldEarned: Int = 0,
  val durationMinutes: Int = 18,
  val boughtItemIds: List<String> = emptyList(),
  val recommendedItemIds: List<String> = emptyList(),
  val enemyChampionIds: List<String> = emptyList(),
  val buildAccuracyPct: Int = 0,
  val mistakeTags: List<String> = emptyList(),
  val lessons: List<String> = emptyList(),
  val coachSummaryText: String = "",
  val patchVersion: String = "7.3h",
  val notes: String = "",
)

data class PatchSnapshotSummary(
  val id: Long,
  val patchVersion: String,
  val sourceLabel: String,
  val createdAt: Long,
  val isRolledBack: Boolean,
)
