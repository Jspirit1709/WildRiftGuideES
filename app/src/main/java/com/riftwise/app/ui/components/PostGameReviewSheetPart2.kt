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



fun PostGameReviewSheet(
  state: PostGameReviewUiState,
  allChampions: List<ChampionData>,
  allItems: List<ItemData>,
  language: AppLanguage,
  speechState: CoachSpeechState,
  onPickScoreboardUri: (Uri) -> Unit,
  onUpdateDraft: (Boolean, (PostGameScanDraft) -> PostGameScanDraft) -> Unit,
  onToggleSpeak: (String, String) -> Unit,
  onSaveToJournal: ((MatchJournalEntryData) -> Unit) -> Unit,
  onAskCoachAboutMatch: (MatchJournalEntryData) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  var showMyChampPicker by remember { mutableStateOf(false) }
  var showEnemyPicker by remember { mutableStateOf(false) }
  var showItemPicker by remember { mutableStateOf(false) }

  val ctx = androidx.compose.ui.platform.LocalContext.current
  val palette = LocalRiftPalette.current
  val launchScoreboardPicker =
    rememberSafePickVisualMediaLauncher(ctx) { uri ->
      onPickScoreboardUri(uri)
    }

  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("post_game_review_sheet"),
  ) {
    ProvideSafeTextToolbar {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 28.dp),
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
              if (language == AppLanguage.TH) "วิเคราะห์หลังจบเกม (Post-Game Review)"
              else "Post-Game Scoreboard Review",
            style = MaterialTheme.typography.titleLarge,
            color = HextechGoldBright,
          )
          Text(
            text =
              if (language == AppLanguage.TH) {
                "สแกนสกอร์บอร์ดหรือปรับค่าด้านล่างเพื่อวัดความแม่นยำบิลด์และรับ 3 บทเรียนโค้ช"
              } else {
                "Scan scoreboard or edit stats below to score Build Accuracy & get 3 Coach lessons."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("post_game_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      // Photo Picker Scan Button + Preview
      OutlinedButton(
        onClick = { launchScoreboardPicker() },
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("post_game_pick_image_button"),
        border = minimalSurfaceBorder(ArcaneCyan.copy(alpha = 0.7f)),
      ) {
        Icon(
          Icons.Default.PhotoLibrary,
          contentDescription = null,
          tint = ArcaneCyan,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            if (language == AppLanguage.TH) "สแกนภาพสกอร์บอร์ดหลังจบเกม (Photo Picker)"
            else "Scan Post-Game Scoreboard Screenshot",
          color = ArcaneCyan,
        )
      }

      state.previewBitmap?.let { bmp ->
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 120.dp)
              .clip(MaterialTheme.shapes.small)
              .background(palette.surfaceHigh),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Scoreboard preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(110.dp),
          )
        }
      }

      if (state.isScanning) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(color = ArcaneCyan, modifier = Modifier.size(22.dp))
          Text(
            text =
              if (language == AppLanguage.TH) "AI กำลังอ่าน KDA ไอเทม ทอง และให้คะแนนบิลด์..."
              else "Reading KDA, items, gold & evaluating build accuracy...",
            style = MaterialTheme.typography.bodyMedium,
            color = ArcaneCyan,
          )
        }
      }

      state.errorMessage?.let { err ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = ThreatCrimson.copy(alpha = 0.14f),
          border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = ThreatCrimson,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      val eval = state.evaluation
      val draft = eval?.draft
      val report = eval?.accuracyReport

      if (draft != null) {
        // Inline Editable Match Summary Card
        HextechCard(accentColor = if (draft.isWin) AdvantageEmerald else ThreatCrimson) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = draft.isWin,
              onClick = { onUpdateDraft(false) { it.copy(isWin = true) } },
              label = { Text(if (language == AppLanguage.TH) "ชนะ (WIN)" else "WIN") },
              modifier = Modifier.testTag("post_game_win_chip"),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AdvantageEmerald.copy(alpha = 0.22f),
                  selectedLabelColor = AdvantageEmerald,
                ),
            )
            FilterChip(
              selected = !draft.isWin,
              onClick = { onUpdateDraft(false) { it.copy(isWin = false) } },
              label = { Text(if (language == AppLanguage.TH) "แพ้ (LOSS)" else "LOSS") },
              modifier = Modifier.testTag("post_game_loss_chip"),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ThreatCrimson.copy(alpha = 0.22f),
                  selectedLabelColor = ThreatCrimson,
                ),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (draft.usedModelLabel.isNotBlank()) {
              Text(
                text = draft.usedModelLabel,
                style = MaterialTheme.typography.labelSmall,
                color = ArcaneCyan,
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Champion + Lane
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            draft.myChampion?.let { ChampionCrestAvatar(champion = it, size = 40.dp) }
            OutlinedButton(
              onClick = { showMyChampPicker = true },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Text(
                text =
                  draft.myChampion?.displayName(language)
                    ?: if (language == AppLanguage.TH) "เลือกแชมเปี้ยน" else "Pick Champion",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Lane.entries.forEach { lane ->
              FilterChip(
                selected = draft.detectedLane == lane,
                onClick = { onUpdateDraft(false) { it.copy(detectedLane = lane) } },
                label = { Text(if (language == AppLanguage.TH) lane.labelTh else lane.labelEn) },
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          // K / D / A + Gold / Min quick numeric edit
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StatNumberField(
              label = "K",
              value = draft.kills,
              onValueChange = { k -> onUpdateDraft(false) { it.copy(kills = k.coerceIn(0, 60)) } },
              modifier = Modifier.weight(1f),
            )
            StatNumberField(
              label = "D",
              value = draft.deaths,
              onValueChange = { d -> onUpdateDraft(false) { it.copy(deaths = d.coerceIn(0, 60)) } },
              modifier = Modifier.weight(1f),
            )
            StatNumberField(
              label = "A",
              value = draft.assists,
              onValueChange = { a -> onUpdateDraft(false) { it.copy(assists = a.coerceIn(0, 80)) } },
              modifier = Modifier.weight(1f),
            )
            StatNumberField(
              label = if (language == AppLanguage.TH) "นาที" else "Min",
              value = draft.durationMinutes,
              onValueChange = { m ->
                onUpdateDraft(false) { it.copy(durationMinutes = m.coerceIn(5, 60)) }
              },
              modifier = Modifier.weight(1.1f),
            )
          }

