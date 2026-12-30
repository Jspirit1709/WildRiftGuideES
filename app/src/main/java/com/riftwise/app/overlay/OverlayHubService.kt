package com.riftwise.app.overlay

import android.app.Notification
import com.riftwise.app.R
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

private const val OVERLAY_CHANNEL_ID = "overlay_hub_bubble_channel"
private const val OVERLAY_NOTIFICATION_ID = 4188
private const val POWER_SAVED_NOTIFICATION_ID = 4189

class OverlayHubService : Service(), OverlayVisibilityDelegate {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mainHandler = Handler(Looper.getMainLooper())

  private lateinit var windowManager: WindowManager
  private lateinit var appContainer: AppContainer

  private var bubbleView: DraggableBubbleFrameLayout? = null
  private var bubbleParams: WindowManager.LayoutParams? = null
  private var bubbleLifecycleOwner: OverlayLifecycleOwner? = null

  private var hubView: HubRootFrameLayout? = null
  private var hubParams: WindowManager.LayoutParams? = null
  private var hubLifecycleOwner: OverlayLifecycleOwner? = null

  private var fullAppView: HubRootFrameLayout? = null
  private var fullAppParams: WindowManager.LayoutParams? = null
  private var fullAppLifecycleOwner: OverlayLifecycleOwner? = null
  private val fullAppModalController = OverlayModalHostController()
  private var isFullAppWindowOpen = false

