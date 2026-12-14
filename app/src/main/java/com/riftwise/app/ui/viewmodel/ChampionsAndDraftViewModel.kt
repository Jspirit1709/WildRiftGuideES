package com.riftwise.app.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.riftwise.app.core.AppContainer
import com.riftwise.app.ai.AiModelCatalog
import com.riftwise.app.ai.PostGameEvaluationResult
import com.riftwise.app.ai.PostGameScanDraft
import com.riftwise.app.ai.PostGameScanOutcome
import com.riftwise.app.ai.PostGameVisionService
import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.CustomBuildData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchJournalEntryData
import com.riftwise.app.data.model.MatchupRuleData
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.repository.GameDataRepository
import com.riftwise.app.domain.engine.DraftAnalysisReport
import com.riftwise.app.domain.engine.DraftAssistantEngine
import com.riftwise.app.domain.engine.MatchJournalAggregator
import com.riftwise.app.domain.engine.MatchJournalSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


enum class ChampionSortMode {
  TIER,
  WIN_RATE,
}

data class PostGameReviewUiState(
  val isSheetOpen: Boolean = false,
  val isScanning: Boolean = false,
  val previewBitmap: Bitmap? = null,
  val evaluation: PostGameEvaluationResult? = null,
  val errorMessage: String? = null,
  val isSaved: Boolean = false,
  val lastSavedEntry: MatchJournalEntryData? = null,
)

data class ChampionsUiState(
  val allChampions: List<ChampionData> = emptyList(),
  val filteredChampions: List<ChampionData> = emptyList(),
  val favoriteIds: Set<String> = emptySet(),
  val searchQuery: String = "",
  val selectedLane: Lane? = null,
  val selectedRole: ChampionRole? = null,
  val onlyFavorites: Boolean = false,
  val sortMode: ChampionSortMode = ChampionSortMode.TIER,
  val itemsById: Map<String, ItemData> = emptyMap(),
  val runesById: Map<String, RuneData> = emptyMap(),
  val spellsById: Map<String, SpellData> = emptyMap(),
  val customBuilds: List<CustomBuildData> = emptyList(),
  val matchJournal: List<MatchJournalEntryData> = emptyList(),
  val journalSummary: MatchJournalSummary = MatchJournalSummary(),
  val language: AppLanguage = AppLanguage.TH,
  val activePatchVersion: String = "7.3f",
)

