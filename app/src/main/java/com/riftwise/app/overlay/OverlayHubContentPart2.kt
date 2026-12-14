package com.riftwise.app.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riftwise.app.capture.CaptureTarget
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.capture.QuickScanUiState
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.OverlayCornerAnchor
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.model.OverlaySizePreset
import com.riftwise.app.data.model.OverlayWindowRatioPreset
import com.riftwise.app.ui.components.MiniWindowTutorialOverlay
import com.riftwise.app.ui.components.OverlayModalHostContainer
import com.riftwise.app.ui.components.OverlayModalHostController
import com.riftwise.app.ui.components.ProvideSafeTextToolbar
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.RiftCompanionTheme
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.theme.riftPaletteFor
import com.riftwise.app.ui.viewmodel.AnalyzerViewModel
import com.riftwise.app.ui.viewmodel.CoachViewModel
import com.riftwise.app.ui.viewmodel.DraftViewModel
import com.riftwise.app.ui.viewmodel.HomeAndPatchViewModel
import kotlin.math.roundToInt


@Composable
fun OverlayHubRootContent(
  appContainer: AppContainer,
  ratioLabel: String,
  modalController: OverlayModalHostController = remember { OverlayModalHostController() },
  onDragBy: (dx: Float, dy: Float) -> Unit = { _, _ -> },
  onDragEnd: () -> Unit = {},
  onMinimizeToBubble: () -> Unit = {},
  onOpenMainApp: () -> Unit = {},
  onCloseService: () -> Unit = {},
  onStartCountdownScan: (CaptureTarget) -> Unit = { target ->
    appContainer.overlayHubCoordinator.setLiveConsumer(LiveCaptureConsumer.OVERLAY_HUB)
    appContainer.quickScanCoordinator.setCaptureTarget(target)
    QuickCaptureService.triggerCapture(appContainer.appContext, delayMs = 80L)
  },
  onInputFocusChanged: (Boolean) -> Unit = {},
) {
  val context = LocalContext.current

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

  val draftVm: DraftViewModel =
    viewModel(
      factory =
        DraftViewModel.Factory(
          appContainer.gameDataRepository,
          appContainer.draftAssistantEngine,
          appContainer,
        )
    )

  coachVm.consumerRole = LiveCaptureConsumer.OVERLAY_HUB

  val prefs by homePatchVm.preferences.collectAsStateWithLifecycle()
  val analyzerState by analyzerVm.uiState.collectAsStateWithLifecycle()
  val draftState by draftVm.uiState.collectAsStateWithLifecycle()
  val coachState by coachVm.uiState.collectAsStateWithLifecycle()
  val geminiState by coachVm.geminiState.collectAsStateWithLifecycle()
  val coachMessages by coachVm.messages.collectAsStateWithLifecycle()
  val coachSpeechState by coachVm.speechState.collectAsStateWithLifecycle()
  val coachLiveState by coachVm.liveState.collectAsStateWithLifecycle()

  val hubState by appContainer.overlayHubCoordinator.state.collectAsStateWithLifecycle()
  val quickScanState by appContainer.quickScanCoordinator.uiState.collectAsStateWithLifecycle()

  var showMiniTutorial by remember { mutableStateOf(false) }

  LaunchedEffect(hubState.isExpanded, hubState.activeTab) {
    if (hubState.isExpanded && hubState.activeTab == OverlayHubTab.COACH) {
      appContainer.overlayHubCoordinator.setLiveConsumer(LiveCaptureConsumer.OVERLAY_HUB)
    }
  }

  RiftCompanionTheme(preferences = prefs, inGameMiniMode = true) {
    ProvideSafeTextToolbar {
      val palette = LocalRiftPalette.current
      val lang = prefs.language
      val windowAlpha = prefs.overlayWindowOpacity.coerceIn(0.65f, 1.0f)

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.background.copy(alpha = windowAlpha),
        border = minimalSurfaceBorder(palette.primary),
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxSize().testTag("overlay_hub_root"),
      ) {
        OverlayModalHostContainer(
          controller = modalController,
          modifier = Modifier.fillMaxSize(),
        ) {
          Column(modifier = Modifier.fillMaxSize()) {
            // 1. Compact Corner-Safe Header Bar
            OverlayCompactHeaderBar(
              preferences = prefs,
              isQuickCaptureActive = quickScanState.isQuickCaptureActive,
              isTuningOpen = hubState.isTuningDrawerOpen,
              activeChampLabel = coachState.selectedChampion?.displayName(lang),
              activeLane = coachState.selectedLane,
              onDragBy = onDragBy,
              onDragEnd = onDragEnd,
              onCycleCorner = { homePatchVm.cycleOverlayCornerAnchor() },
              onToggleTuning = {
                appContainer.overlayHubCoordinator.setTuningDrawerOpen(!hubState.isTuningDrawerOpen)
              },
              onQuickScanTap = {
                if (quickScanState.isQuickCaptureActive) {
                  onStartCountdownScan(CaptureTarget.QUICK_SCAN_SHEET)
                } else {
                  appContainer.overlayHubCoordinator.selectTab(OverlayHubTab.SCAN)
                }
              },
              onMinimizeToBubble = onMinimizeToBubble,
              onCloseService = onCloseService,
            )

            HorizontalDivider(thickness = 0.5.dp, color = palette.outline.copy(alpha = 0.45f))

            // Inline Corner/Size/Opacity Quick Tuning Drawer (replaces separate More/Settings tab)
            AnimatedVisibility(visible = hubState.isTuningDrawerOpen) {
              OverlayQuickTuningDrawer(
                preferences = prefs,
                ratioLabel = ratioLabel,
                onSelectCorner = homePatchVm::setOverlayCornerAnchor,
                onSelectSize = homePatchVm::setOverlaySizePreset,
                onCycleRatio = homePatchVm::cycleOverlayRatioPreset,
                onChangeOpacity = homePatchVm::setOverlayWindowOpacity,
                onToggleZeroOcclusion = homePatchVm::setOverlayZeroOcclusionScan,
                onChangeCountdown = homePatchVm::setOverlayCountdownSeconds,
                onOpenTutorial = { showMiniTutorial = true },
                onOpenFullApp = onOpenMainApp,
              )
            }

            // 2. Curated 3-Tab Card Viewport
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              Crossfade(
                targetState = hubState.activeTab,
                label = "overlay_tab_crossfade",
              ) { tab ->
                when (tab) {
                  OverlayHubTab.SCAN -> {
                    OverlayScanCard(
                      state = quickScanState,
                      preferences = prefs,
                      coordinator = appContainer.quickScanCoordinator,
                      onStartCountdownScan = { onStartCountdownScan(CaptureTarget.QUICK_SCAN_SHEET) },
                      onInstantCleanScan = {
                        appContainer.overlayHubCoordinator.setLiveConsumer(LiveCaptureConsumer.OVERLAY_HUB)
                        appContainer.quickScanCoordinator.setCaptureTarget(CaptureTarget.QUICK_SCAN_SHEET)
                        QuickCaptureService.triggerCapture(context, delayMs = 80L)
                      },
                      onStartLiveCountdownScan = { onStartCountdownScan(CaptureTarget.LIVE_COACH) },
                      onNavigateTab = { appContainer.overlayHubCoordinator.selectTab(it) },
                    )
                  }

                  OverlayHubTab.COACH -> {
                    val latestReply =
                      coachMessages.lastOrNull { !it.isUser }?.text
                    OverlayCoachCard(
                      state = coachState,
                      geminiState = geminiState,
                      latestAssistantReply = latestReply,
                      speechState = coachSpeechState,
                      liveState = coachLiveState,
                      isQuickCaptureActive = quickScanState.isQuickCaptureActive,
                      preferences = prefs,
                      onSelectChampion = coachVm::selectChampion,
                      onSelectLane = coachVm::selectLane,
                      onAskGemini = { q -> coachVm.askGeminiCoach(q) },
                      onToggleSpeak = coachVm::toggleSpeak,
                      onStartLiveCountdownScan = { onStartCountdownScan(CaptureTarget.LIVE_COACH) },
                      onInputFocusChanged = onInputFocusChanged,
                    )
                  }

                  OverlayHubTab.COUNTER_BUILD -> {
                    OverlayCounterBuildCard(
                      state = analyzerState,
                      preferences = prefs,
                      onToggleEnemy = analyzerVm::toggleEnemyChampion,
                      onApplyPresetEnemies = analyzerVm::applyQuickEnemyPreset,
                      onClearEnemies = analyzerVm::clearEnemies,
                      onAskCoach = {
                        analyzerVm.syncSharedContext()
                        appContainer.overlayHubCoordinator.selectTab(OverlayHubTab.COACH)
                      },
                      onInputFocusChanged = onInputFocusChanged,
                      draftReport = draftState.report,
                    )
                  }
                }
              }

              if (showMiniTutorial) {
                MiniWindowTutorialOverlay(
                  language = lang,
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

            HorizontalDivider(thickness = 0.5.dp, color = palette.outline.copy(alpha = 0.45f))

            // 3. Curated 3-Tab Pill Footer
            OverlayCuratedBottomBar(
              activeTab = hubState.activeTab,
              language = lang,
              isCaptureActive = quickScanState.isQuickCaptureActive,
              onSelectTab = { appContainer.overlayHubCoordinator.selectTab(it) },
            )
          }
        }
      }
    }
  }
}

