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
private const val OVERLAY_notificationId = 4188


internal object OverlayHubNotification {
  internal fun startForegroundCompat(service: Service, notificationId: Int, channelId: String) {
    val isHidden = appContainer.overlayHubCoordinator.state.value.isHiddenToNotification
    val notification = buildNotification(isHidden = isHidden)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      service.startForeground(
        OVERLAY_notificationId,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      service.startForeground(OVERLAY_notificationId, notification)
    }
  }

  internal fun refreshNotification(context: Context, notificationId: Int, channelId: String, isHidden: Boolean) {
    if (isStopping) return
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(OVERLAY_notificationId, buildNotification(isHidden = isHidden))
  }

  internal fun buildNotification(context: Context, channelId: String, isHidden: Boolean): Notification {
    val restoreIntent =
      Intent(context, OverlayHubService::class.java).setAction(ACTION_RESTORE_BUBBLE)
    val restorePi =
      PendingIntent.getService(
        this,
        204,
        restoreIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val toggleIntent =
      Intent(context, OverlayHubService::class.java).setAction(ACTION_TOGGLE_EXPAND)
    val togglePi =
      PendingIntent.getService(
        this,
        201,
        toggleIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val scanIntent =
      Intent(context, QuickCaptureActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val scanPi =
      PendingIntent.getActivity(
        this,
        202,
        scanIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent = Intent(context, OverlayHubService::class.java).setAction(ACTION_STOP)
    val stopPi =
      PendingIntent.getService(
        this,
        203,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val isTh = latestPrefs.language == com.riftwise.app.data.model.AppLanguage.TH
    val title =
      if (isHidden) {
        if (isTh) "WR-AI Bubble (ซ่อนอยู่เบื้องหลัง)" else "WR-AI Bubble (Hidden in background)"
      } else {
        if (isTh) "WR-AI Bubble Card (3 แท็บ)" else "WR-AI Bubble Card (3 Tabs)"
      }
    val text =
      if (isHidden) {
        if (isTh) "แตะเพื่อเรียก Bubble กลับมา • หรือรอผลสแกน/โค้ชแจ้งเตือนอัตโนมัติ"
        else "Tap to restore Bubble • Auto-wakes on new scan or coach results"
      } else {
        if (isTh) "แตะเพื่อเปิด/ย่อการ์ดมุมจอ • กดปิดถาวรได้ที่ปุ่มด้านล่าง"
        else "Tap to expand/collapse card • Use Kill below to stop service"
      }
    val primaryActionLabel =
      if (isHidden) {
        if (isTh) "เรียก Bubble" else "Show Bubble"
      } else {
        if (isTh) "เปิด/ย่อ Hub" else "Toggle Hub"
      }
    val primaryActionPi = if (isHidden) restorePi else togglePi
    val scanLabel = if (isTh) "สแกนไร้บัง" else "Clean Scan"
    val killLabel = if (isTh) "ปิดถาวร" else "Kill"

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

  internal fun createNotificationChannel(context: Context, channelId: String) {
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

}
