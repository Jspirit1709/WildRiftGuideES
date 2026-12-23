package com.riftwise.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.domain.SmartBuildRecommendation
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.SpellIconSlot
import com.riftwise.app.ui.components.WildRiftRuneLoadoutStrip
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.minimalSurfaceBorder

@Composable
fun RunesRecommendationCard(
  build: SmartBuildRecommendation,
  lang: AppLanguage,
  onInspectRune: (RuneData) -> Unit,
) {
  val strings = LocalUiStrings.current
  HextechCard(accentColor = SkillViolet) {
    Text(text = strings.runesAndSpellsTitle, style = MaterialTheme.typography.titleMedium)
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = if (lang == AppLanguage.ES) build.runeSpellReasonTh else build.runeSpellReasonEn,
      style = MaterialTheme.typography.bodySmall,
      color = ArcaneCyan,
    )
    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text =
        if (lang == AppLanguage.ES) "Toca una runa para ver su resumen"
        else "Toca cualquier ícono de runa para obtener información rápida",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))

    WildRiftRuneLoadoutStrip(
      keystone = build.keystone,
      minorRunes = build.minorRunes,
      language = lang,
      onInspectRune = onInspectRune,
      tagPrefix = "analyzer_rune_",
    )

    build.keystone?.let { ks ->
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "${ks.displayName(lang)}: ${ks.desc(lang)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun SpellsAndSkillOrderCard(
  build: SmartBuildRecommendation,
  skillOrder: String,
  lang: AppLanguage,
  onInspectSpell: (SpellData) -> Unit,
) {
  HextechCard(accentColor = ArcaneCyan) {
    Text(
      text =
        if (lang == AppLanguage.ES) "Hechizos de invocador y orden de habilidades ($skillOrder):"
        else "Orden de habilidades y hechizos de invocador ($skillOrder):",
      style = MaterialTheme.typography.titleSmall,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text =
        if (lang == AppLanguage.ES) "Toca el icono del hechizo para ver un resumen"
        else "Toca el ícono de un hechizo para obtener información rápida",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val laneNote = if (lang == AppLanguage.ES) build.laneConditionNoteTh else build.laneConditionNoteEn
    if (laneNote.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = laneNote,
        style = MaterialTheme.typography.bodySmall,
        color = ArcaneCyan,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      build.spells.forEach { spell ->
        SpellIconSlot(
          spell = spell,
          language = lang,
          onClick = { onInspectSpell(spell) },
          modifier = Modifier.testTag("analyzer_spell_${spell.id}"),
        )
      }
    }
  }
}

@Composable
fun GamePlanPhaseCard(
  build: SmartBuildRecommendation,
  lang: AppLanguage,
  onAskCoach: () -> Unit,
) {
  val strings = LocalUiStrings.current
  HextechCard(accentColor = AdvantageEmerald) {
    Text(text = strings.gamePlanTitle, style = MaterialTheme.typography.titleMedium)
    Spacer(modifier = Modifier.height(8.dp))

    PhaseBlock(
      label = strings.earlyPhase,
      color = ArcaneCyan,
      body = if (lang == AppLanguage.ES) build.earlyGamePlanTh else build.earlyGamePlanEn,
    )
    Spacer(modifier = Modifier.height(8.dp))
    PhaseBlock(
      label = strings.midPhase,
      color = HextechGold,
      body = if (lang == AppLanguage.ES) build.midGamePlanTh else build.midGamePlanEn,
    )
    Spacer(modifier = Modifier.height(8.dp))
    PhaseBlock(
      label = strings.latePhase,
      color = AdvantageEmerald,
      body = if (lang == AppLanguage.ES) build.lateGamePlanTh else build.lateGamePlanEn,
    )

    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
      onClick = onAskCoach,
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("analyzer_ask_coach_button"),
    ) {
      Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ArcaneCyan)
      Spacer(modifier = Modifier.width(8.dp))
      Text(strings.askCoachAboutMatchup)
    }
  }
}

@Composable
private fun PhaseBlock(label: String, color: Color, body: String) {
  val palette = LocalRiftPalette.current
  Surface(
    color = palette.surfaceHigh,
    shape = MaterialTheme.shapes.medium,
    border = minimalSurfaceBorder(color.copy(alpha = 0.4f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Text(text = label, style = MaterialTheme.typography.titleSmall, color = color)
      Spacer(modifier = Modifier.height(6.dp))
      Text(text = body, style = MaterialTheme.typography.bodyMedium)
    }
  }
}
