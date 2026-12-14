package com.riftwise.app.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.ai.PostGameScanDraft
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchJournalEntryData
import com.riftwise.app.domain.engine.MatchJournalAggregator
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.PostGameReviewUiState



          Spacer(modifier = Modifier.height(10.dp))

          // Bought Items Strip
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text =
                if (language == AppLanguage.TH) "ไอเทมที่ซื้อจริง (${draft.boughtItems.size})"
                else "Bought Items (${draft.boughtItems.size})",
              style = MaterialTheme.typography.labelLarge,
              color = HextechGold,
            )
            OutlinedButton(
              onClick = { showItemPicker = true },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (language == AppLanguage.TH) "เพิ่มไอเทม" else "Add Item")
            }
          }
          if (draft.boughtItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              draft.boughtItems.forEach { item ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  ItemIconSlot(
                    item = item,
                    language = language,
                    onClick = {
                      onUpdateDraft(false) { cur ->
                        cur.copy(boughtItems = cur.boughtItems.filterNot { it.id == item.id })
                      }
                    },
                    size = 38.dp,
                  )
                  Text(
                    text = "×",
                    style = MaterialTheme.typography.labelSmall,
                    color = ThreatCrimson,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Enemies Strip
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text =
                if (language == AppLanguage.TH) "ฝั่งตรงข้าม (${draft.enemyChampions.size}/5)"
                else "Enemy Team (${draft.enemyChampions.size}/5)",
              style = MaterialTheme.typography.labelLarge,
              color = ThreatCrimson,
            )
            OutlinedButton(
              onClick = { showEnemyPicker = true },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (language == AppLanguage.TH) "เลือกศัตรู" else "Add Enemy")
            }
          }
          if (draft.enemyChampions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              draft.enemyChampions.forEach { enemy ->
                FilterChip(
                  selected = true,
                  onClick = {
                    onUpdateDraft(false) { cur ->
                      cur.copy(enemyChampions = cur.enemyChampions.filterNot { it.id == enemy.id })
                    }
                  },
                  label = { Text(enemy.displayName(language)) },
                  trailingIcon = {
                    Icon(
                      Icons.Default.Close,
                      contentDescription = "Remove",
                      modifier = Modifier.size(14.dp),
                    )
                  },
                )
              }
            }
          }
        }

        // Build Accuracy Card
        if (report != null) {
          val accColor =
            when {
              report.accuracyPct >= 80 -> AdvantageEmerald
              report.accuracyPct >= 60 -> HextechGold
              else -> ThreatCrimson
            }
          HextechCard(
            accentColor = accColor,
            modifier = Modifier.testTag("post_game_accuracy_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (language == AppLanguage.TH) "Build Accuracy Score" else "Build Accuracy",
                style = MaterialTheme.typography.titleMedium,
                color = accColor,
              )
              Text(
                text = "${report.accuracyPct}%",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accColor,
                modifier = Modifier.testTag("post_game_accuracy_pct"),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { (report.accuracyPct / 100f).coerceIn(0f, 1f) },
              color = accColor,
              trackColor = accColor.copy(alpha = 0.18f),
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            )
            if (report.missedCoreItems.isNotEmpty()) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text =
                  if (language == AppLanguage.TH) "ไอเทมแนะนำที่พลาดไป:"
                  else "Missed Smart Build Items:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                report.missedCoreItems.take(4).forEach { missed ->
                  ItemIconSlot(
                    item = missed,
                    language = language,
                    onClick = {},
                    size = 34.dp,
                  )
                }
              }
            }
            if (report.mistakeTags.isNotEmpty()) {
              Spacer(modifier = Modifier.height(8.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                report.mistakeTags.forEach { tag ->
                  val stat = MatchJournalAggregator.mapMistakeStat(tag, 1)
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = minimalSurfaceBorder(WarningAmber.copy(alpha = 0.55f)),
                  ) {
                    Text(
                      text = stat.label(language),
                      style = MaterialTheme.typography.labelSmall,
                      color = WarningAmber,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // 3 Coach Lessons + TTS Card
        HextechCard(
          accentColor = ArcaneCyan,
          modifier = Modifier.testTag("post_game_lessons_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ArcaneCyan)
              Text(
                text =
                  if (language == AppLanguage.TH) "3 บทเรียนสำคัญจากโค้ช"
                  else "3 Post-Game Coach Lessons",
                style = MaterialTheme.typography.titleMedium,
                color = ArcaneCyan,
              )
            }
            val isSpeakingHere = speechState.isSpeaking && speechState.activeMessageId == "post_game_tts"
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
              IconButton(
                onClick = { onUpdateDraft(true) { it } },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  Icons.Default.Refresh,
                  contentDescription = "Recalculate lessons",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  val speakText =
                    draft.spokenBriefing.ifBlank { draft.lessons.joinToString(". ") }
                  onToggleSpeak("post_game_tts", speakText)
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("post_game_tts_button"),
              ) {
                Icon(
                  imageVector = if (isSpeakingHere) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription = "Speak Post-Game Lessons",
                  tint = if (isSpeakingHere) WarningAmber else HextechGoldBright,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          draft.lessons.take(3).forEachIndexed { idx, lesson ->
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
            ) {
              Text(
                text = "${idx + 1}. $lesson",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(9.dp),
              )
            }
          }
        }

