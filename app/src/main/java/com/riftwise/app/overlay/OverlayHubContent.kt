package com.riftwise.app.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.res.painterResource
import com.riftwise.app.R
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

/**
 * Floating Bubble visual rendered inside the collapsed Bubble window. Shows live countdown badge
 * (`2 -> 1`) during zero-occlusion capture preparation, scanning spinner, or quick 3-pill menu on
 * long press.
 */
@Composable
fun OverlayBubbleBadgeContent(
  preferences: UserPreferences,
  quickScanState: QuickScanUiState,
  isQuickMenuOpen: Boolean,
  onExpandHub: () -> Unit,
  onQuickCleanScan: () -> Unit,
  onCloseOverlay: () -> Unit,
) {
  val palette = riftPaletteFor(preferences.darkThemePreset)
  val lang = preferences.language
  val countdown = quickScanState.countdownSeconds
  val isScanning = quickScanState.isScanning

  RiftCompanionTheme(preferences = preferences, inGameMiniMode = true) {
    if (!isQuickMenuOpen) {
      Surface(
        shape = CircleShape,
        color = palette.surface.copy(alpha = 0.96f),
        border =
          when {
            countdown != null -> BorderStroke(1.8.dp, WarningAmber)
            quickScanState.isQuickCaptureActive -> BorderStroke(1.6.dp, AdvantageEmerald)
            else -> BorderStroke(1.3.dp, palette.primary.copy(alpha = 0.68f))
          },
        shadowElevation = 8.dp,
        modifier = Modifier.size(54.dp).testTag("overlay_floating_bubble"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          when {
            countdown != null -> {
              Text(
                text = "$countdown",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = WarningAmber,
              )
            }
            isScanning -> {
              CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = palette.primaryBright,
              )
            }
            else -> {
              Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = if (lang == AppLanguage.TH) "เปิดหน้าต่างลอย RiftWise" else "Open RiftWise Overlay",
                modifier = Modifier.size(46.dp),
              )
            }
          }
          if (quickScanState.isQuickCaptureActive && countdown == null) {
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(5.dp)
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(AdvantageEmerald)
                  .border(1.dp, Color.Black, CircleShape)
            )
          }
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.surface.copy(alpha = 0.96f),
        border = minimalSurfaceBorder(palette.outline),
        shadowElevation = 8.dp,
        modifier = Modifier.testTag("overlay_bubble_quick_menu"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = onExpandHub,
            modifier = Modifier.size(40.dp).testTag("overlay_quick_menu_expand"),
          ) {
            Icon(
              Icons.Default.AutoAwesome,
              contentDescription = if (lang == AppLanguage.TH) "เปิดการ์ด" else "Open Card",
              tint = palette.primaryBright,
            )
          }
          IconButton(
            onClick = onQuickCleanScan,
            modifier = Modifier.size(40.dp).testTag("overlay_quick_menu_scan"),
          ) {
            Icon(
              Icons.Default.CameraAlt,
              contentDescription = if (lang == AppLanguage.TH) "นับถอยหลังสแกน" else "Countdown Scan",
              tint = AdvantageEmerald,
            )
          }
          IconButton(
            onClick = onCloseOverlay,
            modifier = Modifier.size(40.dp).testTag("overlay_quick_menu_close"),
          ) {
            Icon(
              Icons.Default.Close,
              contentDescription = if (lang == AppLanguage.TH) "ปิด Bubble" else "Close Bubble",
              tint = ThreatCrimson,
            )
          }
        }
      }
    }
  }
}

