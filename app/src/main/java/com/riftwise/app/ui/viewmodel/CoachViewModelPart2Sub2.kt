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
        val outcome =
          liveCoachVisionService.analyzeUri(
            uri = uri,
            catalog = catalog,
            fallbackChampion = current.selectedChampion,
            fallbackLane = current.selectedLane,
            patchVersion = current.activePatchVersion,
            language = current.language,
            preferredModelId = current.selectedLiveModelId,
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
        val outcome =
          liveCoachVisionService.analyzeBitmap(
            sourceBitmap = bitmap,
            catalog = catalog,
            fallbackChampion = current.selectedChampion,
            fallbackLane = current.selectedLane,
            patchVersion = current.activePatchVersion,
            language = current.language,
            preferredModelId = current.selectedLiveModelId,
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
      if (state.language == AppLanguage.TH) {
        val resTag = if (entry.isWin) "ชนะ" else "แพ้"
        "เพิ่งจบเกม $champName ($resTag ${entry.kills}/${entry.deaths}/${entry.assists}, Build Accuracy ${entry.buildAccuracyPct}%) " +
          "อยากให้ช่วยวางแผนแก้จุดพลาดเกมหน้า โดยเฉพาะช่วงต้นเกมและลำดับไอเทมครับ"
      } else {
        val resTag = if (entry.isWin) "WIN" else "LOSS"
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
          if (current.language == AppLanguage.TH) {
            "\n\n⏳ กำลังให้ $loadingLabel วิเคราะห์เชิงลึก..."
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

    streamJob =
      viewModelScope.launch {
        geminiCoachService
          .streamCoachingAdvice(
            question = question,
            champion = current.selectedChampion,
            lane = current.selectedLane,
            enemies = current.enemyContext,
            patchVersion = current.activePatchVersion,
            language = current.language,
            preferredModelId = targetModelId,
            bypassCache = bypassCache,
            playerMemorySummary = current.playerMemorySummary,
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

