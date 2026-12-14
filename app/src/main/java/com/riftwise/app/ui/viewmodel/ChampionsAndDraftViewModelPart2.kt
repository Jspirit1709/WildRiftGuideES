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



class ChampionsViewModel(
  private val repository: GameDataRepository,
  private val postGameVisionService: PostGameVisionService? = null,
  private val preferencesRepository: PreferencesRepository? = null,
  private val appContainer: AppContainer? = null,
) : ViewModel() {
  private val _searchQuery = MutableStateFlow("")
  private val _selectedLane = MutableStateFlow<Lane?>(null)
  private val _selectedRole = MutableStateFlow<ChampionRole?>(null)
  private val _onlyFavorites = MutableStateFlow(false)
  private val _sortMode = MutableStateFlow(ChampionSortMode.TIER)

  private val _postGameState = MutableStateFlow(PostGameReviewUiState())
  val postGameState: StateFlow<PostGameReviewUiState> = _postGameState.asStateFlow()
  private var postGameScanJob: Job? = null

  private val _allRunes = MutableStateFlow<List<RuneData>>(emptyList())
  private val _allSpells = MutableStateFlow<List<SpellData>>(emptyList())
  private val _allRules = MutableStateFlow<List<MatchupRuleData>>(emptyList())

  init {
    viewModelScope.launch { repository.runes.collect { _allRunes.value = it } }
    viewModelScope.launch { repository.spells.collect { _allSpells.value = it } }
    viewModelScope.launch { repository.matchupRules.collect { _allRules.value = it } }
  }

  val uiState: StateFlow<ChampionsUiState> =
    combine(
        repository.champions,
        repository.items,
        repository.runes,
        repository.spells,
        repository.favoriteChampionIds,
        repository.customBuilds,
        repository.matchJournal,
        _searchQuery,
        _selectedLane,
        _selectedRole,
        _onlyFavorites,
        _sortMode,
        preferencesRepository?.preferencesFlow
          ?: kotlinx.coroutines.flow.flowOf(com.riftwise.app.data.local.UserPreferences()),
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val champions = values[0] as List<ChampionData>
        @Suppress("UNCHECKED_CAST")
        val items = values[1] as List<ItemData>
        @Suppress("UNCHECKED_CAST")
        val runes = values[2] as List<RuneData>
        @Suppress("UNCHECKED_CAST")
        val spells = values[3] as List<SpellData>
        @Suppress("UNCHECKED_CAST")
        val favIds = values[4] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val customBuilds = values[5] as List<CustomBuildData>
        @Suppress("UNCHECKED_CAST")
        val journalEntries = values[6] as List<MatchJournalEntryData>
        val query = (values[7] as String).trim().lowercase()
        val lane = values[8] as Lane?
        val role = values[9] as ChampionRole?
        val onlyFav = values[10] as Boolean
        val sortMode = values[11] as ChampionSortMode
        val prefs = values[12] as com.riftwise.app.data.local.UserPreferences

        val filtered =
          champions
            .filter { champ ->
              val matchesQuery =
                query.isBlank() ||
                  champ.nameEn.lowercase().contains(query) ||
                  champ.nameTh.lowercase().contains(query) ||
                  champ.titleEn.lowercase().contains(query)
              val matchesLane = lane == null || lane in champ.lanes
              val matchesRole = role == null || role in champ.roles
              val matchesFav = !onlyFav || champ.id in favIds
              matchesQuery && matchesLane && matchesRole && matchesFav
            }
            .let { list ->
              when (sortMode) {
                ChampionSortMode.TIER ->
                  list.sortedWith(
                    compareBy<ChampionData> { it.tierRank.sortOrder }.thenByDescending { it.winRatePct }
                  )
                ChampionSortMode.WIN_RATE ->
                  list.sortedWith(
                    compareByDescending<ChampionData> { it.winRatePct }.thenBy { it.tierRank.sortOrder }
                  )
              }
            }

        val champMap = champions.associateBy { it.id }
        val journalSummary =
          MatchJournalAggregator.summarize(journalEntries, champMap, prefs.language)

        ChampionsUiState(
          allChampions = champions,
          filteredChampions = filtered,
          favoriteIds = favIds,
          searchQuery = query,
          selectedLane = lane,
          selectedRole = role,
          onlyFavorites = onlyFav,
          sortMode = sortMode,
          itemsById = items.associateBy { it.id },
          runesById = runes.associateBy { it.id },
          spellsById = spells.associateBy { it.id },
          customBuilds = customBuilds,
          matchJournal = journalEntries,
          journalSummary = journalSummary,
          language = prefs.language,
          activePatchVersion =
            prefs.activePatchLabel.ifBlank { champions.firstOrNull()?.patchVersion ?: "7.3f" },
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChampionsUiState(),
      )

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setSelectedLane(lane: Lane?) {
    _selectedLane.value = lane
  }

  fun setSelectedRole(role: ChampionRole?) {
    _selectedRole.value = role
  }

  fun setOnlyFavorites(onlyFavorites: Boolean) {
    _onlyFavorites.value = onlyFavorites
  }

  fun setSortMode(mode: ChampionSortMode) {
    _sortMode.value = mode
  }

  fun toggleFavorite(championId: String) {
    val isFav = championId in uiState.value.favoriteIds
    viewModelScope.launch { repository.toggleFavorite(championId, isFav) }
  }

  fun saveCustomBuild(build: CustomBuildData) {
    viewModelScope.launch { repository.saveCustomBuild(build) }
  }

  fun deleteCustomBuild(id: Long) {
    viewModelScope.launch { repository.deleteCustomBuild(id) }
  }

  fun openPostGameSheet(preselectedChamp: ChampionData? = null) {
    val state = uiState.value
    val activeCtx = appContainer?.sharedMatchupContext?.value
    val champ =
      preselectedChamp
        ?: state.allChampions.firstOrNull { it.id == activeCtx?.myChampionId }
        ?: state.allChampions.firstOrNull()
    val lane = activeCtx?.lane ?: champ?.lanes?.firstOrNull() ?: Lane.MID
    val enemies =
      activeCtx?.enemyIds?.mapNotNull { id -> state.allChampions.firstOrNull { it.id == id } }.orEmpty()
    val draft =
      PostGameScanDraft(
        isWin = true,
        myChampion = champ,
        detectedLane = lane,
        kills = 6,
        deaths = 3,
        assists = 8,
        goldEarned = 14200,
        durationMinutes = 18,
        boughtItems = emptyList(),
        enemyChampions = enemies,
        lessons = emptyList(),
        spokenBriefing = "",
      )
    val eval =
      postGameVisionService?.evaluateManualOrEdited(
        draft = draft,
        items = state.itemsById.values.toList(),
        runes = _allRunes.value,
        spells = _allSpells.value,
        matchupRules = _allRules.value,
        language = state.language,
        regenerateLessonsFromEngine = true,
      ) ?: PostGameEvaluationResult(draft, null)

    _postGameState.value =
      PostGameReviewUiState(
        isSheetOpen = true,
        isScanning = false,
        previewBitmap = null,
        evaluation = eval,
        errorMessage = null,
        isSaved = false,
      )
  }

  fun dismissPostGameSheet() {
    postGameScanJob?.cancel()
    _postGameState.update { it.copy(isSheetOpen = false, isScanning = false) }
  }

  fun scanPostGameUri(uri: Uri, preview: Bitmap? = null) {
    val service = postGameVisionService ?: return
    postGameScanJob?.cancel()
    postGameScanJob =
      viewModelScope.launch {
        repository.ensureSeeded()
        val state = uiState.value
        val activeCtx = appContainer?.sharedMatchupContext?.value
        val prefs = preferencesRepository?.preferencesFlow?.first()
        val lang = prefs?.language ?: state.language
        val modelId = prefs?.selectedLiveModelId ?: AiModelCatalog.AUTO_MODEL_ID
        val fallbackChamp =
          state.allChampions.firstOrNull { it.id == activeCtx?.myChampionId }
            ?: state.allChampions.firstOrNull()
        val fallbackLane = activeCtx?.lane ?: fallbackChamp?.lanes?.firstOrNull() ?: Lane.MID

        _postGameState.update {
          it.copy(
            isSheetOpen = true,
            isScanning = true,
            previewBitmap = preview ?: it.previewBitmap,
            errorMessage = null,
            isSaved = false,
          )
        }

        val outcome =
          service.scanScoreboardUri(
            uri = uri,
            champions = state.allChampions,
            items = state.itemsById.values.toList(),
            runes = _allRunes.value.ifEmpty { repository.runes.first() },
            spells = _allSpells.value.ifEmpty { repository.spells.first() },
            matchupRules = _allRules.value.ifEmpty { repository.matchupRules.first() },
            fallbackChampion = fallbackChamp,
            fallbackLane = fallbackLane,
            patchVersion = prefs?.activePatchLabel ?: "7.3f",
            language = lang,
            preferredModelId = modelId,
          )
        handlePostGameOutcome(outcome)
      }
  }

  fun scanPostGameBitmap(bitmap: Bitmap, preview: Bitmap? = bitmap) {
    val service = postGameVisionService ?: return
    postGameScanJob?.cancel()
    postGameScanJob =
      viewModelScope.launch {
        repository.ensureSeeded()
        val state = uiState.value
        val activeCtx = appContainer?.sharedMatchupContext?.value
        val prefs = preferencesRepository?.preferencesFlow?.first()
        val lang = prefs?.language ?: state.language
        val modelId = prefs?.selectedLiveModelId ?: AiModelCatalog.AUTO_MODEL_ID
        val fallbackChamp =
          state.allChampions.firstOrNull { it.id == activeCtx?.myChampionId }
            ?: state.allChampions.firstOrNull()
        val fallbackLane = activeCtx?.lane ?: fallbackChamp?.lanes?.firstOrNull() ?: Lane.MID

        _postGameState.update {
          it.copy(
            isSheetOpen = true,
            isScanning = true,
            previewBitmap = preview ?: it.previewBitmap,
            errorMessage = null,
            isSaved = false,
          )
        }

        val outcome =
          service.scanScoreboardBitmap(
            sourceBitmap = bitmap,
            champions = state.allChampions,
            items = state.itemsById.values.toList(),
            runes = _allRunes.value.ifEmpty { repository.runes.first() },
            spells = _allSpells.value.ifEmpty { repository.spells.first() },
            matchupRules = _allRules.value.ifEmpty { repository.matchupRules.first() },
            fallbackChampion = fallbackChamp,
            fallbackLane = fallbackLane,
            patchVersion = prefs?.activePatchLabel ?: "7.3f",
            language = lang,
            preferredModelId = modelId,
          )
        handlePostGameOutcome(outcome)
      }
  }

  private fun handlePostGameOutcome(outcome: PostGameScanOutcome) {
    when (outcome) {
      is PostGameScanOutcome.Success -> {
        _postGameState.update {
          it.copy(
            isScanning = false,
            evaluation = outcome.result,
            errorMessage = null,
            isSaved = false,
          )
        }
      }
      is PostGameScanOutcome.Failure -> {
        _postGameState.update {
          it.copy(
            isScanning = false,
            errorMessage = outcome.message,
          )
        }
      }
    }
  }

