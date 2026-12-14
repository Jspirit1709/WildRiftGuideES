package com.riftwise.app.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.riftwise.app.MainActivity
import com.riftwise.app.R
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.ai.ScreenScanOutcome
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.overlay.LiveCaptureConsumer
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch



      if (target == CaptureTarget.LIVE_COACH) {
        if (overlayRunning) {
          container.overlayHubCoordinator.setLiveConsumer(LiveCaptureConsumer.OVERLAY_HUB)
          container.overlayHubCoordinator.restoreAfterCleanCapture(OverlayHubTab.COACH)
        }
        container.quickScanCoordinator.dispatchLiveCoachFrame(bitmap)
        updateNotification(
          title = "Live Coach กำลังวิเคราะห์หน้าจอสด...",
          body = "ส่งภาพหน้าจอเข้า Live Coach แล้ว แตะเพื่อกลับไปดูคำแนะนำสด",
        )
        return@launch
      }

      if (overlayRunning) {
        container.overlayHubCoordinator.restoreAfterCleanCapture(OverlayHubTab.SCAN)
      }

      updateNotification(
        title = "กำลังสแกนแชมเปี้ยนจากหน้าจอ...",
        body = "กำลังวิเคราะห์ฝั่งเราและฝั่งตรงข้ามส่งเข้า 1v5, Draft, AI Coach",
      )
      val outcome =
        container.quickScanCoordinator.scanCapturedBitmap(bitmap, openSheet = !overlayRunning)
      when (outcome) {
        is ScreenScanOutcome.Success -> {
          if (overlayRunning) {
            container.overlayHubCoordinator.wakeBubbleForNewResult(
              tab = OverlayHubTab.SCAN,
              expandCard = true,
            )
          }
          val res = outcome.result
          val msg =
            "พบฝั่งเรา ${res.allies.size} • ศัตรู ${res.enemies.size}" +
              if (res.skippedUnpickedCount > 0) " (ข้ามช่องว่าง ${res.skippedUnpickedCount})" else ""
          updateNotification(
            title = "ส่งข้อมูลเข้า 1v5 / Draft / AI Coach แล้ว",
            body = "$msg — แตะเพื่อเปิดดูวิเคราะห์ทันที",
          )
        }
        is ScreenScanOutcome.Failure -> {
          updateNotification(
            title = "สแกนภาพไม่สำเร็จ",
            body = outcome.message.take(120),
          )
        }
      }
    }
  }

  private fun teardownProjection(updateCoordinator: Boolean = true) {
    captureWatchdogJob?.cancel()
    captureWatchdogJob = null
    captureRequested.set(false)
    virtualDisplay?.release()
    virtualDisplay = null
    imageReader?.close()
    imageReader = null
    projectionCallback?.let { cb ->
      try {
        mediaProjection?.unregisterCallback(cb)
      } catch (_: Exception) {
      }
    }
    projectionCallback = null
    mediaProjection?.stop()
    mediaProjection = null
    captureThread?.quitSafely()
    captureThread = null
    captureHandler = null
    if (updateCoordinator) {
      val container = AppContainer.getInstance(applicationContext)
      container.quickScanCoordinator.setQuickCaptureActive(false)
      container.overlayHubCoordinator.restoreAfterCleanCapture(null)
    }
  }

  private fun promoteToForeground(title: String, body: String) {
    val notification = buildNotification(title, body)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun updateNotification(title: String, body: String) {
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(NOTIFICATION_ID, buildNotification(title, body))
  }


  private fun imageToBitmap(image: Image): Bitmap? = QuickCaptureUtils.imageToBitmap(image)
  private fun saveLatestCaptureToCache(bitmap: Bitmap) = QuickCaptureUtils.saveLatestCaptureToCache(this, bitmap)
  private fun resolveDisplayMetrics() {
    val metrics = QuickCaptureUtils.resolveDisplayMetrics(this)
    screenWidth = metrics.first
    screenHeight = metrics.second
    screenDensity = metrics.third
  }
  private fun buildNotification(title: String, body: String): Notification =
    QuickCaptureUtils.buildNotification(this, title, body, CHANNEL_ID)
  private fun createNotificationChannel() = QuickCaptureUtils.createNotificationChannel(this, CHANNEL_ID)
  private fun extractParcelableIntent(intent: Intent, key: String): Intent? =
    QuickCaptureUtils.extractParcelableIntent(intent, key)

    companion object {
    const val ACTION_START_PROJECTION = "com.riftwise.app.capture.START_PROJECTION"
    const val ACTION_CAPTURE_ONCE = "com.riftwise.app.capture.CAPTURE_ONCE"
    const val ACTION_STOP_PROJECTION = "com.riftwise.app.capture.STOP_PROJECTION"
    const val EXTRA_RESULT_CODE = "extra_result_code"
    const val EXTRA_RESULT_DATA = "extra_result_data"
    const val EXTRA_DELAY_MS = "extra_delay_ms"

    fun startProjection(context: Context, resultCode: Int, data: Intent) {
      val intent =
        Intent(context, QuickCaptureService::class.java).apply {
          action = ACTION_START_PROJECTION
          putExtra(EXTRA_RESULT_CODE, resultCode)
          putExtra(EXTRA_RESULT_DATA, data)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun triggerCapture(context: Context, delayMs: Long = 450L) {
      val intent =
        Intent(context, QuickCaptureService::class.java).apply {
          action = ACTION_CAPTURE_ONCE
          putExtra(EXTRA_DELAY_MS, delayMs)
        }
      context.startService(intent)
    }

    fun stopProjection(context: Context) {
      val intent =
        Intent(context, QuickCaptureService::class.java).setAction(ACTION_STOP_PROJECTION)
      context.startService(intent)
    }
  }
}
