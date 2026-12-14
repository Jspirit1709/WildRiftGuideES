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



        // Save + Ask AI Coach Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { onSaveToJournal {} },
            enabled = !state.isSaved,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("post_game_save_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (state.isSaved) AdvantageEmerald else HextechGold,
                contentColor = Color(0xFF140F02),
              ),
          ) {
            Icon(
              imageVector = if (state.isSaved) Icons.Default.BookmarkAdded else Icons.Default.Save,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (state.isSaved) {
                  if (language == AppLanguage.TH) "บันทึกแล้ว" else "Saved"
                } else {
                  if (language == AppLanguage.TH) "บันทึกลง Journal" else "Save Journal"
                },
              fontWeight = FontWeight.Bold,
            )
          }
          OutlinedButton(
            onClick = {
              val existing = state.lastSavedEntry
              if (existing != null) {
                onDismiss()
                onAskCoachAboutMatch(existing)
              } else {
                onSaveToJournal { saved ->
                  onDismiss()
                  onAskCoachAboutMatch(saved)
                }
              }
            },
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("post_game_ask_coach_button"),
          ) {
            Icon(
              Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = ArcaneCyan,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (language == AppLanguage.TH) "ถาม AI โค้ชต่อ" else "Ask Coach")
          }
        }
      }
    }
    }
  }

  if (showMyChampPicker) {
    ChampionPickerBottomSheet(
      title = if (language == AppLanguage.TH) "เลือกแชมเปี้ยนของคุณ" else "Select Your Champion",
      champions = allChampions,
      selectedIds = setOfNotNull(state.evaluation?.draft?.myChampion?.id),
      language = language,
      onSelectChampion = { champ ->
        showMyChampPicker = false
        onUpdateDraft(true) {
          it.copy(
            myChampion = champ,
            detectedLane = champ.lanes.firstOrNull() ?: it.detectedLane,
            enemyChampions = it.enemyChampions.filterNot { e -> e.id == champ.id },
          )
        }
      },
      onDismiss = { showMyChampPicker = false },
    )
  }

  if (showEnemyPicker) {
    val draft = state.evaluation?.draft
    ChampionPickerBottomSheet(
      title = if (language == AppLanguage.TH) "เลือกแชมเปี้ยนฝั่งตรงข้าม" else "Toggle Enemy Champion",
      champions = allChampions,
      selectedIds = draft?.enemyChampions?.map { it.id }?.toSet().orEmpty(),
      disabledIds = setOfNotNull(draft?.myChampion?.id),
      language = language,
      onSelectChampion = { champ ->
        onUpdateDraft(true) { cur ->
          val next =
            if (cur.enemyChampions.any { it.id == champ.id }) {
              cur.enemyChampions.filterNot { it.id == champ.id }
            } else if (cur.enemyChampions.size < 5) {
              cur.enemyChampions + champ
            } else cur.enemyChampions
          cur.copy(enemyChampions = next)
        }
      },
      onDismiss = { showEnemyPicker = false },
    )
  }

  if (showItemPicker) {
    ItemPickerBottomSheet(
      title = if (language == AppLanguage.TH) "เพิ่มไอเทมที่ซื้อในเกม" else "Add Bought Item",
      items = allItems,
      selectedIds = state.evaluation?.draft?.boughtItems?.map { it.id }?.toSet().orEmpty(),
      language = language,
      onSelectItem = { item ->
        onUpdateDraft(true) { cur ->
          val next =
            if (cur.boughtItems.any { it.id == item.id }) {
              cur.boughtItems.filterNot { it.id == item.id }
            } else if (cur.boughtItems.size < 7) {
              cur.boughtItems + item
            } else cur.boughtItems
          cur.copy(boughtItems = next)
        }
      },
      onDismiss = { showItemPicker = false },
    )
  }
}

