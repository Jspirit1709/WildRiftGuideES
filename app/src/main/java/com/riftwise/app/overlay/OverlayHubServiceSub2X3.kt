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
    appContainer.overlayHubCoordinator.setExpanded(false)
    val intent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    startActivity(intent)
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


  private fun startForegroundCompat() = OverlayHubNotification.startForegroundCompat(this, NOTIFICATION_ID, CHANNEL_ID)
  private fun refreshNotification(isHidden: Boolean) = OverlayHubNotification.refreshNotification(this, NOTIFICATION_ID, CHANNEL_ID, isHidden)
  private fun createNotificationChannel() = OverlayHubNotification.createNotificationChannel(this, CHANNEL_ID)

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

