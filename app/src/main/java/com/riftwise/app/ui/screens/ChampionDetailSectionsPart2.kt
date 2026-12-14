package com.riftwise.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.domain.engine.ChampionComboSynergyEngine
import com.riftwise.app.domain.engine.ComboDifficulty
import com.riftwise.app.domain.engine.ComboSituation
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.TacticalMeterBar
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.RiftThemePalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder


@Composable
fun ChampionCombosCard(champion: ChampionData, lang: AppLanguage) {
  val palette = LocalRiftPalette.current
  val allCombos =
    remember(champion.id) { ChampionComboSynergyEngine.getCombosForChampion(champion) }
  var selectedDifficulty by remember(champion.id) { mutableStateOf(ComboDifficulty.BASIC) }
  val visibleCombos =
    remember(allCombos, selectedDifficulty) {
      allCombos.filter { it.difficulty == selectedDifficulty }
    }

  HextechCard(
    accentColor = palette.primary,
    modifier = Modifier.testTag("detail_combos_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Default.Bolt,
          contentDescription = null,
          tint = palette.primaryBright,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text =
            if (lang == AppLanguage.TH) "คอมโบใช้งานจริง (Basic – Hard)"
            else "Combo Playbook (Basic – Hard)",
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
        )
      }
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.55f)),
      ) {
        Text(
          text = if (lang == AppLanguage.TH) "5 สถานการณ์" else "5 Situations",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = palette.primaryBright,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    SecondaryTabRow(
      selectedTabIndex = selectedDifficulty.ordinal,
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      contentColor = palette.primaryBright,
      modifier = Modifier.clip(RoundedCornerShape(8.dp)),
    ) {
      ComboDifficulty.entries.forEach { diff ->
        val selected = selectedDifficulty == diff
        Tab(
          selected = selected,
          onClick = { selectedDifficulty = diff },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("combo_tab_${diff.name}"),
          text = {
            Text(
              text = if (lang == AppLanguage.TH) diff.labelTh else diff.labelEn,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      visibleCombos.forEach { entry ->
        val sitColor = situationColor(entry.situation, palette)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(palette.outline.copy(alpha = 0.85f)),
          modifier = Modifier.fillMaxWidth().testTag("combo_entry_${entry.id}"),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (lang == AppLanguage.TH) entry.titleTh else entry.titleEn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              )
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = sitColor.copy(alpha = 0.14f),
                border = minimalSurfaceBorder(sitColor.copy(alpha = 0.6f)),
              ) {
                Text(
                  text =
                    if (lang == AppLanguage.TH) entry.situation.labelTh
                    else entry.situation.labelEn,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = sitColor,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Visual Skill Keycaps Sequence (Q-W-E-R-Flash-AA)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              entry.sequence.forEachIndexed { idx, token ->
                val badgeColor = keycapColor(token, palette)
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = badgeColor.copy(alpha = 0.15f),
                    border = minimalSurfaceBorder(badgeColor.copy(alpha = 0.78f)),
                  ) {
                    Text(
                      text = token,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = badgeColor,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                  if (idx < entry.sequence.lastIndex) {
                    Text(
                      text = " → ",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = palette.textMuted,
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text = if (lang == AppLanguage.TH) entry.summaryTh else entry.summaryEn,
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
              shape = RoundedCornerShape(8.dp),
              color = palette.surfaceHighest,
              border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Timer,
                  contentDescription = null,
                  tint = palette.secondary,
                  modifier = Modifier.size(15.dp).padding(top = 1.dp),
                )
                Text(
                  text =
                    if (lang == AppLanguage.TH) "ทริคจังหวะกด: ${entry.timingTipTh}"
                    else "Timing & Practice Tip: ${entry.timingTipEn}",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.onSecondaryContainer,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    }
  }
}

