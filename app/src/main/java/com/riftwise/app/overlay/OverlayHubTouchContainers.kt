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

private const val OVERLAY_CHANNEL_ID = "overlay_hub_bubble_channel"
private const val OVERLAY_NOTIFICATION_ID = 4188


internal class HubRootFrameLayout(
  context: Context,
  private val onBackPressed: () -> Unit,
  private val onOutsideTouch: () -> Unit,
) : FrameLayout(context) {
  override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
    if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
      clearFocus()
      onOutsideTouch()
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

internal class DraggableBubbleFrameLayout(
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
