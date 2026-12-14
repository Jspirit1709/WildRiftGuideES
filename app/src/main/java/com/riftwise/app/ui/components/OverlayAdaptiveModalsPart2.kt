package com.riftwise.app.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.overlay.OverlayActionBridge
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.minimalSurfaceBorder


@Composable
fun rememberSafeOpenDocumentLauncher(
  context: Context,
  onUriPicked: (Uri) -> Unit,
): (Array<String>) -> Unit {
  val registryOwner = LocalActivityResultRegistryOwner.current
  val inOverlay = LocalOverlayContainerMode.current
  return if (!inOverlay && registryOwner != null) {
    val launcher =
      rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onUriPicked(uri)
      }
    val launchDocPicker: (Array<String>) -> Unit = { mimeTypes -> launcher.launch(mimeTypes) }
    launchDocPicker
  } else {
    val launchBridgeDocPicker: (Array<String>) -> Unit = { mimeTypes ->
      OverlayActionBridge.launchOpenDocument(context, mimeTypes) { uri ->
        if (uri != null) onUriPicked(uri)
      }
    }
    launchBridgeDocPicker
  }
}

/**
 * ActivityResult-safe MediaProjection + Android 13 notification permission flow working inside both
 * Activity and Overlay Service.
 */
@Composable
fun rememberSafeScreenCaptureStarter(
  context: Context,
  onDeclined: () -> Unit,
  onStarted: () -> Unit = {},
): () -> Unit {
  val registryOwner = LocalActivityResultRegistryOwner.current
  val inOverlay = LocalOverlayContainerMode.current
  return if (!inOverlay && registryOwner != null) {
    val projectionLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
          QuickCaptureService.startProjection(context, result.resultCode, data)
          onStarted()
        } else {
          onDeclined()
        }
      }
    val notificationLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        launchCaptureConsent(context) { intent -> projectionLauncher.launch(intent) }
      }
    val startCapture: () -> Unit = {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
      ) {
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      } else {
        launchCaptureConsent(context) { intent -> projectionLauncher.launch(intent) }
      }
    }
    startCapture
  } else {
    val startBridgeCapture: () -> Unit = {
      OverlayActionBridge.launchMediaProjectionConsent(context) { resultCode, data ->
        if (resultCode == Activity.RESULT_OK && data != null) {
          onStarted()
        } else {
          onDeclined()
        }
      }
    }
    startBridgeCapture
  }
}

internal fun launchCaptureConsent(
  context: Context,
  onLaunch: (Intent) -> Unit,
) {
  val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
  val intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      mgr.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
    } else {
      mgr.createScreenCaptureIntent()
    }
  onLaunch(intent)
}
