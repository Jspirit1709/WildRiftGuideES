package com.riftwise.app.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.capture.QuickScanCoordinator
import com.riftwise.app.capture.QuickScanUiState
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.LaneDifficulty
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.ItemIconSlot
import com.riftwise.app.ui.components.RuneIconSlot
import com.riftwise.app.ui.components.SpellIconSlot
import com.riftwise.app.ui.components.rememberSafePickVisualMediaLauncher
import com.riftwise.app.ui.components.rememberSafeScreenCaptureStarter
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.AnalyzerUiState
import com.riftwise.app.ui.viewmodel.CoachUiState
import com.riftwise.app.ui.viewmodel.GeminiUiState
import com.riftwise.app.ui.viewmodel.LiveCoachUiState



@Composable
fun OverlayScanCard(
  state: QuickScanUiState,
  preferences: UserPreferences,
  coordinator: QuickScanCoordinator,
  onStartCountdownScan: () -> Unit,
  onInstantCleanScan: () -> Unit,
  onStartLiveCountdownScan: () -> Unit,
  onNavigateTab: (OverlayHubTab) -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalRiftPalette.current
  val lang = preferences.language
  val countdownSec = preferences.overlayCountdownSeconds.coerceAtLeast(1)

  val launchPhotoPicker =
    rememberSafePickVisualMediaLauncher(context) { uri ->
      coordinator.scanUriAsync(uri, openSheet = false)
    }

  val requestCaptureStart =
    rememberSafeScreenCaptureStarter(
      context = context,
      onDeclined = {
        coordinator.reportCaptureError(
          if (lang == AppLanguage.TH) "ไม่ได้รับอนุญาตจับภาพหน้าจอ ลองใช้ปุ่มเลือกรูปแทนได้"
          else "Capture permission denied. Pick an image instead."
        )
      },
    )

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp).testTag("overlay_scan_card"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Primary Action Row (Countdown Zero-Occlusion Scan vs Permission Request)
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = palette.surface,
      border =
        minimalSurfaceBorder(
          when {
            state.countdownSeconds != null -> WarningAmber
            state.isQuickCaptureActive -> AdvantageEmerald
            else -> palette.primary
          },
        ),
      modifier = Modifier.fillMaxWidth().testTag("overlay_zero_occlusion_banner"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.VisibilityOff,
              contentDescription = null,
              tint = if (preferences.overlayZeroOcclusionScan) AdvantageEmerald else WarningAmber,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text =
                when {
                  state.countdownSeconds != null && lang == AppLanguage.TH ->
                    "กำลังนับถอยหลัง ${state.countdownSeconds} วิ • ซ่อนหน้าต่างอัตโนมัติ"
                  state.countdownSeconds != null ->
                    "Countdown ${state.countdownSeconds}s • Hiding overlays"
                  lang == AppLanguage.TH ->
                    "ซ่อน Bubble+แผงก่อนแคป (${preferences.overlayCountdownSeconds} วิ)"
                  else ->
                    "Zero-Occlusion Countdown (${preferences.overlayCountdownSeconds}s)"
                },
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (state.countdownSeconds != null) WarningAmber else palette.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color =
              if (state.isQuickCaptureActive) AdvantageEmerald.copy(alpha = 0.14f)
              else palette.surfaceHigh,
            border =
              minimalSurfaceBorder(
                if (state.isQuickCaptureActive) AdvantageEmerald else null,
              ),
          ) {
            Text(
              text =
                if (state.isQuickCaptureActive) {
                  if (lang == AppLanguage.TH) "พร้อมแคป" else "Ready"
                } else {
                  if (lang == AppLanguage.TH) "รอสิทธิ์" else "Idle"
                },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (state.isQuickCaptureActive) AdvantageEmerald else palette.textMuted,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
        }

        if (!state.isQuickCaptureActive) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { requestCaptureStart() },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = palette.primary,
                  contentColor = palette.onPrimary,
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("overlay_scan_enable_projection"),
            ) {
              Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (lang == AppLanguage.TH) "เปิดจับภาพหน้าจอ" else "Enable Capture",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = { launchPhotoPicker() },
              border = minimalSurfaceBorder(HextechGold),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = palette.surfaceHigh,
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("overlay_scan_pick_image"),
            ) {
              Icon(
                Icons.Default.PhotoLibrary,
                contentDescription = if (lang == AppLanguage.TH) "เลือกรูป" else "Pick image",
                tint = HextechGoldBright,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (lang == AppLanguage.TH) "รูป" else "Image",
                style = MaterialTheme.typography.labelMedium,
                color = HextechGoldBright,
              )
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = {
                if (state.countdownSeconds != null) {
                  coordinator.cancelCountdown()
                } else {
                  onStartCountdownScan()
                }
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor =
                    if (state.countdownSeconds != null) WarningAmber else AdvantageEmerald,
                  contentColor = Color(0xFF03170D),
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("overlay_scan_countdown_button"),
            ) {
              Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text =
                  if (state.countdownSeconds != null) {
                    if (lang == AppLanguage.TH) "ยกเลิก (${state.countdownSeconds})" else "Cancel (${state.countdownSeconds})"
                  } else {
                    if (lang == AppLanguage.TH) "สแกน $countdownSec วิ (ซ่อน)" else "Scan ${countdownSec}s"
                  },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              onClick = onInstantCleanScan,
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(AdvantageEmerald),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_now_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.CameraAlt,
                  contentDescription = if (lang == AppLanguage.TH) "แคปทันที" else "Instant capture",
                  tint = AdvantageEmerald,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
            Surface(
              onClick = onStartLiveCountdownScan,
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(palette.secondary),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_live_coach_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = if (lang == AppLanguage.TH) "สแกนสดเข้า Live Coach" else "Live Coach Scan",
                  tint = palette.secondary,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
            Surface(
              onClick = { launchPhotoPicker() },
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(HextechGold),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_pick_image"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.PhotoLibrary,
                  contentDescription = if (lang == AppLanguage.TH) "เลือกรูป" else "Pick image",
                  tint = HextechGoldBright,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
            Surface(
              onClick = { QuickCaptureService.stopProjection(context) },
              shape = RoundedCornerShape(10.dp),
              color = ThreatCrimson.copy(alpha = 0.14f),
              border = minimalSurfaceBorder(ThreatCrimson),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_stop_projection"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.StopCircle,
                  contentDescription = if (lang == AppLanguage.TH) "ปิดจับภาพ" else "Stop capture",
                  tint = ThreatCrimson,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
          }
        }
      }
    }