  private val modalController = OverlayModalHostController()
  private var currentRatioLabel by mutableStateOf("Auto")
  private var latestPrefs = com.riftwise.app.data.local.UserPreferences()
  private var lastCornerAnchor = com.riftwise.app.data.model.OverlayCornerAnchor.TOP_RIGHT
  private var hasCustomHubPosition = false
  private var lastWasExpanded = false
  private var currentHiddenForCapture = false
  private var isStopping = false
  private var lastHiddenToNotification: Boolean? = null
  private var lastNotifiedLang: com.riftwise.app.data.model.AppLanguage? = null
  private var idleWatchdogJob: kotlinx.coroutines.Job? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    appContainer = AppContainer.getInstance(applicationContext)
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        serviceScope.launch {
          runCatching { appContainer.saveRecentSessionNow() }
          stopServiceAndRemoveNotification()
        }
        return START_NOT_STICKY
      }
      ACTION_RESTORE_BUBBLE -> {
        isStopping = false
        appContainer.touchSessionActivity()
        if (Settings.canDrawOverlays(this)) {
          ensureOverlayInitialized(startExpanded = false, initialTab = null)
          appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = false)
        }
        return START_STICKY
      }
      ACTION_TOGGLE_EXPAND -> {
        isStopping = false
        appContainer.touchSessionActivity()
        if (Settings.canDrawOverlays(this)) {
          ensureOverlayInitialized(startExpanded = false, initialTab = null)
          val state = appContainer.overlayHubCoordinator.state.value
          if (state.isHiddenToNotification) {
            appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = true)
          } else {
            appContainer.overlayHubCoordinator.setExpanded(!state.isExpanded)
          }
        }
        return START_STICKY
      }
      ACTION_EXPAND_TAB -> {
        isStopping = false
        appContainer.touchSessionActivity()
        val tabName = intent.getStringExtra(EXTRA_TAB)
        val tab = OverlayHubTab.entries.firstOrNull { it.name == tabName }
        ensureOverlayInitialized(startExpanded = true, initialTab = tab)
        appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = true, tab = tab)
        return START_STICKY
      }
      else -> {
        isStopping = false
        appContainer.touchSessionActivity()
        val expand = intent?.getBooleanExtra(EXTRA_START_EXPANDED, false) ?: false
        val tabName = intent?.getStringExtra(EXTRA_TAB)
        val tab = OverlayHubTab.entries.firstOrNull { it.name == tabName }
        ensureOverlayInitialized(startExpanded = expand, initialTab = tab)
        appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = expand, tab = tab)
      }
    }
    return START_STICKY
  }

  private fun stopServiceAndRemoveNotification() {
    isStopping = true
    idleWatchdogJob?.cancel()
    idleWatchdogJob = null
    mainHandler.removeCallbacksAndMessages(null)
    serviceScope.cancel()
    appContainer.overlayHubCoordinator.attachServiceDelegate(null)
    appContainer.overlayHubCoordinator.setServiceRunning(false)
    removeOverlayWindows()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(
      OVERLAY_NOTIFICATION_ID
    )
    stopSelf()
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    updateHubLayoutBounds(justExpanded = false, cornerChanged = false)
    if (isFullAppWindowOpen) {
      clampFullAppPosition()
    } else if (!appContainer.overlayHubCoordinator.state.value.isExpanded) {
      snapBubbleInsideScreen()
    }
  }

  override fun onDestroy() {
    isStopping = true
    idleWatchdogJob?.cancel()
    idleWatchdogJob = null
    mainHandler.removeCallbacksAndMessages(null)
    appContainer.overlayHubCoordinator.attachServiceDelegate(null)
    appContainer.overlayHubCoordinator.setServiceRunning(false)
    removeOverlayWindows()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(
      OVERLAY_NOTIFICATION_ID
    )
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun setHiddenForCleanCapture(hidden: Boolean, onFrameCleared: () -> Unit) {
    mainHandler.post {
      currentHiddenForCapture = hidden
      syncWindowVisibilities()
      val called = AtomicBoolean(false)
      val done = {
        if (called.compareAndSet(false, true)) {
          onFrameCleared()
        }
      }
      Choreographer.getInstance().postFrameCallback { done() }
      mainHandler.postDelayed({ done() }, 60L)
    }
  }

  override fun revealAfterCleanCapture(openTab: OverlayHubTab?) {
    mainHandler.post {
      currentHiddenForCapture = false
      syncWindowVisibilities()
      updateHubLayoutBounds(justExpanded = false, cornerChanged = false)
    }
  }

  private fun ensureOverlayInitialized(startExpanded: Boolean, initialTab: OverlayHubTab?) {
    if (!Settings.canDrawOverlays(this)) {
      stopSelf()
      return
    }
    startForegroundCompat()

    appContainer.touchSessionActivity()
    appContainer.overlayHubCoordinator.attachServiceDelegate(this)
    appContainer.overlayHubCoordinator.setServiceRunning(true)

    if (bubbleView == null || hubView == null) {
      createOverlayWindows()
      observeCoordinatorAndPreferences()
    }
    startIdleWatchdog()

    if (initialTab != null) {
      appContainer.overlayHubCoordinator.setExpanded(startExpanded, tab = initialTab)
    } else if (startExpanded) {
      appContainer.overlayHubCoordinator.setExpanded(true)
    }
    syncWindowVisibilities()
    updateHubLayoutBounds(justExpanded = startExpanded, cornerChanged = false)
  }

  private fun startIdleWatchdog() {
    if (idleWatchdogJob?.isActive == true) return
    idleWatchdogJob =
      serviceScope.launch {
        while (!isStopping) {
          kotlinx.coroutines.delay(30_000L)
          val timeoutMin = latestPrefs.autoEndProcessMinutes
          if (timeoutMin > 0) {
            val idleMs = System.currentTimeMillis() - appContainer.lastActivityAtMs.value
            if (idleMs >= timeoutMin * 60_000L) {
              runCatching { appContainer.saveRecentSessionNow() }
              QuickCaptureService.stopProjection(applicationContext)
              showAutoEndPowerSavedNotification(timeoutMin)
              stopServiceAndRemoveNotification()
              break
            }
          }
        }
      }
  }

  private fun showAutoEndPowerSavedNotification(timeoutMin: Int) {
    val isTh = latestPrefs.language == com.riftwise.app.data.model.AppLanguage.ES
    val openAppIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    val openAppPi =
      PendingIntent.getActivity(
        this,
        205,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val title =
      if (isTh) "Sesión reciente guardada y overlay cerrado"
      else "Sesión reciente guardada y superposición cerrada automáticamente"
    val body =
      if (isTh) "Inactivo $timeoutMin min — se guardó tu sesión reciente y se detuvo Overlay/Captura para ahorrar batería."
      else "Inactivo durante $timeoutMin min: guardó su sesión reciente y detuvo la superposición/captura para ahorrar batería."
    val notification =
      NotificationCompat.Builder(this, OVERLAY_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_menu_save)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setAutoCancel(true)
        .setContentIntent(openAppPi)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(POWER_SAVED_NOTIFICATION_ID, notification)
  }

  private fun createOverlayWindows() {
    val (screenW, screenH, density) = readDisplayMetricsPx()
    val overlayType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }

    // 1. Floating Bubble Window
    val bubbleSizePx = (56f * density).roundToInt()
    val startBubblePos =
      OverlayRatioCalculator.snapBubblePosition(
        xPx = screenW - bubbleSizePx - (12f * density).roundToInt(),
        yPx = (screenH * 0.28f).roundToInt(),
        bubbleSizePx = bubbleSizePx,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )

    val bParams =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        overlayType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = startBubblePos.x
        y = startBubblePos.y
      }

    val bLifecycle = OverlayLifecycleOwner()
    val bContainer =
      DraggableBubbleFrameLayout(
        context = this,
        shouldInterceptTapWhenCollapsed = {
          !appContainer.overlayHubCoordinator.state.value.isBubbleQuickMenuOpen
        },
        onDragDelta = { dx, dy ->
          if (appContainer.overlayHubCoordinator.state.value.isExpanded) {
            dragHubBy(dx, dy)
          } else if (!latestPrefs.bubblePositionLocked) {
            val (sw, sh, d) = readDisplayMetricsPx()
            val wPx = (bubbleView?.width ?: (56f * d).roundToInt()).coerceAtLeast(1)
            val hPx = (bubbleView?.height ?: (56f * d).roundToInt()).coerceAtLeast(1)
            bParams.x = (bParams.x + dx).roundToInt().coerceIn(0, (sw - wPx).coerceAtLeast(0))
            bParams.y = (bParams.y + dy).roundToInt().coerceIn(0, (sh - hPx).coerceAtLeast(0))
            bubbleView?.let { runCatching { windowManager.updateViewLayout(it, bParams) } }
          }
        },
        onDragFinished = {
          appContainer.touchSessionActivity()
          if (appContainer.overlayHubCoordinator.state.value.isExpanded) {
            clampHubPosition()
          } else {
            snapBubbleInsideScreen()
          }
        },
        onSingleTap = {
          appContainer.touchSessionActivity()
          val state = appContainer.overlayHubCoordinator.state.value
          if (state.isBubbleQuickMenuOpen) {
            appContainer.overlayHubCoordinator.setBubbleQuickMenuOpen(false)
          } else {
            appContainer.overlayHubCoordinator.setExpanded(!state.isExpanded)
          }
        },
        onLongPress = {
          appContainer.touchSessionActivity()
          val cur = appContainer.overlayHubCoordinator.state.value.isBubbleQuickMenuOpen
          appContainer.overlayHubCoordinator.setBubbleQuickMenuOpen(!cur)
        },
      )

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
      setFullAppFocusable(false)
      bubbleView?.visibility = View.GONE
      hubView?.visibility = View.GONE
      fullAppView?.visibility = View.GONE
    } else if (hideForCapture) {
      setHubFocusable(false)
      setFullAppFocusable(false)
      bubbleView?.visibility = View.INVISIBLE
      hubView?.visibility = if (hubState.isExpanded && !isFullAppWindowOpen) View.INVISIBLE else View.GONE
      fullAppView?.visibility = if (isFullAppWindowOpen) View.INVISIBLE else View.GONE
    } else if (isFullAppWindowOpen) {
      setHubFocusable(false)
      setFullAppFocusable(true)
      bubbleView?.visibility = View.GONE
      hubView?.visibility = View.GONE
      fullAppView?.visibility = View.VISIBLE
    } else if (hubState.isExpanded) {
      setFullAppFocusable(false)
      bubbleView?.visibility = View.VISIBLE
      hubView?.visibility = View.VISIBLE
      fullAppView?.visibility = View.GONE
    } else {
      setHubFocusable(false)
      setFullAppFocusable(false)
      bubbleView?.visibility = View.VISIBLE
      hubView?.visibility = View.GONE
      fullAppView?.visibility = View.GONE
    }
  }

  private fun setFullAppFocusable(focusable: Boolean) {
    val fView = fullAppView ?: return
    val fParams = fullAppParams ?: return
    val wasNotFocusable = (fParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0
    val wantNotFocusable = !focusable
    if (wasNotFocusable == wantNotFocusable) return
    fParams.flags =
      if (wantNotFocusable) {
        fParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
      } else {
        fParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
      }
    runCatching { windowManager.updateViewLayout(fView, fParams) }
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

    if (hParams.width != newW || hParams.height != newH || hParams.x != pos.x || hParams.y != pos.y) {
      hParams.width = newW
      hParams.height = newH
      hParams.x = pos.x
      hParams.y = pos.y
      if (hView.isAttachedToWindow) {
        runCatching { windowManager.updateViewLayout(hView, hParams) }
      }
    }
    syncAttachedBubbleToHub()
  }

  private fun syncAttachedBubbleToHub() {
    val bView = bubbleView ?: return
    val bParams = bubbleParams ?: return
    val hParams = hubParams ?: return
    val (screenW, screenH, density) = readDisplayMetricsPx()
    val bSize = (bView.width.takeIf { it > 0 } ?: (56f * density).roundToInt())
    val attached =
      OverlayRatioCalculator.attachedBubblePositionForHub(
        hubX = hParams.x,
        hubY = hParams.y,
        windowWidthPx = hParams.width,
        windowHeightPx = hParams.height,
        bubbleSizePx = bSize,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    if (bParams.x != attached.x || bParams.y != attached.y) {
      bParams.x = attached.x
      bParams.y = attached.y
      if (bView.isAttachedToWindow) {
        runCatching { windowManager.updateViewLayout(bView, bParams) }
      }
    }
  }

  private fun dragHubBy(dx: Float, dy: Float) {
    val hView = hubView ?: return
    val hParams = hubParams ?: return
    val (screenW, screenH, _) = readDisplayMetricsPx()
    hasCustomHubPosition = true
    val clamped =
      OverlayRatioCalculator.clampWindowPosition(
        xPx = (hParams.x + dx).roundToInt(),
        yPx = (hParams.y + dy).roundToInt(),
        windowWidthPx = hParams.width,
        windowHeightPx = hParams.height,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    hParams.x = clamped.x
    hParams.y = clamped.y
    if (hView.isAttachedToWindow) {
      runCatching { windowManager.updateViewLayout(hView, hParams) }
    }
    syncAttachedBubbleToHub()
  }

  private fun clampHubPosition() {
    val hView = hubView ?: return
    val hParams = hubParams ?: return
    val (screenW, screenH, _) = readDisplayMetricsPx()
    val clamped =
      OverlayRatioCalculator.clampWindowPosition(
        xPx = hParams.x,
        yPx = hParams.y,
        windowWidthPx = hParams.width,
        windowHeightPx = hParams.height,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    hParams.x = clamped.x
    hParams.y = clamped.y
    if (hView.isAttachedToWindow) {
      runCatching { windowManager.updateViewLayout(hView, hParams) }
    }
    syncAttachedBubbleToHub()
  }

  private fun snapBubbleInsideScreen() {
    val bView = bubbleView ?: return
    val bParams = bubbleParams ?: return
    val (screenW, screenH, density) = readDisplayMetricsPx()
    val bSize = (bView.width.takeIf { it > 0 } ?: (56f * density).roundToInt())
    val snapped =
      OverlayRatioCalculator.snapBubblePosition(
        xPx = bParams.x,
        yPx = bParams.y,
        bubbleSizePx = bSize,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
      )
    bParams.x = snapped.x
    bParams.y = snapped.y
    if (bView.isAttachedToWindow) {
      runCatching { windowManager.updateViewLayout(bView, bParams) }
    }
  }

  private fun startCountdownCleanCapture(target: CaptureTarget) {
    appContainer.touchSessionActivity()
    appContainer.overlayHubCoordinator.setBubbleQuickMenuOpen(false)
    appContainer.overlayHubCoordinator.setLiveConsumer(LiveCaptureConsumer.OVERLAY_HUB)
    appContainer.quickScanCoordinator.setCaptureTarget(target)

    val countdownSec = latestPrefs.overlayCountdownSeconds.coerceIn(0, 3)
    if (appContainer.quickScanCoordinator.uiState.value.isQuickCaptureActive) {
      if (countdownSec > 0) {
        appContainer.overlayHubCoordinator.setExpanded(false)
        appContainer.quickScanCoordinator.startCountdownAndCapture(countdownSec) {
          QuickCaptureService.triggerCapture(applicationContext, delayMs = 40L)
        }
      } else {
        QuickCaptureService.triggerCapture(applicationContext, delayMs = 80L)
      }
    } else {
      OverlayActionBridge.launchMediaProjectionConsent(applicationContext) { resultCode, data ->
        if (resultCode == android.app.Activity.RESULT_OK && data != null) {
          if (countdownSec > 0) {
            appContainer.overlayHubCoordinator.setExpanded(false)
            appContainer.quickScanCoordinator.startCountdownAndCapture(countdownSec) {
              QuickCaptureService.triggerCapture(applicationContext, delayMs = 80L)
            }
          } else {
            QuickCaptureService.triggerCapture(applicationContext, delayMs = 600L)
          }
        } else {
          appContainer.overlayHubCoordinator.setExpanded(true, OverlayHubTab.SCAN)
        }
      }
    }
  }

  private fun triggerBubbleCleanScan() {
    startCountdownCleanCapture(CaptureTarget.QUICK_SCAN_SHEET)
  }

  private fun openMainAppFromOverlay() {
    appContainer.touchSessionActivity()
    appContainer.overlayHubCoordinator.setExpanded(false)
    openFullAppFloatingWindow()
  }

  private fun openFullAppFloatingWindow() {
    if (!Settings.canDrawOverlays(this)) return
    val (screenW, screenH, _) = readDisplayMetricsPx()
    val isLandscape = screenW > screenH
    val winW = (screenW * if (isLandscape) 0.72f else 0.92f).roundToInt().coerceIn(360, (screenW - 24).coerceAtLeast(360))
    val winH = (screenH * if (isLandscape) 0.88f else 0.78f).roundToInt().coerceIn(420, (screenH - 36).coerceAtLeast(420))

    if (fullAppView == null) {
      val overlayType =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
          @Suppress("DEPRECATION")
          WindowManager.LayoutParams.TYPE_PHONE
        }
      val fParams =
        WindowManager.LayoutParams(
          winW,
          winH,
          overlayType,
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
          PixelFormat.TRANSLUCENT,
        ).apply {
          gravity = Gravity.TOP or Gravity.START
          x = ((screenW - winW) / 2).coerceAtLeast(0)
          y = ((screenH - winH) / 2).coerceAtLeast(0)
          @Suppress("DEPRECATION")
          softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

      lateinit var fLifecycleRef: OverlayLifecycleOwner
      val fLifecycle =
        OverlayLifecycleOwner(
          onBackFallback = { closeFullAppFloatingWindow(reopenHub = false) }
        )
      fLifecycleRef = fLifecycle

      val fContainer =
        HubRootFrameLayout(
          context = this,
          onBackPressed = {
            if (!fullAppModalController.dismissTop()) {
              fLifecycleRef.onBackPressedDispatcher.onBackPressed()
            }
          },
          onOutsideTouch = { setFullAppFocusable(false) },
          onInsideTouch = { setFullAppFocusable(true) },
        )

      val fCompose =
        ComposeView(this).apply {
          setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
          setContent {
            OverlayFullAppWindowContent(
              appContainer = appContainer,
              modalController = fullAppModalController,
              onDragBy = { dx, dy -> dragFullAppBy(dx, dy) },
              onDragEnd = { clampFullAppPosition() },
              onMinimizeToHub = { closeFullAppFloatingWindow(reopenHub = true) },
              onCloseToBubble = { closeFullAppFloatingWindow(reopenHub = false) },
            )
          }
        }

      fLifecycle.attachToView(fContainer)
      fContainer.addView(fCompose)
      windowManager.addView(fContainer, fParams)
      fLifecycle.onCreateAndResume()

      fullAppView = fContainer
      fullAppParams = fParams
      fullAppLifecycleOwner = fLifecycle
    } else {
      fullAppParams?.let { p ->
        p.width = winW
        p.height = winH
        p.x = p.x.coerceIn(0, (screenW - winW).coerceAtLeast(0))
        p.y = p.y.coerceIn(0, (screenH - winH).coerceAtLeast(0))
        fullAppView?.let { v -> runCatching { windowManager.updateViewLayout(v, p) } }
      }
    }

    isFullAppWindowOpen = true
    syncWindowVisibilities()
  }

  private fun closeFullAppFloatingWindow(reopenHub: Boolean) {
    isFullAppWindowOpen = false
    if (reopenHub) {
      appContainer.overlayHubCoordinator.setExpanded(true)
    }
    syncWindowVisibilities()
  }

  private fun dragFullAppBy(dx: Float, dy: Float) {
    val fView = fullAppView ?: return
    val fParams = fullAppParams ?: return
    val (screenW, screenH, _) = readDisplayMetricsPx()
    fParams.x = (fParams.x + dx).roundToInt().coerceIn(0, (screenW - fParams.width).coerceAtLeast(0))
    fParams.y = (fParams.y + dy).roundToInt().coerceIn(0, (screenH - fParams.height).coerceAtLeast(0))
    runCatching { windowManager.updateViewLayout(fView, fParams) }
  }

  private fun clampFullAppPosition() {
    val fView = fullAppView ?: return
    val fParams = fullAppParams ?: return
    val (screenW, screenH, _) = readDisplayMetricsPx()
    val isLandscape = screenW > screenH
    val winW = (screenW * if (isLandscape) 0.72f else 0.92f).roundToInt().coerceIn(360, (screenW - 24).coerceAtLeast(360))
    val winH = (screenH * if (isLandscape) 0.88f else 0.78f).roundToInt().coerceIn(420, (screenH - 36).coerceAtLeast(420))
    fParams.width = winW
    fParams.height = winH
    fParams.x = fParams.x.coerceIn(0, (screenW - winW).coerceAtLeast(0))
    fParams.y = fParams.y.coerceIn(0, (screenH - winH).coerceAtLeast(0))
    runCatching { windowManager.updateViewLayout(fView, fParams) }
  }

  private fun removeOverlayWindows() {
    bubbleView?.let { v ->
      if (v.isAttachedToWindow) runCatching { windowManager.removeViewImmediate(v) }
    }
    bubbleView = null
    bubbleParams = null
    bubbleLifecycleOwner?.onDestroy()
    bubbleLifecycleOwner = null

    hubView?.let { v ->
      if (v.isAttachedToWindow) runCatching { windowManager.removeViewImmediate(v) }
    }
    hubView = null
    hubParams = null
    hubLifecycleOwner?.onDestroy()
    hubLifecycleOwner = null

    fullAppView?.let { v ->
      if (v.isAttachedToWindow) runCatching { windowManager.removeViewImmediate(v) }
    }
    fullAppView = null
    fullAppParams = null
    fullAppLifecycleOwner?.onDestroy()
    fullAppLifecycleOwner = null
    isFullAppWindowOpen = false
  }

  private fun readDisplayMetricsPx(): Triple<Int, Int, Float> {
    val density = resources.displayMetrics.density.coerceAtLeast(1f)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      Triple(bounds.width().coerceAtLeast(360), bounds.height().coerceAtLeast(360), density)
    } else {
      val dm = DisplayMetrics()
      @Suppress("DEPRECATION")
      windowManager.defaultDisplay.getMetrics(dm)
      Triple(dm.widthPixels.coerceAtLeast(360), dm.heightPixels.coerceAtLeast(360), density)
    }
  }

  private fun startForegroundCompat() {
    val isHidden = appContainer.overlayHubCoordinator.state.value.isHiddenToNotification
    val notification = buildNotification(isHidden = isHidden)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        OVERLAY_NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(OVERLAY_NOTIFICATION_ID, notification)
    }
  }

  private fun refreshNotification(isHidden: Boolean) {
    if (isStopping) return
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(OVERLAY_NOTIFICATION_ID, buildNotification(isHidden = isHidden))
  }

  private fun buildNotification(isHidden: Boolean): Notification {
    val restoreIntent =
      Intent(this, OverlayHubService::class.java).setAction(ACTION_RESTORE_BUBBLE)
    val restorePi =
      PendingIntent.getService(
        this,
        204,
        restoreIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val toggleIntent =
      Intent(this, OverlayHubService::class.java).setAction(ACTION_TOGGLE_EXPAND)
    val togglePi =
      PendingIntent.getService(
        this,
        201,
        toggleIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val scanIntent =
      Intent(this, QuickCaptureActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val scanPi =
      PendingIntent.getActivity(
        this,
        202,
        scanIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent = Intent(this, OverlayHubService::class.java).setAction(ACTION_STOP)
    val stopPi =
      PendingIntent.getService(
        this,
        203,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val isTh = latestPrefs.language == com.riftwise.app.data.model.AppLanguage.ES
    val title =
      if (isHidden) {
        if (isTh) "Burbuja WR-AI (oculta en segundo plano)" else "Burbuja WR-AI (oculta en segundo plano)"
      } else {
        if (isTh) "Tarjeta Burbuja WR-AI (3 pestañas)" else "Tarjeta de burbujas WR-AI (3 pestañas)"
      }
    val text =
      if (isHidden) {
        if (isTh) "Toca para restaurar la burbuja • Se reactiva al llegar resultados de escaneo o coach"
        else "Toque para restaurar la burbuja • Se activa automáticamente con nuevos resultados de escaneo o entrenador"
      } else {
        if (isTh) "Toca para expandir/contraer • Usa Cerrar abajo para detener el servicio"
        else "Toque para expandir/contraer la tarjeta • Utilice Eliminar a continuación para detener el servicio"
      }
    val primaryActionLabel =
      if (isHidden) {
        if (isTh) "Mostrar Burbuja" else "Mostrar burbuja"
      } else {
        if (isTh) "Alternar Hub" else "Buje de palanca"
      }
    val primaryActionPi = if (isHidden) restorePi else togglePi
    val scanLabel = if (isTh) "Escaneo limpio" else "Escaneo limpio"
    val killLabel = if (isTh) "Cerrar" else "Matar"

    return NotificationCompat.Builder(this, OVERLAY_CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_menu_compass)
      .setContentTitle(title)
      .setContentText(text)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(if (isHidden) restorePi else togglePi)
      .addAction(android.R.drawable.ic_menu_view, primaryActionLabel, primaryActionPi)
      .addAction(android.R.drawable.ic_menu_camera, scanLabel, scanPi)
      .addAction(android.R.drawable.ic_menu_close_clear_cancel, killLabel, stopPi)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel =
        NotificationChannel(
            OVERLAY_CHANNEL_ID,
            getString(R.string.overlay_hub_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply { description = getString(R.string.overlay_hub_channel_desc) }
      nm.createNotificationChannel(channel)
    }
  }

  companion object {
    const val ACTION_START = "com.riftwise.app.overlay.ACTION_START"
    const val ACTION_STOP = "com.riftwise.app.overlay.ACTION_STOP"
    const val ACTION_RESTORE_BUBBLE = "com.riftwise.app.overlay.ACTION_RESTORE_BUBBLE"
    const val ACTION_TOGGLE_EXPAND = "com.riftwise.app.overlay.ACTION_TOGGLE_EXPAND"
    const val ACTION_EXPAND_TAB = "com.riftwise.app.overlay.ACTION_EXPAND_TAB"
    const val EXTRA_START_EXPANDED = "extra_start_expanded"
    const val EXTRA_TAB = "extra_tab"

    fun start(
      context: Context,
      expanded: Boolean = false,
      tab: OverlayHubTab? = null,
    ) {
      val intent =
        Intent(context, OverlayHubService::class.java).apply {
          action = if (tab != null) ACTION_EXPAND_TAB else ACTION_START
          putExtra(EXTRA_START_EXPANDED, expanded)
          if (tab != null) putExtra(EXTRA_TAB, tab.name)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      context.startService(Intent(context, OverlayHubService::class.java).setAction(ACTION_STOP))
    }
  }
}

private class HubRootFrameLayout(
  context: Context,
  private val onBackPressed: () -> Unit,
  private val onOutsideTouch: () -> Unit,
  private val onInsideTouch: (() -> Unit)? = null,
) : FrameLayout(context) {
  override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
    if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
      clearFocus()
      onOutsideTouch()
    } else if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
      onInsideTouch?.invoke()
    }
    return super.dispatchTouchEvent(ev)
  }

  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
      onBackPressed()
      return true
    }
    return super.dispatchKeyEvent(event)
  }
}

private class DraggableBubbleFrameLayout(
  context: Context,
  private val shouldInterceptTapWhenCollapsed: () -> Boolean,
  private val onDragDelta: (Float, Float) -> Unit,
  private val onDragFinished: () -> Unit,
  private val onSingleTap: () -> Unit,
  private val onLongPress: () -> Unit,
) : FrameLayout(context) {
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
  private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
  private val handler = Handler(Looper.getMainLooper())

  private var downRawX = 0f
  private var downRawY = 0f
  private var lastRawX = 0f
  private var lastRawY = 0f
  private var dragging = false
  private var longPressTriggered = false

  private val longPressRunnable = Runnable {
    if (!dragging) {
      longPressTriggered = true
      onLongPress()
    }
  }

  override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
    when (ev.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        downRawX = ev.rawX
        downRawY = ev.rawY
        lastRawX = ev.rawX
        lastRawY = ev.rawY
        dragging = false
        longPressTriggered = false
        handler.removeCallbacks(longPressRunnable)
        handler.postDelayed(longPressRunnable, longPressTimeoutMs)
        return shouldInterceptTapWhenCollapsed()
      }
      MotionEvent.ACTION_MOVE -> {
        if (hypot((ev.rawX - downRawX).toDouble(), (ev.rawY - downRawY).toDouble()) > touchSlop) {
          dragging = true
          handler.removeCallbacks(longPressRunnable)
          return true
        }
      }
      MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
        handler.removeCallbacks(longPressRunnable)
      }
    }
    return super.onInterceptTouchEvent(ev)
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> return true
      MotionEvent.ACTION_MOVE -> {
        val dx = event.rawX - lastRawX
        val dy = event.rawY - lastRawY
        if (!dragging && hypot((event.rawX - downRawX).toDouble(), (event.rawY - downRawY).toDouble()) > touchSlop) {
          dragging = true
          handler.removeCallbacks(longPressRunnable)
        }
        if (dragging) {
          onDragDelta(dx, dy)
        }
        lastRawX = event.rawX
        lastRawY = event.rawY
        return true
      }
      MotionEvent.ACTION_UP -> {
        handler.removeCallbacks(longPressRunnable)
        if (dragging) {
          onDragFinished()
        } else if (!longPressTriggered) {
          onSingleTap()
        }
        return true
      }
      MotionEvent.ACTION_CANCEL -> {
        handler.removeCallbacks(longPressRunnable)
        if (dragging) onDragFinished()
        return true
      }
    }
    return super.onTouchEvent(event)
  }
}
