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

@Composable
fun DraftScreen(
  state: DraftUiState,
  onToggleAlly: (String) -> Unit,
  onToggleEnemy: (String) -> Unit,
  onSelectLane: (Lane) -> Unit,
  onSelectRole: (ChampionRole?) -> Unit,
  onClearDraft: () -> Unit,
  onOpenChampionDetail: (String) -> Unit = {},
  onSetMyChampion: (String) -> Unit = {},
) {
  val strings = LocalUiStrings.current
  val isMiniMode = LocalInGameMiniMode.current
  val lang = LocalUserPrefs.current.language

  var pickingAllies by remember { mutableStateOf(false) }
  var pickingEnemies by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding = PaddingValues(if (isMiniMode) 10.dp else 16.dp),
      verticalArrangement = Arrangement.spacedBy(if (isMiniMode) 9.dp else 14.dp),
    ) {
      // Allied & Enemy 5v5 Board
      item {
        HextechCard(accentColor = ArcaneCyan) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(text = strings.draftAlliesTitle, style = MaterialTheme.typography.titleMedium, color = ArcaneCyan)
            Row(verticalAlignment = Alignment.CenterVertically) {
              TextButton(
                onClick = { pickingAllies = true },
                modifier = Modifier.testTag("draft_pick_allies_button"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = ArcaneCyan)
                Spacer(modifier = Modifier.width(2.dp))
                Text(if (lang == AppLanguage.ES) "Seleccionar" else "Selección", color = ArcaneCyan)
              }
              if (state.allies.isNotEmpty() || state.enemies.isNotEmpty()) {
                TextButton(onClick = onClearDraft, modifier = Modifier.testTag("draft_clear_button")) {
                  Text(strings.clearAll, color = ThreatCrimson)
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          DraftFiveSlotRow(
            champions = state.allies,
            accent = ArcaneCyan,
            tagPrefix = "draft_ally",
            myChampionId = state.myChampionId,
            onSetMyChampion = onSetMyChampion,
            onOpenPicker = { pickingAllies = true },
            onOpenProfile = onOpenChampionDetail,
            onRemove = onToggleAlly,
          )
          if (state.allies.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) "Toca ★ para establecer Mi Campeón (sincroniza con Coach / Analyzer / Overlay)"
                else "Toque ★ para configurar Mi campeón (se sincroniza con Entrenador/Analizador/Superposición)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.draftEnemiesTitle,
              style = MaterialTheme.typography.titleMedium,
              color = ThreatCrimson,
            )
            TextButton(
              onClick = { pickingEnemies = true },
              modifier = Modifier.testTag("draft_pick_enemies_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = ThreatCrimson)
              Spacer(modifier = Modifier.width(2.dp))
              Text(if (lang == AppLanguage.ES) "Seleccionar" else "Selección", color = ThreatCrimson)
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          DraftFiveSlotRow(
            champions = state.enemies,
            accent = ThreatCrimson,
            tagPrefix = "draft_enemy",
            onOpenPicker = { pickingEnemies = true },
            onOpenProfile = onOpenChampionDetail,
            onRemove = onToggleEnemy,
          )
        }
      }

      // Intended Lane & Role Filter (clean single-line horizontal rails)
      item {
        HextechCard {
          Text(
            text =
              if (lang == AppLanguage.ES) "Línea y rol deseados"
              else "Carril y función previstos",
            style = MaterialTheme.typography.titleSmall,
          )
          Spacer(modifier = Modifier.height(6.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Lane.entries, key = { it.name }) { lane ->
              FilterChip(
                selected = state.intendedLane == lane,
                onClick = { onSelectLane(lane) },
                label = { Text(if (lang == AppLanguage.ES) lane.labelES else lane.labelEn) },
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = state.preferredRole == null,
                onClick = { onSelectRole(null) },
                label = { Text(if (lang == AppLanguage.ES) "Cualquier rol" else "Cualquier rol") },
              )
            }
            items(ChampionRole.entries, key = { it.name }) { role ->
              FilterChip(
                selected = state.preferredRole == role,
                onClick = {
                  onSelectRole(if (state.preferredRole == role) null else role)
                },
                label = { Text(if (lang == AppLanguage.ES) role.labelES else role.labelEn) },
              )
            }
          }
        }
      }

      // Draft Analysis Report
      state.report?.let { report ->
        if (report.warnings.isNotEmpty()) {
          item {
            HextechCard(accentColor = WarningAmber) {
              Text(text = strings.draftWarningsTitle, style = MaterialTheme.typography.titleMedium, color = WarningAmber)
              Spacer(modifier = Modifier.height(6.dp))
              report.warnings.forEach { w ->
                Row(
                  modifier = Modifier.padding(vertical = 3.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (w.severityCritical) ThreatCrimson else WarningAmber,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Column {
                    Text(text = w.title(lang), style = MaterialTheme.typography.titleSmall)
                    Text(
                      text = w.detail(lang),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        item {
          HextechCard(accentColor = HextechGold) {
            Text(text = strings.draftBalanceTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                "AD ${report.physicalSharePct}%  •  AP ${report.magicSharePct}%  •  Hybrid/True ${report.trueHybridSharePct}%",
              style = MaterialTheme.typography.labelLarge,
              color = HextechGold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TacticalMeterBar(
                  label = if (lang == AppLanguage.ES) "Vanguardia" else "Primera línea",
                  valuePercent = report.frontlineScore,
                  barColor = HextechGold,
                  modifier = Modifier.weight(1f),
                )
                TacticalMeterBar(
                  label = if (lang == AppLanguage.ES) "Control (CC)" else "Control de multitudes",
                  valuePercent = report.ccScore,
                  barColor = SkillViolet,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TacticalMeterBar(
                  label = if (lang == AppLanguage.ES) "Iniciación" else "Participar",
                  valuePercent = report.engageScore,
                  barColor = ThreatCrimson,
                  modifier = Modifier.weight(1f),
                )
                TacticalMeterBar(
                  label = if (lang == AppLanguage.ES) "Desenganche" else "Desenganchar",
                  valuePercent = report.disengageScore,
                  barColor = ArcaneCyan,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TacticalMeterBar(
                  label = if (lang == AppLanguage.ES) "Teamfight" else "Pelea en equipo",
                  valuePercent = report.teamfightScore,
                  barColor = AdvantageEmerald,
                  modifier = Modifier.weight(1f),
                )
                TacticalMeterBar(
                  label = if (lang == AppLanguage.ES) "Split-push" else "Empuje dividido",
                  valuePercent = report.splitPushScore,
                  barColor = WarningAmber,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        item {
          Text(text = strings.draftSuggestionsTitle, style = MaterialTheme.typography.titleMedium)
        }

        items(report.recommendedPicks, key = { it.champion.id }) { suggestion ->
          HextechCard(
            accentColor = AdvantageEmerald,
            modifier = Modifier.testTag("draft_suggestion_${suggestion.champion.id}"),
            onClick = { onToggleAlly(suggestion.champion.id) },
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              ChampionCrestAvatar(
                champion = suggestion.champion,
                size = 42.dp,
                onClick = { onOpenChampionDetail(suggestion.champion.id) },
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = suggestion.champion.displayName(lang),
                    style = MaterialTheme.typography.titleMedium,
                  )
                  TierBadge(suggestion.champion.tierRank)
                }
                Text(
                  text = suggestion.reason(lang),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "${suggestion.totalScore}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AdvantageEmerald,
              )
            }
          }
        }

        if (report.teamNeedPicks.isNotEmpty()) {
          item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) "Picks de teamfight y roles faltantes"
                else "Teamfight y selecciones de roles faltantes",
              style = MaterialTheme.typography.titleMedium,
              color = SkillViolet,
            )
          }
          items(report.teamNeedPicks, key = { "need_${it.champion.id}" }) { pick ->
            HextechCard(
              accentColor = SkillViolet,
              modifier = Modifier.testTag("draft_team_need_${pick.champion.id}"),
              onClick = { onToggleAlly(pick.champion.id) },
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                ChampionCrestAvatar(
                  champion = pick.champion,
                  size = 40.dp,
                  onClick = { onOpenChampionDetail(pick.champion.id) },
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = pick.champion.displayName(lang),
                      style = MaterialTheme.typography.titleSmall,
                    )
                    TierBadge(pick.champion.tierRank)
                  }
                  Text(
                    text = pick.reason(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = SkillViolet,
                  )
                }
                Text(
                  text = "${pick.totalScore}%",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = SkillViolet,
                )
              }
            }
          }
        }

        if (report.laneCounterPicks.isNotEmpty()) {
          item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) "Counters por línea rival"
                else "Contadores de carriles enemigos (por carril)",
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
                  text = if (lang == AppLanguage.ES) group.lane.labelES else group.lane.labelEn,
                  style = MaterialTheme.typography.titleSmall,
                  color = HextechGold,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = if (lang == AppLanguage.ES) "vs" else "frente a",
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

@Composable
private fun DraftFiveSlotRow(
  champions: List<ChampionData>,
  accent: Color,
  tagPrefix: String,
  myChampionId: String? = null,
  onSetMyChampion: ((String) -> Unit)? = null,
  onOpenPicker: () -> Unit,
  onOpenProfile: (String) -> Unit,
  onRemove: (String) -> Unit,
) {
  val isMiniMode = LocalInGameMiniMode.current
  val palette = LocalRiftPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(if (isMiniMode) 4.dp else 8.dp),
  ) {
    for (i in 0 until 5) {
      val champ = champions.getOrNull(i)
      val isMe = champ != null && onSetMyChampion != null && champ.id == myChampionId
      val slotAccent = if (isMe) HextechGold else accent
      Surface(
        modifier =
          Modifier.weight(1f)
            .height(if (isMiniMode) 58.dp else 68.dp)
            .clip(MaterialTheme.shapes.small)
            .then(if (champ == null) Modifier.clickable(onClick = onOpenPicker) else Modifier)
            .testTag("${tagPrefix}_slot_$i"),
        color =
          if (champ != null) slotAccent.copy(alpha = if (isMe) 0.22f else 0.14f)
          else palette.surfaceHigh,
        border =
          minimalSurfaceBorder(
            if (champ != null) slotAccent.copy(alpha = if (isMe) 0.85f else 0.55f) else palette.outline
          ),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(3.dp)) {
          if (champ != null) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier =
                Modifier.fillMaxSize()
                  .clip(MaterialTheme.shapes.small)
                  .clickable { onOpenProfile(champ.id) }
                  .padding(top = 4.dp)
                  .testTag("${tagPrefix}_profile_$i"),
            ) {
              ChampionCrestAvatar(champion = champ, size = 32.dp)
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = champ.nameEn,
                style = MaterialTheme.typography.labelSmall,
                color = if (isMe) HextechGold else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (onSetMyChampion != null) {
              Box(
                modifier =
                  Modifier.align(Alignment.TopStart)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(
                      if (isMe) HextechGold.copy(alpha = 0.9f)
                      else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    )
                    .clickable { onSetMyChampion(champ.id) }
                    .testTag("${tagPrefix}_set_me_$i"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Default.Star,
                  contentDescription = "Set My Champion",
                  tint = if (isMe) MaterialTheme.colorScheme.surface else HextechGold,
                  modifier = Modifier.size(12.dp),
                )
              }
            }
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .size(20.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                  .clickable { onRemove(champ.id) }
                  .testTag("${tagPrefix}_remove_$i"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Default.Close,
                contentDescription = "Remove",
                tint = accent,
                modifier = Modifier.size(12.dp),
              )
            }
          } else {
            Icon(
              Icons.Default.Add,
              contentDescription = "Add",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
