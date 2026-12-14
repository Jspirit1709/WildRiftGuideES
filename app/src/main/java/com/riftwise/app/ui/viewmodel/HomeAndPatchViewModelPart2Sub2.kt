package com.riftwise.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.riftwise.app.ai.GeminiCoachService
import com.riftwise.app.data.local.CoachCacheStats
import com.riftwise.app.data.local.GameDao
import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppFontPreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchJournalEntryData
import com.riftwise.app.data.model.PatchNoteData
import com.riftwise.app.data.model.PatchSnapshotSummary
import com.riftwise.app.data.remote.LiveVersionCheckState
import com.riftwise.app.data.remote.MetaRefreshState
import com.riftwise.app.data.remote.MetaServerRegion
import com.riftwise.app.data.remote.OfficialPatchParser
import com.riftwise.app.data.remote.OfficialPatchVersionChecker
import com.riftwise.app.data.remote.OtaCheckStatus
import com.riftwise.app.data.remote.OtaPatchRepository
import com.riftwise.app.data.remote.ServerMetaSyncService
import com.riftwise.app.data.repository.GameDataRepository
import com.riftwise.app.data.repository.ImportResult
import com.riftwise.app.data.validation.ValidationResult
import com.riftwise.app.domain.engine.TopMetaChampionEntry
import com.riftwise.app.domain.engine.TopMetaRankingEngine
import com.riftwise.app.domain.engine.TopMetaSortMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch



  private suspend fun syncLiveVersionStateToPatch(appliedPatch: String) {
    val current = _liveVersionState.value
    val prefs = preferencesRepository.preferencesFlow.first()
    val knownOfficial =
      when (current) {
        is LiveVersionCheckState.Matched -> current.officialPatch
        is LiveVersionCheckState.Outdated -> current.officialPatch
        else -> prefs.lastKnownOfficialPatch.takeIf { it.isNotBlank() }
      }
    val officialUrl =
      when (current) {
        is LiveVersionCheckState.Matched -> current.officialUrl
        is LiveVersionCheckState.Outdated -> current.officialUrl
        else -> com.riftwise.app.data.remote.OfficialPatchVersionChecker.OFFICIAL_GAME_UPDATES_URL
      }
    if (knownOfficial != null && current !is LiveVersionCheckState.Idle) {
      val cmp = OfficialPatchParser.comparePatchVersions(knownOfficial, appliedPatch)
      val now = System.currentTimeMillis()
      _liveVersionState.value =
        if (cmp <= 0) {
          LiveVersionCheckState.Matched(
            appPatch = appliedPatch,
            officialPatch = knownOfficial,
            officialUrl = officialUrl,
            checkedAtMs = now,
          )
        } else {
          LiveVersionCheckState.Outdated(
            appPatch = appliedPatch,
            officialPatch = knownOfficial,
            officialUrl = officialUrl,
            otaReady = null,
            checkedAtMs = now,
          )
        }
    } else {
      _liveVersionState.value =
        LiveVersionCheckState.Idle(
          appPatch = appliedPatch,
          lastKnownOfficialPatch = knownOfficial,
        )
    }
  }

  fun refreshServerMetaStats() {
    viewModelScope.launch {
      val prefs = preferencesRepository.preferencesFlow.first()
      val server = MetaServerRegion.fromId(prefs.selectedMetaServerId)
      val lang = prefs.language
      val appPatch = prefs.activePatchLabel.ifBlank { homeUiState.value.activePatch?.version ?: "7.3f" }
      _metaRefreshState.value = MetaRefreshState.Refreshing(server)

      when (server) {
        MetaServerRegion.CN_DIAMOND_PLUS -> {
          val service = serverMetaSyncService
          if (service == null) {
            _metaRefreshState.value =
              MetaRefreshState.Failed(server, "Server sync service unavailable.")
            return@launch
          }
          val champs = repository.champions.first()
          val result = service.fetchCnRankedStats(champs)
          if (result.isSuccess) {
            val payload = result.getOrThrow()
            val updated = repository.updateChampionMetaMetrics(payload.updates, patchLabelOverride = appPatch)
            val now = System.currentTimeMillis()
            preferencesRepository.setMetaSyncTimestamp(now)
            _metaRefreshState.value =
              MetaRefreshState.Synced(
                server = server,
                patchVersion = appPatch,
                updatedCount = updated,
                syncedAtMs = now,
                note =
                  if (lang == AppLanguage.TH) {
                    "อัปเดตสถิติแรงก์ Diamond+ (${updated} แชมป์) แล้ว"
                  } else {
                    "Synced CN Diamond+ stats ($updated champions)"
                  },
              )
          } else {
            val err = result.exceptionOrNull()?.localizedMessage ?: "Connection failed"
            _metaRefreshState.value =
              MetaRefreshState.Failed(
                server = server,
                message =
                  if (lang == AppLanguage.TH) "ดึงสถิติเซิร์ฟ CN ไม่สำเร็จ: $err"
                  else "CN server sync failed: $err",
              )
          }
        }

        MetaServerRegion.GLOBAL_SEA -> {
          val otaRepo = otaPatchRepository
          if (otaRepo != null && otaRepo.isValidRepoSlug(prefs.otaRepoSlug) && prefs.otaPublicKeyBase64.isNotBlank()) {
            when (val otaRes = otaRepo.checkAndVerifyLatestRelease(language = lang)) {
              is OtaCheckStatus.UpdateReady -> {
                _otaStatus.value = otaRes
                val applied = otaRepo.applyVerifiedOtaPack(otaRes.download, lang)
                if (applied is OtaCheckStatus.Applied) {
                  val now = System.currentTimeMillis()
                  preferencesRepository.setMetaSyncTimestamp(now)
                  _metaRefreshState.value =
                    MetaRefreshState.Synced(
                      server = server,
                      patchVersion = applied.patchVersion,
                      updatedCount = otaRes.download.validation.championsCount,
                      syncedAtMs = now,
                      note =
                        if (lang == AppLanguage.TH) "อัปเดต Global/SEA OTA Patch ${applied.patchVersion} แล้ว"
                        else "Applied Global/SEA OTA Patch ${applied.patchVersion}",
                    )
                } else if (applied is OtaCheckStatus.Error) {
                  _metaRefreshState.value = MetaRefreshState.Failed(server, applied.message)
                }
              }
              is OtaCheckStatus.UpToDate -> {
                val now = System.currentTimeMillis()
                preferencesRepository.setMetaSyncTimestamp(now)
                _metaRefreshState.value =
                  MetaRefreshState.Synced(
                    server = server,
                    patchVersion = otaRes.currentPatch,
                    updatedCount = repository.champions.first().size,
                    syncedAtMs = now,
                    note =
                      if (lang == AppLanguage.TH) "Global/SEA Meta ตรงกับ Patch ${otaRes.currentPatch} แล้ว"
                      else "Global/SEA Meta already on Patch ${otaRes.currentPatch}",
                  )
              }
              is OtaCheckStatus.Error -> {
                _metaRefreshState.value = MetaRefreshState.Failed(server, otaRes.message)
              }
              else -> Unit
            }
          } else {
            _metaRefreshState.value =
              MetaRefreshState.Failed(
                server = server,
                message =
                  if (lang == AppLanguage.TH) {
                    "กรุณาตั้งค่า OTA Repo ใน Patch Center หรือสลับเป็นเซิร์ฟจีน (CN) เพื่อดึงสถิติสด"
                  } else {
                    "Configure OTA Repo in Patch Center or switch to CN Official for live stats."
                  },
              )
          }
        }
      }
    }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { preferencesRepository.setLanguage(language) }
  }

  fun setFontScale(multiplier: Float) {
    viewModelScope.launch { preferencesRepository.setFontScaleMultiplier(multiplier) }
  }

  fun setHighContrastCards(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setHighContrastCards(enabled) }
  }

  fun setInGameMiniMode(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setInGameMiniMode(enabled) }
  }

  fun setDarkThemePreset(preset: AppDarkThemePreset) {
    viewModelScope.launch { preferencesRepository.setDarkThemePreset(preset) }
  }

  fun cycleDarkThemePreset() {
    viewModelScope.launch {
      val current = preferencesRepository.preferencesFlow.first().darkThemePreset
      preferencesRepository.setDarkThemePreset(current.next())
    }
  }

  fun setFontPreset(preset: AppFontPreset) {
    viewModelScope.launch { preferencesRepository.setFontPreset(preset) }
  }

  fun setIconSizePreset(preset: IconSizePreset) {
    viewModelScope.launch { preferencesRepository.setIconSizePreset(preset) }
  }

  fun setHasSeenMiniWindowTutorial(seen: Boolean) {
    viewModelScope.launch { preferencesRepository.setHasSeenMiniWindowTutorial(seen) }
  }

  fun setOverlayRatioPreset(preset: com.riftwise.app.data.model.OverlayWindowRatioPreset) {
    viewModelScope.launch { preferencesRepository.setOverlayRatioPreset(preset) }
  }

  fun cycleOverlayRatioPreset() {
    viewModelScope.launch {
      val current = preferencesRepository.preferencesFlow.first().overlayRatioPreset
      preferencesRepository.setOverlayRatioPreset(current.next())
    }
  }

  fun setOverlaySizePreset(preset: com.riftwise.app.data.model.OverlaySizePreset) {
    viewModelScope.launch { preferencesRepository.setOverlaySizePreset(preset) }
  }

  fun cycleOverlaySizePreset() {
    viewModelScope.launch {
      val current = preferencesRepository.preferencesFlow.first().overlaySizePreset
      preferencesRepository.setOverlaySizePreset(current.next())
    }
  }

  fun setOverlayWindowOpacity(opacity: Float) {
    viewModelScope.launch { preferencesRepository.setOverlayWindowOpacity(opacity) }
  }

  fun setOverlayZeroOcclusionScan(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setOverlayZeroOcclusionScan(enabled) }
  }

  fun setOverlayCornerAnchor(anchor: com.riftwise.app.data.model.OverlayCornerAnchor) {
    viewModelScope.launch { preferencesRepository.setOverlayCornerAnchor(anchor) }
  }

  fun cycleOverlayCornerAnchor() {
    viewModelScope.launch {
      val current = preferencesRepository.preferencesFlow.first().overlayCornerAnchor
      preferencesRepository.setOverlayCornerAnchor(current.next())
    }
  }

  fun setOverlayCountdownSeconds(seconds: Int) {
    viewModelScope.launch { preferencesRepository.setOverlayCountdownSeconds(seconds) }
  }

  fun clearCoachCache() {
    viewModelScope.launch {
      geminiCoachService?.clearPersistentCache() ?: gameDao?.clearAllCoachCache()
    }
  }

  fun importPatchJsonUri(uri: Uri) {
    viewModelScope.launch {
      val lang = preferencesRepository.preferencesFlow.first().language
      _patchActionStatus.value = PatchActionStatus.Working
      when (val result = repository.importPatchFromUri(uri)) {
        is ImportResult.Success -> {
          _validationResult.value = result.validation
          syncLiveVersionStateToPatch(result.patchVersion)
          val syncedCount = autoSyncServerMetaAfterPatch(result.patchVersion, lang)
          val syncSuffix =
            if (syncedCount > 0) " • Synced $syncedCount champ Winrate/Tier." else ""
          _patchActionStatus.value =
            PatchActionStatus.Message(
              isError = false,
              text =
                "Imported Patch ${result.patchVersion}: +${result.validation.championsCount} champs, +${result.validation.itemsCount} items, +${result.validation.matchupsCount} matchups$syncSuffix",
            )
        }
        is ImportResult.Invalid -> {
          _validationResult.value = result.validation
          _patchActionStatus.value = PatchActionStatus.Message(isError = true, text = result.message)
        }
      }
    }
  }

  fun verifyDatabaseIntegrity() {
    viewModelScope.launch {
      _patchActionStatus.value = PatchActionStatus.Working
      val result = repository.validateCurrentDatabase()
      _validationResult.value = result
      _patchActionStatus.value =
        if (result.isValid) {
          PatchActionStatus.Message(
            isError = false,
            text =
              "Integrity OK (${result.championsCount} champions, ${result.itemsCount} items, ${result.runesCount} runes, ${result.matchupsCount} rules).",
          )
        } else {
          PatchActionStatus.Message(
            isError = true,
            text = result.errors.joinToString("\n"),
          )
        }
    }
  }

  fun resetToBundledSeed() {
    viewModelScope.launch {
      _patchActionStatus.value = PatchActionStatus.Working
      when (val result = repository.resetToBundledSeed()) {
        is ImportResult.Success -> {
          _validationResult.value = result.validation
          _patchActionStatus.value =
            PatchActionStatus.Message(
              isError = false,
              text = "Restored bundled Patch ${result.patchVersion} dataset.",
            )
        }
        is ImportResult.Invalid -> {
          _patchActionStatus.value = PatchActionStatus.Message(isError = true, text = result.message)
        }
      }
    }
  }

