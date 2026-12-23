package com.riftwise.app.data.repository

import com.riftwise.app.data.local.GameDao
import com.riftwise.app.data.local.PatchSnapshotEntity
import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.local.toDomain
import com.riftwise.app.data.model.AbilityPatchDelta
import com.riftwise.app.data.model.ChampionPatchDelta
import com.riftwise.app.data.model.ItemPatchDelta
import com.riftwise.app.data.model.PatchChangeEntry
import com.riftwise.app.data.model.PatchChangeType
import com.riftwise.app.data.model.PatchNoteData
import com.riftwise.app.data.model.PatchPackPayload
import com.riftwise.app.data.model.TierRank
import com.squareup.moshi.JsonAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal class PatchSnapshotManager(
  private val dao: GameDao,
  private val preferencesRepository: PreferencesRepository,
  private val payloadAdapter: JsonAdapter<PatchPackPayload>,
) {
  suspend fun buildCurrentPayload(): PatchPackPayload =
    withContext(Dispatchers.IO) {
      val prefs = preferencesRepository.preferencesFlow.first()
      val champions = dao.getAllChampionsOnce().map { it.toDomain() }
      val items = dao.getAllItemsOnce().map { it.toDomain() }
      val runes = dao.getAllRunesOnce().map { it.toDomain() }
      val spells = dao.getAllSpellsOnce().map { it.toDomain() }
      val matchups = dao.getAllMatchupRulesOnce().map { it.toDomain() }
      val notes = dao.observePatchNotes().first().map { it.toDomain() }
      PatchPackPayload(
        packVersion = 1,
        patchVersion = prefs.activePatchLabel,
        lastUpdated = champions.firstOrNull()?.lastUpdated ?: "2026-12-14",
        sourceLabel = prefs.lastImportedPackInfo.ifBlank { "Patch ${prefs.activePatchLabel}" },
        champions = champions,
        items = items,
        runes = runes,
        spells = spells,
        matchupRules = matchups,
        patchNotes = notes,
      )
    }

  suspend fun captureRollbackSnapshot() {
    withContext(Dispatchers.IO) {
      val current = buildCurrentPayload()
      val json = payloadAdapter.toJson(current)
      dao.insertPatchSnapshot(
        PatchSnapshotEntity(
          patchVersion = current.patchVersion,
          sourceLabel = current.sourceLabel,
          createdAt = System.currentTimeMillis(),
          payloadJson = json,
          isRolledBack = false,
        )
      )
      dao.trimPatchSnapshots(keepLimit = 5)
    }
  }

  suspend fun rollbackToLatestSnapshot(
    applyJson: suspend (String) -> ImportResult,
  ): ImportResult =
    withContext(Dispatchers.IO) {
      val snap =
        dao.getLatestRollbackSnapshot()
          ?: return@withContext ImportResult.Invalid("No saved patch snapshot available for rollback.")
      val res = applyJson(snap.payloadJson)
      if (res is ImportResult.Success) {
        dao.markSnapshotRolledBack(snap.id)
      }
      res
    }

  fun buildSampleTemplateJson(): String {
    val sample =
      PatchPackPayload(
        packVersion = 1,
        patchVersion = "7.3h",
        lastUpdated = "2026-12-14",
        sourceLabel = "Compact OTA Delta Pack",
        championUpdates =
          listOf(
            ChampionPatchDelta(
              id = "ahri",
              tierRank = TierRank.S_PLUS,
              winRatePct = 52.8,
              abilityUpdates =
                listOf(
                  AbilityPatchDelta(
                    slot = "Q",
                    cooldownNote = "6s",
                    summaryEn = "Daño base del Orbe de Engaño +10 en todos los rangos.",
                    summaryTh = "Daño base de Orbe de Engaño (Q) +10 en todos los niveles.",
                  )
                ),
            )
          ),
        itemUpdates =
          listOf(
            ItemPatchDelta(
              id = "statikk_shiv",
              cost = 2900,
              statsSummaryEn = "+35 DA • +30 AP • +25% Velocidad de ataque",
              statsSummaryTh = "+35 AD • +30 AP • +25% Vel. de ataque",
            )
          ),
        patchNotes =
          listOf(
            PatchNoteData(
              version = "7.3h",
              releaseDate = "2026-12-14",
              headlineEn = "Parche 7.3h Actualización de equilibrio",
              headlineTh = "Actualización de balance del parche 7.3h",
              summaryEn = "Actualización delta compacta para campeones y artículos.",
              summaryTh = "Actualización compacta de campeones y objetos.",
              sourceLabel = "OTA",
              isActive = true,
              changes =
                listOf(
                  PatchChangeEntry(
                    targetName = "Ahri",
                    changeType = PatchChangeType.BUFF,
                    detailEn = "Se redujo el tiempo de reutilización de Q y se aumentó el daño base.",
                    detailTh = "Enfriamiento de la Q reducido y daño base aumentado.",
                  )
                ),
            )
          ),
      )
    return payloadAdapter.toJson(sample)
  }
}
