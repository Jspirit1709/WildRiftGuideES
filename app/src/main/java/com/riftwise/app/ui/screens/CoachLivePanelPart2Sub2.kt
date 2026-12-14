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



    // Live Coach Analysis Cards
    if (analysis != null) {
      item(key = "live_header_card") {
        val phaseColor =
          when (analysis.phase) {
            LiveScreenPhase.CHAMP_SELECT -> palette.primary
            LiveScreenPhase.LOADING_SCREEN -> palette.secondary
            LiveScreenPhase.IN_GAME -> AdvantageEmerald
            LiveScreenPhase.UNKNOWN -> palette.secondary
          }
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = minimalSurfaceBorder(phaseColor.copy(alpha = 0.75f), width = 1.5.dp),
          modifier = Modifier.fillMaxWidth().testTag("coach_live_result_card"),
        ) {
          Column(
            modifier = Modifier.padding(if (isCompactHeight) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = phaseColor.copy(alpha = 0.15f),
                border = minimalSurfaceBorder(phaseColor.copy(alpha = 0.55f)),
              ) {
                Text(
                  text = if (language == AppLanguage.TH) analysis.phase.labelTh else analysis.phase.labelEn,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = phaseColor,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (analysis.usedModelLabel.isNotBlank()) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surfaceHigh,
                    border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text = analysis.usedModelLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.secondary,
                      maxLines = 1,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
                if (analysis.skippedUnpickedCount > 0) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = minimalSurfaceBorder(WarningAmber.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text =
                        if (language == AppLanguage.TH) "ข้ามว่าง ${analysis.skippedUnpickedCount}"
                        else "Skip ${analysis.skippedUnpickedCount}",
                      style = MaterialTheme.typography.labelSmall,
                      color = WarningAmber,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
                IconButton(
                  onClick = onSpeakBriefing,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("coach_live_speak_button"),
                ) {
                  Icon(
                    imageVector =
                      if (isSpeakingLive) Icons.Default.Stop
                      else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription =
                      if (isSpeakingLive) {
                        if (language == AppLanguage.TH) "หยุดอ่าน" else "Stop speaking"
                      } else {
                        if (language == AppLanguage.TH) "ฟังคำแนะนำสด" else "Speak live briefing"
                      },
                    tint = if (isSpeakingLive) palette.primaryBright else palette.secondary,
                    modifier = Modifier.size(btnIconSize),
                  )
                }
              }
            }

            if (analysis.headline.isNotBlank()) {
              Text(
                text = analysis.headline,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = phaseColor,
              )
            }

            // Detected Allies & Enemies mini-roster
            if (analysis.allies.isNotEmpty() || analysis.enemies.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                analysis.allies.forEach { ally ->
                  val isMe = analysis.myChampion?.id == ally.id
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color =
                      if (isMe) palette.primary.copy(alpha = 0.18f)
                      else palette.surfaceHigh,
                    border =
                      minimalSurfaceBorder(
                        if (isMe) palette.primary else palette.secondary.copy(alpha = 0.5f)
                      ),
                    modifier =
                      Modifier.clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenChampionDetail(ally.id) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      ChampionCrestAvatar(champion = ally, size = chipAvatarSize)
                      Text(
                        text = ally.displayName(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMe) palette.primaryBright else palette.textPrimary,
                      )
                    }
                  }
                }
                analysis.enemies.forEach { enemy ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ThreatCrimson.copy(alpha = 0.14f),
                    border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.5f)),
                    modifier =
                      Modifier.clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenChampionDetail(enemy.id) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      ChampionCrestAvatar(champion = enemy, size = chipAvatarSize)
                      Text(
                        text = enemy.displayName(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = ThreatCrimson,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Recommended Picks during Champ Select
      if (analysis.recommendedPicks.isNotEmpty()) {
        item(key = "live_picks_card") {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.surface,
            border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("coach_live_picks_card"),
          ) {
            Column(
              modifier = Modifier.padding(if (isCompactHeight) 12.dp else 16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text =
                  if (language == AppLanguage.TH) "ตัวละครแนะนำให้เลือก (Draft Picks)"
                  else "Recommended Draft Picks",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.primaryBright,
              )
              analysis.recommendedPicks.forEach { pick ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  pick.resolvedChampion?.let { champ ->
                    ChampionCrestAvatar(
                      champion = champ,
                      size = pickAvatarSize,
                      onClick = { onOpenChampionDetail(champ.id) },
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = pick.resolvedChampion?.displayName(language) ?: pick.championName,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = palette.primaryBright,
                    )
                    if (pick.reason.isNotBlank()) {
                      Text(
                        text = pick.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Recommended Items & Boot Enchants
      if (analysis.recommendedItems.isNotEmpty()) {
        item(key = "live_items_card") {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.surface,
            border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("coach_live_items_card"),
          ) {
            Column(
              modifier = Modifier.padding(if (isCompactHeight) 12.dp else 16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text =
                  if (language == AppLanguage.TH) "ไอเทม & Enchant ที่ควรออก"
                  else "Recommended Items & Enchants",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.secondary,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                analysis.recommendedItems.forEach { itemText ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceHigh,
                    border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text = itemText,
                      style = MaterialTheme.typography.labelMedium,
                      color = palette.textPrimary,
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

