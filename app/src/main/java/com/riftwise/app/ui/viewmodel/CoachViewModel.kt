package com.riftwise.app.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.riftwise.app.capture.CaptureTarget
import com.riftwise.app.core.AppContainer
import com.riftwise.app.ai.AiModelCatalog
import com.riftwise.app.ai.AiModelSpec
import com.riftwise.app.ai.AiProviderId
import com.riftwise.app.ai.ApiKeyTestResult
import com.riftwise.app.ai.CoachErrorKind
import com.riftwise.app.ai.CoachSpeechController
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.ai.CoachStreamEvent
import com.riftwise.app.ai.ExternalApiKeyStatus
import com.riftwise.app.ai.GeminiCoachService
import com.riftwise.app.ai.LiveCoachAnalysisResult
import com.riftwise.app.ai.LiveCoachOutcome
import com.riftwise.app.ai.LiveCoachVisionService
import com.riftwise.app.data.local.CoachCacheStats
import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchJournalEntryData
import com.riftwise.app.data.repository.GameDataRepository
import com.riftwise.app.domain.engine.CoachPlaybookSection
import com.riftwise.app.domain.engine.MatchJournalAggregator
import com.riftwise.app.domain.engine.OfflineCoachEngine
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


sealed interface GeminiUiState {
  data object Idle : GeminiUiState

  data class Loading(val modelLabel: String = "") : GeminiUiState

  data class Streaming(val text: String, val modelLabel: String = "") : GeminiUiState

  data class Success(val text: String) : GeminiUiState

  data class Error(
    val message: String,
    val errorKind: CoachErrorKind = CoachErrorKind.OTHER,
    val failedModelId: String = "",
    val suggestedFallbackModelId: String? = null,
  ) : GeminiUiState
}

data class ProviderKeyTestState(
  val isTesting: Boolean = false,
  val lastResult: ApiKeyTestResult? = null,
)

data class CoachChatMessage(
  val id: String,
  val isUser: Boolean,
  val text: String,
  val modelId: String = "",
  val modelLabel: String = "",
  val fromCache: Boolean = false,
  val isFallbackUsed: Boolean = false,
  val questionText: String = "",
)

enum class CoachPromptCategory(val labelTh: String, val labelEn: String) {
  ALL("ทั้งหมด", "All"),
  LANING("เทรดเลน", "Laning"),
  BUILD_COUNTER("ออกของ/แก้ทาง", "Build & Counter"),
  OBJECTIVES("ไฟต์/มังกร", "Fights & Obj"),
  COMEBACK("คัมแบ็ก", "Comeback"),
}

data class CoachQuickPrompt(
  val id: String,
  val shortLabel: String,
  val fullQuestion: String,
  val category: CoachPromptCategory = CoachPromptCategory.LANING,
)

data class LiveCoachUiState(
  val isAnalyzing: Boolean = false,
  val countdownSeconds: Int? = null,
  val previewBitmap: Bitmap? = null,
  val analysis: LiveCoachAnalysisResult? = null,
  val autoSpeakLive: Boolean = false,
  val errorMessage: String? = null,
)

data class CoachUiState(
  val allChampions: List<ChampionData> = emptyList(),
  val selectedChampion: ChampionData? = null,
  val selectedLane: Lane = Lane.MID,
  val enemyContext: List<ChampionData> = emptyList(),
  val offlinePlaybook: List<CoachPlaybookSection> = emptyList(),
  val quickPrompts: List<CoachQuickPrompt> = emptyList(),
  val activePatchVersion: String = "7.3f",
  val language: AppLanguage = AppLanguage.TH,
  val selectedCoachModelId: String = AiModelCatalog.AUTO_MODEL_ID,
  val selectedLiveModelId: String = AiModelCatalog.AUTO_MODEL_ID,
  val availableModels: List<AiModelSpec> = AiModelCatalog.allKnownModels(),
  val customAiModelIds: List<String> = emptyList(),
  val isRefreshingModels: Boolean = false,
  val modelRefreshMessage: String? = null,
  val keyStatus: ExternalApiKeyStatus = ExternalApiKeyStatus(),
  val cacheStats: CoachCacheStats = CoachCacheStats(),
  val cooldownModelIds: Set<String> = emptySet(),
  val playerMemorySummary: String = "",
  val journalGameCount: Int = 0,
  val recentChampionIds: List<String> = emptyList(),
)

