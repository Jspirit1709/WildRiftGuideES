package com.riftwise.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.ai.LiveScreenPhase
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.LiveCoachUiState



fun CoachLivePanel(
  liveState: LiveCoachUiState,
  speechState: CoachSpeechState,
  isQuickCaptureActive: Boolean,
  language: AppLanguage,
  isCompactHeight: Boolean,
  onStartCountdownCapture: (() -> Unit) -> Unit,
  onCancelCountdown: () -> Unit,
  onPickLiveUri: (Uri) -> Unit,
  onToggleAutoSpeak: () -> Unit,
  onSpeakBriefing: () -> Unit,
  onCapturePermissionDeclined: (String) -> Unit,
  onOpenAnalyzer: () -> Unit,
  onOpenDraft: () -> Unit,
  onOpenChampionDetail: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val palette = LocalRiftPalette.current
  val prefs = LocalUserPrefs.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val btnIconSize = if (compactIcons) 15.dp else 20.dp
  val chipAvatarSize = if (compactIcons) 18.dp else 24.dp
  val pickAvatarSize = if (compactIcons) 28.dp else 36.dp

  val launchLivePhotoPicker =
    com.riftwise.app.ui.components.rememberSafePickVisualMediaLauncher(context) { uri ->
      onPickLiveUri(uri)
    }

  val startProjectionConsent =
    com.riftwise.app.ui.components.rememberSafeScreenCaptureStarter(
      context = context,
      onDeclined = {
        onCapturePermissionDeclined(
          if (language == AppLanguage.TH) {
            "ไม่ได้รับอนุญาตจับภาพหน้าจอ สามารถใช้ปุ่ม 'เลือกรูป' แทนได้ทันที"
          } else {
            "Screen capture permission declined. You can pick a screenshot instead."
          }
        )
      },
    )

  fun onLiveCaptureClick() {
    if (!isQuickCaptureActive) {
      startProjectionConsent()
    } else if (liveState.countdownSeconds != null) {
      onCancelCountdown()
    } else {
      onStartCountdownCapture { QuickCaptureService.triggerCapture(context, delayMs = 0L) }
    }
  }

  val isSpeakingLive = speechState.isSpeaking && speechState.activeMessageId == "live_briefing"

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("coach_live_list"),
    contentPadding = PaddingValues(if (isCompactHeight) 10.dp else 16.dp),
    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 9.dp else 14.dp),
  ) {
    // Manual Live Trigger Controls (quota-friendly)
    item(key = "live_controls") {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = { onLiveCaptureClick() },
            enabled = !liveState.isAnalyzing,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("coach_live_capture_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isQuickCaptureActive) AdvantageEmerald else palette.secondary,
                contentColor = palette.onSecondary,
              ),
          ) {
            Icon(
              imageVector =
                if (liveState.countdownSeconds != null) Icons.Default.Timer
                else if (isQuickCaptureActive) Icons.Default.Visibility
                else Icons.Default.CameraAlt,
              contentDescription = null,
              modifier = Modifier.size(btnIconSize),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                liveState.countdownSeconds?.let { sec ->
                  if (language == AppLanguage.TH) "แคปใน ${sec}s (แตะยกเลิก)"
                  else "Capturing ${sec}s (Cancel)"
                }
                  ?: if (isQuickCaptureActive) {
                    if (language == AppLanguage.TH) "แคปวิเคราะห์สด (3s)" else "Live Scan (3s)"
                  } else {
                    if (language == AppLanguage.TH) "เปิดดูหน้าจอสด" else "Enable Live Screen"
                  },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          OutlinedButton(
            onClick = { launchLivePhotoPicker() },
            enabled = !liveState.isAnalyzing,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("coach_live_pick_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.75f)),
          ) {
            Icon(
              Icons.Default.PhotoLibrary,
              contentDescription = if (language == AppLanguage.TH) "เลือกรูป" else "Pick Image",
              tint = palette.primaryBright,
              modifier = Modifier.size(btnIconSize),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (language == AppLanguage.TH) "รูปภาพ" else "Image",
              style = MaterialTheme.typography.labelMedium,
              color = palette.primaryBright,
              maxLines = 1,
            )
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color =
              if (liveState.autoSpeakLive) AdvantageEmerald.copy(alpha = 0.18f)
              else palette.surfaceHigh,
            border =
              minimalSurfaceBorder(
                if (liveState.autoSpeakLive) AdvantageEmerald else palette.outline
              ),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleAutoSpeak)
                .testTag("coach_live_autospeak_toggle"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription =
                  if (language == AppLanguage.TH) "อ่านผล Live อัตโนมัติ" else "Auto-speak live advice",
                tint =
                  if (liveState.autoSpeakLive) AdvantageEmerald
                  else palette.textSecondary,
                modifier = Modifier.size(btnIconSize),
              )
              Text(
                text = if (language == AppLanguage.TH) "พูดสด" else "Voice",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (liveState.autoSpeakLive) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (liveState.autoSpeakLive) AdvantageEmerald
                  else palette.textSecondary,
              )
            }
          }
        }
      }
    }

    // Thumbnail + Loading overlay
    if (liveState.isAnalyzing) {
      item(key = "live_analyzing") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            liveState.previewBitmap?.let { bmp ->
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Live screen frame",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(110.dp),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(
                color = palette.secondary,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
              )
              Text(
                text =
                  if (language == AppLanguage.TH) {
                    "Live Coach กำลังตรวจจับหน้าจอและวิเคราะห์คำแนะนำสด..."
                  } else {
                    "Live Coach is analyzing your game screen..."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondary,
              )
            }
          }
        }
      }
    }

    // Error card
    liveState.errorMessage?.let { err ->
      item(key = "live_error") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = ThreatCrimson.copy(alpha = 0.14f),
          border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("coach_live_error_card"),
        ) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodyMedium,
            color = ThreatCrimson,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    }

    // Empty instructions before first capture
    val analysis = liveState.analysis
    if (analysis == null && !liveState.isAnalyzing) {
      item(key = "live_empty_guide") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth().testTag("coach_live_empty_card"),
        ) {
          Column(
            modifier = Modifier.padding(if (isCompactHeight) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text =
                if (language == AppLanguage.TH) "โหมด Live Coach (ประหยัดโควตา)"
                else "Live Coach (On-Demand)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = palette.secondary,
            )
            val emptyStyle = MaterialTheme.typography.bodySmall
            Text(
              text =
                if (language == AppLanguage.TH) {
                  "กด 'เปิดดูหน้าจอสด' หรือ 'รูปภาพ' เพื่อสแกนหน้าดราฟต์/โหลดเกมและรับคำแนะนำทันที"
                } else {
                  "Tap 'Enable Live Screen' or 'Image' to scan Draft or Loading Screen on demand."
                },
              style = emptyStyle.copy(lineHeight = emptyStyle.fontSize * 1.45f),
              color = palette.textPrimary,
            )
          }
        }
      }
    }