/**
 * Redesigned Curated 3-Tab Corner-Docked Bubble Card (Scan, AI Coach, Counter & Build). Uses
 * inline tuning/selectors instead of heavy full-app screens or nested modal windows.
 */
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
    appContainer.touchSessionActivity()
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
              onCycleCorner = {
                appContainer.touchSessionActivity()
                homePatchVm.cycleOverlayCornerAnchor()
              },
              onToggleTuning = {
                appContainer.touchSessionActivity()
                appContainer.overlayHubCoordinator.setTuningDrawerOpen(!hubState.isTuningDrawerOpen)
              },
              onQuickScanTap = {
                appContainer.touchSessionActivity()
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
                onChangeAutoEndMinutes = homePatchVm::setAutoEndProcessMinutes,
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
                        appContainer.touchSessionActivity()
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
                      onAskGemini = { q ->
                        appContainer.touchSessionActivity()
                        coachVm.askGeminiCoach(q)
                      },
                      onToggleSpeak = coachVm::toggleSpeak,
                      onStartLiveCountdownScan = { onStartCountdownScan(CaptureTarget.LIVE_COACH) },
                      onInputFocusChanged = onInputFocusChanged,
                      selectedCoachModelId = coachState.selectedCoachModelId,
                      selectedLiveModelId = coachState.selectedLiveModelId,
                      onSelectCoachModel = coachVm::selectCoachModel,
                      onSelectLiveModel = coachVm::selectLiveModel,
                      onClearLiveError = coachVm::clearLiveError,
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
              onSelectTab = {
                appContainer.touchSessionActivity()
                appContainer.overlayHubCoordinator.selectTab(it)
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OverlayCompactHeaderBar(
  preferences: UserPreferences,
  isQuickCaptureActive: Boolean,
  isTuningOpen: Boolean,
  activeChampLabel: String?,
  activeLane: Lane,
  onDragBy: (Float, Float) -> Unit,
  onDragEnd: () -> Unit,
  onCycleCorner: () -> Unit,
  onToggleTuning: () -> Unit,
  onQuickScanTap: () -> Unit,
  onMinimizeToBubble: () -> Unit,
  onCloseService: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val lang = preferences.language

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(palette.surface.copy(alpha = 0.96f))
        .padding(horizontal = 10.dp, vertical = 7.dp)
        .testTag("overlay_hub_header"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier =
        Modifier.weight(1f)
          .pointerInput(Unit) {
            detectDragGestures(
              onDragEnd = onDragEnd,
              onDragCancel = onDragEnd,
            ) { change, dragAmount ->
              change.consume()
              onDragBy(dragAmount.x, dragAmount.y)
            }
          }
          .padding(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Default.DragIndicator,
        contentDescription = if (lang == AppLanguage.TH) "ลากการ์ด" else "Drag card",
        tint = palette.textMuted,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = "WR",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = palette.primaryBright,
        maxLines = 1,
      )
      if (!activeChampLabel.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(palette.outline),
        ) {
          Text(
            text =
              "$activeChampLabel•${if (lang == AppLanguage.TH) activeLane.labelTh else activeLane.labelEn}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Surface(
        onClick = onCycleCorner,
        shape = RoundedCornerShape(8.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.primary),
        modifier = Modifier.height(28.dp).testTag("overlay_header_corner_button"),
      ) {
        Box(modifier = Modifier.padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
          Text(
            text = preferences.overlayCornerAnchor.shortLabel(lang),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.primaryBright,
            maxLines = 1,
          )
        }
      }

      Surface(
        onClick = onToggleTuning,
        shape = CircleShape,
        color = if (isTuningOpen) palette.secondary.copy(alpha = 0.2f) else palette.surfaceHigh,
        border = minimalSurfaceBorder(if (isTuningOpen) palette.secondary else null),
        modifier = Modifier.size(28.dp).testTag("overlay_header_tuning_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.Settings,
            contentDescription = if (lang == AppLanguage.TH) "ปรับมุม/ขนาด" else "Card settings",
            tint = if (isTuningOpen) palette.secondary else palette.textSecondary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Surface(
        onClick = onQuickScanTap,
        shape = CircleShape,
        color =
          if (isQuickCaptureActive) AdvantageEmerald.copy(alpha = 0.18f)
          else palette.surfaceHigh,
        border = minimalSurfaceBorder(if (isQuickCaptureActive) AdvantageEmerald else null),
        modifier = Modifier.size(28.dp).testTag("overlay_header_scan_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.CameraAlt,
            contentDescription = if (lang == AppLanguage.TH) "สแกนไร้การบัง" else "Clean scan",
            tint = if (isQuickCaptureActive) AdvantageEmerald else palette.secondary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Surface(
        onClick = onMinimizeToBubble,
        shape = CircleShape,
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(),
        modifier = Modifier.size(28.dp).testTag("overlay_header_minimize_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.CloseFullscreen,
            contentDescription = if (lang == AppLanguage.TH) "ย่อเป็น Bubble" else "Minimize to bubble",
            tint = palette.textPrimary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Surface(
        onClick = onCloseService,
        shape = CircleShape,
        color = ThreatCrimson.copy(alpha = 0.14f),
        border = minimalSurfaceBorder(ThreatCrimson),
        modifier = Modifier.size(28.dp).testTag("overlay_header_close_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.Close,
            contentDescription = if (lang == AppLanguage.TH) "ปิด Bubble" else "Close Bubble",
            tint = ThreatCrimson,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverlayQuickTuningDrawer(
  preferences: UserPreferences,
  ratioLabel: String,
  onSelectCorner: (OverlayCornerAnchor) -> Unit,
  onSelectSize: (OverlaySizePreset) -> Unit,
  onCycleRatio: () -> Unit,
  onChangeOpacity: (Float) -> Unit,
  onToggleZeroOcclusion: (Boolean) -> Unit,
  onChangeCountdown: (Int) -> Unit,
  onChangeAutoEndMinutes: (Int) -> Unit = {},
  onOpenTutorial: () -> Unit,
  onOpenFullApp: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val lang = preferences.language
  var confirmOpenFullApp by remember { mutableStateOf(false) }

  LaunchedEffect(confirmOpenFullApp) {
    if (confirmOpenFullApp) {
      kotlinx.coroutines.delay(3000L)
      confirmOpenFullApp = false
    }
  }

  Surface(
    color = palette.surface,
    border = minimalSurfaceBorder(palette.outline),
    tonalElevation = 0.dp,
    modifier = Modifier.fillMaxWidth().testTag("overlay_tuning_drawer"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (lang == AppLanguage.TH) "มุมวางการ์ด & ขนาด ($ratioLabel)"
            else "Corner Anchor & Size ($ratioLabel)",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = palette.primaryBright,
        )
        Surface(
          onClick = onCycleRatio,
          shape = RoundedCornerShape(8.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(palette.outline),
          modifier = Modifier.testTag("overlay_tune_ratio_button"),
        ) {
          Text(
            text = preferences.overlayRatioPreset.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OverlayCornerAnchor.entries.forEach { corner ->
          FilterChip(
            selected = preferences.overlayCornerAnchor == corner,
            onClick = { onSelectCorner(corner) },
            label = {
              Text(corner.shortLabel(lang), style = MaterialTheme.typography.labelSmall)
            },
            modifier = Modifier.testTag("overlay_tune_corner_${corner.id}"),
          )
        }
        OverlaySizePreset.entries.forEach { size ->
          FilterChip(
            selected = preferences.overlaySizePreset == size,
            onClick = { onSelectSize(size) },
            label = { Text(size.shortLabel, style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.testTag("overlay_tune_size_${size.id}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text =
            if (lang == AppLanguage.TH) "ทึบ ${(preferences.overlayWindowOpacity * 100).roundToInt()}%"
            else "Opacity ${(preferences.overlayWindowOpacity * 100).roundToInt()}%",
          style = MaterialTheme.typography.labelSmall,
          color = palette.textSecondary,
        )
        Slider(
          value = preferences.overlayWindowOpacity,
          onValueChange = onChangeOpacity,
          valueRange = 0.65f..1.0f,
          modifier = Modifier.weight(1f).testTag("overlay_tune_opacity_slider"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = if (lang == AppLanguage.TH) "ซ่อนตัวก่อนสแกน" else "Auto-hide scan",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
          )
          Switch(
            checked = preferences.overlayZeroOcclusionScan,
            onCheckedChange = onToggleZeroOcclusion,
            modifier = Modifier.testTag("overlay_tune_zero_occlusion_switch"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(0, 2).forEach { sec ->
            FilterChip(
              selected = preferences.overlayCountdownSeconds == sec,
              onClick = { onChangeCountdown(sec) },
              label = {
                Text(
                  text =
                    if (sec == 0) (if (lang == AppLanguage.TH) "ทันที" else "0s")
                    else "${sec}s",
                  style = MaterialTheme.typography.labelSmall,
                )
              },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (lang == AppLanguage.TH) "ปิดประหยัดแบต" else "Auto-end",
          style = MaterialTheme.typography.labelSmall,
          color = palette.textSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(0, 10, 20, 30).forEach { mins ->
            FilterChip(
              selected = preferences.autoEndProcessMinutes == mins,
              onClick = { onChangeAutoEndMinutes(mins) },
              modifier = Modifier.testTag("overlay_tune_auto_end_$mins"),
              label = {
                Text(
                  text =
                    when {
                      mins == 0 && lang == AppLanguage.TH -> "ปิด"
                      mins == 0 -> "Off"
                      lang == AppLanguage.TH -> "${mins}น."
                      else -> "${mins}m"
                    },
                  style = MaterialTheme.typography.labelSmall,
                )
              },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpenTutorial,
          border = minimalSurfaceBorder(palette.secondary),
          colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = palette.surfaceHigh,
          ),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier.weight(1f).testTag("overlay_tune_tutorial_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = null,
            tint = palette.secondary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (lang == AppLanguage.TH) "คู่มือ" else "Guide",
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondary,
          )
        }
        OutlinedButton(
          onClick = {
            if (confirmOpenFullApp) {
              confirmOpenFullApp = false
              onOpenFullApp()
            } else {
              confirmOpenFullApp = true
            }
          },
          border =
            minimalSurfaceBorder(
              if (confirmOpenFullApp) WarningAmber else palette.primary
            ),
          colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor =
              if (confirmOpenFullApp) WarningAmber.copy(alpha = 0.14f)
              else palette.surfaceHigh,
          ),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier.weight(1f).testTag("overlay_tune_full_app_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = if (confirmOpenFullApp) WarningAmber else palette.primaryBright,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text =
              when {
                confirmOpenFullApp && lang == AppLanguage.TH -> "แตะซ้ำ: หน้าต่างลอย"
                confirmOpenFullApp -> "Tap again: Window"
                lang == AppLanguage.TH -> "แอพเต็ม"
                else -> "Full App"
              },
            style = MaterialTheme.typography.labelSmall,
            color = if (confirmOpenFullApp) WarningAmber else palette.primaryBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun OverlayCuratedBottomBar(
  activeTab: OverlayHubTab,
  language: AppLanguage,
  isCaptureActive: Boolean,
  onSelectTab: (OverlayHubTab) -> Unit,
) {
  val palette = LocalRiftPalette.current
  val items: List<Triple<OverlayHubTab, ImageVector, String>> =
    listOf(
      Triple(
        OverlayHubTab.SCAN,
        Icons.Default.CameraAlt,
        if (language == AppLanguage.TH) "สแกน" else "Scan",
      ),
      Triple(
        OverlayHubTab.COACH,
        Icons.Default.AutoAwesome,
        if (language == AppLanguage.TH) "AI โค้ช" else "AI Coach",
      ),
      Triple(
        OverlayHubTab.COUNTER_BUILD,
        Icons.Default.Security,
        if (language == AppLanguage.TH) "แก้ทาง/ของ" else "Counter",
      ),
    )

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(palette.surface.copy(alpha = 0.96f))
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("overlay_hub_bottom_bar"),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items.forEach { (tab, icon, label) ->
      val selected = tab == activeTab
      val accent =
        when {
          tab == OverlayHubTab.SCAN && isCaptureActive -> AdvantageEmerald
          selected -> palette.primaryBright
          else -> palette.textSecondary
        }
      Surface(
        onClick = { onSelectTab(tab) },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.primaryContainer else Color.Transparent,
        border = if (selected) minimalSurfaceBorder(palette.primary) else null,
        modifier = Modifier.weight(1f).testTag("overlay_tab_${tab.name}"),
      ) {
        Row(
          modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
