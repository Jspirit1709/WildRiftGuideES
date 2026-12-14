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
internal fun OverlayQuickTuningDrawer(
  preferences: UserPreferences,
  ratioLabel: String,
  onSelectCorner: (OverlayCornerAnchor) -> Unit,
  onSelectSize: (OverlaySizePreset) -> Unit,
  onCycleRatio: () -> Unit,
  onChangeOpacity: (Float) -> Unit,
  onToggleZeroOcclusion: (Boolean) -> Unit,
  onChangeCountdown: (Int) -> Unit,
  onOpenTutorial: () -> Unit,
  onOpenFullApp: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val lang = preferences.language

  Surface(
    color = palette.surface,
    border = minimalSurfaceBorder(palette.outline),
    tonalElevation = 0.dp,
    modifier = Modifier.fillMaxWidth().testTag("overlay_tuning_drawer"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (lang == AppLanguage.TH) "มุมวางการ์ด & ขนาด ($ratioLabel)"
            else "Corner Anchor & Size ($ratioLabel)",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = palette.primaryBright,
        )
        Surface(
          onClick = onCycleRatio,
          shape = RoundedCornerShape(8.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(palette.outline),
          modifier = Modifier.testTag("overlay_tune_ratio_button"),
        ) {
          Text(
            text = preferences.overlayRatioPreset.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OverlayCornerAnchor.entries.forEach { corner ->
          FilterChip(
            selected = preferences.overlayCornerAnchor == corner,
            onClick = { onSelectCorner(corner) },
            label = {
              Text(corner.shortLabel(lang), style = MaterialTheme.typography.labelSmall)
            },
            modifier = Modifier.testTag("overlay_tune_corner_${corner.id}"),
          )
        }
        OverlaySizePreset.entries.forEach { size ->
          FilterChip(
            selected = preferences.overlaySizePreset == size,
            onClick = { onSelectSize(size) },
            label = { Text(size.shortLabel, style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.testTag("overlay_tune_size_${size.id}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text =
            if (lang == AppLanguage.TH) "ทึบ ${(preferences.overlayWindowOpacity * 100).roundToInt()}%"
            else "Opacity ${(preferences.overlayWindowOpacity * 100).roundToInt()}%",
          style = MaterialTheme.typography.labelSmall,
          color = palette.textSecondary,
        )
        Slider(
          value = preferences.overlayWindowOpacity,
          onValueChange = onChangeOpacity,
          valueRange = 0.65f..1.0f,
          modifier = Modifier.weight(1f).testTag("overlay_tune_opacity_slider"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = if (lang == AppLanguage.TH) "ซ่อนตัวก่อนสแกน" else "Auto-hide scan",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
          )
          Switch(
            checked = preferences.overlayZeroOcclusionScan,
            onCheckedChange = onToggleZeroOcclusion,
            modifier = Modifier.testTag("overlay_tune_zero_occlusion_switch"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf(0, 2).forEach { sec ->
            FilterChip(
              selected = preferences.overlayCountdownSeconds == sec,
              onClick = { onChangeCountdown(sec) },
              label = {
                Text(
                  text =
                    if (sec == 0) (if (lang == AppLanguage.TH) "ทันที" else "0s")
                    else "${sec}s",
                  style = MaterialTheme.typography.labelSmall,
                )
              },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpenTutorial,
          border = minimalSurfaceBorder(palette.secondary),
          colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = palette.surfaceHigh,
          ),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier.weight(1f).testTag("overlay_tune_tutorial_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = null,
            tint = palette.secondary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (lang == AppLanguage.TH) "คู่มือ" else "Guide",
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondary,
          )
        }
        OutlinedButton(
          onClick = onOpenFullApp,
          border = minimalSurfaceBorder(palette.primary),
          colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = palette.surfaceHigh,
          ),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier.weight(1f).testTag("overlay_tune_full_app_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = palette.primaryBright,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (lang == AppLanguage.TH) "แอพเต็ม" else "Full App",
            style = MaterialTheme.typography.labelSmall,
            color = palette.primaryBright,
          )
        }
      }
    }
  }
}

@Composable
internal fun OverlayCuratedBottomBar(
  activeTab: OverlayHubTab,
  language: AppLanguage,
  isCaptureActive: Boolean,
  onSelectTab: (OverlayHubTab) -> Unit,
) {
  val palette = LocalRiftPalette.current
  val items: List<Triple<OverlayHubTab, ImageVector, String>> =
    listOf(
      Triple(
        OverlayHubTab.SCAN,
        Icons.Default.CameraAlt,
        if (language == AppLanguage.TH) "สแกน" else "Scan",
      ),
      Triple(
        OverlayHubTab.COACH,
        Icons.Default.AutoAwesome,
        if (language == AppLanguage.TH) "AI โค้ช" else "AI Coach",
      ),
      Triple(
        OverlayHubTab.COUNTER_BUILD,
        Icons.Default.Security,
        if (language == AppLanguage.TH) "แก้ทาง/ของ" else "Counter",
      ),
    )

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(palette.surface.copy(alpha = 0.96f))
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("overlay_hub_bottom_bar"),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items.forEach { (tab, icon, label) ->
      val selected = tab == activeTab
      val accent =
        when {
          tab == OverlayHubTab.SCAN && isCaptureActive -> AdvantageEmerald
          selected -> palette.primaryBright
          else -> palette.textSecondary
        }
      Surface(
        onClick = { onSelectTab(tab) },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.primaryContainer else Color.Transparent,
        border = if (selected) minimalSurfaceBorder(palette.primary) else null,
        modifier = Modifier.weight(1f).testTag("overlay_tab_${tab.name}"),
      ) {
        Row(
          modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
