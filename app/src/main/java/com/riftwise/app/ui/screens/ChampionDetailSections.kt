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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChampionGamePlanCard(champion: ChampionData, lang: AppLanguage) {
  val palette = LocalRiftPalette.current
  var selectedGamePlanTab by remember { mutableIntStateOf(0) }
  HextechCard(accentColor = palette.secondary) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (lang == AppLanguage.TH) "Game Plan • แผนการเดินเกม" else "Game Plan & Strategy",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.testTag("detail_game_plan_title"),
      )
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.55f)),
      ) {
        Text(
          text = if (lang == AppLanguage.TH) "3 ช่วงเกม" else "3 Phases",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = palette.secondary,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    SecondaryTabRow(
      selectedTabIndex = selectedGamePlanTab,
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      contentColor = palette.primaryBright,
      modifier = Modifier.clip(RoundedCornerShape(8.dp)),
    ) {
      Tab(
        selected = selectedGamePlanTab == 0,
        onClick = { selectedGamePlanTab = 0 },
        modifier = Modifier.testTag("game_plan_tab_0"),
        text = {
          Text(
            text = if (lang == AppLanguage.TH) "ต้นเกม (Early)" else "Early Game",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selectedGamePlanTab == 0) FontWeight.Bold else FontWeight.Normal,
          )
        },
      )
      Tab(
        selected = selectedGamePlanTab == 1,
        onClick = { selectedGamePlanTab = 1 },
        modifier = Modifier.testTag("game_plan_tab_1"),
        text = {
          Text(
            text = if (lang == AppLanguage.TH) "กลางเกม (Mid)" else "Mid Game",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selectedGamePlanTab == 1) FontWeight.Bold else FontWeight.Normal,
          )
        },
      )
      Tab(
        selected = selectedGamePlanTab == 2,
        onClick = { selectedGamePlanTab = 2 },
        modifier = Modifier.testTag("game_plan_tab_2"),
        text = {
          Text(
            text = if (lang == AppLanguage.TH) "ท้ายเกม (Late)" else "Late Game",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selectedGamePlanTab == 2) FontWeight.Bold else FontWeight.Normal,
          )
        },
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    when (selectedGamePlanTab) {
      0 -> {
        TacticalMeterBar(
          label = if (lang == AppLanguage.TH) "ระดับพลังต้นเกม (Early Power)" else "Early Game Power",
          valuePercent = champion.earlyPower * 10,
          barColor = palette.secondary,
          trailingLabel = "${champion.earlyPower}/10",
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = champion.earlyPlan(lang),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("game_plan_content_0"),
        )
      }
      1 -> {
        TacticalMeterBar(
          label = if (lang == AppLanguage.TH) "ระดับพลังกลางเกม (Mid Power)" else "Mid Game Power",
          valuePercent = champion.midPower * 10,
          barColor = palette.primary,
          trailingLabel = "${champion.midPower}/10",
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = champion.midPlan(lang),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("game_plan_content_1"),
        )
      }
      else -> {
        TacticalMeterBar(
          label = if (lang == AppLanguage.TH) "ระดับพลังท้ายเกม (Late Power)" else "Late Game Power",
          valuePercent = champion.latePower * 10,
          barColor = AdvantageEmerald,
          trailingLabel = "${champion.latePower}/10",
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = champion.latePlan(lang),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("game_plan_content_2"),
        )
      }
    }
  }
}

internal fun situationColor(situation: ComboSituation, palette: RiftThemePalette): Color =
  when (situation) {
    ComboSituation.WAVE_CLEAR -> palette.secondary
    ComboSituation.LANE_TRADE -> SkillViolet
    ComboSituation.SOLO_KILL -> ThreatCrimson
    ComboSituation.TEAMFIGHT -> palette.primaryBright
    ComboSituation.ESCAPE_SURVIVAL -> AdvantageEmerald
  }

internal fun keycapColor(token: String, palette: RiftThemePalette): Color {
  val norm = token.uppercase()
  return when {
    norm.startsWith("R") -> palette.primaryBright
    norm.contains("FLASH") || norm.contains("GHOST") -> WarningAmber
    norm == "AA" || norm == "P" -> palette.textSecondary
    norm.startsWith("W") -> palette.secondary
    norm.startsWith("E") -> AdvantageEmerald
    else -> palette.tertiary
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
