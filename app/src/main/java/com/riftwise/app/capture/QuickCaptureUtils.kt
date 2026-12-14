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

private const val TAG = "QuickCaptureService"
private const val CHANNEL_ID = "quick_champion_scan_channel"
private const val NOTIFICATION_ID = 4107


internal object QuickCaptureUtils {
  internal fun imageToBitmap(image: Image): Bitmap? {
    val planes = image.planes
    if (planes.isEmpty()) return null
    val plane = planes[0]
    val buffer = plane.buffer
    val pixelStride = plane.pixelStride
    val rowStride = plane.rowStride
    val rowPadding = rowStride - pixelStride * image.width
    val rawBitmap =
      Bitmap.createBitmap(
        image.width + rowPadding / pixelStride,
        image.height,
        Bitmap.Config.ARGB_8888,
      )
    rawBitmap.copyPixelsFromBuffer(buffer)
    return if (rawBitmap.width != image.width) {
      val cropped = Bitmap.createBitmap(rawBitmap, 0, 0, image.width, image.height)
      rawBitmap.recycle()
      cropped
    } else {
      rawBitmap
    }
  }

  internal fun saveLatestCaptureToCache(context: Context, bitmap: Bitmap) {
    try {
      val dir = File(context.cacheDir, "captures").apply { mkdirs() }
      val file = File(dir, "latest_capture.jpg")
      FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out) }
    } catch (e: Exception) {
      Log.w(TAG, "Unable to cache capture thumbnail", e)
    }
  }

  internal fun resolveDisplayMetrics(context: Context): Triple<Int, Int, Int> {
    val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = wm.maximumWindowMetrics.bounds
      displayWidth = bounds.width().coerceAtLeast(360)
      displayHeight = bounds.height().coerceAtLeast(360)
      displayDensity = resources.configuration.densityDpi.coerceAtLeast(160)
    } else {
      val metrics = DisplayMetrics()
      @Suppress("DEPRECATION")
      wm.defaultDisplay.getRealMetrics(metrics)
      displayWidth = metrics.widthPixels.coerceAtLeast(360)
      displayHeight = metrics.heightPixels.coerceAtLeast(360)
      displayDensity = metrics.densityDpi.coerceAtLeast(160)
    }
  }

  internal fun buildNotification(context: Context, title: String, body: String, channelId: String): Notification {
    val isLiveTarget =
      AppContainer.getInstance(applicationContext).quickScanCoordinator.captureTarget.value ==
        CaptureTarget.LIVE_COACH
    val openAppIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (isLiveTarget) {
          putExtra(MainActivity.EXTRA_OPEN_LIVE_COACH, true)
        } else {
          putExtra(MainActivity.EXTRA_OPEN_QUICK_SCAN, true)
        }
      }
    val openAppPi =
      PendingIntent.getActivity(
        this,
        101,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val captureIntent =
      Intent(context, QuickCaptureActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val capturePi =
      PendingIntent.getActivity(
        this,
        102,
        captureIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent = Intent(context, QuickCaptureService::class.java).setAction(ACTION_STOP_PROJECTION)
    val stopPi =
      PendingIntent.getService(
        this,
        103,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(context, channelId)
      .setSmallIcon(android.R.drawable.ic_menu_camera)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openAppPi)
      .addAction(android.R.drawable.ic_menu_camera, "แคป & สแกน", capturePi)
      .addAction(android.R.drawable.ic_menu_close_clear_cancel, "ปิดโหมด", stopPi)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .build()
  }

  internal fun createNotificationChannel(context: Context, channelId: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.quick_capture_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply { description = getString(R.string.quick_capture_channel_desc) }
      nm.createNotificationChannel(channel)
    }
  }

  internal fun extractParcelableIntent(intent: Intent, key: String): Intent? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableExtra(key, Intent::class.java)
    } else {
      @Suppress("DEPRECATION") intent.getParcelableExtra(key)
    }

}
