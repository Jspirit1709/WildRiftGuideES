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
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiModelSpec
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.ai.ApiKeyTestResult
import com.riftwise.app.ai.CoachErrorKind
import com.riftwise.app.ai.CoachSpeechController
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.ai.CoachStreamEvent
import com.riftwise.app.data.ai.ExternalApiKeyStatus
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
import com.riftwise.app.domain.CoachPlaybookSection
import com.riftwise.app.domain.MatchJournalAggregator
import com.riftwise.app.domain.OfflineCoachEngine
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
    val errorKind: CoachErrorKind = CoachErrorKind.UNKNOWN,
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

enum class CoachPromptCategory(val labelES: String, val labelEn: String) {
  ALL("Todos", "All"),
  LANING("Línea", "Laning"),
  BUILD_COUNTER("Items/Contrarrestar", "Build & Counter"),
  OBJECTIVES("Peleas/Objetivos", "Fights & Obj"),
  COMEBACK("Remontada", "Comeback"),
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
  val language: AppLanguage = AppLanguage.ES,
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

class CoachViewModel(
  private val appContext: Context,
  private val repository: GameDataRepository,
  private val preferencesRepository: PreferencesRepository,
  private val offlineCoachEngine: OfflineCoachEngine,
  private val geminiCoachService: GeminiCoachService,
  private val liveCoachVisionService: LiveCoachVisionService,
  private val appContainer: AppContainer,
) : ViewModel() {

  private val speechController = CoachSpeechController(appContext)
  val speechState: StateFlow<CoachSpeechState> = speechController.state

  private val _selectedChampId = MutableStateFlow<String?>(null)
  private val _selectedLane = MutableStateFlow(Lane.MID)
  private val _enemyIds = MutableStateFlow<List<String>>(emptyList())

  private val _geminiState = MutableStateFlow<GeminiUiState>(GeminiUiState.Idle)
  val geminiState: StateFlow<GeminiUiState> = _geminiState.asStateFlow()

  private val _messages = MutableStateFlow<List<CoachChatMessage>>(emptyList())
  val messages: StateFlow<List<CoachChatMessage>> = _messages.asStateFlow()

  private val _liveState = MutableStateFlow(LiveCoachUiState())
  val liveState: StateFlow<LiveCoachUiState> = _liveState.asStateFlow()

  private val _keyTestStates = MutableStateFlow<Map<AiProviderId, ProviderKeyTestState>>(emptyMap())
  val keyTestStates: StateFlow<Map<AiProviderId, ProviderKeyTestState>> = _keyTestStates.asStateFlow()

  private val _fetchedDynamicModels = MutableStateFlow<List<AiModelSpec>>(emptyList())
  private val _isRefreshingModels = MutableStateFlow(false)
  private val _modelRefreshMessage = MutableStateFlow<String?>(null)
  private val modelCatalogStateFlow =
    combine(_fetchedDynamicModels, _isRefreshingModels, _modelRefreshMessage) { fetched, refreshing, msg ->
      Triple(fetched, refreshing, msg)
    }

  private var streamJob: Job? = null
  private var liveJob: Job? = null
  private var liveCountdownJob: Job? = null
  private var lastQuestion: String? = null
  private var messageSeq = 0L
  private var lastAppliedExternalSeq = 0L

  val uiState: StateFlow<CoachUiState> =
    combine(
        repository.champions,
        preferencesRepository.preferencesFlow,
        _selectedChampId,
        _selectedLane,
        _enemyIds,
        appContainer.secureApiKeyStore.keyStatusFlow,
        appContainer.gameDao.observeCoachCacheStats(),
        geminiCoachService.cooldownModelIds,
        repository.matchJournal,
        modelCatalogStateFlow,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val champions = values[0] as List<ChampionData>
        val prefs = values[1] as com.riftwise.app.data.local.UserPreferences
        val champId = values[2] as String?
        val lane = values[3] as Lane
        @Suppress("UNCHECKED_CAST")
        val enemyIds = values[4] as List<String>
        val keyStatus = values[5] as ExternalApiKeyStatus
        val cacheStats = values[6] as CoachCacheStats
        @Suppress("UNCHECKED_CAST")
        val cooldowns = values[7] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val journalEntries = values[8] as List<MatchJournalEntryData>
        @Suppress("UNCHECKED_CAST")
        val catalogTriple = values[9] as Triple<List<AiModelSpec>, Boolean, String?>
        val fetchedModels = catalogTriple.first
        val isRefreshingModels = catalogTriple.second
        val modelRefreshMsg = catalogTriple.third

        val customSpecs =
          prefs.customAiModelIds
            .map { AiModelCatalog.findById(it) }
            .filter { it.id != AiModelCatalog.AUTO_MODEL_ID }
        AiModelCatalog.setDynamicModels(fetchedModels + customSpecs)
        val availableModels = AiModelCatalog.allKnownModels()

        val map = champions.associateBy { it.id }
        val selected = map[champId] ?: champions.firstOrNull()
        val enemies = enemyIds.mapNotNull { map[it] }
        val playbook =
          if (selected != null) {
            offlineCoachEngine.buildPlaybook(selected, lane, enemies)
          } else emptyList()
        val prompts = buildQuickPrompts(selected, lane, enemies, prefs.language)
        val playerMemory =
          MatchJournalAggregator.buildCoachPlayerMemory(journalEntries, map, selected?.id)

        CoachUiState(
          allChampions = champions,
          selectedChampion = selected,
          selectedLane = lane,
          enemyContext = enemies,
          offlinePlaybook = playbook,
          quickPrompts = prompts,
          activePatchVersion = prefs.activePatchLabel,
          language = prefs.language,
          selectedCoachModelId = prefs.selectedCoachModelId,
          selectedLiveModelId = prefs.selectedLiveModelId,
          availableModels = availableModels,
          customAiModelIds = prefs.customAiModelIds,
          isRefreshingModels = isRefreshingModels,
          modelRefreshMessage = modelRefreshMsg,
          keyStatus = keyStatus,
          cacheStats = cacheStats,
          cooldownModelIds = cooldowns,
          playerMemorySummary = playerMemory,
          journalGameCount = journalEntries.size,
          recentChampionIds = prefs.recentChampionIds,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CoachUiState(),
      )

  @Volatile
  var consumerRole: com.riftwise.app.overlay.LiveCaptureConsumer =
    com.riftwise.app.overlay.LiveCaptureConsumer.MAIN_ACTIVITY

  init {
    viewModelScope.launch {
      val prefs = preferencesRepository.preferencesFlow.first()
      appContainer.restoreRecentSessionIfIdle(prefs)
    }

    viewModelScope.launch {
      appContainer.sharedMatchupContext.collect { ctx ->
        if (ctx.externalUpdateSeq > lastAppliedExternalSeq) {
          lastAppliedExternalSeq = ctx.externalUpdateSeq
          if (ctx.myChampionId != null) {
            _selectedChampId.value = ctx.myChampionId
          }
          _selectedLane.value = ctx.lane
          _enemyIds.value = ctx.enemyIds
        }
      }
    }

    viewModelScope.launch {
      appContainer.quickScanCoordinator.liveCoachFrames.collect { bitmap ->
        val activeConsumer = appContainer.overlayHubCoordinator.liveConsumer.value
        val overlayRunning = appContainer.overlayHubCoordinator.state.value.isServiceRunning
        val shouldConsume =
          if (consumerRole == com.riftwise.app.overlay.LiveCaptureConsumer.OVERLAY_HUB) {
            overlayRunning && activeConsumer == com.riftwise.app.overlay.LiveCaptureConsumer.OVERLAY_HUB
          } else {
            !overlayRunning || activeConsumer == com.riftwise.app.overlay.LiveCaptureConsumer.MAIN_ACTIVITY
          }
        if (shouldConsume) {
          analyzeLiveBitmap(bitmap)
        }
      }
    }
  }

  fun selectChampion(champ: ChampionData) {
    _selectedChampId.value = champ.id
    val nextLane =
      if (champ.lanes.isEmpty() || _selectedLane.value in champ.lanes) {
        _selectedLane.value
      } else {
        champ.lanes.first()
      }
    _selectedLane.value = nextLane
    lastAppliedExternalSeq =
      appContainer.updateSharedMatchupContext(
        myChampionId = champ.id,
        lane = nextLane,
        enemyIds = _enemyIds.value,
      )
    viewModelScope.launch { preferencesRepository.setLastMyChampAndLane(champ.id, nextLane) }
  }

  fun selectLane(lane: Lane) {
    _selectedLane.value = lane
    val currentChampId = _selectedChampId.value ?: uiState.value.selectedChampion?.id
    lastAppliedExternalSeq =
      appContainer.updateSharedMatchupContext(
        myChampionId = currentChampId,
        lane = lane,
        enemyIds = _enemyIds.value,
      )
    viewModelScope.launch { preferencesRepository.setLastSelectedLane(lane) }
  }

  fun selectCoachModel(modelId: String) {
    viewModelScope.launch { preferencesRepository.setSelectedCoachModelId(modelId) }
  }

  fun selectLiveModel(modelId: String) {
    viewModelScope.launch { preferencesRepository.setSelectedLiveModelId(modelId) }
  }

  fun refreshProviderModels() {
    val lang = uiState.value.language
    viewModelScope.launch {
      _isRefreshingModels.value = true
      _modelRefreshMessage.value = null
      val discovered = mutableListOf<AiModelSpec>()
      var activeProviders = 0
      var lastError: String? = null

      AiModelCatalog.externalProviders.forEach { provider ->
        val rawKey = appContainer.secureApiKeyStore.getKey(provider).orEmpty()
        if (rawKey.isNotBlank()) {
          activeProviders++
          appContainer.externalAiClient
            .fetchAvailableModels(provider, rawKey)
            .onSuccess { specs -> discovered += specs }
            .onFailure { err -> lastError = "${provider.shortLabel}: ${err.message}" }
        }
      }

      if (discovered.isNotEmpty()) {
        _fetchedDynamicModels.value = discovered.distinctBy { it.id }
        _modelRefreshMessage.value =
          if (lang == AppLanguage.ES) {
            "Se cargaron ${discovered.distinctBy { it.id }.size} modelos desde $activeProviders clave(s)"
          } else {
            "Loaded ${discovered.distinctBy { it.id }.size} models from $activeProviders key(s)"
          }
      } else if (activeProviders == 0) {
        _modelRefreshMessage.value =
          if (lang == AppLanguage.ES) {
            "Aún no se ha guardado ninguna clave de API externa. Añade una clave (Groq / OpenRouter / AI Studio) antes de actualizar"
          } else {
            "No external API keys saved yet. Add a Groq/OpenRouter/AI Studio key first."
          }
      } else {
        _modelRefreshMessage.value =
          if (lang == AppLanguage.ES) {
            "No se pudieron obtener más modelos (${lastError ?: "inténtalo de nuevo"})"
          } else {
            "Could not fetch models (${lastError ?: "try again"})"
          }
      }
      _isRefreshingModels.value = false
    }
  }

  fun addCustomModel(provider: AiProviderId, rawModelId: String, forVision: Boolean = false) {
    val cleaned = rawModelId.trim()
    if (cleaned.isEmpty()) return
    val spec = AiModelCatalog.buildDynamicSpec(provider, cleaned)
    viewModelScope.launch {
      preferencesRepository.addCustomAiModelId(spec.id)
      if (forVision) {
        preferencesRepository.setSelectedLiveModelId(spec.id)
      } else {
        preferencesRepository.setSelectedCoachModelId(spec.id)
      }
      _modelRefreshMessage.value =
        if (uiState.value.language == AppLanguage.ES) {
          "Añadido y seleccionado ${spec.displayName}"
        } else {
          "Added and selected ${spec.displayName}"
        }
    }
  }

  fun removeCustomModel(fullModelId: String) {
    viewModelScope.launch {
      preferencesRepository.removeCustomAiModelId(fullModelId)
      if (uiState.value.selectedCoachModelId == fullModelId) {
        preferencesRepository.setSelectedCoachModelId(AiModelCatalog.AUTO_MODEL_ID)
      }
      if (uiState.value.selectedLiveModelId == fullModelId) {
        preferencesRepository.setSelectedLiveModelId(AiModelCatalog.AUTO_MODEL_ID)
      }
    }
  }

  fun clearModelRefreshMessage() {
    _modelRefreshMessage.value = null
  }

  fun saveAndTestApiKey(provider: AiProviderId, rawKey: String) {
    val lang = uiState.value.language
    viewModelScope.launch {
      _keyTestStates.update { it + (provider to ProviderKeyTestState(isTesting = true)) }
      val result = appContainer.externalAiClient.testProviderKey(provider, rawKey, lang)
      if (result.isValid) {
        appContainer.secureApiKeyStore.saveKey(provider, rawKey)
      }
      _keyTestStates.update {
        it + (provider to ProviderKeyTestState(isTesting = false, lastResult = result))
      }
    }
  }

  fun clearApiKey(provider: AiProviderId) {
    appContainer.secureApiKeyStore.clearKey(provider)
    _keyTestStates.update { it - provider }
    val currentTextSpec = AiModelCatalog.findById(uiState.value.selectedCoachModelId)
    if (currentTextSpec.provider == provider) {
      selectCoachModel(AiModelCatalog.AUTO_MODEL_ID)
    }
    val currentLiveSpec = AiModelCatalog.findById(uiState.value.selectedLiveModelId)
    if (currentLiveSpec.provider == provider) {
      selectLiveModel(AiModelCatalog.AUTO_MODEL_ID)
    }
  }

  fun clearKeyTestStatus(provider: AiProviderId) {
    _keyTestStates.update { it - provider }
  }

  fun clearAiCache() {
    viewModelScope.launch { geminiCoachService.clearPersistentCache() }
  }

  fun toggleSpeak(messageId: String, text: String) {
    speechController.toggleSpeak(messageId, text, uiState.value.language)
  }

  fun stopSpeaking() {
    speechController.stop()
  }

  fun clearSpeechError() {
    speechController.clearError()
  }

  fun setLiveModeActive(active: Boolean) {
    appContainer.quickScanCoordinator.setCaptureTarget(
      if (active) CaptureTarget.LIVE_COACH else CaptureTarget.QUICK_SCAN_SHEET
    )
  }

  fun reportLiveError(message: String) {
    _liveState.update { it.copy(isAnalyzing = false, countdownSeconds = null, errorMessage = message) }
  }

  fun clearLiveError() {
    _liveState.update { it.copy(errorMessage = null) }
  }

  fun toggleAutoSpeakLive() {
    _liveState.update { it.copy(autoSpeakLive = !it.autoSpeakLive) }
  }

  fun startLiveCaptureCountdown(seconds: Int = 3, onFireCapture: () -> Unit) {
    liveCountdownJob?.cancel()
    liveCountdownJob =
      viewModelScope.launch {
        for (sec in seconds downTo 1) {
          _liveState.update { it.copy(countdownSeconds = sec, errorMessage = null) }
          delay(1000L)
        }
        _liveState.update { it.copy(countdownSeconds = null) }
        onFireCapture()
      }
  }

  fun cancelLiveCountdown() {
    liveCountdownJob?.cancel()
    _liveState.update { it.copy(countdownSeconds = null) }
  }

  fun analyzeLiveUri(uri: Uri) {
    liveJob?.cancel()
    liveJob =
      viewModelScope.launch {
        val thumb = withContext(Dispatchers.IO) { decodePreviewThumbnail(uri) }
        _liveState.update {
          it.copy(
            isAnalyzing = true,
            countdownSeconds = null,
            previewBitmap = thumb ?: it.previewBitmap,
            errorMessage = null,
          )
        }
        repository.ensureSeeded()
        val current = uiState.value
        val catalog = current.allChampions.ifEmpty { repository.champions.first() }
        val prefs = preferencesRepository.preferencesFlow.first()
        val outcome =
          liveCoachVisionService.analyzeUri(
            uri = uri,
            catalog = catalog,
            fallbackChampion = current.selectedChampion,
            fallbackLane = current.selectedLane,
            patchVersion = current.activePatchVersion,
            language = current.language,
            preferredModelId = current.selectedLiveModelId,
            playerName = prefs.playerName,
          )
        handleLiveOutcome(outcome, current.language)
      }
  }

  fun analyzeLiveBitmap(bitmap: Bitmap) {
    liveJob?.cancel()
    liveJob =
      viewModelScope.launch {
        val thumb = withContext(Dispatchers.Default) { createThumbnail(bitmap) }
        _liveState.update {
          it.copy(
            isAnalyzing = true,
            countdownSeconds = null,
            previewBitmap = thumb,
            errorMessage = null,
          )
        }
        repository.ensureSeeded()
        val current = uiState.value
        val catalog = current.allChampions.ifEmpty { repository.champions.first() }
        val prefs = preferencesRepository.preferencesFlow.first()
        val outcome =
          liveCoachVisionService.analyzeBitmap(
            sourceBitmap = bitmap,
            catalog = catalog,
            fallbackChampion = current.selectedChampion,
            fallbackLane = current.selectedLane,
            patchVersion = current.activePatchVersion,
            language = current.language,
            preferredModelId = current.selectedLiveModelId,
            playerName = prefs.playerName,
          )
        handleLiveOutcome(outcome, current.language)
      }
  }

  fun speakLiveBriefing() {
    val analysis = _liveState.value.analysis ?: return
    val text = buildLiveSpeechText(analysis)
    if (text.isNotBlank()) {
      speechController.toggleSpeak("live_briefing", text, uiState.value.language)
    }
  }

  private fun handleLiveOutcome(outcome: LiveCoachOutcome, language: AppLanguage) {
    when (outcome) {
      is LiveCoachOutcome.Success -> {
        val res = outcome.result
        if (res.allies.isNotEmpty() || res.enemies.isNotEmpty()) {
          appContainer.applyDetectedRoster(
            myChampionId = res.myChampion?.id,
            lane = res.detectedLane,
            allyIds = res.allies.map { it.id },
            enemyIds = res.enemies.map { it.id },
          )
        }
        _liveState.update {
          it.copy(
            isAnalyzing = false,
            analysis = res,
            errorMessage = null,
          )
        }
        if (consumerRole == com.riftwise.app.overlay.LiveCaptureConsumer.OVERLAY_HUB) {
          appContainer.overlayHubCoordinator.wakeBubbleForNewResult(
            tab = com.riftwise.app.data.model.OverlayHubTab.COACH
          )
        }
        if (_liveState.value.autoSpeakLive) {
          val text = buildLiveSpeechText(res)
          if (text.isNotBlank()) {
            speechController.speak("live_briefing", text, language)
          }
        }
      }
      is LiveCoachOutcome.Failure -> {
        _liveState.update {
          it.copy(
            isAnalyzing = false,
            errorMessage = outcome.message,
          )
        }
      }
    }
  }

  private fun buildLiveSpeechText(analysis: LiveCoachAnalysisResult): String {
    if (analysis.spokenBriefing.isNotBlank()) return analysis.spokenBriefing
    return buildString {
      if (analysis.headline.isNotBlank()) append(analysis.headline).append(". ")
      if (analysis.recommendedPicks.isNotEmpty()) {
        append(analysis.recommendedPicks.joinToString(", ") { "${it.championName}: ${it.reason}" })
          .append(". ")
      }
      if (analysis.recommendedItems.isNotEmpty()) {
        append(analysis.recommendedItems.joinToString(", ")).append(". ")
      }
      if (analysis.earlyLanePlan.isNotBlank()) append(analysis.earlyLanePlan)
    }.trim()
  }

  fun askGeminiCoach(question: String, bypassCache: Boolean = false) {
    val trimmed = question.trim()
    if (trimmed.isBlank()) return
    lastQuestion = trimmed
    val userMsgId = "msg_${++messageSeq}"
    _messages.value = _messages.value + CoachChatMessage(id = userMsgId, isUser = true, text = trimmed)
    launchCoachRequest(trimmed, bypassCache = bypassCache)
  }

  fun regenerateQuestion(question: String) {
    val trimmed = question.trim()
    if (trimmed.isBlank()) return
    lastQuestion = trimmed
    launchCoachRequest(trimmed, bypassCache = true)
  }

  fun retryLastQuestion() {
    val q = lastQuestion ?: _messages.value.lastOrNull { it.isUser }?.text ?: return
    launchCoachRequest(q, bypassCache = false)
  }

  fun switchModelAndRetry(modelId: String) {
    viewModelScope.launch {
      preferencesRepository.setSelectedCoachModelId(modelId)
      val q = lastQuestion ?: _messages.value.lastOrNull { it.isUser }?.text
      if (q != null) {
        launchCoachRequest(q, bypassCache = false, overrideModelId = modelId)
      }
    }
  }

  fun askMatchFollowUp(entry: MatchJournalEntryData) {
    _selectedChampId.value = entry.championId
    _selectedLane.value = entry.lane
    _enemyIds.value = entry.enemyChampionIds
    appContainer.updateSharedMatchupContext(
      myChampionId = entry.championId,
      lane = entry.lane,
      enemyIds = entry.enemyChampionIds,
      isExternal = false,
    )
    val state = uiState.value
    val champName =
      state.allChampions.firstOrNull { it.id == entry.championId }?.displayName(state.language)
        ?: entry.championId
    val prompt =
      if (state.language == AppLanguage.ES) {
        val resTag = if (entry.isWin) "victoria" else "derrota"
        "Acabo de terminar una partida de $champName ($resTag ${entry.kills}/${entry.deaths}/${entry.assists}, Precisión de build ${entry.buildAccuracyPct}%). " +
          "Quiero que me ayudes a planificar las correcciones para la próxima partida, especialmente en la fase de carril y el orden de los objetos."
      } else {
        val resTag = if (entry.isWin) "WIN" else "PÉRDIDA"
        "Review my recent $champName match ($resTag ${entry.kills}/${entry.deaths}/${entry.assists}, Build Accuracy ${entry.buildAccuracyPct}%). " +
          "Give me concrete fixes for laning and itemization next game."
      }
    askGeminiCoach(prompt)
  }

  private fun launchCoachRequest(
    question: String,
    bypassCache: Boolean,
    overrideModelId: String? = null,
  ) {
    val current = uiState.value
    val targetModelId = overrideModelId ?: current.selectedCoachModelId
    val loadingLabel = AiModelCatalog.findById(targetModelId).displayName
    streamJob?.cancel()
    val instantLocalBrief =
      current.selectedChampion?.let { champ ->
        buildInstantLocalBrief(champ, current.selectedLane, current.enemyContext, current.language)
      }
    _geminiState.value =
      if (!instantLocalBrief.isNullOrBlank()) {
        val statusFooter =
          if (current.language == AppLanguage.ES) {
            "\n\n⏳ $loadingLabel está generando un análisis más profundo..."
          } else {
            "\n\n⏳ Streaming deeper analysis from $loadingLabel..."
          }
        GeminiUiState.Streaming(
          text = instantLocalBrief + statusFooter,
          modelLabel = "Local Coach + $loadingLabel",
        )
      } else {
        GeminiUiState.Loading(modelLabel = loadingLabel)
      }

    val targetChampion = current.selectedChampion ?: return

    streamJob =
      viewModelScope.launch {
        val prefs = preferencesRepository.preferencesFlow.first()
        geminiCoachService
          .streamCoachingAdvice(
            question = question,
            champion = targetChampion,
            lane = current.selectedLane,
            enemies = current.enemyContext,
            patchVersion = current.activePatchVersion,
            language = current.language,
            preferredModelId = targetModelId,
            bypassCache = bypassCache,
            playerMemorySummary = current.playerMemorySummary,
            playerName = prefs.playerName,
          )
          .collect { event ->
            when (event) {
              is CoachStreamEvent.Chunk -> {
                _geminiState.value =
                  GeminiUiState.Streaming(
                    text = event.accumulatedText,
                    modelLabel = event.modelLabel,
                  )
              }
              is CoachStreamEvent.Completed -> {
                _geminiState.value = GeminiUiState.Success(event.finalText)
                val botMsgId = "msg_${++messageSeq}"
                _messages.value =
                  _messages.value +
                    CoachChatMessage(
                      id = botMsgId,
                      isUser = false,
                      text = event.finalText,
                      modelId = event.modelId,
                      modelLabel = event.modelLabel,
                      fromCache = event.fromCache,
                      isFallbackUsed = event.isFallbackUsed,
                      questionText = question,
                    )
                if (consumerRole == com.riftwise.app.overlay.LiveCaptureConsumer.OVERLAY_HUB) {
                  appContainer.overlayHubCoordinator.wakeBubbleForNewResult(
                    tab = com.riftwise.app.data.model.OverlayHubTab.COACH
                  )
                }
              }
              is CoachStreamEvent.Error -> {
                _geminiState.value =
                  GeminiUiState.Error(
                    message = event.message,
                    errorKind = event.kind,
                    failedModelId = event.failedModelId,
                    suggestedFallbackModelId = event.suggestedFallbackModelId,
                  )
              }
            }
          }
      }
  }

  private fun buildInstantLocalBrief(
    champion: ChampionData,
    lane: Lane,
    enemies: List<ChampionData>,
    language: AppLanguage,
  ): String {
    val loadout = champion.resolveForLane(lane)
    val sections = offlineCoachEngine.buildPlaybook(champion, lane, enemies)
    val earlySummary = sections.firstOrNull()?.body(language)?.lineSequence()?.firstOrNull().orEmpty()
    return if (language == AppLanguage.ES) {
      buildString {
        appendLine("⚡ Resumen rápido (Local Coach — ${champion.displayName(language)} ${lane.labelES}):")
        appendLine("• Habilidades: ${loadout.skillOrder} | Hechizos: ${loadout.spellIds.joinToString(" + ")}")
        appendLine("• Objetos principales: ${loadout.coreItemIds.take(3).joinToString(" → ")} | Encantamiento: ${loadout.enchantId}")
        if (earlySummary.isNotBlank()) append("• Plan de inicio: $earlySummary")
      }.trim()
    } else {
      buildString {
        appendLine("⚡ Instant Brief (Local Coach — ${champion.displayName(language)} ${lane.labelEn}):")
        appendLine("• Skills: ${loadout.skillOrder} | Spells: ${loadout.spellIds.joinToString(" + ")}")
        appendLine("• Core: ${loadout.coreItemIds.take(3).joinToString(" → ")} | Enchant: ${loadout.enchantId}")
        if (earlySummary.isNotBlank()) append("• Early Plan: $earlySummary")
      }.trim()
    }
  }

  fun clearChat() {
    streamJob?.cancel()
    speechController.stop()
    lastQuestion = null
    _messages.value = emptyList()
    _geminiState.value = GeminiUiState.Idle
  }

  override fun onCleared() {
    speechController.shutdown()
    super.onCleared()
  }

  private fun decodePreviewThumbnail(uri: Uri): Bitmap? {
    return try {
      val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
      appContext.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)
      }?.let { createThumbnail(it) }
    } catch (_: Exception) {
      null
    }
  }

