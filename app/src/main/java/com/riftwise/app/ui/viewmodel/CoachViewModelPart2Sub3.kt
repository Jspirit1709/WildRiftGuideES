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



  private fun buildInstantLocalBrief(
    champion: ChampionData,
    lane: Lane,
    enemies: List<ChampionData>,
    language: AppLanguage,
  ): String {
    val loadout = champion.resolveForLane(lane)
    val sections = offlineCoachEngine.buildPlaybook(champion, lane, enemies)
    val earlySummary = sections.firstOrNull()?.body(language)?.lineSequence()?.firstOrNull().orEmpty()
    return if (language == AppLanguage.TH) {
      buildString {
        appendLine("⚡ สรุปด่วน (Local Coach — ${champion.displayName(language)} ${lane.labelTh}):")
        appendLine("• อัปสกิล: ${loadout.skillOrder} | Spells: ${loadout.spellIds.joinToString(" + ")}")
        appendLine("• ไอเทมหลัก: ${loadout.coreItemIds.take(3).joinToString(" → ")} | Enchant: ${loadout.enchantId}")
        if (earlySummary.isNotBlank()) append("• แผนต้นเกม: $earlySummary")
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

      return if (language == AppLanguage.TH) {
        val champTag = champName ?: "ตัวเรา"
        val laneTag = lane.labelTh
        listOf(
          CoachQuickPrompt(
            id = "trade_lv1_3",
            shortLabel = "เทรด Lv 1–3 & คุมเวฟ",
            fullQuestion =
              "เล่น $champTag เลน$laneTag ช่วง Lv 1–3 ควรอัพสกิล คุมเวฟ และหาจังหวะเทรดยังไงให้ได้เปรียบ?",
            category = CoachPromptCategory.LANING,
          ),
          CoachQuickPrompt(
            id = "power_spike",
            shortLabel = "จังหวะ All-In & Power Spike",
            fullQuestion =
              "$champTag เก่งสุดช่วงเลเวลไหนหรือตอนได้ไอเทมชิ้นไหน และคอมโบสั้นสำหรับคิลในเลน$laneTag ควรกดยังไง?",
            category = CoachPromptCategory.LANING,
          ),
          CoachQuickPrompt(
            id = "rush_item_enchant",
            shortLabel = "ไอเทมแรก & Enchant",
            fullQuestion =
              "เกมนี้ $champTag ควรออกชิ้นแรก รองเท้า และ Boot Enchant (เช่น Stasis/QSS) ชิ้นไหนก่อนเพราะอะไร?",
            category = CoachPromptCategory.BUILD_COUNTER,
          ),
          CoachQuickPrompt(
            id = "counter_threat",
            shortLabel = if (topEnemy != null) "แก้ทาง $topEnemy" else "แก้ทางศัตรูตัวหลัก",
            fullQuestion =
              if (topEnemy != null) {
                "วิธีรับมือ $topEnemy และทีมศัตรูเมื่อเล่น $champTag ต้องระวังสกิลไหนและออกไอเทมแก้ทางอะไร?"
              } else {
                "เวลาเจอตัวเบิร์สหรือฮีลแรงในเลน$laneTag $champTag ควรปรับบิลด์และจังหวะเข้าไฟต์ยังไง?"
              },
            category = CoachPromptCategory.BUILD_COUNTER,
          ),
          CoachQuickPrompt(
            id = "objective_setup",
            shortLabel = "ไฟต์มังกร / บารอน",
            fullQuestion =
              "จังหวะชิงมังกร/Herald นาที 5:00 และบารอน $champTag ควรยืนตำแหน่งตรงไหนและเปิดไฟต์เมื่อไหร่?",
            category = CoachPromptCategory.OBJECTIVES,
          ),
          CoachQuickPrompt(
            id = "teamfight_target",
            shortLabel = "ยืนตำแหน่งทีมไฟต์",
            fullQuestion =
              "ในทีมไฟต์ 5v5 $champTag ควรโฟกัสตัวไหนก่อน ระหว่างล้วงแครี่หรือกันหลังบ้านให้ทีม?",
            category = CoachPromptCategory.OBJECTIVES,
          ),
          CoachQuickPrompt(
            id = "play_behind",
            shortLabel = "คัมแบ็กตอนเสียเปรียบ",
            fullQuestion =
              "ถ้าช่วงต้นเกม $champTag เสียเปรียบหรือโดนกดเลน ต้องปรับวิธีฟาร์ม ออกของ และเดินเกมยังไงให้กลับมาชนะไฟต์ได้?",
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
            shortLabel = if (topEnemy != null) "Counter $topEnemy" else "Counter Top Threat",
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
