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



class HomeAndPatchViewModel(
  private val repository: GameDataRepository,
  private val preferencesRepository: PreferencesRepository,
  private val gameDao: GameDao? = null,
  private val geminiCoachService: GeminiCoachService? = null,
  private val otaPatchRepository: OtaPatchRepository? = null,
  private val officialPatchChecker: OfficialPatchVersionChecker? = null,
  private val serverMetaSyncService: ServerMetaSyncService? = null,
) : ViewModel() {

  private val _selectedTierLane = MutableStateFlow<Lane?>(null)
  private val _selectedMetaSortMode = MutableStateFlow(TopMetaSortMode.MOST_PLAYED)
  private val _patchActionStatus = MutableStateFlow<PatchActionStatus>(PatchActionStatus.Idle)
  val patchActionStatus: StateFlow<PatchActionStatus> = _patchActionStatus.asStateFlow()

  private val _validationResult = MutableStateFlow<ValidationResult?>(null)
  val validationResult: StateFlow<ValidationResult?> = _validationResult.asStateFlow()

  private val _otaStatus = MutableStateFlow<OtaCheckStatus>(OtaCheckStatus.Idle)
  val otaStatus: StateFlow<OtaCheckStatus> = _otaStatus.asStateFlow()

  private val _liveVersionState =
    MutableStateFlow<LiveVersionCheckState>(LiveVersionCheckState.Idle(appPatch = "7.3f"))
  val liveVersionState: StateFlow<LiveVersionCheckState> = _liveVersionState.asStateFlow()

  private val _metaRefreshState = MutableStateFlow<MetaRefreshState>(MetaRefreshState.Idle)
  val metaRefreshState: StateFlow<MetaRefreshState> = _metaRefreshState.asStateFlow()

  private var startupOtaChecked = false

  val preferences: StateFlow<UserPreferences> =
    preferencesRepository.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = UserPreferences(),
    )

  val coachCacheStats: StateFlow<CoachCacheStats> =
    (gameDao?.observeCoachCacheStats() ?: flowOf(CoachCacheStats())).stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = CoachCacheStats(),
    )

  val patchSnapshots: StateFlow<List<PatchSnapshotSummary>> =
    repository.patchSnapshots.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val homeUiState: StateFlow<HomeUiState> =
    combine(
        repository.champions,
        repository.items,
        repository.patchNotes,
        repository.favoriteChampionIds,
        preferences,
        _selectedTierLane,
        repository.matchJournal,
        _selectedMetaSortMode,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val champions = values[0] as List<ChampionData>
        @Suppress("UNCHECKED_CAST")
        val items = values[1] as List<com.riftwise.app.data.model.ItemData>
        @Suppress("UNCHECKED_CAST")
        val patchNotes = values[2] as List<PatchNoteData>
        @Suppress("UNCHECKED_CAST")
        val favIds = values[3] as Set<String>
        val prefs = values[4] as UserPreferences
        val tierLane = values[5] as Lane?
        @Suppress("UNCHECKED_CAST")
        val journalEntries = values[6] as List<MatchJournalEntryData>
        val metaSortMode = values[7] as TopMetaSortMode

        val favorites = champions.filter { it.id in favIds }
        val filteredMeta =
          champions
            .filter { tierLane == null || tierLane in it.lanes }
            .sortedWith(
              compareBy<ChampionData> { it.tierRank.sortOrder }.thenByDescending { it.winRatePct }
            )
        val topPlayedSlice =
          TopMetaRankingEngine.computeTopChampions(
            champions = champions,
            journalEntries = journalEntries,
            laneFilter = tierLane,
            sortMode = metaSortMode,
            limit = 5,
          )

        HomeUiState(
          isLoading = champions.isEmpty(),
          activePatch = patchNotes.firstOrNull { it.isActive } ?: patchNotes.firstOrNull(),
          allPatchNotes = patchNotes,
          totalChampions = champions.size,
          totalItems = items.size,
          favoriteChampions = favorites,
          topMetaChampions = filteredMeta,
          topPlayedMeta = topPlayedSlice.entries,
          selectedMetaSortMode = metaSortMode,
          topMetaAvgWinRatePct = topPlayedSlice.avgWinRatePct,
          topMetaAvgPickRatePct = topPlayedSlice.avgPickRatePct,
          selectedTierLane = tierLane,
          selectedMetaServer = MetaServerRegion.fromId(prefs.selectedMetaServerId),
          lastMetaSyncMs = prefs.lastMetaSyncMs,
          preferences = prefs,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(),
      )

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      val prefs = preferencesRepository.preferencesFlow.first()
      if (_liveVersionState.value is LiveVersionCheckState.Idle) {
        _liveVersionState.value =
          LiveVersionCheckState.Idle(
            appPatch = prefs.activePatchLabel,
            lastKnownOfficialPatch = prefs.lastKnownOfficialPatch.takeIf { it.isNotBlank() },
          )
      }
    }
  }

  fun selectTierLane(lane: Lane?) {
    _selectedTierLane.value = lane
  }

  fun selectMetaSortMode(mode: TopMetaSortMode) {
    _selectedMetaSortMode.value = mode
  }

  fun selectMetaServer(server: MetaServerRegion) {
    viewModelScope.launch {
      preferencesRepository.setSelectedMetaServerId(server.id)
      _metaRefreshState.value = MetaRefreshState.Idle
    }
  }

  fun checkLiveGameVersion() {
    val checker = officialPatchChecker ?: return
    viewModelScope.launch {
      val prefs = preferencesRepository.preferencesFlow.first()
      val appPatch = prefs.activePatchLabel.ifBlank { homeUiState.value.activePatch?.version ?: "7.3f" }
      val lang = prefs.language
      _liveVersionState.value = LiveVersionCheckState.Checking(appPatch)

      val officialResult = checker.fetchLatestOfficialPatch()
      if (officialResult.isFailure) {
        val msg = officialResult.exceptionOrNull()?.localizedMessage ?: "Network unavailable"
        _liveVersionState.value =
          LiveVersionCheckState.Error(
            appPatch = appPatch,
            reason =
              if (lang == AppLanguage.TH) "ตรวจสอบเวอร์ชั่นทางการไม่สำเร็จ: $msg"
              else "Failed to check official patch notes: $msg",
          )
        return@launch
      }

      val official = officialResult.getOrThrow()
      val now = System.currentTimeMillis()
      preferencesRepository.setOfficialPatchCheck(official.patchVersion, now)

      val cmp = OfficialPatchParser.comparePatchVersions(official.patchVersion, appPatch)
      if (cmp <= 0) {
        _liveVersionState.value =
          LiveVersionCheckState.Matched(
            appPatch = appPatch,
            officialPatch = official.patchVersion,
            officialUrl = official.articleUrl,
            checkedAtMs = now,
          )
      } else {
        var otaReady: com.riftwise.app.data.remote.VerifiedOtaDownload? = null
        var otaHint: String? = null
        val otaRepo = otaPatchRepository
        if (otaRepo != null && otaRepo.isValidRepoSlug(prefs.otaRepoSlug) && prefs.otaPublicKeyBase64.isNotBlank()) {
          when (val otaRes = otaRepo.checkAndVerifyLatestRelease(language = lang)) {
            is OtaCheckStatus.UpdateReady -> {
              otaReady = otaRes.download
              _otaStatus.value = otaRes
            }
            is OtaCheckStatus.UpToDate -> {
              otaHint =
                if (lang == AppLanguage.TH) {
                  "OTA Repo (${otaRes.remoteTag}) ยังไม่อัปเดตเป็น Patch ${official.patchVersion}"
                } else {
                  "OTA Repo (${otaRes.remoteTag}) has not published Patch ${official.patchVersion} yet."
                }
            }
            is OtaCheckStatus.Error -> {
              otaHint = otaRes.message
            }
            else -> Unit
          }
        } else {
          otaHint =
            if (lang == AppLanguage.TH) {
              "ตั้งค่า OTA Repo ใน Patch Center หรือนำเข้าไฟล์ .json เพื่ออัปเดตเป็น ${official.patchVersion}"
            } else {
              "Configure OTA Repo in Patch Center or import a .json pack to update to ${official.patchVersion}."
            }
        }

        _liveVersionState.value =
          LiveVersionCheckState.Outdated(
            appPatch = appPatch,
            officialPatch = official.patchVersion,
            officialUrl = official.articleUrl,
            otaReady = otaReady,
            otaMessage = otaHint,
            checkedAtMs = now,
          )
      }
    }
  }

  fun applyUpdateFromLiveVersionCheck() {
    val repo = otaPatchRepository ?: return
    val outdated = _liveVersionState.value as? LiveVersionCheckState.Outdated ?: return
    val ready = outdated.otaReady ?: return
    viewModelScope.launch {
      val lang = preferencesRepository.preferencesFlow.first().language
      _liveVersionState.value = LiveVersionCheckState.Checking(outdated.appPatch)
      when (val outcome = repo.applyVerifiedOtaPack(ready, lang)) {
        is OtaCheckStatus.Applied -> {
          _otaStatus.value = outcome
          _validationResult.value = ready.validation
          val syncedCount = autoSyncServerMetaAfterPatch(outcome.patchVersion, lang)
          val now = System.currentTimeMillis()
          val cmp = OfficialPatchParser.comparePatchVersions(outdated.officialPatch, outcome.patchVersion)
          val syncedSuffix =
            if (syncedCount > 0) {
              if (lang == AppLanguage.TH) " • ซิงค์ Winrate/Tier ${syncedCount} แชมป์"
              else " • Synced $syncedCount champ stats"
            } else ""
          _liveVersionState.value =
            if (cmp <= 0) {
              LiveVersionCheckState.Matched(
                appPatch = outcome.patchVersion,
                officialPatch = outdated.officialPatch,
                officialUrl = outdated.officialUrl,
                checkedAtMs = now,
              )
            } else {
              LiveVersionCheckState.Outdated(
                appPatch = outcome.patchVersion,
                officialPatch = outdated.officialPatch,
                officialUrl = outdated.officialUrl,
                otaReady = null,
                otaMessage =
                  if (lang == AppLanguage.TH) {
                    "อัปเดตเป็น ${outcome.patchVersion} แล้ว$syncedSuffix (ทางการอยู่ที่ ${outdated.officialPatch})"
                  } else {
                    "Updated to ${outcome.patchVersion}$syncedSuffix (Live game is ${outdated.officialPatch})."
                  },
                checkedAtMs = now,
              )
            }
        }
        is OtaCheckStatus.Error -> {
          _liveVersionState.value =
            LiveVersionCheckState.Error(appPatch = outdated.appPatch, reason = outcome.message)
        }
        else -> Unit
      }
    }
  }

  private suspend fun autoSyncServerMetaAfterPatch(appliedPatch: String, lang: AppLanguage): Int {
    val service = serverMetaSyncService ?: return 0
    return runCatching {
      val champs = repository.champions.first()
      val result = service.fetchCnRankedStats(champs)
      if (result.isSuccess) {
        val payload = result.getOrThrow()
        val updated = repository.updateChampionMetaMetrics(payload.updates, patchLabelOverride = appliedPatch)
        val now = System.currentTimeMillis()
        preferencesRepository.setMetaSyncTimestamp(now)
        _metaRefreshState.value =
          MetaRefreshState.Synced(
            server = MetaServerRegion.CN_DIAMOND_PLUS,
            patchVersion = appliedPatch,
            updatedCount = updated,
            syncedAtMs = now,
            note =
              if (lang == AppLanguage.TH) {
                "ซิงค์ Winrate & Tier List (${updated} แชมป์) ตามแพทช์ $appliedPatch แล้ว"
              } else {
                "Auto-synced Winrate & Tier List ($updated champs) for Patch $appliedPatch"
              },
          )
        updated
      } else {
        0
      }
    }.getOrDefault(0)
  }

