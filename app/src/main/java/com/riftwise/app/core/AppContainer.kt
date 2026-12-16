package com.riftwise.app.core

import android.content.Context
import com.riftwise.app.capture.QuickScanCoordinator
import com.riftwise.app.ai.ExternalAiProvidersClient
import com.riftwise.app.ai.GeminiCoachService
import com.riftwise.app.ai.LiveCoachVisionService
import com.riftwise.app.ai.PostGameVisionService
import com.riftwise.app.ai.ScreenChampionScanner
import com.riftwise.app.data.local.AppDatabase
import com.riftwise.app.data.local.GameDao
import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.remote.OfficialPatchVersionChecker
import com.riftwise.app.data.remote.OtaPatchRepository
import com.riftwise.app.data.remote.ServerMetaSyncService
import com.riftwise.app.data.repository.GameDataRepository
import com.riftwise.app.domain.BuildAccuracyEngine
import com.riftwise.app.domain.ChampionScanMatcher
import com.riftwise.app.domain.DraftAssistantEngine
import com.riftwise.app.domain.MatchupCounterEngine
import com.riftwise.app.domain.OfflineCoachEngine
import com.riftwise.app.domain.SmartItemEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveMatchupContext(
  val myChampionId: String? = null,
  val lane: Lane = Lane.BARON,
  val enemyIds: List<String> = emptyList(),
  val externalUpdateSeq: Long = 0L,
)

data class ActiveDraftContext(
  val myChampionId: String? = null,
  val allyIds: List<String> = emptyList(),
  val enemyIds: List<String> = emptyList(),
  val intendedLane: Lane = Lane.MID,
  val preferredRole: ChampionRole? = null,
  val externalUpdateSeq: Long = 0L,
)

class AppContainer(context: Context) {
  val appContext: Context = context.applicationContext
  private val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
  val gameDao: GameDao by lazy { database.gameDao() }

