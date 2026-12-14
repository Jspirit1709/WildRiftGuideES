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


data class HomeUiState(
  val isLoading: Boolean = true,
  val activePatch: PatchNoteData? = null,
  val allPatchNotes: List<PatchNoteData> = emptyList(),
  val totalChampions: Int = 0,
  val totalItems: Int = 0,
  val favoriteChampions: List<ChampionData> = emptyList(),
  val topMetaChampions: List<ChampionData> = emptyList(),
  val topPlayedMeta: List<TopMetaChampionEntry> = emptyList(),
  val selectedMetaSortMode: TopMetaSortMode = TopMetaSortMode.MOST_PLAYED,
  val topMetaAvgWinRatePct: Double = 0.0,
  val topMetaAvgPickRatePct: Double = 0.0,
  val selectedTierLane: Lane? = null,
  val selectedMetaServer: MetaServerRegion = MetaServerRegion.CN_DIAMOND_PLUS,
  val lastMetaSyncMs: Long = 0L,
  val preferences: UserPreferences = UserPreferences(),
)

sealed interface PatchActionStatus {
  data object Idle : PatchActionStatus

  data object Working : PatchActionStatus

  data class Message(val isError: Boolean, val text: String) : PatchActionStatus
}

