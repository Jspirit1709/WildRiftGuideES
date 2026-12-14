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




    // 1.5 Quick 1-Tap Lane Selector Strip
    LazyRow(
      modifier = Modifier.fillMaxWidth().testTag("overlay_coach_quick_lane_strip"),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      items(Lane.entries, key = { it.name }) { lane ->
        val sel = lane == state.selectedLane
        val shortLabel =
          when (lane) {
            Lane.BARON -> if (lang == AppLanguage.TH) "บารอน" else "Baron"
            Lane.JUNGLE -> if (lang == AppLanguage.TH) "ป่า" else "JG"
            Lane.MID -> if (lang == AppLanguage.TH) "กลาง" else "Mid"
            Lane.DRAGON -> if (lang == AppLanguage.TH) "มังกร" else "Duo"
            Lane.SUPPORT -> if (lang == AppLanguage.TH) "ซัพ" else "Sup"
          }
        Surface(
          onClick = { onSelectLane(lane) },
          shape = RoundedCornerShape(8.dp),
          color = if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface,
          border = minimalSurfaceBorder(if (sel) palette.primaryBright else null),
          modifier = Modifier.testTag("overlay_coach_quick_lane_${lane.name}"),
        ) {
          Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
            color = if (sel) palette.primaryBright else palette.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Optional Inline Champion & Lane Selector Drawer (Zero Modal Windows)
    AnimatedVisibility(visible = showInlinePicker) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.primary),
        modifier = Modifier.fillMaxWidth().testTag("overlay_coach_inline_picker"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(Lane.entries, key = { it.name }) { lane ->
              val sel = lane == state.selectedLane
              FilterChip(
                selected = sel,
                onClick = { onSelectLane(lane) },
                label = {
                  Text(
                    text = if (lang == AppLanguage.TH) lane.labelTh else lane.labelEn,
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
                modifier = Modifier.testTag("overlay_coach_lane_${lane.name}"),
              )
            }
          }
          OutlinedTextField(
            value = champQuery,
            onValueChange = { champQuery = it },
            placeholder = {
              Text(
                text = if (lang == AppLanguage.TH) "ค้นหาแชมเปี้ยน..." else "Find champion...",
                style = MaterialTheme.typography.labelSmall,
              )
            },
            leadingIcon = {
              Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { onInputFocusChanged(it.isFocused) },
          )
          val filtered =
            remember(state.allChampions, champQuery, state.selectedLane, state.recentChampionIds) {
              val q = champQuery.trim().lowercase()
              val recentIdx = state.recentChampionIds.withIndex().associate { (idx, id) -> id to idx }
              state.allChampions
                .filter { c ->
                  q.isBlank() || c.nameEn.lowercase().contains(q) || c.nameTh.lowercase().contains(q)
                }
                .sortedWith(
                  compareBy<ChampionData>(
                    { recentIdx[it.id] ?: Int.MAX_VALUE },
                    { if (state.selectedLane in it.lanes) 0 else 1 },
                    { it.nameEn },
                  )
                )
                .take(16)
            }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { champ ->
              Surface(
                onClick = {
                  onSelectChampion(champ)
                  showInlinePicker = false
                },
                shape = RoundedCornerShape(8.dp),
                color =
                  if (champ.id == activeChamp?.id) palette.surfaceHighest
                  else palette.surface,
                border =
                  minimalSurfaceBorder(
                    if (champ.id == activeChamp?.id) palette.primaryBright else null,
                  ),
                modifier = Modifier.testTag("overlay_coach_pick_champ_${champ.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  ChampionCrestAvatar(champion = champ, size = 20.dp)
                  Text(
                    text = champ.displayName(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    }

