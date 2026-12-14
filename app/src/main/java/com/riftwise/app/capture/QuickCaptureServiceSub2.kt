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



class QuickCaptureService : Service() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private var mediaProjection: MediaProjection? = null
  private var virtualDisplay: VirtualDisplay? = null
  private var imageReader: ImageReader? = null
  private var captureThread: HandlerThread? = null
  private var captureHandler: Handler? = null

  private var displayWidth = 1080
  private var displayHeight = 1920
  private var displayDensity = DisplayMetrics.DENSITY_HIGH

  private val captureRequested = AtomicBoolean(false)
  private var projectionCallback: MediaProjection.Callback? = null
  private var captureWatchdogJob: kotlinx.coroutines.Job? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    resolveDisplayMetrics()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_START_PROJECTION -> {
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData = extractParcelableIntent(intent, EXTRA_RESULT_DATA)
        if (resultCode != Activity.RESULT_OK || resultData == null) {
          stopSelf()
          return START_NOT_STICKY
        }
        promoteToForeground(
          title = "WR-AI Quick Capture พร้อมใช้งาน",
          body = "เปิดเกม Wild Rift แล้วกด 'แคป & สแกน' เพื่อส่งเข้า 1v5, Draft, Live Coach อัตโนมัติ",
        )
        startMediaProjection(resultCode, resultData)
      }
      ACTION_CAPTURE_ONCE -> {
        val delayMs = intent.getLongExtra(EXTRA_DELAY_MS, 450L)
        val container = AppContainer.getInstance(applicationContext)
        if (mediaProjection == null || virtualDisplay == null) {
          container.overlayHubCoordinator.restoreAfterCleanCapture(null)
          container.quickScanCoordinator.reportCaptureError(
            "กรุณาเปิด Quick Capture (อนุญาตจับภาพหน้าจอ) ก่อนทำการแคปเร็ว"
          )
          return START_NOT_STICKY
        }
        captureWatchdogJob?.cancel()
        serviceScope.launch {
          if (delayMs > 0L) delay(delayMs)
          val zeroOcclusion =
            runCatching {
              container.preferencesRepository.preferencesFlow.first().overlayZeroOcclusionScan
            }.getOrDefault(true)
          val overlayRunning = container.overlayHubCoordinator.state.value.isServiceRunning
          if (zeroOcclusion && overlayRunning) {
            container.overlayHubCoordinator.hideForCleanCapture()
            // Allow SurfaceFlinger compositor to flush overlay-free framebuffer before grabbing frame
            delay(220L)
          }
          attachSurfaceForSingleCapture()
          captureRequested.set(true)
          captureWatchdogJob =
            serviceScope.launch {
              delay(1800L)
              if (captureRequested.compareAndSet(true, false)) {
                detachSurfaceToIdle()
                if (zeroOcclusion && overlayRunning) {
                  container.overlayHubCoordinator.restoreAfterCleanCapture(null)
                }
                container.quickScanCoordinator.reportCaptureError(
                  "หน้าจอนิ่งอยู่ ลองขยับหน้าจอเกมเล็กน้อยแล้วกดแคปอีกครั้ง"
                )
              }
            }
        }
      }
      ACTION_STOP_PROJECTION -> {
        teardownProjection()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
          stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
          @Suppress("DEPRECATION")
          stopForeground(true)
        }
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID)
        stopSelf()
      }
    }
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    captureWatchdogJob?.cancel()
    AppContainer.getInstance(applicationContext).overlayHubCoordinator.restoreAfterCleanCapture(null)
    teardownProjection()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun startMediaProjection(resultCode: Int, data: Intent) {
    teardownProjection(updateCoordinator = false)

    val thread = HandlerThread("QuickCaptureThread").apply { start() }
    captureThread = thread
    captureHandler = Handler(thread.looper)

    val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    val projection =
      try {
        mgr.getMediaProjection(resultCode, data)
      } catch (e: Exception) {
        Log.e(TAG, "Failed to obtain MediaProjection", e)
        null
      }

    if (projection == null) {
      AppContainer.getInstance(applicationContext)
        .quickScanCoordinator
        .reportCaptureError("ไม่สามารถเริ่มจับภาพหน้าจอได้ กรุณาลองอนุญาตใหม่อีกครั้ง")
      stopSelf()
      return
    }

    val callback =
      object : MediaProjection.Callback() {
        override fun onStop() {
          Log.d(TAG, "MediaProjection stopped by system or user")
          Handler(Looper.getMainLooper()).post {
            teardownProjection()
            stopSelf()
          }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
          if (width > 0 && height > 0 && (width != displayWidth || height != displayHeight)) {
            displayWidth = width
            displayHeight = height
            recreateImageReaderAndResizeDisplay()
          }
        }
      }
    projectionCallback = callback
    projection.registerCallback(callback, captureHandler)
    mediaProjection = projection

    createImageReaderAndVirtualDisplay(projection)
    AppContainer.getInstance(applicationContext).quickScanCoordinator.setQuickCaptureActive(true)
  }

  private fun createImageReaderAndVirtualDisplay(projection: MediaProjection) {
    resolveDisplayMetrics()
    // Keep VirtualDisplay paused (surface = null) while idle so SurfaceFlinger does not
    // continuously copy 60-120fps game frames and drain battery between captures.
    virtualDisplay =
      projection.createVirtualDisplay(
        "RiftQuickCapture",
        displayWidth,
        displayHeight,
        displayDensity,
        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
        null,
        null,
        captureHandler,
      )
  }

  private fun attachSurfaceForSingleCapture() {
    val handler = captureHandler ?: return
    handler.post {
      val vd = virtualDisplay ?: return@post
      val oldReader = imageReader
      val reader = buildImageReader()
      imageReader = reader
      vd.surface = reader.surface
      oldReader?.close()
    }
  }

  private fun detachSurfaceToIdle() {
    val handler = captureHandler ?: return
    handler.post {
      virtualDisplay?.surface = null
      imageReader?.close()
      imageReader = null
    }
  }

  private fun buildImageReader(): ImageReader {
    val reader = ImageReader.newInstance(displayWidth, displayHeight, PixelFormat.RGBA_8888, 2)
    reader.setOnImageAvailableListener(
      { ir ->
        var image: Image? = null
        var capturedBitmap: Bitmap? = null
        try {
          image = ir.acquireLatestImage()
          if (image != null && captureRequested.compareAndSet(true, false)) {
            capturedBitmap = imageToBitmap(image)
          }
        } catch (e: Exception) {
          Log.e(TAG, "Error acquiring capture image", e)
        } finally {
          image?.close()
        }
        if (capturedBitmap != null) {
          // Immediately pause VirtualDisplay again after grabbing the single frame.
          virtualDisplay?.surface = null
          imageReader?.close()
          imageReader = null
          saveLatestCaptureToCache(capturedBitmap)
          dispatchCapturedBitmap(capturedBitmap)
        }
      },
      captureHandler,
    )
    return reader
  }

  private fun recreateImageReaderAndResizeDisplay() {
    val projection = mediaProjection ?: return
    val vd = virtualDisplay
    if (vd != null) {
      val oldReader = imageReader
      vd.resize(displayWidth, displayHeight, displayDensity)
      if (oldReader != null) {
        val reader = buildImageReader()
        imageReader = reader
        vd.surface = reader.surface
        oldReader.close()
      }
    } else {
      createImageReaderAndVirtualDisplay(projection)
    }
  }

  private fun dispatchCapturedBitmap(bitmap: Bitmap) {
    captureWatchdogJob?.cancel()
    captureWatchdogJob = null
    serviceScope.launch {
      val container = AppContainer.getInstance(applicationContext)
      val overlayRunning = container.overlayHubCoordinator.state.value.isServiceRunning
      val target = container.quickScanCoordinator.captureTarget.value

