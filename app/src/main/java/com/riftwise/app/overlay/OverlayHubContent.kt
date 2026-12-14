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


/**
 * Floating Bubble visual rendered inside the collapsed Bubble window. Shows live countdown badge
 * (`2 -> 1`) during zero-occlusion capture preparation, scanning spinner, or quick 3-pill menu on
 * long press.
 */
@Composable
fun OverlayBubbleBadgeContent(
  preferences: UserPreferences,
  quickScanState: QuickScanUiState,
  isQuickMenuOpen: Boolean,
  onExpandHub: () -> Unit,
  onQuickCleanScan: () -> Unit,
  onCloseOverlay: () -> Unit,
) {
  val palette = riftPaletteFor(preferences.darkThemePreset)
  val lang = preferences.language
  val countdown = quickScanState.countdownSeconds
  val isScanning = quickScanState.isScanning

  RiftCompanionTheme(preferences = preferences, inGameMiniMode = true) {
    if (!isQuickMenuOpen) {
      Surface(
        shape = CircleShape,
        color = palette.surface.copy(alpha = 0.96f),
        border =
          when {
            countdown != null -> BorderStroke(1.8.dp, WarningAmber)
            quickScanState.isQuickCaptureActive -> BorderStroke(1.6.dp, AdvantageEmerald)
            else -> BorderStroke(1.3.dp, palette.primary.copy(alpha = 0.68f))
          },
        shadowElevation = 8.dp,
        modifier = Modifier.size(54.dp).testTag("overlay_floating_bubble"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          when {
            countdown != null -> {
              Text(
                text = "$countdown",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = WarningAmber,
              )
            }
            isScanning -> {
              CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = palette.primaryBright,
              )
            }
            else -> {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = if (lang == AppLanguage.TH) "เปิดการ์ด Bubble" else "Open Bubble Card",
                  tint = palette.primaryBright,
                  modifier = Modifier.size(21.dp),
                )
                Text(
                  text = "WR",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = palette.textPrimary,
                )
              }
            }
          }
          if (quickScanState.isQuickCaptureActive && countdown == null) {
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(5.dp)
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(AdvantageEmerald)
                  .border(1.dp, Color.Black, CircleShape)
            )
          }
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.surface.copy(alpha = 0.96f),
        border = minimalSurfaceBorder(palette.outline),
        shadowElevation = 8.dp,
        modifier = Modifier.testTag("overlay_bubble_quick_menu"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = onExpandHub,
            modifier = Modifier.size(40.dp).testTag("overlay_quick_menu_expand"),
          ) {
            Icon(
              Icons.Default.AutoAwesome,
              contentDescription = if (lang == AppLanguage.TH) "เปิดการ์ด" else "Open Card",
              tint = palette.primaryBright,
            )
          }
          IconButton(
            onClick = onQuickCleanScan,
            modifier = Modifier.size(40.dp).testTag("overlay_quick_menu_scan"),
          ) {
            Icon(
              Icons.Default.CameraAlt,
              contentDescription = if (lang == AppLanguage.TH) "นับถอยหลังสแกน" else "Countdown Scan",
              tint = AdvantageEmerald,
            )
          }
          IconButton(
            onClick = onCloseOverlay,
            modifier = Modifier.size(40.dp).testTag("overlay_quick_menu_close"),
          ) {
            Icon(
              Icons.Default.Close,
              contentDescription = if (lang == AppLanguage.TH) "ปิด Bubble" else "Close Bubble",
              tint = ThreatCrimson,
            )
          }
        }
      }
    }
  }
}

/**
 * Redesigned Curated 3-Tab Corner-Docked Bubble Card (Scan, AI Coach, Counter & Build). Uses
 * inline tuning/selectors instead of heavy full-app screens or nested modal windows.
 */
