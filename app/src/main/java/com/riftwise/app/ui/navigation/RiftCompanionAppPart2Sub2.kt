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
                  onSelectLanguage = homePatchVm::setLanguage,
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
                  onBack = { navController.popBackStack() },
                )
              }
            }
          }
        }
      }
      }
      }

