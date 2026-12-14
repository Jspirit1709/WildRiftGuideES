package com.riftwise.app.ui.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.capture.QuickScanCoordinator
import com.riftwise.app.capture.QuickScanUiState
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.TextPrimaryLight
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder



fun QuickScanBottomSheet(
  state: QuickScanUiState,
  language: AppLanguage,
  coordinator: QuickScanCoordinator,
  onNavigateToAnalyzer: () -> Unit,
  onNavigateToDraft: () -> Unit,
  onNavigateToCoach: () -> Unit,
  onAnalyzePostGame: (android.net.Uri?, android.graphics.Bitmap?) -> Unit = { _, _ -> },
  isOverlayHubRunning: Boolean = false,
  onLaunchOverlayBubble: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalRiftPalette.current

  val launchPhotoPicker =
    rememberSafePickVisualMediaLauncher(context) { uri ->
      coordinator.scanUriAsync(uri, openSheet = true)
    }

  val requestQuickCaptureStart =
    rememberSafeScreenCaptureStarter(
      context = context,
      onDeclined = {
        coordinator.reportCaptureError(
          if (language == AppLanguage.TH) {
            "ไม่ได้รับอนุญาตให้จับภาพหน้าจอ คุณยังสามารถใช้ปุ่ม 'เลือกรูปที่แคปไว้' หรือแชร์ภาพเข้าแอปได้"
          } else {
            "Screen capture permission declined. You can still pick or share a screenshot."
          }
        )
      },
    )

  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("quick_scan_sheet"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (language == AppLanguage.TH) "แคปเร็ว & สแกนแชมเปี้ยนอัตโนมัติ"
              else "Quick Capture & Auto Champion Scan",
            style = MaterialTheme.typography.titleLarge,
            color = HextechGoldBright,
          )
          Text(
            text =
              if (language == AppLanguage.TH) {
                "ตรวจจับฝั่งเรา/ฝั่งตรงข้าม ข้ามช่องที่ยังไม่เลือก และส่งเข้า 1v5, Draft, AI Coach ทันที"
              } else {
                "Detects allies & enemies, skips unpicked slots, and syncs to 1v5, Draft & AI Coach."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_scan_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      // Quick Capture Mode Card (MediaProjection + Notification/Quick Settings Tile)
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surfaceHigh,
        border =
          minimalSurfaceBorder(
            if (state.isQuickCaptureActive) AdvantageEmerald.copy(alpha = 0.7f)
            else ArcaneCyan.copy(alpha = 0.55f)
          ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CameraAlt,
              contentDescription = null,
              tint = if (state.isQuickCaptureActive) AdvantageEmerald else ArcaneCyan,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (state.isQuickCaptureActive) {
                    if (language == AppLanguage.TH) "โหมดแคปเร็วกำลังเปิดใช้งานอยู่"
                    else "Quick Capture Service Active"
                  } else {
                    if (language == AppLanguage.TH) "แคปหน้าจอแบบเร็ว (1-Tap Notification / Tile)"
                    else "Quick Screen Capture (Notification & QS Tile)"
                  },
                style = MaterialTheme.typography.titleSmall,
                color = if (state.isQuickCaptureActive) AdvantageEmerald else ArcaneCyan,
              )
              Text(
                text =
                  if (state.isQuickCaptureActive) {
                    if (language == AppLanguage.TH) {
                      "สลับเข้าเกม Wild Rift แล้วดึงแถบแจ้งเตือนกด 'แคป & สแกน' หรือกดปุ่มนับถอยหลัง 3 วิ"
                    } else {
                      "Switch to Wild Rift, pull notification shade & tap 'Capture & Scan', or use 3s timer."
                    }
                  } else {
                    if (language == AppLanguage.TH) {
                      "เปิดทิ้งไว้ข้างเกม เพื่อกดแคปจากแถบแจ้งเตือนหรือ Quick Settings ส่งเข้าแอปอัตโนมัติ"
                    } else {
                      "Keep active while in Wild Rift to capture from Notification/Quick Settings automatically."
                    }
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (!state.isQuickCaptureActive) {
            Button(
              onClick = { requestQuickCaptureStart() },
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("quick_scan_start_capture_button"),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ArcaneCyan,
                  contentColor = Color(0xFF031520),
                ),
            ) {
              Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (language == AppLanguage.TH) "เปิดโหมดแคปเร็วบนแถบแจ้งเตือน"
                  else "Enable Quick Screen Capture",
                fontWeight = FontWeight.Bold,
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  if (state.countdownSeconds != null) {
                    coordinator.cancelCountdown()
                  } else {
                    coordinator.startCountdownAndCapture(seconds = 3) {
                      QuickCaptureService.triggerCapture(context, delayMs = 0L)
                    }
                  }
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_countdown_button"),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = HextechGold,
                    contentColor = Color(0xFF140F02),
                  ),
              ) {
                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    state.countdownSeconds?.let { sec ->
                      if (language == AppLanguage.TH) "กำลังแคปใน ${sec}s... (แตะยกเลิก)"
                      else "Capturing in ${sec}s... (Cancel)"
                    }
                      ?: if (language == AppLanguage.TH) "แคป & สแกนใน 3 วิ"
                      else "Capture in 3s",
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              OutlinedButton(
                onClick = { QuickCaptureService.stopProjection(context) },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("quick_scan_stop_capture_button"),
                border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.7f)),
              ) {
                Icon(
                  Icons.Default.StopCircle,
                  contentDescription = "Stop capture",
                  tint = ThreatCrimson,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
          OutlinedButton(
            onClick = {
              onDismiss()
              onLaunchOverlayBubble()
            },
            border =
              minimalSurfaceBorder(
                if (isOverlayHubRunning) AdvantageEmerald.copy(alpha = 0.75f)
                else HextechGold.copy(alpha = 0.75f)
              ),
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("quick_scan_launch_bubble_button"),
          ) {
            Icon(
              Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = if (isOverlayHubRunning) AdvantageEmerald else HextechGoldBright,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (isOverlayHubRunning) {
                  if (language == AppLanguage.TH) "เปิด Bubble Overlay-Hub (ซ่อนตัวก่อนสแกนอัตโนมัติ)"
                  else "Open Bubble Overlay-Hub (Zero-Occlusion)"
                } else {
                  if (language == AppLanguage.TH) "ปล่อยปุ่ม Bubble Overlay-Hub ทับจอเกม"
                  else "Launch Floating Bubble Overlay-Hub"
                },
              color = if (isOverlayHubRunning) AdvantageEmerald else HextechGoldBright,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      // Zero-permission Photo Picker + Share tip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = { launchPhotoPicker() },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("quick_scan_pick_image_button"),
          border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.65f)),
        ) {
          Icon(
            Icons.Default.PhotoLibrary,
            contentDescription = null,
            tint = HextechGoldBright,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (language == AppLanguage.TH) "เลือกรูปสแกน"
              else "Pick Image",
            color = HextechGoldBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        OutlinedButton(
          onClick = {
            onDismiss()
            onAnalyzePostGame(state.sourceUri, coordinator.lastPostGameBitmap ?: state.previewBitmap)
          },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("quick_scan_post_game_button"),
          border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.7f)),
        ) {
          Icon(
            Icons.Default.Analytics,
            contentDescription = null,
            tint = AdvantageEmerald,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (language == AppLanguage.TH) "วิเคราะห์จบเกม"
              else "Post-Game",
            color = AdvantageEmerald,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

