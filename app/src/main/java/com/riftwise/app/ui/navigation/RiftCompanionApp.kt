package com.riftwise.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.remote.LiveVersionCheckState
import com.riftwise.app.overlay.LiveCaptureConsumer
import com.riftwise.app.overlay.OverlayActionBridge
import com.riftwise.app.overlay.OverlayHubService
import com.riftwise.app.ui.components.GameHubDrawerSheet
import com.riftwise.app.ui.components.LiveVersionCheckSheet
import com.riftwise.app.ui.components.LocalOverlayContainerMode
import com.riftwise.app.ui.components.MiniWindowTutorialOverlay
import com.riftwise.app.ui.components.PostGameReviewSheet
import com.riftwise.app.ui.components.ProvideSafeTextToolbar
import com.riftwise.app.ui.components.QuickScanBottomSheet
import com.riftwise.app.ui.components.TopBarVersionCheckPill
import com.riftwise.app.ui.screens.AnalyzerScreen
import com.riftwise.app.ui.screens.ChampionDetailScreen
import com.riftwise.app.ui.screens.ChampionsScreen
import com.riftwise.app.ui.screens.CoachScreen
import com.riftwise.app.ui.screens.DraftScreen
import com.riftwise.app.ui.screens.HomeDashboardScreen
import com.riftwise.app.ui.screens.PatchMetaScreen
import com.riftwise.app.ui.screens.SettingsScreen
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.RiftCompanionTheme
import com.riftwise.app.ui.viewmodel.AnalyzerViewModel
import com.riftwise.app.ui.viewmodel.ChampionsViewModel
import com.riftwise.app.ui.viewmodel.CoachViewModel
import com.riftwise.app.ui.viewmodel.DraftViewModel
import com.riftwise.app.ui.viewmodel.HomeAndPatchViewModel
import kotlinx.coroutines.launch

object NavRoutes {
  const val HOME = "home"
  const val ANALYZER = "analyzer"
  const val CHAMPIONS = "champions"
  const val DRAFT = "draft"
  const val COACH = "coach"
  const val CHAMPION_DETAIL = "champion_detail/{championId}"
  const val PATCH_CENTER = "patch_center"
  const val SETTINGS = "settings"

  fun championDetail(id: String) = "champion_detail/$id"
}

