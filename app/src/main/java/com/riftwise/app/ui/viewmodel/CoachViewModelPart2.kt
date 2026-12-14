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
      val savedChamp = prefs.lastMyChampionId.takeIf { it.isNotBlank() }
      val savedLane = Lane.entries.firstOrNull { it.name == prefs.lastSelectedLaneId }
      appContainer.restoreLastSelectionIfIdle(savedChamp, savedLane)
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
          if (lang == AppLanguage.TH) {
            "โหลดโมเดลสำเร็จ ${discovered.distinctBy { it.id }.size} รายการ จาก $activeProviders Key"
          } else {
            "Loaded ${discovered.distinctBy { it.id }.size} models from $activeProviders key(s)"
          }
      } else if (activeProviders == 0) {
        _modelRefreshMessage.value =
          if (lang == AppLanguage.TH) {
            "ยังไม่ได้ใส่ API Key ภายนอก กรุณาเพิ่ม Key (Groq / OpenRouter / AI Studio) ก่อนรีเฟรช"
          } else {
            "No external API keys saved yet. Add a Groq/OpenRouter/AI Studio key first."
          }
      } else {
        _modelRefreshMessage.value =
          if (lang == AppLanguage.TH) {
            "ไม่สามารถดึงรายการโมเดลเพิ่มได้ (${lastError ?: "ลองใหม่อีกครั้ง"})"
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
        if (uiState.value.language == AppLanguage.TH) {
          "เพิ่มและเลือกใช้ ${spec.displayName} แล้ว"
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

