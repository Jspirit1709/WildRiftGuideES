package com.riftwise.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.riftwise.app.data.model.CustomBuildData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchJournalEntryData
import com.riftwise.app.data.model.PatchSnapshotSummary

@Entity(tableName = "favorite_champions")
data class FavoriteChampionEntity(
  @PrimaryKey val championId: String,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_matchups")
data class SavedMatchupEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val myChampionId: String,
  val lane: Lane,
  val enemyIds: List<String>,
  val label: String,
  val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_builds")
data class CustomBuildEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(tableName = "ai_coach_cache")
data class AiCoachCacheEntity(
  @PrimaryKey val cacheKey: String,
  val normalizedQuestion: String,
  val championId: String,
  val lane: String,
  val patchVersion: String,
  val languageCode: String,
  val responseText: String,
  val modelId: String,
  val modelLabel: String,
  val createdAt: Long,
  val lastAccessedAt: Long,
  val hitCount: Int = 0,
)

data class CoachCacheStats(val entryCount: Int = 0, val totalHitsSaved: Int = 0)

@Entity(tableName = "match_journal")
data class MatchJournalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playedAt: Long,
  val championId: String,
  val lane: Lane,
  val isWin: Boolean,
  val kills: Int,
  val deaths: Int,
  val assists: Int,
  val goldEarned: Int,
  val durationMinutes: Int,
  val boughtItemIds: List<String>,
  val recommendedItemIds: List<String>,
  val enemyChampionIds: List<String>,
  val buildAccuracyPct: Int,
  val mistakeTags: List<String>,
  val lessons: List<String>,
  val coachSummaryText: String,
  val patchVersion: String,
  val notes: String = "",
)

@Entity(tableName = "patch_snapshots")
data class PatchSnapshotEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val patchVersion: String,
  val sourceLabel: String,
  val createdAt: Long,
  val payloadJson: String,
  val isRolledBack: Boolean = false,
)

fun CustomBuildEntity.toDomain() =
  CustomBuildData(
    id, name, championId, lane, starterItemId, coreItemIds, bootsId,
    enchantId, keystoneId, minorRuneIds, spellIds, notes, updatedAt,
  )

fun CustomBuildData.toEntity() =
  CustomBuildEntity(
    id, name, championId, lane, starterItemId, coreItemIds, bootsId,
    enchantId, keystoneId, minorRuneIds, spellIds, notes, updatedAt,
  )

fun MatchJournalEntity.toDomain() =
  MatchJournalEntryData(
    id, playedAt, championId, lane, isWin, kills, deaths, assists,
    goldEarned, durationMinutes, boughtItemIds, recommendedItemIds,
    enemyChampionIds, buildAccuracyPct, mistakeTags, lessons,
    coachSummaryText, patchVersion, notes,
  )

fun MatchJournalEntryData.toEntity() =
  MatchJournalEntity(
    id, playedAt, championId, lane, isWin, kills, deaths, assists,
    goldEarned, durationMinutes, boughtItemIds, recommendedItemIds,
    enemyChampionIds, buildAccuracyPct, mistakeTags, lessons,
    coachSummaryText, patchVersion, notes,
  )

fun PatchSnapshotEntity.toSummary() =
  PatchSnapshotSummary(id, patchVersion, sourceLabel, createdAt, isRolledBack)
