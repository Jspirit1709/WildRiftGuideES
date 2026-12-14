package com.riftwise.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Choreographer
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riftwise.app.MainActivity
import com.riftwise.app.R
import com.riftwise.app.capture.CaptureTarget
import com.riftwise.app.capture.QuickCaptureActivity
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.ui.components.OverlayModalHostController
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch



    val bCompose =
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
          val prefs by
            appContainer.preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
              initialValue = com.riftwise.app.data.local.UserPreferences()
            )
          val quickScan by appContainer.quickScanCoordinator.uiState.collectAsStateWithLifecycle()
          val hubState by appContainer.overlayHubCoordinator.state.collectAsStateWithLifecycle()

          OverlayBubbleBadgeContent(
            preferences = prefs,
            quickScanState = quickScan,
            isQuickMenuOpen = hubState.isBubbleQuickMenuOpen,
            onExpandHub = { appContainer.overlayHubCoordinator.setExpanded(true) },
            onQuickCleanScan = { triggerBubbleCleanScan() },
            onCloseOverlay = { appContainer.overlayHubCoordinator.hideToNotification() },
          )
        }
      }

    bLifecycle.attachToView(bContainer)
    bContainer.addView(bCompose)
    windowManager.addView(bContainer, bParams)
    bLifecycle.onCreateAndResume()

    bubbleView = bContainer
    bubbleParams = bParams
    bubbleLifecycleOwner = bLifecycle

    // 2. Expandable Overlay-Hub Window
    val initialDims =
      OverlayRatioCalculator.computeWindowDimensions(
        screenWidthDp = (screenW / density).roundToInt(),
        screenHeightDp = (screenH / density).roundToInt(),
        activeTab = appContainer.overlayHubCoordinator.state.value.activeTab,
        hasChampionDetailOpen = false,
        ratioPreset = com.riftwise.app.data.model.OverlayWindowRatioPreset.AUTO,
        sizePreset = com.riftwise.app.data.model.OverlaySizePreset.MEDIUM,
      )
    currentRatioLabel = initialDims.ratioLabel
    val initWidthPx = (initialDims.widthDp * density).roundToInt()
    val initHeightPx = (initialDims.heightDp * density).roundToInt()
    val initHubPos =
      OverlayRatioCalculator.cornerWindowPosition(
        anchor = latestPrefs.overlayCornerAnchor,
        windowWidthPx = initWidthPx,
        windowHeightPx = initHeightPx,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )

    val hParams =
      WindowManager.LayoutParams(
        initWidthPx,
        initHeightPx,
        overlayType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
          WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = initHubPos.x
        y = initHubPos.y
        @Suppress("DEPRECATION")
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
      }

    lateinit var hLifecycleRef: OverlayLifecycleOwner
    val hLifecycle =
      OverlayLifecycleOwner(
        onBackFallback = { appContainer.overlayHubCoordinator.setExpanded(false) }
      )
    hLifecycleRef = hLifecycle

    val hContainer =
      HubRootFrameLayout(
        context = this,
        onBackPressed = {
          if (!modalController.dismissTop()) {
            hLifecycleRef.onBackPressedDispatcher.onBackPressed()
          }
        },
        onOutsideTouch = { setHubFocusable(false) },
      )

    val hCompose =
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
          OverlayHubRootContent(
            appContainer = appContainer,
            ratioLabel = currentRatioLabel,
            modalController = modalController,
            onDragBy = { dx, dy -> dragHubBy(dx, dy) },
            onDragEnd = { clampHubPosition() },
            onMinimizeToBubble = { appContainer.overlayHubCoordinator.setExpanded(false) },
            onOpenMainApp = { openMainAppFromOverlay() },
            onCloseService = { appContainer.overlayHubCoordinator.hideToNotification() },
            onStartCountdownScan = { target -> startCountdownCleanCapture(target) },
            onInputFocusChanged = { focused -> setHubFocusable(focused) },
          )
        }
      }

    hLifecycle.attachToView(hContainer)
    hContainer.addView(hCompose)
    hContainer.visibility = View.GONE
    windowManager.addView(hContainer, hParams)
    hLifecycle.onCreateAndResume()

    hubView = hContainer
    hubParams = hParams
    hubLifecycleOwner = hLifecycle
  }

  private fun observeCoordinatorAndPreferences() {
    serviceScope.launch {
      combine(
          appContainer.overlayHubCoordinator.state,
          appContainer.preferencesRepository.preferencesFlow,
        ) { hubState, prefs ->
          hubState to prefs
        }
        .collect { (hubState, prefs) ->
          val cornerChanged = prefs.overlayCornerAnchor != lastCornerAnchor
          if (cornerChanged) {
            lastCornerAnchor = prefs.overlayCornerAnchor
            hasCustomHubPosition = false
          }
          val justExpanded = hubState.isExpanded && !lastWasExpanded
          lastWasExpanded = hubState.isExpanded
          latestPrefs = prefs
          syncWindowVisibilities()
          if (
            lastHiddenToNotification != hubState.isHiddenToNotification ||
              lastNotifiedLang != prefs.language
          ) {
            lastHiddenToNotification = hubState.isHiddenToNotification
            lastNotifiedLang = prefs.language
            refreshNotification(isHidden = hubState.isHiddenToNotification)
          }
          if (hubState.isExpanded && !hubState.isHiddenToNotification) {
            updateHubLayoutBounds(
              justExpanded = justExpanded,
              cornerChanged = cornerChanged,
              ratioPreset = prefs.overlayRatioPreset,
              sizePreset = prefs.overlaySizePreset,
              activeTab = hubState.activeTab,
              anchor = prefs.overlayCornerAnchor,
            )
          }
        }
    }
  }

  private fun syncWindowVisibilities() {
    val hubState = appContainer.overlayHubCoordinator.state.value
    val hideForCapture = currentHiddenForCapture || hubState.isHiddenForCleanCapture
    if (hubState.isHiddenToNotification) {
      setHubFocusable(false)
      bubbleView?.visibility = View.GONE
      hubView?.visibility = View.GONE
    } else if (hideForCapture) {
      setHubFocusable(false)
      bubbleView?.visibility = View.INVISIBLE
      hubView?.visibility = if (hubState.isExpanded) View.INVISIBLE else View.GONE
    } else if (hubState.isExpanded) {
      bubbleView?.visibility = View.VISIBLE
      hubView?.visibility = View.VISIBLE
    } else {
      setHubFocusable(false)
      bubbleView?.visibility = View.VISIBLE
      hubView?.visibility = View.GONE
    }
  }

  private fun setHubFocusable(focusable: Boolean) {
    val hView = hubView ?: return
    val hParams = hubParams ?: return
    val wasNotFocusable = (hParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0
    val wantNotFocusable = !focusable
    if (wasNotFocusable == wantNotFocusable) return
    hParams.flags =
      if (wantNotFocusable) {
        hParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
      } else {
        hParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
      }
    runCatching { windowManager.updateViewLayout(hView, hParams) }
  }

  private fun updateHubLayoutBounds(
    justExpanded: Boolean,
    cornerChanged: Boolean,
    ratioPreset: com.riftwise.app.data.model.OverlayWindowRatioPreset = latestPrefs.overlayRatioPreset,
    sizePreset: com.riftwise.app.data.model.OverlaySizePreset = latestPrefs.overlaySizePreset,
    activeTab: OverlayHubTab? = null,
    anchor: com.riftwise.app.data.model.OverlayCornerAnchor = latestPrefs.overlayCornerAnchor,
  ) {
    val hView = hubView ?: return
    val hParams = hubParams ?: return
    val (screenW, screenH, density) = readDisplayMetricsPx()
    val state = appContainer.overlayHubCoordinator.state.value

    val dims =
      OverlayRatioCalculator.computeWindowDimensions(
        screenWidthDp = (screenW / density).roundToInt(),
        screenHeightDp = (screenH / density).roundToInt(),
        activeTab = activeTab ?: state.activeTab,
        ratioPreset = ratioPreset,
        sizePreset = sizePreset,
      )
    currentRatioLabel = dims.ratioLabel
    val newW = (dims.widthDp * density).roundToInt()
    val newH = (dims.heightDp * density).roundToInt()

    val bParams = bubbleParams
    val bSize = (bubbleView?.width?.takeIf { it > 0 } ?: (56f * density).roundToInt())
    val pos =
      when {
        cornerChanged ->
          OverlayRatioCalculator.cornerWindowPosition(
            anchor = anchor,
            windowWidthPx = newW,
            windowHeightPx = newH,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
          )
        justExpanded && bParams != null ->
          OverlayRatioCalculator.attachedHubPositionForBubble(
            bubbleX = bParams.x,
            bubbleY = bParams.y,
            bubbleSizePx = bSize,
            windowWidthPx = newW,
            windowHeightPx = newH,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
          )
        !hasCustomHubPosition && bParams != null ->
          OverlayRatioCalculator.attachedHubPositionForBubble(
            bubbleX = bParams.x,
            bubbleY = bParams.y,
            bubbleSizePx = bSize,
            windowWidthPx = newW,
            windowHeightPx = newH,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
          )
        else ->
          OverlayRatioCalculator.clampWindowPosition(
            xPx = hParams.x,
            yPx = hParams.y,
            windowWidthPx = newW,
            windowHeightPx = newH,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
          )
      }

