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
fun ChampionTeamSynergyCard(
  champion: ChampionData,
  allChampions: List<ChampionData>,
  lang: AppLanguage,
  onOpenChampionDetail: (String) -> Unit,
) {
  val palette = LocalRiftPalette.current
  val partners =
    remember(champion.id, allChampions) {
      ChampionComboSynergyEngine.getTeamSynergies(champion, allChampions, limit = 5)
    }

  if (partners.isEmpty()) return

  HextechCard(
    accentColor = palette.secondary,
    modifier = Modifier.testTag("detail_synergy_card"),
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
          imageVector = Icons.Default.Groups,
          contentDescription = null,
          tint = palette.secondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text =
            if (lang == AppLanguage.TH) "คู่แชมเปี้ยนเข้าขา & คอมโบร่วมทีม"
            else "Best Teammates & Team Combos",
          style = MaterialTheme.typography.titleMedium,
          color = palette.textPrimary,
        )
      }
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.55f)),
      ) {
        Text(
          text = "${partners.size} Duo",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = palette.secondary,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text =
        if (lang == AppLanguage.TH) "แตะที่ตัวละครเพื่อเปิดหน้าโปรไฟล์และดูคอมโบคู่กัน"
        else "Tap any partner to inspect their full profile & combos.",
      style = MaterialTheme.typography.bodySmall,
      color = palette.textMuted,
    )

    Spacer(modifier = Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      partners.forEach { partner ->
        val c = partner.champion
        val laneText =
          c.lanes.firstOrNull()?.let { if (lang == AppLanguage.TH) it.labelTh else it.labelEn } ?: ""
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(palette.outline.copy(alpha = 0.85f)),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onOpenChampionDetail(c.id) }
              .testTag("detail_synergy_${c.id}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ChampionCrestAvatar(champion = c, size = 42.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = c.displayName(lang),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = palette.textPrimary,
                )
                if (laneText.isNotBlank()) {
                  Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = palette.surfaceHighest,
                    border = minimalSurfaceBorder(palette.outline),
                  ) {
                    Text(
                      text = laneText,
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.textSecondary,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(5.dp),
                  color = AdvantageEmerald.copy(alpha = 0.14f),
                  border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.55f)),
                ) {
                  Text(
                    text = "${partner.synergyScore}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AdvantageEmerald,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text =
                  if (lang == AppLanguage.TH) "${partner.tagTh} • ${partner.comboSequenceLabel}"
                  else "${partner.tagEn} • ${partner.comboSequenceLabel}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.primaryBright,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (lang == AppLanguage.TH) partner.reasonTh else partner.reasonEn,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = c.displayName(lang),
              tint = palette.textMuted,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChampionCountersCard(
  champion: ChampionData,
  champMap: Map<String, ChampionData>,
  lang: AppLanguage,
  onOpenChampionDetail: (String) -> Unit,
) {
  HextechCard {
    Text(
      text =
        if (lang == AppLanguage.TH) "ตัวแก้ทางและตัวที่ชนะทาง"
        else "Counters & Favorable Matchups",
      style = MaterialTheme.typography.titleMedium,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = if (lang == AppLanguage.TH) "แพ้ทาง:" else "Countered By:",
      style = MaterialTheme.typography.labelMedium,
      color = ThreatCrimson,
    )
    Spacer(modifier = Modifier.height(4.dp))
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      champion.counterChampionIds.mapNotNull { champMap[it] }.forEach { c ->
        val palette = LocalRiftPalette.current
        Surface(
          color = palette.surfaceHigh,
          shape = MaterialTheme.shapes.small,
          border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.5f)),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(MaterialTheme.shapes.small)
              .clickable { onOpenChampionDetail(c.id) }
              .testTag("detail_counter_${c.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            ChampionCrestAvatar(champion = c, size = 20.dp)
            Text(
              text = c.displayName(lang),
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = if (lang == AppLanguage.TH) "ชนะทาง:" else "Strong Against:",
      style = MaterialTheme.typography.labelMedium,
      color = AdvantageEmerald,
    )
    Spacer(modifier = Modifier.height(4.dp))
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      champion.favorableAgainstIds.mapNotNull { champMap[it] }.forEach { c ->
        val palette = LocalRiftPalette.current
        Surface(
          color = palette.surfaceHigh,
          shape = MaterialTheme.shapes.small,
          border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.5f)),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(MaterialTheme.shapes.small)
              .clickable { onOpenChampionDetail(c.id) }
              .testTag("detail_favorable_${c.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            ChampionCrestAvatar(champion = c, size = 20.dp)
            Text(
              text = c.displayName(lang),
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      }
    }
  }
}

