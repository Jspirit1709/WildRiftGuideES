package com.riftwise.app.overlay

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.riftwise.app.capture.QuickCaptureService

object OverlayActionBridge {
  @Volatile private var onMediaPicked: ((Uri?) -> Unit)? = null
  @Volatile private var onDocumentPicked: ((Uri?) -> Unit)? = null
  @Volatile private var onProjectionResult: ((Int, Intent?) -> Unit)? = null
  @Volatile private var onOverlayPermissionResult: ((Boolean) -> Unit)? = null

  fun launchPickVisualMedia(context: Context, onResult: (Uri?) -> Unit) {
    onMediaPicked = onResult
    startAction(context, OverlayActionActivity.ACTION_PICK_MEDIA)
  }

  fun launchOpenDocument(
    context: Context,
    mimeTypes: Array<String>,
    onResult: (Uri?) -> Unit,
  ) {
    onDocumentPicked = onResult
    startAction(
      context,
      OverlayActionActivity.ACTION_OPEN_DOCUMENT,
      Intent().putExtra(OverlayActionActivity.EXTRA_MIME_TYPES, mimeTypes),
    )
  }

  fun launchMediaProjectionConsent(
    context: Context,
    onResult: (resultCode: Int, data: Intent?) -> Unit,
  ) {
    onProjectionResult = onResult
    startAction(context, OverlayActionActivity.ACTION_REQUEST_PROJECTION)
  }

  fun launchOverlayPermissionRequest(
    context: Context,
    onResult: (Boolean) -> Unit,
  ) {
    if (Settings.canDrawOverlays(context)) {
      onResult(true)
      return
    }
    onOverlayPermissionResult = onResult
    startAction(context, OverlayActionActivity.ACTION_REQUEST_OVERLAY_PERMISSION)
  }

  internal fun deliverMedia(uri: Uri?) {
    val cb = onMediaPicked
    onMediaPicked = null
    cb?.invoke(uri)
  }

  internal fun deliverDocument(uri: Uri?) {
    val cb = onDocumentPicked
    onDocumentPicked = null
    cb?.invoke(uri)
  }

  internal fun deliverProjection(resultCode: Int, data: Intent?) {
    val cb = onProjectionResult
    onProjectionResult = null
    if (cb != null) {
      cb(resultCode, data)
    } else if (resultCode == Activity.RESULT_OK && data != null) {
      // Fallback if launched directly without an active callback
    }
  }

  internal fun deliverOverlayPermission(granted: Boolean) {
    val cb = onOverlayPermissionResult
    onOverlayPermissionResult = null
    cb?.invoke(granted)
  }

  private fun startAction(context: Context, action: String, extras: Intent? = null) {
    val intent =
      Intent(context, OverlayActionActivity::class.java).apply {
        this.action = action
        if (extras != null) putExtras(extras)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
      }
    context.startActivity(intent)
  }
}

/**
 * Translucent Activity bridge allowing Floating Overlay-Hub (a Service WindowManager window) to
 * invoke ActivityResult-based Android system flows cleanly: Photo Picker, Storage Access Framework
 * JSON picker, MediaProjection consent + Android 13 notification permission, and Overlay Settings.
 */
class OverlayActionActivity : ComponentActivity() {
  private lateinit var pickMediaLauncher: ActivityResultLauncher<PickVisualMediaRequest>
  private lateinit var openDocLauncher: ActivityResultLauncher<Array<String>>
  private lateinit var projectionLauncher: ActivityResultLauncher<Intent>
  private lateinit var notifPermissionLauncher: ActivityResultLauncher<String>
  private lateinit var overlaySettingsLauncher: ActivityResultLauncher<Intent>

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    pickMediaLauncher =
      registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        OverlayActionBridge.deliverMedia(uri)
        finishCleanly()
      }

    openDocLauncher =
      registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        OverlayActionBridge.deliverDocument(uri)
        finishCleanly()
      }

    projectionLauncher =
      registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val data = res.data
        if (res.resultCode == Activity.RESULT_OK && data != null) {
          QuickCaptureService.startProjection(applicationContext, res.resultCode, data)
        }
        OverlayActionBridge.deliverProjection(res.resultCode, data)
        finishCleanly()
      }

    notifPermissionLauncher =
      registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        launchProjectionConsent()
      }

    overlaySettingsLauncher =
      registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        OverlayActionBridge.deliverOverlayPermission(Settings.canDrawOverlays(this))
        finishCleanly()
      }

    when (intent?.action) {
      ACTION_PICK_MEDIA -> {
        pickMediaLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      }
      ACTION_OPEN_DOCUMENT -> {
        val mimes =
          intent.getStringArrayExtra(EXTRA_MIME_TYPES)
            ?: arrayOf("application/json", "text/plain", "*/*")
        openDocLauncher.launch(mimes)
      }
      ACTION_REQUEST_PROJECTION -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
          notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
          launchProjectionConsent()
        }
      }
      ACTION_REQUEST_OVERLAY_PERMISSION -> {
        val settingsIntent =
          Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
          )
        overlaySettingsLauncher.launch(settingsIntent)
      }
      else -> finishCleanly()
    }
  }

  private fun launchProjectionConsent() {
    val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    val captureIntent =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        mgr.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
      } else {
        mgr.createScreenCaptureIntent()
      }
    projectionLauncher.launch(captureIntent)
  }

  private fun finishCleanly() {
    finish()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      @Suppress("DEPRECATION")
      overridePendingTransition(0, 0)
    }
  }

  companion object {
    const val ACTION_PICK_MEDIA = "com.riftwise.app.overlay.ACTION_PICK_MEDIA"
    const val ACTION_OPEN_DOCUMENT = "com.riftwise.app.overlay.ACTION_OPEN_DOCUMENT"
    const val ACTION_REQUEST_PROJECTION = "com.riftwise.app.overlay.ACTION_REQUEST_PROJECTION"
    const val ACTION_REQUEST_OVERLAY_PERMISSION = "com.riftwise.app.overlay.ACTION_REQUEST_OVERLAY_PERMISSION"
    const val EXTRA_MIME_TYPES = "extra_mime_types"
  }
}
