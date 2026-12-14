package com.riftwise.app.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riftwise.app.capture.CaptureTarget
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.capture.QuickScanUiState
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.OverlayCornerAnchor
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.model.OverlaySizePreset
import com.riftwise.app.data.model.OverlayWindowRatioPreset
import com.riftwise.app.ui.components.MiniWindowTutorialOverlay
import com.riftwise.app.ui.components.OverlayModalHostContainer
import com.riftwise.app.ui.components.OverlayModalHostController
import com.riftwise.app.ui.components.ProvideSafeTextToolbar
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.RiftCompanionTheme
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.theme.riftPaletteFor
import com.riftwise.app.ui.viewmodel.AnalyzerViewModel
import com.riftwise.app.ui.viewmodel.CoachViewModel
import com.riftwise.app.ui.viewmodel.DraftViewModel
import com.riftwise.app.ui.viewmodel.HomeAndPatchViewModel
import kotlin.math.roundToInt


@Composable
internal fun OverlayCompactHeaderBar(
  preferences: UserPreferences,
  isQuickCaptureActive: Boolean,
  isTuningOpen: Boolean,
  activeChampLabel: String?,
  activeLane: Lane,
  onDragBy: (Float, Float) -> Unit,
  onDragEnd: () -> Unit,
  onCycleCorner: () -> Unit,
  onToggleTuning: () -> Unit,
  onQuickScanTap: () -> Unit,
  onMinimizeToBubble: () -> Unit,
  onCloseService: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val lang = preferences.language

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(palette.surface.copy(alpha = 0.96f))
        .padding(horizontal = 10.dp, vertical = 7.dp)
        .testTag("overlay_hub_header"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier =
        Modifier.weight(1f)
          .pointerInput(Unit) {
            detectDragGestures(
              onDragEnd = onDragEnd,
              onDragCancel = onDragEnd,
            ) { change, dragAmount ->
              change.consume()
              onDragBy(dragAmount.x, dragAmount.y)
            }
          }
          .padding(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Default.DragIndicator,
        contentDescription = if (lang == AppLanguage.TH) "ลากการ์ด" else "Drag card",
        tint = palette.textMuted,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = "WR",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = palette.primaryBright,
        maxLines = 1,
      )
      if (!activeChampLabel.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(palette.outline),
        ) {
          Text(
            text =
              "$activeChampLabel•${if (lang == AppLanguage.TH) activeLane.labelTh else activeLane.labelEn}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Surface(
        onClick = onCycleCorner,
        shape = RoundedCornerShape(8.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.primary),
        modifier = Modifier.height(28.dp).testTag("overlay_header_corner_button"),
      ) {
        Box(modifier = Modifier.padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
          Text(
            text = preferences.overlayCornerAnchor.shortLabel(lang),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.primaryBright,
            maxLines = 1,
          )
        }
      }

      Surface(
        onClick = onToggleTuning,
        shape = CircleShape,
        color = if (isTuningOpen) palette.secondary.copy(alpha = 0.2f) else palette.surfaceHigh,
        border = minimalSurfaceBorder(if (isTuningOpen) palette.secondary else null),
        modifier = Modifier.size(28.dp).testTag("overlay_header_tuning_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.Settings,
            contentDescription = if (lang == AppLanguage.TH) "ปรับมุม/ขนาด" else "Card settings",
            tint = if (isTuningOpen) palette.secondary else palette.textSecondary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Surface(
        onClick = onQuickScanTap,
        shape = CircleShape,
        color =
          if (isQuickCaptureActive) AdvantageEmerald.copy(alpha = 0.18f)
          else palette.surfaceHigh,
        border = minimalSurfaceBorder(if (isQuickCaptureActive) AdvantageEmerald else null),
        modifier = Modifier.size(28.dp).testTag("overlay_header_scan_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.CameraAlt,
            contentDescription = if (lang == AppLanguage.TH) "สแกนไร้การบัง" else "Clean scan",
            tint = if (isQuickCaptureActive) AdvantageEmerald else palette.secondary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Surface(
        onClick = onMinimizeToBubble,
        shape = CircleShape,
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(),
        modifier = Modifier.size(28.dp).testTag("overlay_header_minimize_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.CloseFullscreen,
            contentDescription = if (lang == AppLanguage.TH) "ย่อเป็น Bubble" else "Minimize to bubble",
            tint = palette.textPrimary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Surface(
        onClick = onCloseService,
        shape = CircleShape,
        color = ThreatCrimson.copy(alpha = 0.14f),
        border = minimalSurfaceBorder(ThreatCrimson),
        modifier = Modifier.size(28.dp).testTag("overlay_header_close_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.Close,
            contentDescription = if (lang == AppLanguage.TH) "ปิด Bubble" else "Close Bubble",
            tint = ThreatCrimson,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
