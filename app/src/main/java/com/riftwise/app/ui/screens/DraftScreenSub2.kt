package com.riftwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.Lane
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.ChampionPickerBottomSheet
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.TacticalMeterBar
import com.riftwise.app.ui.components.TierBadge
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.DraftUiState



        if (report.laneCounterPicks.isNotEmpty()) {
          item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) "ตัวแก้ทางศัตรูฝั่งตรงข้าม (แยกตามเลน)"
                else "Enemy Lane Counters (By Lane)",
              style = MaterialTheme.typography.titleMedium,
              color = ThreatCrimson,
            )
          }
          items(report.laneCounterPicks, key = { "lane_counter_${it.lane.name}" }) { group ->
            HextechCard(
              accentColor = ThreatCrimson,
              modifier = Modifier.testTag("draft_lane_counter_${group.lane.name}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = if (lang == AppLanguage.TH) group.lane.labelTh else group.lane.labelEn,
                  style = MaterialTheme.typography.titleSmall,
                  color = HextechGold,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = if (lang == AppLanguage.TH) "แก้ทาง:" else "vs",
                    style = MaterialTheme.typography.labelSmall,
                    color = ThreatCrimson,
                  )
                  ChampionCrestAvatar(champion = group.targetEnemy, size = 24.dp)
                  Text(
                    text = group.targetEnemy.displayName(lang),
                    style = MaterialTheme.typography.labelMedium,
                    color = ThreatCrimson,
                  )
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(group.counters, key = { "${group.lane.name}_${it.champion.id}" }) { counter ->
                  Surface(
                    onClick = { onToggleAlly(counter.champion.id) },
                    shape = MaterialTheme.shapes.small,
                    color = AdvantageEmerald.copy(alpha = 0.12f),
                    border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("draft_counter_pick_${group.lane.name}_${counter.champion.id}"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      ChampionCrestAvatar(champion = counter.champion, size = 28.dp)
                      Column {
                        Text(
                          text = counter.champion.displayName(lang),
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = "${counter.totalScore}%",
                          style = MaterialTheme.typography.labelSmall,
                          color = AdvantageEmerald,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (pickingAllies) {
    ChampionPickerBottomSheet(
      title = strings.draftAlliesTitle,
      champions = state.allChampions,
      selectedIds = state.allies.map { it.id }.toSet(),
      disabledIds = state.enemies.map { it.id }.toSet(),
      language = lang,
      onSelectChampion = { onToggleAlly(it.id) },
      onDismiss = { pickingAllies = false },
    )
  }

  if (pickingEnemies) {
    ChampionPickerBottomSheet(
      title = strings.draftEnemiesTitle,
      champions = state.allChampions,
      selectedIds = state.enemies.map { it.id }.toSet(),
      disabledIds = state.allies.map { it.id }.toSet(),
      language = lang,
      onSelectChampion = { onToggleEnemy(it.id) },
      onDismiss = { pickingEnemies = false },
    )
  }
}

