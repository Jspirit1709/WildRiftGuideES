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

/**
 * `true` when composables are hosted inside the floating WindowManager Overlay-Hub Service rather
 * than an Activity window. Prevents spawning OS Dialog windows (`ModalBottomSheet`/`AlertDialog`
 * causing `BadTokenException`) and skips `rememberLauncherForActivityResult` in favor of
 * [OverlayActionBridge].
 */
val LocalOverlayContainerMode = staticCompositionLocalOf { false }

internal class OverlaySheetEntry(
  val id: String,
  val isDialog: Boolean,
  onDismissRequest: () -> Unit,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier,
  content: @Composable () -> Unit,
) {
  var onDismissRequest by mutableStateOf(onDismissRequest)
  var containerColor by mutableStateOf(containerColor)
  var contentColor by mutableStateOf(contentColor)
  var modifier by mutableStateOf(modifier)
  var content by mutableStateOf(content)
}

class OverlayModalHostController {
  internal val entries = mutableStateListOf<OverlaySheetEntry>()

  internal fun attachOrGet(
    id: String,
    isDialog: Boolean,
    onDismissRequest: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier,
    content: @Composable () -> Unit,
  ): OverlaySheetEntry {
    val existing = entries.firstOrNull { it.id == id }
    if (existing != null) return existing
    val created =
      OverlaySheetEntry(
        id = id,
        isDialog = isDialog,
        onDismissRequest = onDismissRequest,
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier,
        content = content,
      )
    entries.add(created)
    return created
  }

  fun remove(id: String) {
    entries.removeAll { it.id == id }
  }

  fun dismissTop(): Boolean {
    val top = entries.lastOrNull() ?: return false
    top.onDismissRequest()
    return true
  }
}

val LocalOverlayModalHost = staticCompositionLocalOf<OverlayModalHostController?> { null }

@Composable
fun OverlayModalHostContainer(
  controller: OverlayModalHostController,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(
    LocalOverlayContainerMode provides true,
    LocalOverlayModalHost provides controller,
  ) {
    Box(modifier = modifier) {
      content()

      controller.entries.forEach { entry ->
        BackHandler(enabled = true, onBack = { entry.onDismissRequest() })
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Black.copy(alpha = 0.68f))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { entry.onDismissRequest() },
              ),
          contentAlignment = if (entry.isDialog) Alignment.Center else Alignment.BottomCenter,
        ) {
          val palette = LocalRiftPalette.current
          if (entry.isDialog) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = entry.containerColor,
              contentColor = entry.contentColor,
              border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.7f)),
              tonalElevation = 0.dp,
              shadowElevation = 12.dp,
              modifier =
                Modifier.padding(16.dp)
                  .fillMaxWidth()
                  .widthIn(max = 360.dp)
                  .pointerInput(Unit) { detectTapGestures {} }
                  .then(entry.modifier),
            ) {
              entry.content()
            }
          } else {
            Surface(
              shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
              color = entry.containerColor,
              contentColor = entry.contentColor,
              border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.55f)),
              tonalElevation = 0.dp,
              shadowElevation = 12.dp,
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(min = 120.dp)
                  .padding(top = 18.dp)
                  .pointerInput(Unit) { detectTapGestures {} }
                  .then(entry.modifier),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                entry.content()
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveModalSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  contentColor: Color = MaterialTheme.colorScheme.onSurface,
  content: @Composable ColumnScope.() -> Unit,
) {
  val inOverlay = LocalOverlayContainerMode.current
  val host = LocalOverlayModalHost.current
  if (inOverlay && host != null) {
    val entryId = remember { java.util.UUID.randomUUID().toString() }
    val latestContent: @Composable () -> Unit = {
      Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
    DisposableEffect(entryId, host) {
      host.attachOrGet(
        id = entryId,
        isDialog = false,
        onDismissRequest = onDismissRequest,
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier,
        content = latestContent,
      )
      onDispose { host.remove(entryId) }
    }
    SideEffect {
      host.entries.firstOrNull { it.id == entryId }?.let { entry ->
        entry.onDismissRequest = onDismissRequest
        entry.containerColor = containerColor
        entry.contentColor = contentColor
        entry.modifier = modifier
        entry.content = latestContent
      }
    }
  } else {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = onDismissRequest,
      sheetState = sheetState,
      containerColor = containerColor,
      contentColor = contentColor,
      modifier = modifier,
      content = content,
    )
  }
}

@Composable
fun AdaptiveAlertDialog(
  onDismissRequest: () -> Unit,
  confirmButton: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  dismissButton: (@Composable () -> Unit)? = null,
  title: (@Composable () -> Unit)? = null,
  text: (@Composable () -> Unit)? = null,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
  textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
  val inOverlay = LocalOverlayContainerMode.current
  val host = LocalOverlayModalHost.current
  if (inOverlay && host != null) {
    val entryId = remember { java.util.UUID.randomUUID().toString() }
    val latestContent: @Composable () -> Unit = {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (title != null) {
          androidx.compose.material3.ProvideTextStyle(
            value = MaterialTheme.typography.titleMedium.copy(color = titleContentColor)
          ) {
            title()
          }
        }
        if (text != null) {
          androidx.compose.material3.ProvideTextStyle(
            value = MaterialTheme.typography.bodyMedium.copy(color = textContentColor)
          ) {
            text()
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          dismissButton?.invoke()
          confirmButton()
        }
      }
    }
    DisposableEffect(entryId, host) {
      host.attachOrGet(
        id = entryId,
        isDialog = true,
        onDismissRequest = onDismissRequest,
        containerColor = containerColor,
        contentColor = textContentColor,
        modifier = modifier,
        content = latestContent,
      )
      onDispose { host.remove(entryId) }
    }
    SideEffect {
      host.entries.firstOrNull { it.id == entryId }?.let { entry ->
        entry.onDismissRequest = onDismissRequest
        entry.containerColor = containerColor
        entry.contentColor = textContentColor
        entry.modifier = modifier
        entry.content = latestContent
      }
    }
  } else {
    AlertDialog(
      onDismissRequest = onDismissRequest,
      confirmButton = confirmButton,
      modifier = modifier,
      dismissButton = dismissButton,
      title = title,
      text = text,
      containerColor = containerColor,
      titleContentColor = titleContentColor,
      textContentColor = textContentColor,
    )
  }
}

/**
 * ActivityResult-safe Photo Picker launcher that works inside both Activity (`MainActivity`) and
 * Service (`OverlayHubService`) Compose trees.
 */
@Composable
fun rememberSafePickVisualMediaLauncher(
  context: Context,
  onUriPicked: (Uri) -> Unit,
): () -> Unit {
  val registryOwner = LocalActivityResultRegistryOwner.current
  val inOverlay = LocalOverlayContainerMode.current
  return if (!inOverlay && registryOwner != null) {
    val launcher =
      rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUriPicked(uri)
      }
    val launchPicker: () -> Unit = {
      launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    launchPicker
  } else {
    val launchBridgePicker: () -> Unit = {
      OverlayActionBridge.launchPickVisualMedia(context) { uri ->
        if (uri != null) onUriPicked(uri)
      }
    }
    launchBridgePicker
  }
}

/**
 * ActivityResult-safe SAF OpenDocument launcher working inside both Activity and Overlay Service.
 */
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

private fun launchCaptureConsent(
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
