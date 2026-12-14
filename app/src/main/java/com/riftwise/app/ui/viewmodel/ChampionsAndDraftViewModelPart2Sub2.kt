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



  fun updatePostGameDraft(
    regenerateLessons: Boolean = false,
    transform: (PostGameScanDraft) -> PostGameScanDraft,
  ) {
    val currentEval = _postGameState.value.evaluation ?: return
    val updatedDraft = transform(currentEval.draft)
    val state = uiState.value
    val reEvaluated =
      postGameVisionService?.evaluateManualOrEdited(
        draft = updatedDraft,
        items = state.itemsById.values.toList(),
        runes = _allRunes.value,
        spells = _allSpells.value,
        matchupRules = _allRules.value,
        language = state.language,
        regenerateLessonsFromEngine = regenerateLessons,
      ) ?: currentEval.copy(draft = updatedDraft)

    _postGameState.update {
      it.copy(evaluation = reEvaluated, isSaved = false)
    }
  }

  fun savePostGameToJournal(onSaved: (MatchJournalEntryData) -> Unit = {}) {
    val eval = _postGameState.value.evaluation ?: return
    val draft = eval.draft
    val champ = draft.myChampion ?: return
    val report = eval.accuracyReport
    val state = uiState.value

    val entry =
      MatchJournalEntryData(
        championId = champ.id,
        lane = draft.detectedLane,
        isWin = draft.isWin,
        kills = draft.kills,
        deaths = draft.deaths,
        assists = draft.assists,
        goldEarned = draft.goldEarned,
        durationMinutes = draft.durationMinutes,
        boughtItemIds = draft.boughtItems.map { it.id },
        recommendedItemIds = report?.recommendedItems?.map { it.id }.orEmpty(),
        enemyChampionIds = draft.enemyChampions.map { it.id },
        buildAccuracyPct = report?.accuracyPct ?: 75,
        lessons = draft.lessons.ifEmpty {
          report?.feedback(state.language).orEmpty().take(3)
        },
        mistakeTags = report?.mistakeTags.orEmpty(),
        patchVersion = preferencesRepository?.preferencesFlow?.let { "7.3f" } ?: "7.3f",
      )

    viewModelScope.launch {
      val patchLabel =
        preferencesRepository?.preferencesFlow?.first()?.activePatchLabel ?: entry.patchVersion
      val finalEntry = entry.copy(patchVersion = patchLabel)
      val id = repository.saveMatchJournalEntry(finalEntry)
      val persisted = finalEntry.copy(id = id)
      _postGameState.update { it.copy(isSaved = true, lastSavedEntry = persisted) }
      onSaved(persisted)
    }
  }

  fun deleteMatchJournalEntry(id: Long) {
    viewModelScope.launch { repository.deleteMatchJournalEntry(id) }
  }

  class Factory(
    private val repository: GameDataRepository,
    private val postGameVisionService: PostGameVisionService? = null,
    private val preferencesRepository: PreferencesRepository? = null,
    private val appContainer: AppContainer? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      ChampionsViewModel(
        repository = repository,
        postGameVisionService = postGameVisionService,
        preferencesRepository = preferencesRepository,
        appContainer = appContainer,
      ) as T
  }
}

