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



      Text(
        text =
          if (language == AppLanguage.TH) {
            "เคล็ดลับ: กดแคปหน้าจอมือถือตามปกติแล้วกด 'แชร์ -> WR-AI' ระบบจะสแกนเข้า 1v5, Draft และ AI Coach ให้อัตโนมัติทันที"
          } else {
            "Tip: Take a system screenshot and tap Share -> WR-AI to auto-scan directly into 1v5, Draft, and AI Coach."
          },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Thumbnail preview + Scanning indicator
      state.previewBitmap?.let { bmp ->
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 140.dp)
              .clip(MaterialTheme.shapes.small)
              .background(palette.surfaceHigh),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Captured screenshot preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(130.dp),
          )
          if (state.isScanning) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(130.dp)
                  .background(Color.Black.copy(alpha = 0.62f)),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(
                  color = ArcaneCyan,
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                )
                Text(
                  text =
                    if (language == AppLanguage.TH) "กำลังตรวจจับแชมเปี้ยนในภาพ..."
                    else "Detecting champions from screenshot...",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextPrimaryLight,
                )
              }
            }
          }
        }
      }

      if (state.isScanning && state.previewBitmap == null) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(
            color = ArcaneCyan,
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
          )
          Text(
            text =
              if (language == AppLanguage.TH) "กำลังสแกนแชมเปี้ยนฝั่งเราและฝั่งตรงข้าม..."
              else "Scanning allied and enemy champions...",
            style = MaterialTheme.typography.bodyMedium,
            color = ArcaneCyan,
          )
        }
      }

      // Error message if any
      state.errorMessage?.let { err ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = ThreatCrimson.copy(alpha = 0.14f),
          border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth().testTag("quick_scan_error_card"),
        ) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = ThreatCrimson,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      // Detected Roster + Auto-Apply + Routing to 1v5 / Draft / AI Coach
      state.scanResult?.takeIf { it.allies.isNotEmpty() || it.enemies.isNotEmpty() }?.let { res ->
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("quick_scan_result_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                  Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = AdvantageEmerald,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text =
                    if (language == AppLanguage.TH) {
                      "ซิงก์เข้า 1v5 • Draft • AI Coach แล้ว"
                    } else {
                      "Synced to 1v5 • Draft • AI Coach"
                    },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = AdvantageEmerald,
                )
              }
              if (res.skippedUnpickedCount > 0) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = WarningAmber.copy(alpha = 0.16f),
                  border = minimalSurfaceBorder(WarningAmber.copy(alpha = 0.55f)),
                ) {
                  Text(
                    text =
                      if (language == AppLanguage.TH) "ข้ามยังไม่เลือก ${res.skippedUnpickedCount}"
                      else "Skipped ${res.skippedUnpickedCount} empty",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }

            if (res.confidenceNote.isNotBlank()) {
              Text(
                text = res.confidenceNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            // Lane selector
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Lane.entries.forEach { lane ->
                FilterChip(
                  selected = res.detectedLane == lane,
                  onClick = { coordinator.setDetectedLane(lane) },
                  label = { Text(if (language == AppLanguage.TH) lane.labelTh else lane.labelEn) },
                )
              }
            }

            // Allies (tap to set as My Champion, tap X to remove)
            Text(
              text =
                if (language == AppLanguage.TH) {
                  "ฝั่งเรา (${res.allies.size}/5) — แตะเลือกเป็นตัวของคุณ"
                } else {
                  "Allied Team (${res.allies.size}/5) — Tap to set as You"
                },
              style = MaterialTheme.typography.labelMedium,
              color = ArcaneCyan,
            )
            if (res.allies.isEmpty()) {
              Text(
                text =
                  if (language == AppLanguage.TH) "ยังไม่มีฝั่งเราที่เลือกแล้ว (ข้ามช่องว่าง)"
                  else "No picked allies detected yet (empty slots skipped)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                res.allies.forEach { ally ->
                  val isMe = res.myChampion?.id == ally.id
                  DetectedChampionChip(
                    champion = ally,
                    language = language,
                    isHighlightedMe = isMe,
                    accentColor = if (isMe) HextechGold else ArcaneCyan,
                    onClick = { coordinator.setDetectedMyChampion(ally) },
                    onRemove = { coordinator.removeDetectedAlly(ally.id) },
                  )
                }
              }
            }

            // Enemies
            Text(
              text =
                if (language == AppLanguage.TH) "ฝั่งตรงข้าม (${res.enemies.size}/5)"
                else "Enemy Team (${res.enemies.size}/5)",
              style = MaterialTheme.typography.labelMedium,
              color = ThreatCrimson,
            )
            if (res.enemies.isEmpty()) {
              Text(
                text =
                  if (language == AppLanguage.TH) "ยังไม่มีฝั่งตรงข้ามที่เลือกแล้ว (ข้ามช่องว่าง)"
                  else "No picked enemies detected yet (empty slots skipped)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                res.enemies.forEach { enemy ->
                  DetectedChampionChip(
                    champion = enemy,
                    language = language,
                    isHighlightedMe = false,
                    accentColor = ThreatCrimson,
                    onClick = {},
                    onRemove = { coordinator.removeDetectedEnemy(enemy.id) },
                  )
                }
              }
            }

            // Direct mode action buttons
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  onDismiss()
                  onNavigateToAnalyzer()
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_go_analyzer_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = HextechGold,
                    contentColor = Color(0xFF140F02),
                  ),
              ) {
                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (language == AppLanguage.TH) "1v5" else "1v5",
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
              }
              OutlinedButton(
                onClick = {
                  onDismiss()
                  onNavigateToDraft()
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_go_draft_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (language == AppLanguage.TH) "Draft" else "Draft",
                  maxLines = 1,
                )
              }
              OutlinedButton(
                onClick = {
                  onDismiss()
                  onNavigateToCoach()
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_go_coach_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = ArcaneCyan,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (language == AppLanguage.TH) "AI โค้ช" else "AI Coach",
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

