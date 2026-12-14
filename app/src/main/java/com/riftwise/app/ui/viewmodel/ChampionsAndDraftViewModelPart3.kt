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


data class DraftUiState(
  val allChampions: List<ChampionData> = emptyList(),
  val allies: List<ChampionData> = emptyList(),
  val enemies: List<ChampionData> = emptyList(),
  val myChampionId: String? = null,
  val intendedLane: Lane = Lane.MID,
  val preferredRole: ChampionRole? = null,
  val report: DraftAnalysisReport? = null,
)

class DraftViewModel(
  private val repository: GameDataRepository,
  private val draftEngine: DraftAssistantEngine,
  private val appContainer: AppContainer? = null,
) : ViewModel() {
  private val _myChampionId = MutableStateFlow<String?>(null)
  private val _allyIds = MutableStateFlow<List<String>>(emptyList())
  private val _enemyIds = MutableStateFlow<List<String>>(emptyList())
  private val _intendedLane = MutableStateFlow(Lane.MID)
  private val _preferredRole = MutableStateFlow<ChampionRole?>(null)
  private var lastAppliedExternalSeq = 0L

  init {
    appContainer?.let { container ->
      viewModelScope.launch {
        container.sharedDraftContext.collect { ctx ->
          if (ctx.externalUpdateSeq > lastAppliedExternalSeq) {
            lastAppliedExternalSeq = ctx.externalUpdateSeq
            _myChampionId.value = ctx.myChampionId
            _allyIds.value = ctx.allyIds
            _enemyIds.value = ctx.enemyIds
            _intendedLane.value = ctx.intendedLane
            _preferredRole.value = ctx.preferredRole
          }
        }
      }
    }
  }

  val uiState: StateFlow<DraftUiState> =
    combine(
        repository.champions,
        repository.matchupRules,
        _allyIds,
        _enemyIds,
        _intendedLane,
        _preferredRole,
        _myChampionId,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val champions = values[0] as List<ChampionData>
        @Suppress("UNCHECKED_CAST")
        val rules = values[1] as List<com.riftwise.app.data.model.MatchupRuleData>
        @Suppress("UNCHECKED_CAST")
        val allyIds = values[2] as List<String>
        @Suppress("UNCHECKED_CAST")
        val enemyIds = values[3] as List<String>
        val lane = values[4] as Lane
        val role = values[5] as ChampionRole?
        val myChampId = values[6] as String?

        val champMap = champions.associateBy { it.id }
        val allies = allyIds.mapNotNull { champMap[it] }
        val enemies = enemyIds.mapNotNull { champMap[it] }
        val report =
          if (champions.isNotEmpty()) {
            draftEngine.analyzeDraft(allies, enemies, lane, role, champions, rules)
          } else null

        DraftUiState(
          allChampions = champions,
          allies = allies,
          enemies = enemies,
          myChampionId = myChampId ?: allies.firstOrNull()?.id,
          intendedLane = lane,
          preferredRole = role,
          report = report,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DraftUiState(),
      )

  private fun syncSharedDraftContext(persist: Boolean = false) {
    val container = appContainer ?: return
    val effectiveMy = _myChampionId.value?.takeIf { it in _allyIds.value } ?: _allyIds.value.firstOrNull()
    lastAppliedExternalSeq =
      container.updateSharedDraftContext(
        allyIds = _allyIds.value,
        enemyIds = _enemyIds.value,
        intendedLane = _intendedLane.value,
        preferredRole = _preferredRole.value,
        myChampionId = effectiveMy,
      )
    if (persist) {
      viewModelScope.launch {
        container.preferencesRepository.setLastMyChampAndLane(effectiveMy, _intendedLane.value)
      }
    }
  }

  fun setMyChampion(champId: String) {
    if (champId in _enemyIds.value) return
    val current = _allyIds.value.toMutableList()
    if (champId !in current) {
      if (current.size < 5) current.add(0, champId)
      else current[0] = champId
      _allyIds.value = current
    }
    _myChampionId.value = champId
    syncSharedDraftContext(persist = true)
  }

  fun addOrRemoveAlly(champId: String) {
    val current = _allyIds.value.toMutableList()
    if (champId in current) {
      current.remove(champId)
      if (_myChampionId.value == champId) {
        _myChampionId.value = current.firstOrNull()
      }
    } else if (current.size < 5 && champId !in _enemyIds.value) {
      current.add(champId)
      if (_myChampionId.value == null) {
        _myChampionId.value = champId
      }
    }
    _allyIds.value = current
    syncSharedDraftContext(persist = true)
  }

  fun addOrRemoveEnemy(champId: String) {
    val current = _enemyIds.value.toMutableList()
    if (champId in current) {
      current.remove(champId)
    } else if (current.size < 5 && champId !in _allyIds.value) {
      current.add(champId)
    }
    _enemyIds.value = current
    syncSharedDraftContext(persist = false)
  }

  fun setIntendedLane(lane: Lane) {
    _intendedLane.value = lane
    syncSharedDraftContext(persist = true)
  }

  fun setPreferredRole(role: ChampionRole?) {
    _preferredRole.value = role
    syncSharedDraftContext(persist = false)
  }

  fun clearDraft() {
    _allyIds.value = emptyList()
    _enemyIds.value = emptyList()
    _myChampionId.value = null
    syncSharedDraftContext(persist = false)
  }

  class Factory(
    private val repository: GameDataRepository,
    private val draftEngine: DraftAssistantEngine,
    private val appContainer: AppContainer? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      DraftViewModel(repository, draftEngine, appContainer) as T
  }
}