  val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(appContext) }
  val secureApiKeyStore: SecureApiKeyStore by lazy { SecureApiKeyStore(appContext) }
  val externalAiClient: ExternalAiProvidersClient by lazy { ExternalAiProvidersClient() }

  val gameDataRepository: GameDataRepository by lazy {
    GameDataRepository(
      context = appContext,
      dao = gameDao,
      preferencesRepository = preferencesRepository,
    )
  }

  val matchupCounterEngine: MatchupCounterEngine by lazy { MatchupCounterEngine() }
  val smartItemEngine: SmartItemEngine by lazy { SmartItemEngine() }
  val draftAssistantEngine: DraftAssistantEngine by lazy { DraftAssistantEngine() }
  val offlineCoachEngine: OfflineCoachEngine by lazy { OfflineCoachEngine() }
  val buildAccuracyEngine: BuildAccuracyEngine by lazy {
    BuildAccuracyEngine(matchupCounterEngine, smartItemEngine)
  }
  val geminiCoachService: GeminiCoachService by lazy {
    GeminiCoachService(
      context = appContext,
      gameDao = gameDao,
      secureKeyStore = secureApiKeyStore,
      externalClient = externalAiClient,
    )
  }
  val championScanMatcher: ChampionScanMatcher by lazy { ChampionScanMatcher() }
  val screenChampionScanner: ScreenChampionScanner by lazy {
    ScreenChampionScanner(appContext, championScanMatcher)
  }
  val liveCoachVisionService: LiveCoachVisionService by lazy {
    LiveCoachVisionService(
      context = appContext,
      matcher = championScanMatcher,
      secureKeyStore = secureApiKeyStore,
      externalClient = externalAiClient,
    )
  }
  val postGameVisionService: PostGameVisionService by lazy {
    PostGameVisionService(
      context = appContext,
      matcher = championScanMatcher,
      accuracyEngine = buildAccuracyEngine,
      secureKeyStore = secureApiKeyStore,
      externalClient = externalAiClient,
    )
  }
  val otaPatchRepository: OtaPatchRepository by lazy {
    OtaPatchRepository(
      gameDataRepository = gameDataRepository,
      preferencesRepository = preferencesRepository,
    )
  }
  val officialPatchVersionChecker: OfficialPatchVersionChecker by lazy {
    OfficialPatchVersionChecker()
  }
  val serverMetaSyncService: ServerMetaSyncService by lazy { ServerMetaSyncService() }
  val overlayHubCoordinator: com.riftwise.app.overlay.OverlayHubCoordinator by lazy {
    com.riftwise.app.overlay.OverlayHubCoordinator()
  }
  val quickScanCoordinator: QuickScanCoordinator by lazy {
    QuickScanCoordinator(
      context = appContext,
      repository = gameDataRepository,
      preferencesRepository = preferencesRepository,
      scanner = screenChampionScanner,
      onApplyDetectedRoster = { myChampId, lane, allyIds, enemyIds ->
        applyDetectedRoster(
          myChampionId = myChampId,
          lane = lane,
          allyIds = allyIds,
          enemyIds = enemyIds,
        )
      },
    )
  }

  private val _sharedMatchupContext = MutableStateFlow(ActiveMatchupContext())
  val sharedMatchupContext: StateFlow<ActiveMatchupContext> = _sharedMatchupContext.asStateFlow()

  private val _sharedDraftContext = MutableStateFlow(ActiveDraftContext())
  val sharedDraftContext: StateFlow<ActiveDraftContext> = _sharedDraftContext.asStateFlow()

  private var seqCounter = 0L

  private val _lastActivityAtMs = MutableStateFlow(System.currentTimeMillis())
  val lastActivityAtMs: StateFlow<Long> = _lastActivityAtMs.asStateFlow()

  fun touchSessionActivity() {
    _lastActivityAtMs.value = System.currentTimeMillis()
  }

  suspend fun saveRecentSessionNow() {
    val matchup = _sharedMatchupContext.value
    val draft = _sharedDraftContext.value
    val myChamp = matchup.myChampionId ?: draft.myChampionId
    val enemies = matchup.enemyIds.ifEmpty { draft.enemyIds }
    val allies = draft.allyIds
    if (myChamp.isNullOrBlank() && allies.isEmpty() && enemies.isEmpty()) return
    preferencesRepository.saveRecentSessionSnapshot(
      myChampionId = myChamp,
      lane = matchup.lane,
      enemyChampionId = enemies.firstOrNull(),
      allyIds = allies,
      enemyIds = enemies,
    )
  }

  @Synchronized
  fun restoreRecentSessionIfIdle(prefs: com.riftwise.app.data.local.UserPreferences): Long {
    if (seqCounter > 0L) return seqCounter
    val cleanChamp = prefs.lastMyChampionId.takeIf { it.isNotBlank() }
    val targetLane = Lane.entries.firstOrNull { it.name == prefs.lastSelectedLaneId } ?: _sharedMatchupContext.value.lane
    val savedAllies = prefs.lastAllyIds.filter { it.isNotBlank() }.distinct().take(5)
    val savedEnemies =
      (prefs.lastEnemyIds + listOfNotNull(prefs.lastEnemyChampionId.takeIf { it.isNotBlank() }))
        .filter { it.isNotBlank() }
        .distinct()
        .take(5)
    if (cleanChamp == null && savedAllies.isEmpty() && savedEnemies.isEmpty() && prefs.lastSelectedLaneId.isBlank()) {
      return 0L
    }
    val nextSeq = ++seqCounter
    val effectiveMyChamp = cleanChamp ?: savedAllies.firstOrNull()
    val effectiveAllies =
      if (effectiveMyChamp != null && effectiveMyChamp !in savedAllies && savedAllies.size < 5) {
        listOf(effectiveMyChamp) + savedAllies
      } else savedAllies
    _sharedMatchupContext.value =
      ActiveMatchupContext(
        myChampionId = effectiveMyChamp,
        lane = targetLane,
        enemyIds = savedEnemies,
        externalUpdateSeq = nextSeq,
      )
    _sharedDraftContext.value =
      ActiveDraftContext(
        myChampionId = effectiveMyChamp,
        allyIds = effectiveAllies,
        enemyIds = savedEnemies,
        intendedLane = targetLane,
        preferredRole = null,
        externalUpdateSeq = nextSeq,
      )
    return nextSeq
  }

  @Synchronized
  fun restoreLastSelectionIfIdle(myChampionId: String?, lane: Lane?): Long {
    if (seqCounter > 0L) return seqCounter
    val cleanChamp = myChampionId?.takeIf { it.isNotBlank() }
    val targetLane = lane ?: _sharedMatchupContext.value.lane
    if (cleanChamp == null && lane == null) return 0L
    val nextSeq = ++seqCounter
    _sharedMatchupContext.value =
      _sharedMatchupContext.value.copy(
        myChampionId = cleanChamp ?: _sharedMatchupContext.value.myChampionId,
        lane = targetLane,
        externalUpdateSeq = nextSeq,
      )
    val currentAllies = _sharedDraftContext.value.allyIds
    val updatedAllies =
      if (cleanChamp != null && cleanChamp !in currentAllies && currentAllies.size < 5) {
        listOf(cleanChamp) + currentAllies
      } else currentAllies
    _sharedDraftContext.value =
      _sharedDraftContext.value.copy(
        myChampionId = cleanChamp ?: _sharedDraftContext.value.myChampionId,
        allyIds = updatedAllies,
        intendedLane = targetLane,
        externalUpdateSeq = nextSeq,
      )
    return nextSeq
  }

  @Synchronized
  fun updateSharedMatchupContext(
    myChampionId: String?,
    lane: Lane,
    enemyIds: List<String>,
    isExternal: Boolean = true,
  ): Long {
    touchSessionActivity()
    val nextSeq = ++seqCounter
    val cleanEnemies = enemyIds.filter { it != myChampionId }.distinct().take(5)
    _sharedMatchupContext.value =
      ActiveMatchupContext(
        myChampionId = myChampionId,
        lane = lane,
        enemyIds = cleanEnemies,
        externalUpdateSeq = nextSeq,
      )
    val currentDraft = _sharedDraftContext.value
    val baseAllies = currentDraft.allyIds.filter { it !in cleanEnemies }
    val updatedAllies =
      if (myChampionId != null && myChampionId !in baseAllies) {
        if (baseAllies.size < 5) listOf(myChampionId) + baseAllies
        else listOf(myChampionId) + baseAllies.drop(1)
      } else {
        baseAllies
      }
    _sharedDraftContext.value =
      currentDraft.copy(
        myChampionId = myChampionId ?: currentDraft.myChampionId,
        allyIds = updatedAllies,
        enemyIds = cleanEnemies,
        intendedLane = lane,
        externalUpdateSeq = nextSeq,
      )
    return nextSeq
  }

  @Synchronized
  fun updateSharedDraftContext(
    allyIds: List<String>,
    enemyIds: List<String>,
    intendedLane: Lane,
    preferredRole: ChampionRole? = _sharedDraftContext.value.preferredRole,
    myChampionId: String? = _sharedDraftContext.value.myChampionId,
  ): Long {
    touchSessionActivity()
    val nextSeq = ++seqCounter
    val cleanAllies = allyIds.distinct().take(5)
    val cleanEnemies = enemyIds.filter { it !in cleanAllies }.distinct().take(5)
    val effectiveMyChamp =
      myChampionId?.takeIf { it in cleanAllies && it !in cleanEnemies }
        ?: _sharedMatchupContext.value.myChampionId?.takeIf { it in cleanAllies && it !in cleanEnemies }
        ?: cleanAllies.firstOrNull()
        ?: _sharedMatchupContext.value.myChampionId?.takeIf { it !in cleanEnemies }

    _sharedDraftContext.value =
      ActiveDraftContext(
        myChampionId = effectiveMyChamp,
        allyIds = cleanAllies,
        enemyIds = cleanEnemies,
        intendedLane = intendedLane,
        preferredRole = preferredRole,
        externalUpdateSeq = nextSeq,
      )
    _sharedMatchupContext.value =
      ActiveMatchupContext(
        myChampionId = effectiveMyChamp,
        lane = intendedLane,
        enemyIds = cleanEnemies,
        externalUpdateSeq = nextSeq,
      )
    return nextSeq
  }

  @Synchronized
  fun applyDetectedRoster(
    myChampionId: String?,
    lane: Lane,
    allyIds: List<String>,
    enemyIds: List<String>,
  ) {
    touchSessionActivity()
    val nextSeq = ++seqCounter
    val cleanAllies = allyIds.distinct().take(5)
    val cleanEnemies = enemyIds.filter { it !in cleanAllies }.distinct().take(5)
    val effectiveMyChamp =
      myChampionId?.takeIf { it !in cleanEnemies } ?: cleanAllies.firstOrNull()

    _sharedMatchupContext.value =
      ActiveMatchupContext(
        myChampionId = effectiveMyChamp,
        lane = lane,
        enemyIds = cleanEnemies,
        externalUpdateSeq = nextSeq,
      )
    _sharedDraftContext.value =
      ActiveDraftContext(
        myChampionId = effectiveMyChamp,
        allyIds = cleanAllies,
        enemyIds = cleanEnemies,
        intendedLane = lane,
        preferredRole = null,
        externalUpdateSeq = nextSeq,
      )
  }

  companion object {
    @Volatile private var instance: AppContainer? = null

    fun getInstance(context: Context): AppContainer {
      val appCtx = context.applicationContext
      val existing = instance
      if (existing != null && existing.appContext === appCtx) {
        return existing
      }
      return synchronized(this) {
        val current = instance
        if (current != null && current.appContext === appCtx) {
          current
        } else {
          AppContainer(appCtx).also { instance = it }
        }
      }
    }
  }
}
