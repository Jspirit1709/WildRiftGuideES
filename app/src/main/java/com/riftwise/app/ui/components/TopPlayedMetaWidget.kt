package com.riftwise.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.remote.MetaRefreshState
import com.riftwise.app.data.remote.MetaServerRegion
import com.riftwise.app.domain.TopMetaChampionEntry
import com.riftwise.app.domain.TopMetaSortMode
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.HextechNavy
import com.riftwise.app.ui.theme.HextechObsidian
import com.riftwise.app.ui.theme.HextechOutline
import com.riftwise.app.ui.theme.HextechSurface
import com.riftwise.app.ui.theme.HextechSurfaceHigh
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.TextMutedLight
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopPlayedMetaWidget(
  entries: List<TopMetaChampionEntry>,
  selectedLane: Lane?,
  selectedSortMode: TopMetaSortMode,
  avgWinRatePct: Double,
  avgPickRatePct: Double,
  patchVersion: String,
  language: AppLanguage,
  selectedServer: MetaServerRegion = MetaServerRegion.CN_DIAMOND_PLUS,
  metaRefreshState: MetaRefreshState = MetaRefreshState.Idle,
  lastSyncedMs: Long = 0L,
  onSelectServer: (MetaServerRegion) -> Unit = {},
  onRefreshMeta: () -> Unit = {},
  onSelectLane: (Lane?) -> Unit,
  onSelectSortMode: (TopMetaSortMode) -> Unit,
  onOpenChampionDetail: (String) -> Unit,
  onOpenAnalyzer: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isMiniMode = LocalInGameMiniMode.current
  val palette = LocalRiftPalette.current
  var expandedChampionId by remember { mutableStateOf<String?>(null) }
  var serverMenuExpanded by remember { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.large,
    color = palette.surface,
    tonalElevation = 0.dp,
    border = minimalSurfaceBorder(palette.primary),
    modifier = modifier.fillMaxWidth().testTag("top_played_meta_widget"),
  ) {
    Column(
      modifier = Modifier.padding(if (isMiniMode) 11.dp else 16.dp),
      verticalArrangement = Arrangement.spacedBy(if (isMiniMode) 9.dp else 12.dp),
    ) {
      // Widget Header + Patch Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = palette.surfaceHigh,
            border = minimalSurfaceBorder(palette.primary),
            modifier = Modifier.size(if (isMiniMode) 30.dp else 34.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Leaderboard,
                contentDescription = null,
                tint = palette.primaryBright,
                modifier = Modifier.size(if (isMiniMode) 16.dp else 18.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (language == AppLanguage.ES) "Top 5 meta clasificatoria"
                else "Top 5 meta clasificados",
              style =
                if (isMiniMode) MaterialTheme.typography.titleSmall
                else MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = palette.primaryBright,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (language == AppLanguage.ES) "Win Rate • Tier • Pick/Ban"
                else "Tasa de victorias • Nivel • Seleccionar/Banear",
              style = MaterialTheme.typography.labelSmall,
              color = TextMutedLight,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(6.dp))
        PatchBadgePill(
          patchVersion = patchVersion,
          sourceLabel = selectedServer.shortLabel,
        )
      }

      // Per-Server Live Data Selector + Refresh Control
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(modifier = Modifier.weight(1f)) {
            Surface(
              onClick = { serverMenuExpanded = true },
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(palette.secondary),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("meta_server_selector_chip"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Public,
                  contentDescription = null,
                  tint = palette.secondary,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text =
                    if (language == AppLanguage.ES) selectedServer.labelES
                    else selectedServer.labelEn,
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.secondary,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Icon(
                  imageVector = Icons.Default.ArrowDropDown,
                  contentDescription = "Select Server",
                  tint = palette.secondary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            DropdownMenu(
              expanded = serverMenuExpanded,
              onDismissRequest = { serverMenuExpanded = false },
            ) {
              MetaServerRegion.entries.forEach { server ->
                val isSelected = server == selectedServer
                DropdownMenuItem(
                  text = {
                    Text(
                      text = if (language == AppLanguage.ES) server.labelES else server.labelEn,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                      color = if (isSelected) ArcaneCyan else MaterialTheme.colorScheme.onSurface,
                    )
                  },
                  trailingIcon =
                    if (isSelected) {
                      {
                        Icon(
                          Icons.Default.Check,
                          contentDescription = null,
                          tint = ArcaneCyan,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    } else null,
                  onClick = {
                    onSelectServer(server)
                    serverMenuExpanded = false
                  },
                  modifier = Modifier.testTag("meta_server_option_${server.name}"),
                )
              }
            }
          }

          val isRefreshing = metaRefreshState is MetaRefreshState.Refreshing
          Surface(
            onClick = { if (!isRefreshing) onRefreshMeta() },
            shape = RoundedCornerShape(10.dp),
            color = palette.surfaceHigh,
            border = minimalSurfaceBorder(AdvantageEmerald),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("meta_refresh_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (isRefreshing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = AdvantageEmerald,
                )
              } else {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = if (language == AppLanguage.ES) "Actualizar estadísticas meta" else "Actualizar metaestadísticas",
                  tint = AdvantageEmerald,
                  modifier = Modifier.size(15.dp),
                )
              }
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text =
                  when {
                    isRefreshing && language == AppLanguage.ES -> "Sincronizando"
                    isRefreshing -> "Syncing"
                    language == AppLanguage.ES -> "Actualizar"
                    else -> "Actualizar"
                  },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = AdvantageEmerald,
                maxLines = 1,
              )
            }
          }
        }

        val statusInfo: Pair<String, Color> =
          when (metaRefreshState) {
            is MetaRefreshState.Refreshing ->
              (if (language == AppLanguage.ES) "Sincronizando estadísticas de ${metaRefreshState.server.shortLabel} (Parche $patchVersion)..."
              else "Sincronizando estadísticas clasificadas de ${metaRefreshState.server.shortLabel} (parche $patchVersion)...") to ArcaneCyan
            is MetaRefreshState.Synced -> {
              val timeStr =
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(metaRefreshState.syncedAtMs))
              "${metaRefreshState.note} • Patch ${metaRefreshState.patchVersion} ($timeStr)" to AdvantageEmerald
            }
            is MetaRefreshState.Failed ->
              metaRefreshState.message to ThreatCrimson
            MetaRefreshState.Idle -> {
              if (lastSyncedMs > 0L) {
                val timeStr =
                  SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(lastSyncedMs))
                (if (language == AppLanguage.ES) "Sincronizado $timeStr • ${selectedServer.shortLabel} • Parche $patchVersion"
                else "Sincronizado $timeStr • ${selectedServer.shortLabel} • Parche $patchVersion") to TextMutedLight
              } else {
                (if (language == AppLanguage.ES) "Matriz del parche $patchVersion • Toca Actualizar para sincronizar ${selectedServer.shortLabel}"
                else "Matriz de parche $patchVersion • Toque Actualizar para sincronizar ${selectedServer.shortLabel}") to TextMutedLight
              }
            }
          }
        Text(
          text = statusInfo.first,
          style = MaterialTheme.typography.labelSmall,
          color = statusInfo.second,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 2.dp).testTag("meta_refresh_status"),
        )
      }

      // Metric Mode Pill Bar + Aggregate Stats Summary
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        TopMetaSortMode.entries.forEach { mode ->
          val selected = selectedSortMode == mode
          FilterChip(
            selected = selected,
            onClick = { onSelectSortMode(mode) },
            modifier = Modifier.testTag("top_meta_sort_${mode.name}"),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = palette.primaryContainer,
                selectedLabelColor = palette.primaryBright,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = palette.outline.copy(alpha = 0.55f),
                selectedBorderColor = palette.primary.copy(alpha = 0.78f),
                selectedBorderWidth = 1.dp,
              ),
            label = {
              Text(
                text = if (language == AppLanguage.ES) mode.labelES else mode.labelEn,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
              )
            },
          )
        }
      }

      if (entries.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MetricSummaryMiniPill(
            label = if (language == AppLanguage.ES) "WR prom. Top 5" else "Top 5 promedio WR",
            value = "${"%.1f".format(avgWinRatePct)}%",
            accent = AdvantageEmerald,
            modifier = Modifier.weight(1f),
          )
          MetricSummaryMiniPill(
            label = if (language == AppLanguage.ES) "PR prom. Top 5" else "Top 5 promedio de relaciones públicas",
            value = "${"%.1f".format(avgPickRatePct)}%",
            accent = ArcaneCyan,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Lane Filter Rail (synchronized with Home Meta Tier Lane filter)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
          val allSelected = selectedLane == null
          FilterChip(
            selected = allSelected,
            onClick = { onSelectLane(null) },
            modifier = Modifier.testTag("top_meta_lane_ALL"),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = palette.primaryContainer,
                selectedLabelColor = palette.primaryBright,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = allSelected,
                borderColor = palette.outline.copy(alpha = 0.55f),
                selectedBorderColor = palette.primary.copy(alpha = 0.78f),
                selectedBorderWidth = 1.dp,
              ),
            label = {
              Text(
                text = if (language == AppLanguage.ES) "Todas" else "Todos",
                style = MaterialTheme.typography.labelMedium,
              )
            },
          )
        }
        items(Lane.entries, key = { "top_lane_${it.name}" }) { lane ->
          val laneSelected = selectedLane == lane
          FilterChip(
            selected = laneSelected,
            onClick = { onSelectLane(if (laneSelected) null else lane) },
            modifier = Modifier.testTag("top_meta_lane_${lane.name}"),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = palette.primaryContainer,
                selectedLabelColor = palette.primaryBright,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = laneSelected,
                borderColor = palette.outline.copy(alpha = 0.55f),
                selectedBorderColor = palette.primary.copy(alpha = 0.78f),
                selectedBorderWidth = 1.dp,
              ),
            label = {
              Text(
                text = if (language == AppLanguage.ES) lane.labelES else lane.labelEn,
                style = MaterialTheme.typography.labelMedium,
              )
            },
          )
        }
      }

      if (entries.isEmpty()) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(),
          modifier = Modifier.fillMaxWidth().testTag("top_meta_empty_state"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.EmojiEvents,
              contentDescription = null,
              tint = palette.primary,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text =
                if (language == AppLanguage.ES) "No hay datos de meta para esta línea"
                else "No hay metadatos clasificados que coincidan con este filtro de carril",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = { onSelectLane(null) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text(if (language == AppLanguage.ES) "Mostrar todas las líneas" else "Mostrar todos los carriles")
            }
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          entries.forEach { entry ->
            val isExpanded = expandedChampionId == entry.champion.id
            TopMetaChampionRow(
              entry = entry,
              isExpanded = isExpanded,
              isMiniMode = isMiniMode,
              language = language,
              onToggleExpand = {
                expandedChampionId = if (isExpanded) null else entry.champion.id
              },
              onOpenKit = { onOpenChampionDetail(entry.champion.id) },
              onOpenAnalyzer = { onOpenAnalyzer(entry.champion.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MetricSummaryMiniPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = palette.surfaceHigh,
    border = minimalSurfaceBorder(accent),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopMetaChampionRow(
  entry: TopMetaChampionEntry,
  isExpanded: Boolean,
  isMiniMode: Boolean,
  language: AppLanguage,
  onToggleExpand: () -> Unit,
  onOpenKit: () -> Unit,
  onOpenAnalyzer: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val champ = entry.champion
  val rankColor =
    when (entry.rank) {
      1 -> palette.primaryBright
      2 -> ArcaneCyan
      3 -> SkillViolet
      else -> TextMutedLight
    }
  val wrColor =
    when {
      champ.winRatePct >= 52.0 -> AdvantageEmerald
      champ.winRatePct >= 50.0 -> HextechGoldBright
      else -> ThreatCrimson
    }

  Surface(
    onClick = onToggleExpand,
    shape = MaterialTheme.shapes.medium,
    color = if (entry.rank == 1) palette.surfaceHighest else palette.surfaceHigh,
    border = minimalSurfaceBorder(if (entry.rank == 1) palette.primary else null),
    modifier =
      Modifier.fillMaxWidth()
        .testTag("top_meta_row_${champ.id}"),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Rank Pill (#1..#5)
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = palette.surfaceNavy,
          border = minimalSurfaceBorder(rankColor),
          modifier = Modifier.width(34.dp),
        ) {
          Box(
            modifier = Modifier.padding(vertical = 5.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "#${entry.rank}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = rankColor,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))

        ChampionCrestAvatar(
          champion = champ,
          size = if (isMiniMode) 34.dp else 40.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = champ.displayName(language),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            TierBadge(champ.tierRank)
          }
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DamageTypeBadge(champ.damageType, language)
            Text(
              text =
                champ.lanes.joinToString("/") {
                  if (language == AppLanguage.ES) it.labelES else it.labelEn
                },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (entry.personalGames > 0 && entry.personalWinRatePct != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = AdvantageEmerald.copy(alpha = 0.14f),
              modifier = Modifier.testTag("top_meta_personal_${champ.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Person,
                  contentDescription = null,
                  tint = AdvantageEmerald,
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text =
                    if (language == AppLanguage.ES) {
                      "Tú: ${entry.personalGames}P • ${entry.personalWinRatePct}% WR"
                    } else {
                      "You: ${entry.personalGames}G • ${entry.personalWinRatePct}% WR"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = AdvantageEmerald,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Surface(
            onClick = onOpenAnalyzer,
            shape = RoundedCornerShape(8.dp),
            color = palette.primaryContainer,
            border = minimalSurfaceBorder(palette.primary),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("top_meta_analyze_${champ.id}"),
          ) {
            Text(
              text = "1v5",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = palette.primaryBright,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
          Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpanded) "Collapse meta row" else "Expandir metafila",
            tint = palette.textMuted,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(7.dp))

      // Proportional WinRate + PickRate + BanRate telemetry bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "WR ${"%.1f".format(champ.winRatePct)}%",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = wrColor,
            )
            Text(
              text = "PR ${"%.1f".format(champ.pickRatePct)}%",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = ArcaneCyan,
            )
            Text(
              text = "BR ${"%.1f".format(champ.banRatePct)}%",
              style = MaterialTheme.typography.labelSmall,
              color = if (champ.banRatePct >= 15.0) ThreatCrimson else WarningAmber,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            val wrProgress = ((champ.winRatePct - 42.0) / 16.0).toFloat().coerceIn(0.08f, 1f)
            val prProgress = (champ.pickRatePct / 28.0).toFloat().coerceIn(0.08f, 1f)
            LinearProgressIndicator(
              progress = { wrProgress },
              color = wrColor,
              trackColor = wrColor.copy(alpha = 0.16f),
              modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(4.dp)),
            )
            LinearProgressIndicator(
              progress = { prProgress },
              color = ArcaneCyan,
              trackColor = ArcaneCyan.copy(alpha = 0.16f),
              modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(4.dp)),
            )
          }
        }
      }

      AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .padding(top = 8.dp)
              .testTag("top_meta_expand_${champ.id}"),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          HorizontalDivider(color = HextechOutline.copy(alpha = 0.6f))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            PhaseScoreChip(
              label = if (language == AppLanguage.ES) "Temprano" else "Temprano",
              score = champ.earlyPower,
            )
            PhaseScoreChip(
              label = if (language == AppLanguage.ES) "Medio" else "Medio",
              score = champ.midPower,
            )
            PhaseScoreChip(
              label = if (language == AppLanguage.ES) "Tardío" else "Tarde",
              score = champ.latePower,
            )
            PhaseScoreChip(
              label = if (language == AppLanguage.ES) "CC" else "CC",
              score = champ.ccRating,
            )
          }
          champ.strengths(language).firstOrNull()?.let { strength ->
            Text(
              text = "• $strength",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (language == AppLanguage.ES) {
                  "Dificultad ${champ.difficulty}/3 • Parche ${champ.patchVersion}"
                } else {
                  "Difficulty ${champ.difficulty}/3 • Patch ${champ.patchVersion}"
                },
              style = MaterialTheme.typography.labelSmall,
              color = TextMutedLight,
            )
            OutlinedButton(
              onClick = onOpenKit,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("top_meta_kit_${champ.id}"),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text(
                text = if (language == AppLanguage.ES) "Ver kit" else "Ver kit",
                style = MaterialTheme.typography.labelMedium,
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PhaseScoreChip(label: String, score: Int) {
  val palette = LocalRiftPalette.current
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = palette.surfaceNavy,
    border = minimalSurfaceBorder(),
  ) {
    Text(
      text = "$label $score/10",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}