  private fun createThumbnail(source: Bitmap): Bitmap {
    val maxSide = max(source.width, source.height)
    if (maxSide <= 640 || maxSide <= 0) return source
    val ratio = 640f / maxSide.toFloat()
    val w = (source.width * ratio).roundToInt().coerceAtLeast(1)
    val h = (source.height * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, w, h, true)
  }

  companion object {
    internal fun buildQuickPrompts(
      champion: ChampionData?,
      lane: Lane,
      enemies: List<ChampionData>,
      language: AppLanguage,
    ): List<CoachQuickPrompt> {
      val champName = champion?.displayName(language)
      val topEnemy = enemies.firstOrNull()?.displayName(language)

      return if (language == AppLanguage.ES) {
        val champTag = champName ?: "mi campeón"
        val laneTag = lane.labelES
        listOf(
          CoachQuickPrompt(
            id = "trade_lv1_3",
            shortLabel = "Trade Lv 1–3 y oleada",
            fullQuestion =
              "Jugando $champTag en la línea $laneTag durante los niveles 1–3, ¿cómo debo mejorar habilidades, controlar la oleada y buscar momentos de intercambio para sacar ventaja?",
            category = CoachPromptCategory.LANING,
          ),
          CoachQuickPrompt(
            id = "power_spike",
            shortLabel = "Momento de All-In y Power Spike",
            fullQuestion =
              "¿En qué nivel o con qué objeto $champTag alcanza su mayor pico de poder en la línea $laneTag, y qué combo corto para conseguir kills debería buscar?",
            category = CoachPromptCategory.LANING,
          ),
          CoachQuickPrompt(
            id = "rush_item_enchant",
            shortLabel = "Primer objeto y encantamiento",
            fullQuestion =
              "En esta partida, ¿qué primer objeto, botas y encantamiento de botas (como Stasis/QSS) debería comprar $champTag primero y por qué?",
            category = CoachPromptCategory.BUILD_COUNTER,
          ),
          CoachQuickPrompt(
            id = "counter_threat",
            shortLabel = if (topEnemy != null) "Contrarrestar a $topEnemy" else "Contrarrestar la mayor amenaza",
            fullQuestion =
              if (topEnemy != null) {
                "¿Cómo contrarrestar a $topEnemy y al equipo enemigo jugando $champTag? ¿Qué habilidades debo vigilar y qué objetos defensivos comprar?"
              } else {
                "Contra burst fuerte o mucha curación en la línea $laneTag, ¿cómo debe $champTag ajustar su build y el momento de entrar en peleas?"
              },
            category = CoachPromptCategory.BUILD_COUNTER,
          ),
          CoachQuickPrompt(
            id = "objective_setup",
            shortLabel = "Pelea de dragón / Barón",
            fullQuestion =
              "¿En qué posición debe colocarse $champTag y cuándo iniciar peleas alrededor del dragón/Herald de las 5:00 y del Barón tardío?",
            category = CoachPromptCategory.OBJECTIVES,
          ),
          CoachQuickPrompt(
            id = "teamfight_target",
            shortLabel = "Posicionamiento en peleas de equipo",
            fullQuestion =
              "En peleas de equipo 5v5 como $champTag, ¿debo enfocarme primero en el carry enemigo o proteger a los míos?",
            category = CoachPromptCategory.OBJECTIVES,
          ),
          CoachQuickPrompt(
            id = "play_behind",
            shortLabel = "Remontada cuando vas perdiendo",
            fullQuestion =
              "Si $champTag va perdiendo a inicio de partida o le dominan la línea, ¿cómo ajustar el farmeo, la build y el juego para remontar y ganar peleas?",
            category = CoachPromptCategory.COMEBACK,
          ),
        )
      } else {
        val champTag = champName ?: "my champion"
        val laneTag = lane.labelEn
        listOf(
          CoachQuickPrompt(
            id = "trade_lv1_3",
            shortLabel = "Lv 1–3 Trade & Wave",
            fullQuestion =
              "Playing $champTag in $laneTag, how should I manage the wave and trade levels 1–3?",
            category = CoachPromptCategory.LANING,
          ),
          CoachQuickPrompt(
            id = "power_spike",
            shortLabel = "All-In & Power Spike",
            fullQuestion =
              "At what level and core item does $champTag spike hardest in $laneTag, and what kill combo should I look for?",
            category = CoachPromptCategory.LANING,
          ),
          CoachQuickPrompt(
            id = "rush_item_enchant",
            shortLabel = "First Item & Enchant",
            fullQuestion =
              "For $champTag in this match, what first core item, boots, and boot enchant (Stasis/QSS/etc.) should I rush?",
            category = CoachPromptCategory.BUILD_COUNTER,
          ),
          CoachQuickPrompt(
            id = "counter_threat",
            shortLabel = if (topEnemy != null) "Counter $topEnemy" else "Amenaza de encimera",
            fullQuestion =
              if (topEnemy != null) {
                "How do I counter $topEnemy and the enemy comp with $champTag, including key cooldowns and counter items?"
              } else {
                "Against heavy burst or healing in $laneTag, how should $champTag adapt items and positioning?"
              },
            category = CoachPromptCategory.BUILD_COUNTER,
          ),
          CoachQuickPrompt(
            id = "objective_setup",
            shortLabel = "Dragon / Baron Setup",
            fullQuestion =
              "How should $champTag position and play around 5:00 Dragon/Herald and late Baron fights?",
            category = CoachPromptCategory.OBJECTIVES,
          ),
          CoachQuickPrompt(
            id = "teamfight_target",
            shortLabel = "Teamfight Target",
            fullQuestion =
              "In 5v5 teamfights as $champTag, should I dive the backline or peel for my carries first?",
            category = CoachPromptCategory.OBJECTIVES,
          ),
          CoachQuickPrompt(
            id = "play_behind",
            shortLabel = "Play From Behind",
            fullQuestion =
              "If $champTag falls behind early, how do I farm safely, build budget defense, and look for comeback picks?",
            category = CoachPromptCategory.COMEBACK,
          ),
        )
      }
    }
  }

  class Factory(
    private val appContext: Context,
    private val repository: GameDataRepository,
    private val preferencesRepository: PreferencesRepository,
    private val offlineCoachEngine: OfflineCoachEngine,
    private val geminiCoachService: GeminiCoachService,
    private val liveCoachVisionService: LiveCoachVisionService,
    private val appContainer: AppContainer,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      CoachViewModel(
        appContext,
        repository,
        preferencesRepository,
        offlineCoachEngine,
        geminiCoachService,
        liveCoachVisionService,
        appContainer,
      ) as T
  }
}
