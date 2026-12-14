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



  fun clearPatchStatus() {
    _patchActionStatus.value = PatchActionStatus.Idle
  }

  fun clearOtaStatus() {
    _otaStatus.value = OtaCheckStatus.Idle
  }

  fun runStartupOtaCheckIfDue() {
    if (startupOtaChecked) return
    val repo = otaPatchRepository ?: return
    startupOtaChecked = true
    viewModelScope.launch {
      val lang = preferencesRepository.preferencesFlow.first().language
      val res = repo.checkForUpdatesOnLaunchIfDue(lang)
      if (res != null) {
        _otaStatus.value = res
      }
    }
  }

  fun saveOtaConfig(repoSlug: String, publicKeyBase64: String, autoCheckOnLaunch: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setOtaConfig(
        repoSlug = repoSlug.trim(),
        publicKeyBase64 = publicKeyBase64.trim(),
        autoCheckOnLaunch = autoCheckOnLaunch,
      )
    }
  }

  fun checkOtaUpdates(repoSlugOverride: String? = null, publicKeyOverride: String? = null) {
    val repo = otaPatchRepository ?: return
    viewModelScope.launch {
      val lang = preferencesRepository.preferencesFlow.first().language
      if (repoSlugOverride != null || publicKeyOverride != null) {
        val current = preferencesRepository.preferencesFlow.first()
        preferencesRepository.setOtaConfig(
          repoSlug = (repoSlugOverride ?: current.otaRepoSlug).trim(),
          publicKeyBase64 = (publicKeyOverride ?: current.otaPublicKeyBase64).trim(),
          autoCheckOnLaunch = current.autoCheckOtaOnLaunch,
        )
      }
      _otaStatus.value = OtaCheckStatus.Checking
      _otaStatus.value =
        repo.checkAndVerifyLatestRelease(
          repoSlugOverride = repoSlugOverride,
          publicKeyOverride = publicKeyOverride,
          language = lang,
        )
    }
  }

  fun applyVerifiedOtaPack() {
    val repo = otaPatchRepository ?: return
    val ready = (_otaStatus.value as? OtaCheckStatus.UpdateReady)?.download ?: return
    viewModelScope.launch {
      val lang = preferencesRepository.preferencesFlow.first().language
      _otaStatus.value = OtaCheckStatus.Checking
      val outcome = repo.applyVerifiedOtaPack(ready, lang)
      _otaStatus.value = outcome
      if (outcome is OtaCheckStatus.Applied) {
        _validationResult.value = ready.validation
        syncLiveVersionStateToPatch(outcome.patchVersion)
        val syncedCount = autoSyncServerMetaAfterPatch(outcome.patchVersion, lang)
        val syncNoteTh = if (syncedCount > 0) " และซิงค์ Winrate/Tier ($syncedCount แชมป์)" else ""
        val syncNoteEn = if (syncedCount > 0) " & synced $syncedCount champ stats" else ""
        _patchActionStatus.value =
          PatchActionStatus.Message(
            isError = false,
            text =
              if (lang == AppLanguage.TH) {
                "อัปเดต OTA Patch ${outcome.patchVersion} สำเร็จ$syncNoteTh (บันทึกจุด Rollback แล้ว)"
              } else {
                "Applied signed OTA Patch ${outcome.patchVersion}$syncNoteEn (Rollback snapshot saved)."
              },
          )
      }
    }
  }

  fun rollbackToPreviousPatch() {
    viewModelScope.launch {
      val lang = preferencesRepository.preferencesFlow.first().language
      _patchActionStatus.value = PatchActionStatus.Working
      when (val result = repository.rollbackToLatestSnapshot()) {
        is ImportResult.Success -> {
          _validationResult.value = result.validation
          _otaStatus.value = OtaCheckStatus.Idle
          syncLiveVersionStateToPatch(result.patchVersion)
          _patchActionStatus.value =
            PatchActionStatus.Message(
              isError = false,
              text =
                if (lang == AppLanguage.TH) {
                  "ย้อนกลับเป็น Patch ${result.patchVersion} เรียบร้อย"
                } else {
                  "Rolled back cleanly to Patch ${result.patchVersion}."
                },
            )
        }
        is ImportResult.Invalid -> {
          _patchActionStatus.value =
            PatchActionStatus.Message(isError = true, text = result.message)
        }
      }
    }
  }

  fun getSampleSchemaJson(): String = repository.buildSamplePatchPackTemplateJson()

  class Factory(
    private val repository: GameDataRepository,
    private val preferencesRepository: PreferencesRepository,
    private val gameDao: GameDao? = null,
    private val geminiCoachService: GeminiCoachService? = null,
    private val otaPatchRepository: OtaPatchRepository? = null,
    private val officialPatchChecker: OfficialPatchVersionChecker? = null,
    private val serverMetaSyncService: ServerMetaSyncService? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      HomeAndPatchViewModel(
        repository = repository,
        preferencesRepository = preferencesRepository,
        gameDao = gameDao,
        geminiCoachService = geminiCoachService,
        otaPatchRepository = otaPatchRepository,
        officialPatchChecker = officialPatchChecker,
        serverMetaSyncService = serverMetaSyncService,
      ) as T
  }
}
