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
import com.riftwise.app.domain.engine.TopMetaChampionEntry
import com.riftwise.app.domain.engine.TopMetaSortMode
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
                if (language == AppLanguage.TH) "Top 5 เมต้า & Tier List"
                else "Top 5 Ranked Meta",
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
                if (language == AppLanguage.TH) "สถิติ Win Rate • Pick • Ban แรงก์"
                else "Win Rate • Tier • Pick/Ban",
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
                    if (language == AppLanguage.TH) selectedServer.labelTh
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
                      text = if (language == AppLanguage.TH) server.labelTh else server.labelEn,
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
                  contentDescription = if (language == AppLanguage.TH) "รีเฟรชข้อมูลเมต้า" else "Refresh Meta Stats",
                  tint = AdvantageEmerald,
                  modifier = Modifier.size(15.dp),
                )
              }
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text =
                  when {
                    isRefreshing && language == AppLanguage.TH -> "กำลังซิงค์"
                    isRefreshing -> "Syncing"
                    language == AppLanguage.TH -> "รีเฟรช"
                    else -> "Refresh"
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
              (if (language == AppLanguage.TH) "กำลังดึงสถิติ ${metaRefreshState.server.shortLabel} (Patch $patchVersion)..."
              else "Syncing ${metaRefreshState.server.shortLabel} ranked stats (Patch $patchVersion)...") to ArcaneCyan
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
                (if (language == AppLanguage.TH) "ซิงค์ล่าสุด $timeStr • ${selectedServer.shortLabel} • Patch $patchVersion"
                else "Synced $timeStr • ${selectedServer.shortLabel} • Patch $patchVersion") to TextMutedLight
              } else {
                (if (language == AppLanguage.TH) "ฐานข้อมูล Patch $patchVersion • กดรีเฟรชเพื่อซิงค์สถิติ ${selectedServer.shortLabel}"
                else "Patch $patchVersion matrix • Tap Refresh to sync ${selectedServer.shortLabel}") to TextMutedLight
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
                selectedContainerColor = HextechGold.copy(alpha = 0.22f),
                selectedLabelColor = HextechGoldBright,
              ),
            label = {
              Text(
                text = if (language == AppLanguage.TH) mode.labelTh else mode.labelEn,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
              )
            },
          )
        }
      }