private data class TopLevelNavItem(
  val route: String,
  val labelProvider: @Composable () -> String,
  val icon: ImageVector,
  val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiftCompanionApp(appContainer: AppContainer) {
  val context = LocalContext.current
  val homePatchVm: HomeAndPatchViewModel =
    viewModel(
      factory =
        HomeAndPatchViewModel.Factory(
          context,
          appContainer.gameDataRepository,
          appContainer.preferencesRepository,
          appContainer.gameDao,
          appContainer.geminiCoachService,
          appContainer.otaPatchRepository,
          appContainer.officialPatchVersionChecker,
          appContainer.serverMetaSyncService,
        )
    )
  val analyzerVm: AnalyzerViewModel =
    viewModel(
      factory =
        AnalyzerViewModel.Factory(
          appContainer.gameDataRepository,
          appContainer.matchupCounterEngine,
          appContainer.smartItemEngine,
          appContainer,
        )
    )
  val championsVm: ChampionsViewModel =
    viewModel(
      factory =
        ChampionsViewModel.Factory(
          repository = appContainer.gameDataRepository,
          postGameVisionService = appContainer.postGameVisionService,
          preferencesRepository = appContainer.preferencesRepository,
          appContainer = appContainer,
        )
    )
  val draftVm: DraftViewModel =
    viewModel(
      factory =
        DraftViewModel.Factory(
          appContainer.gameDataRepository,
          appContainer.draftAssistantEngine,
          appContainer,
        )
    )
  val coachVm: CoachViewModel =
    viewModel(
      factory =
        CoachViewModel.Factory(
          appContainer.appContext,
          appContainer.gameDataRepository,
          appContainer.preferencesRepository,
          appContainer.offlineCoachEngine,
          appContainer.geminiCoachService,
          appContainer.liveCoachVisionService,
          appContainer,
        )
    )

  val prefs by homePatchVm.preferences.collectAsStateWithLifecycle()
  val coachCacheStats by homePatchVm.coachCacheStats.collectAsStateWithLifecycle()
  val homeState by homePatchVm.homeUiState.collectAsStateWithLifecycle()
  val patchActionStatus by homePatchVm.patchActionStatus.collectAsStateWithLifecycle()
  val validationResult by homePatchVm.validationResult.collectAsStateWithLifecycle()
  val otaStatus by homePatchVm.otaStatus.collectAsStateWithLifecycle()
  val liveVersionState by homePatchVm.liveVersionState.collectAsStateWithLifecycle()
  val metaRefreshState by homePatchVm.metaRefreshState.collectAsStateWithLifecycle()
  val patchSnapshots by homePatchVm.patchSnapshots.collectAsStateWithLifecycle()
  var showVersionCheckSheet by remember { mutableStateOf(false) }
  var showMiniTutorial by remember { mutableStateOf(false) }
  val analyzerState by analyzerVm.uiState.collectAsStateWithLifecycle()
  val championsState by championsVm.uiState.collectAsStateWithLifecycle()
  val postGameState by championsVm.postGameState.collectAsStateWithLifecycle()
  val draftState by draftVm.uiState.collectAsStateWithLifecycle()
  val coachState by coachVm.uiState.collectAsStateWithLifecycle()
  val geminiState by coachVm.geminiState.collectAsStateWithLifecycle()
  val coachMessages by coachVm.messages.collectAsStateWithLifecycle()
  val coachSpeechState by coachVm.speechState.collectAsStateWithLifecycle()
  val coachLiveState by coachVm.liveState.collectAsStateWithLifecycle()
  val keyTestStates by coachVm.keyTestStates.collectAsStateWithLifecycle()
  val quickScanState by appContainer.quickScanCoordinator.uiState.collectAsStateWithLifecycle()
  val overlayHubState by appContainer.overlayHubCoordinator.state.collectAsStateWithLifecycle()
  val openLiveCoachRequested by
    appContainer.quickScanCoordinator.openLiveCoachRequested.collectAsStateWithLifecycle()

  val context = LocalContext.current
  fun toggleOverlayHub(enable: Boolean, expandTab: OverlayHubTab? = null) {
    if (enable) {
      OverlayActionBridge.launchOverlayPermissionRequest(context) { granted ->
        if (granted) {
          OverlayHubService.start(
            context = context,
            expanded = expandTab != null,
            tab = expandTab,
          )
        }
      }
    } else {
      OverlayHubService.stop(context)
    }
  }

  LaunchedEffect(Unit) { homePatchVm.runStartupOtaCheckIfDue() }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 680.dp
    val autoCompactWindow = maxWidth < 380.dp || maxHeight < 560.dp
    val effectiveMiniMode = prefs.inGameMiniMode || autoCompactWindow

    RiftCompanionTheme(preferences = prefs, inGameMiniMode = effectiveMiniMode) {
      ProvideSafeTextToolbar {
      val navController = rememberNavController()
      val backStackEntry by navController.currentBackStackEntryAsState()
      val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME
      val strings = LocalUiStrings.current
      val palette = LocalRiftPalette.current
      val focusManager = LocalFocusManager.current
      val textToolbar = LocalTextToolbar.current

      val navItems =
        listOf(
          TopLevelNavItem(NavRoutes.HOME, { strings.navHome }, Icons.Default.Home, "nav_home"),
          TopLevelNavItem(
            NavRoutes.ANALYZER,
            { strings.navAnalyzer },
            Icons.Default.Security,
            "nav_analyzer",
          ),
          TopLevelNavItem(
            NavRoutes.CHAMPIONS,
            { strings.navChampions },
            Icons.Default.Shield,
            "nav_champions",
          ),
          TopLevelNavItem(NavRoutes.DRAFT, { strings.navDraft }, Icons.Default.Groups, "nav_draft"),
          TopLevelNavItem(
            NavRoutes.COACH,
            { strings.navCoach },
            Icons.Default.AutoAwesome,
            "nav_coach",
          ),
        )

      val showChrome = currentRoute in navItems.map { it.route }

      fun navigateTopLevel(route: String) {
        textToolbar.hide()
        focusManager.clearFocus(force = true)
        navController.navigate(route) {
          popUpTo(NavRoutes.HOME) { saveState = true }
          launchSingleTop = true
          restoreState = true
        }
      }

      LaunchedEffect(openLiveCoachRequested) {
        if (openLiveCoachRequested) {
          appContainer.quickScanCoordinator.consumeOpenLiveCoachRequest()
          navigateTopLevel(NavRoutes.COACH)
        }
      }

      // Never persist/restore open drawer state across activity recreation or floating-window resizes.
      val drawerState = remember { DrawerState(DrawerValue.Closed) }
      val drawerScope = rememberCoroutineScope()
      val activePatchLabel =
        prefs.activePatchLabel.ifBlank { homeState.activePatch?.version ?: "7.3f" }

      fun closeDrawerSafely() {
        drawerScope.launch {
          try {
            drawerState.close()
          } finally {
            if (drawerState.isOpen) {
              drawerState.snapTo(DrawerValue.Closed)
            }
          }
        }
      }

      BackHandler(enabled = drawerState.isOpen) {
        closeDrawerSafely()
      }

      LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (drawerState.isOpen || drawerState.isAnimationRunning) {
          drawerScope.launch { drawerState.snapTo(DrawerValue.Closed) }
        }
      }

      LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (drawerState.isOpen || drawerState.isAnimationRunning) {
          drawerScope.launch { drawerState.snapTo(DrawerValue.Closed) }
        }
      }

      LaunchedEffect(autoCompactWindow) {
        if (drawerState.isOpen || drawerState.isAnimationRunning) {
          drawerState.snapTo(DrawerValue.Closed)
        }
      }

      Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
      ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.52f),
        drawerContent = {
          if (
            drawerState.isOpen ||
              drawerState.targetValue == DrawerValue.Open ||
              drawerState.isAnimationRunning
          ) {
            GameHubDrawerSheet(
              currentRoute = currentRoute,
              language = prefs.language,
              activePatchVersion = activePatchLabel,
              currentThemePreset = prefs.darkThemePreset,
              isOverlayHubRunning = overlayHubState.isServiceRunning,
              onNavigateRoute = { route ->
                closeDrawerSafely()
                navigateTopLevel(route)
              },
              onOpenQuickScan = {
                drawerScope.launch { drawerState.snapTo(DrawerValue.Closed) }
                appContainer.quickScanCoordinator.openSheet()
              },
              onToggleOverlayHub = {
                drawerScope.launch { drawerState.snapTo(DrawerValue.Closed) }
                toggleOverlayHub(!overlayHubState.isServiceRunning)
              },
              onOpenPatchCenter = {
                closeDrawerSafely()
                navController.navigate(NavRoutes.PATCH_CENTER)
              },
              onOpenSettings = {
                closeDrawerSafely()
                navController.navigate(NavRoutes.SETTINGS)
              },
              onCycleDarkTheme = homePatchVm::cycleDarkThemePreset,
              onCloseDrawer = { closeDrawerSafely() },
            )
          }
        },
      ) {
      val inOverlayContainer = LocalOverlayContainerMode.current
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets =
          if (showChrome && !inOverlayContainer) WindowInsets.safeDrawing
          else WindowInsets(0, 0, 0, 0),
        topBar = {
          if (showChrome) {
            TopAppBar(
              navigationIcon = {
                IconButton(
                  onClick = { drawerScope.launch { drawerState.open() } },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_drawer_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription =
                      if (prefs.language == AppLanguage.ES) "Abrir menú del Game Hub"
                      else "Abrir menú de Game Hub",
                    tint = palette.textPrimary,
                  )
                }
              },
              title = {
                Text(
                  text =
                    when (currentRoute) {
                      NavRoutes.HOME -> strings.appTitle
                      NavRoutes.ANALYZER -> strings.navAnalyzer
                      NavRoutes.CHAMPIONS -> strings.navChampions
                      NavRoutes.DRAFT -> strings.navDraft
                      NavRoutes.COACH -> strings.navCoach
                      else -> strings.appTitle
                    },
                  style =
                    (if (effectiveMiniMode) MaterialTheme.typography.titleMedium
                     else MaterialTheme.typography.titleLarge)
                      .copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = palette.background,
                  titleContentColor = palette.textPrimary,
                ),
              actions = {
                TopBarVersionCheckPill(
                  state = liveVersionState,
                  language = prefs.language,
                  onClick = {
                    if (liveVersionState !is LiveVersionCheckState.Outdated) {
                      homePatchVm.checkLiveGameVersion()
                    }
                    showVersionCheckSheet = true
                  },
                )
                IconButton(
                  onClick = { toggleOverlayHub(!overlayHubState.isServiceRunning) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_overlay_hub_button"),
                ) {
                  Icon(
                    Icons.Default.Layers,
                    contentDescription =
                      if (prefs.language == AppLanguage.ES) "Modo Overlay-Hub (Burbuja)"
                      else "Modo de burbuja de concentrador de superposición\nTutorial de miniventana",
                    tint =
                      if (overlayHubState.isServiceRunning) palette.primaryBright
                      else palette.textMuted,
                  )
                }
                IconButton(
                  onClick = { appContainer.quickScanCoordinator.openSheet() },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_quick_scan_button"),
                ) {
                  Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = strings.quickScanTitle,
                    tint =
                      if (quickScanState.isQuickCaptureActive) AdvantageEmerald
                      else palette.textMuted,
                  )
                }
                IconButton(
                  onClick = {
                    val target = !prefs.inGameMiniMode
                    homePatchVm.setInGameMiniMode(target)
                    if (target && !prefs.hasSeenMiniWindowTutorial) {
                      showMiniTutorial = true
                    }
                  },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_mini_mode_button"),
                ) {
                  Icon(
                    if (prefs.inGameMiniMode) Icons.Default.CloseFullscreen
                    else Icons.Default.PictureInPictureAlt,
                    contentDescription = strings.miniModeTitle,
                    tint =
                      if (effectiveMiniMode) palette.primaryBright
                      else palette.textMuted,
                  )
                }
                if (effectiveMiniMode) {
                  IconButton(
                    onClick = { showMiniTutorial = true },
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("topbar_mini_tutorial_button"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.HelpOutline,
                      contentDescription =
                        if (prefs.language == AppLanguage.ES) "Tutorial de miniventana"
                        else "",
                      tint = palette.textMuted,
                    )
                  }
                }
                IconButton(
                  onClick = { navController.navigate(NavRoutes.SETTINGS) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_settings_button"),
                ) {
                  Icon(
                    Icons.Default.Settings,
                    contentDescription = strings.settingsTitle,
                    tint = palette.textMuted,
                  )
                }
              },
            )
          }
        },
        bottomBar = {
          if (showChrome && !useNavRail) {
            NavigationBar(
              containerColor = palette.surfaceNavy,
              tonalElevation = 0.dp,
              modifier = if (effectiveMiniMode) Modifier.height(60.dp) else Modifier,
            ) {
              navItems.forEach { item ->
                val selected = currentRoute == item.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(item.route) },
                  alwaysShowLabel = !effectiveMiniMode,
                  modifier = Modifier.testTag(item.testTag),
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = palette.primaryBright,
                      selectedTextColor = palette.primaryBright,
                      indicatorColor = palette.primaryContainer,
                      unselectedIconColor = palette.textMuted,
                      unselectedTextColor = palette.textMuted,
                    ),
                  icon = { Icon(item.icon, contentDescription = item.labelProvider()) },
                  label = {
                    Text(
                      text = item.labelProvider(),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (showChrome && useNavRail) {
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = palette.surfaceNavy,
            ) {
              navItems.forEach { item ->
                NavigationRailItem(
                  selected = currentRoute == item.route,
                  onClick = { navigateTopLevel(item.route) },
                  modifier = Modifier.testTag(item.testTag),
                  colors =
                    NavigationRailItemDefaults.colors(
                      selectedIconColor = palette.primaryBright,
                      selectedTextColor = palette.primaryBright,
                      indicatorColor = palette.primaryContainer,
                      unselectedIconColor = palette.textMuted,
                      unselectedTextColor = palette.textMuted,
                    ),
                  icon = { Icon(item.icon, contentDescription = item.labelProvider()) },
                  label = { Text(item.labelProvider(), maxLines = 1) },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            NavHost(navController = navController, startDestination = NavRoutes.HOME) {
              composable(NavRoutes.HOME) {
                HomeDashboardScreen(
                  state = homeState,
                  otaStatus = otaStatus,
                  metaRefreshState = metaRefreshState,
                  onSelectTierLane = homePatchVm::selectTierLane,
                  onSelectMetaSortMode = homePatchVm::selectMetaSortMode,
                  onSelectMetaServer = homePatchVm::selectMetaServer,
                  onRefreshMeta = homePatchVm::refreshServerMetaStats,
                  onOpenAnalyzer = { champId ->
                    if (champId != null) {
                      analyzerVm.selectMyChampionById(champId)
                    }
                    navigateTopLevel(NavRoutes.ANALYZER)
                  },
                  onOpenChampionDetail = { champId ->
                    navController.navigate(NavRoutes.championDetail(champId))
                  },
                  onOpenChampions = { navigateTopLevel(NavRoutes.CHAMPIONS) },
                  onOpenDraft = { navigateTopLevel(NavRoutes.DRAFT) },
                  onOpenCoach = { navigateTopLevel(NavRoutes.COACH) },
                  onOpenQuickScan = { appContainer.quickScanCoordinator.openSheet() },
                  onOpenPatchCenter = { navController.navigate(NavRoutes.PATCH_CENTER) },
                  onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                  onCycleDarkTheme = homePatchVm::cycleDarkThemePreset,
                  isOverlayHubRunning = overlayHubState.isServiceRunning,
                  onToggleOverlayHub = { toggleOverlayHub(!overlayHubState.isServiceRunning) },
                )
              }

              composable(NavRoutes.ANALYZER) {
                AnalyzerScreen(
                  state = analyzerState,
                  onSelectMyChampion = analyzerVm::selectMyChampion,
                  onSelectLane = analyzerVm::selectLane,
                  onToggleEnemy = analyzerVm::toggleEnemyChampion,
                  onApplyPresetEnemies = analyzerVm::applyQuickEnemyPreset,
                  onClearEnemies = analyzerVm::clearEnemies,
                  onSaveMatchup = analyzerVm::saveCurrentMatchup,
                  onLoadSavedMatchup = analyzerVm::loadSavedMatchup,
                  onDeleteSavedMatchup = analyzerVm::deleteSavedMatchup,
                  onSaveSmartBuildAsCustom = analyzerVm::saveSmartBuildAsCustom,
                  onAskCoachForMatchup = {
                    analyzerVm.syncSharedContext()
                    navigateTopLevel(NavRoutes.COACH)
                  },
                  onOpenChampionDetail = { champId ->
                    navController.navigate(NavRoutes.championDetail(champId))
                  },
                )
              }

              composable(NavRoutes.CHAMPIONS) {
                ChampionsScreen(
                  state = championsState,
                  speechState = coachSpeechState,
                  onSearchChange = championsVm::setSearchQuery,
                  onSelectLane = championsVm::setSelectedLane,
                  onSelectRole = championsVm::setSelectedRole,
                  onToggleOnlyFavorites = championsVm::setOnlyFavorites,
                  onSortModeChange = championsVm::setSortMode,
                  onToggleFavorite = championsVm::toggleFavorite,
                  onSaveCustomBuild = championsVm::saveCustomBuild,
                  onDeleteCustomBuild = championsVm::deleteCustomBuild,
                  onOpenDetail = { champId ->
                    navController.navigate(NavRoutes.championDetail(champId))
                  },
                  onOpenPostGameScanner = { championsVm.openPostGameSheet() },
                  onToggleJournalSpeak = coachVm::toggleSpeak,
                  onAskCoachAboutMatch = { entry ->
                    coachVm.askMatchFollowUp(entry)
                    navigateTopLevel(NavRoutes.COACH)
                  },
                  onDeleteJournalEntry = championsVm::deleteMatchJournalEntry,
                )
              }

              composable(
                route = NavRoutes.CHAMPION_DETAIL,
                arguments = listOf(navArgument("championId") { type = NavType.StringType }),
              ) { entry ->
                val champId = entry.arguments?.getString("championId")
                val champion =
                  championsState.allChampions.firstOrNull { it.id == champId }
                if (champion != null) {
                  ChampionDetailScreen(
                    champion = champion,
                    state = championsState,
                    onToggleFavorite = championsVm::toggleFavorite,
                    onSaveCustomBuild = championsVm::saveCustomBuild,
                    onDeleteCustomBuild = championsVm::deleteCustomBuild,
                    onAnalyze1v5 = { id, lane ->
                      analyzerVm.selectMyChampionWithLane(id, lane)
                      navController.popBackStack()
                      navigateTopLevel(NavRoutes.ANALYZER)
                    },
                    onOpenChampionDetail = { id ->
                      navController.navigate(NavRoutes.championDetail(id))
                    },
                    onBack = { navController.popBackStack() },
                  )
                }
              }

              composable(NavRoutes.DRAFT) {
                DraftScreen(
                  state = draftState,
                  onToggleAlly = draftVm::addOrRemoveAlly,
                  onToggleEnemy = draftVm::addOrRemoveEnemy,
                  onSelectLane = draftVm::setIntendedLane,
                  onSelectRole = draftVm::setPreferredRole,
                  onClearDraft = draftVm::clearDraft,
                  onOpenChampionDetail = { champId ->
                    navController.navigate(NavRoutes.championDetail(champId))
                  },
                  onSetMyChampion = draftVm::setMyChampion,
                )
              }

              composable(NavRoutes.COACH) {
                CoachScreen(
                  state = coachState,
                  geminiState = geminiState,
                  messages = coachMessages,
                  speechState = coachSpeechState,
                  liveState = coachLiveState,
                  isQuickCaptureActive = quickScanState.isQuickCaptureActive,
                  preferences = prefs,
                  keyTestStates = keyTestStates,
                  openLiveTabRequest = openLiveCoachRequested,
                  onConsumeOpenLiveTabRequest = {
                    appContainer.quickScanCoordinator.consumeOpenLiveCoachRequest()
                  },
                  onSelectChampion = coachVm::selectChampion,
                  onSelectLane = coachVm::selectLane,
                  onSelectThemePreset = homePatchVm::setDarkThemePreset,
                  onSelectFontPreset = homePatchVm::setFontPreset,
                  onChangeFontScale = homePatchVm::setFontScale,
                  onSelectIconSizePreset = homePatchVm::setIconSizePreset,
                  onToggleHighContrast = homePatchVm::setHighContrastCards,
                  onSelectCoachModel = coachVm::selectCoachModel,
                  onSelectLiveModel = coachVm::selectLiveModel,
                  onSaveAndTestApiKey = coachVm::saveAndTestApiKey,
                  onClearApiKey = coachVm::clearApiKey,
                  onClearAiCache = coachVm::clearAiCache,
                  onAskGemini = { q -> coachVm.askGeminiCoach(q) },
                  onRegenerateQuestion = coachVm::regenerateQuestion,
                  onSwitchModelAndRetry = coachVm::switchModelAndRetry,
                  onRetryGemini = coachVm::retryLastQuestion,
                  onClearChat = coachVm::clearChat,
                  onToggleSpeak = coachVm::toggleSpeak,
                  onClearSpeechError = coachVm::clearSpeechError,
                  onLiveModeVisible = { active ->
                    if (active) {
                      appContainer.overlayHubCoordinator.setLiveConsumer(LiveCaptureConsumer.MAIN_ACTIVITY)
                    }
                    coachVm.setLiveModeActive(active)
                  },
                  onStartLiveCountdown = { fire ->
                    appContainer.overlayHubCoordinator.setLiveConsumer(LiveCaptureConsumer.MAIN_ACTIVITY)
                    coachVm.startLiveCaptureCountdown(onFireCapture = fire)
                  },
                  onCancelLiveCountdown = coachVm::cancelLiveCountdown,
                  onPickLiveUri = coachVm::analyzeLiveUri,
                  onToggleAutoSpeakLive = coachVm::toggleAutoSpeakLive,
                  onSpeakLiveBriefing = coachVm::speakLiveBriefing,
                  onLivePermissionDeclined = coachVm::reportLiveError,
                  onOpenAnalyzer = { navigateTopLevel(NavRoutes.ANALYZER) },
                  onOpenDraft = { navigateTopLevel(NavRoutes.DRAFT) },
                  onOpenChampionDetail = { champId ->
                    navController.navigate(NavRoutes.championDetail(champId))
                  },
                )
              }

              composable(NavRoutes.PATCH_CENTER) {
                PatchMetaScreen(
                  homeState = homeState,
                  actionStatus = patchActionStatus,
                  validationResult = validationResult,
                  sampleSchemaJson = homePatchVm.getSampleSchemaJson(),
                  otaStatus = otaStatus,
                  liveVersionState = liveVersionState,
                  patchSnapshots = patchSnapshots,
                  onCheckLiveVersion = homePatchVm::checkLiveGameVersion,
                  onApplyLiveVersionUpdate = homePatchVm::applyUpdateFromLiveVersionCheck,
                  onSaveOtaConfig = homePatchVm::saveOtaConfig,
                  onCheckOtaUpdates = homePatchVm::checkOtaUpdates,
                  onApplyVerifiedOta = homePatchVm::applyVerifiedOtaPack,
                  onRollbackToPreviousPatch = homePatchVm::rollbackToPreviousPatch,
                  onImportJsonUri = homePatchVm::importPatchJsonUri,
                  onVerifyIntegrity = homePatchVm::verifyDatabaseIntegrity,
                  onResetSeed = homePatchVm::resetToBundledSeed,
                  onBack = {
                    homePatchVm.clearPatchStatus()
                    navController.popBackStack()
                  },
                )
              }

              composable(NavRoutes.SETTINGS) {
                SettingsScreen(
                  preferences = prefs,
                  keyStatus = coachState.keyStatus,
                  keyTestStates = keyTestStates,
                  cacheStats = coachCacheStats,
                  cooldownModelIds = coachState.cooldownModelIds,
                  availableModels = coachState.availableModels,
                  customModelIds = coachState.customAiModelIds.toSet(),
                  isRefreshingModels = coachState.isRefreshingModels,
                  modelRefreshMessage = coachState.modelRefreshMessage,
                  onChangeFontScale = homePatchVm::setFontScale,
                  onSelectThemePreset = homePatchVm::setDarkThemePreset,
                  onSelectFontPreset = homePatchVm::setFontPreset,
                  onSelectIconSizePreset = homePatchVm::setIconSizePreset,
                  onToggleHighContrast = homePatchVm::setHighContrastCards,
                  onToggleMiniMode = { enabled ->
                    homePatchVm.setInGameMiniMode(enabled)
                    if (enabled && !prefs.hasSeenMiniWindowTutorial) {
                      showMiniTutorial = true
                    }
                  },
                  onOpenMiniTutorial = { showMiniTutorial = true },
                  onSelectCoachModel = coachVm::selectCoachModel,
                  onSelectLiveModel = coachVm::selectLiveModel,
                  onRefreshModels = coachVm::refreshProviderModels,
                  onAddCustomModel = { prov, rawId -> coachVm.addCustomModel(prov, rawId, forVision = false) },
                  onRemoveCustomModel = coachVm::removeCustomModel,
                  onSaveAndTestApiKey = coachVm::saveAndTestApiKey,
                  onClearApiKey = coachVm::clearApiKey,
                  onClearAiCache = homePatchVm::clearCoachCache,
                  isOverlayHubRunning = overlayHubState.isServiceRunning,
                  onToggleOverlayHub = { enabled -> toggleOverlayHub(enabled) },
                  onSelectOverlayRatio = homePatchVm::setOverlayRatioPreset,
                  onSelectOverlaySize = homePatchVm::setOverlaySizePreset,
                  onSelectOverlayCorner = homePatchVm::setOverlayCornerAnchor,
                  onChangeOverlayOpacity = homePatchVm::setOverlayWindowOpacity,
                  onToggleOverlayZeroOcclusion = homePatchVm::setOverlayZeroOcclusionScan,
                  onChangeOverlayCountdown = homePatchVm::setOverlayCountdownSeconds,
                  onChangeAutoEndProcessMinutes = homePatchVm::setAutoEndProcessMinutes,
                  onSyncAllData = homePatchVm::syncAllDataManually,
                  isSyncing = homePatchVm.patchActionStatus.value is com.riftwise.app.ui.viewmodel.PatchActionStatus.Working,
                  onSetPlayerName = homePatchVm::setPlayerName,
                  onToggleAdminMode = homePatchVm::setAdminModeEnabled,
                  onToggleAutoBuild = homePatchVm::setAutoBuildEnabled,
                  onToggleBubblePositionLocked = homePatchVm::setBubblePositionLocked,
                  onBack = { navController.popBackStack() },
                )
              }
            }
          }
        }
      }
      }
      }

      if (quickScanState.isSheetOpen) {
        QuickScanBottomSheet(
          state = quickScanState,
          language = prefs.language,
          coordinator = appContainer.quickScanCoordinator,
          onNavigateToAnalyzer = { navigateTopLevel(NavRoutes.ANALYZER) },
          onNavigateToDraft = { navigateTopLevel(NavRoutes.DRAFT) },
          onNavigateToCoach = { navigateTopLevel(NavRoutes.COACH) },
          onAnalyzePostGame = { uri, bmp ->
            when {
              uri != null -> championsVm.scanPostGameUri(uri, bmp)
              bmp != null -> championsVm.scanPostGameBitmap(bmp)
              else -> championsVm.openPostGameSheet()
            }
          },
          isOverlayHubRunning = overlayHubState.isServiceRunning,
          onLaunchOverlayBubble = { toggleOverlayHub(true, OverlayHubTab.SCAN) },
          onDismiss = { appContainer.quickScanCoordinator.dismissSheet() },
        )
      }

      if (postGameState.isSheetOpen) {
        PostGameReviewSheet(
          state = postGameState,
          allChampions = championsState.allChampions,
          allItems = championsState.itemsById.values.toList(),
          language = prefs.language,
          speechState = coachSpeechState,
          onPickScoreboardUri = { uri -> championsVm.scanPostGameUri(uri) },
          onUpdateDraft = championsVm::updatePostGameDraft,
          onToggleSpeak = coachVm::toggleSpeak,
          onSaveToJournal = championsVm::savePostGameToJournal,
          onAskCoachAboutMatch = { entry ->
            championsVm.dismissPostGameSheet()
            coachVm.askMatchFollowUp(entry)
            navigateTopLevel(NavRoutes.COACH)
          },
          onDismiss = championsVm::dismissPostGameSheet,
        )
      }
      if (showVersionCheckSheet) {
        LiveVersionCheckSheet(
          state = liveVersionState,
          language = prefs.language,
          onRecheck = homePatchVm::checkLiveGameVersion,
          onApplyOtaUpdate = homePatchVm::applyUpdateFromLiveVersionCheck,
          onOpenPatchCenter = { navController.navigate(NavRoutes.PATCH_CENTER) },
          onDismiss = { showVersionCheckSheet = false },
        )
      }
      if (showMiniTutorial) {
        MiniWindowTutorialOverlay(
          language = prefs.language,
          onComplete = {
            homePatchVm.setHasSeenMiniWindowTutorial(true)
            showMiniTutorial = false
          },
          onDismiss = {
            homePatchVm.setHasSeenMiniWindowTutorial(true)
            showMiniTutorial = false
          },
        )
      }
      }
    }
  }
}
