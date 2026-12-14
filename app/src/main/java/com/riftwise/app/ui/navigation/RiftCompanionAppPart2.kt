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




@Composable
fun RiftCompanionApp(appContainer: AppContainer) {
  val homePatchVm: HomeAndPatchViewModel =
    viewModel(
      factory =
        HomeAndPatchViewModel.Factory(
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

