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
