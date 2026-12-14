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
        stopServiceAndRemoveNotification()
        return START_NOT_STICKY
      }
      ACTION_RESTORE_BUBBLE -> {
        isStopping = false
        if (Settings.canDrawOverlays(this)) {
          ensureOverlayInitialized(startExpanded = false, initialTab = null)
          appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = false)
        }
        return START_NOT_STICKY
      }
      ACTION_TOGGLE_EXPAND -> {
        isStopping = false
        if (Settings.canDrawOverlays(this)) {
          ensureOverlayInitialized(startExpanded = false, initialTab = null)
          val state = appContainer.overlayHubCoordinator.state.value
          if (state.isHiddenToNotification) {
            appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = true)
          } else {
            appContainer.overlayHubCoordinator.setExpanded(!state.isExpanded)
          }
        }
        return START_NOT_STICKY
      }
      ACTION_EXPAND_TAB -> {
        isStopping = false
        val tabName = intent.getStringExtra(EXTRA_TAB)
        val tab = OverlayHubTab.entries.firstOrNull { it.name == tabName }
        ensureOverlayInitialized(startExpanded = true, initialTab = tab)
        appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = true, tab = tab)
        return START_NOT_STICKY
      }
      else -> {
        isStopping = false
        val expand = intent?.getBooleanExtra(EXTRA_START_EXPANDED, false) ?: false
        val tabName = intent?.getStringExtra(EXTRA_TAB)
        val tab = OverlayHubTab.entries.firstOrNull { it.name == tabName }
        ensureOverlayInitialized(startExpanded = expand, initialTab = tab)
        appContainer.overlayHubCoordinator.restoreBubbleFromNotification(expand = expand, tab = tab)
      }
    }
    return START_NOT_STICKY
  }

  private fun stopServiceAndRemoveNotification() {
    isStopping = true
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
    if (!appContainer.overlayHubCoordinator.state.value.isExpanded) {
      snapBubbleInsideScreen()
    }
  }

  override fun onDestroy() {
    isStopping = true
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

    appContainer.overlayHubCoordinator.attachServiceDelegate(this)
    appContainer.overlayHubCoordinator.setServiceRunning(true)

    if (bubbleView == null || hubView == null) {
      createOverlayWindows()
      observeCoordinatorAndPreferences()
    }

    if (initialTab != null) {
      appContainer.overlayHubCoordinator.setExpanded(startExpanded, tab = initialTab)
    } else if (startExpanded) {
      appContainer.overlayHubCoordinator.setExpanded(true)
    }
    syncWindowVisibilities()
    updateHubLayoutBounds(justExpanded = startExpanded, cornerChanged = false)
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
          } else {
            val (sw, sh, d) = readDisplayMetricsPx()
            val wPx = (bubbleView?.width ?: (56f * d).roundToInt()).coerceAtLeast(1)
            val hPx = (bubbleView?.height ?: (56f * d).roundToInt()).coerceAtLeast(1)
            bParams.x = (bParams.x + dx).roundToInt().coerceIn(0, (sw - wPx).coerceAtLeast(0))
            bParams.y = (bParams.y + dy).roundToInt().coerceIn(0, (sh - hPx).coerceAtLeast(0))
            bubbleView?.let { runCatching { windowManager.updateViewLayout(it, bParams) } }
          }
        },
        onDragFinished = {
          if (appContainer.overlayHubCoordinator.state.value.isExpanded) {
            clampHubPosition()
          } else {
            snapBubbleInsideScreen()
          }
        },
        onSingleTap = {
          val state = appContainer.overlayHubCoordinator.state.value
          if (state.isBubbleQuickMenuOpen) {
            appContainer.overlayHubCoordinator.setBubbleQuickMenuOpen(false)
          } else {
            appContainer.overlayHubCoordinator.setExpanded(!state.isExpanded)
          }
        },
        onLongPress = {
          val cur = appContainer.overlayHubCoordinator.state.value.isBubbleQuickMenuOpen
          appContainer.overlayHubCoordinator.setBubbleQuickMenuOpen(!cur)
        },
      )

