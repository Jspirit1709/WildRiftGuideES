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



      if (entries.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MetricSummaryMiniPill(
            label = if (language == AppLanguage.TH) "Top 5 เฉลี่ย WR" else "Top 5 Avg WR",
            value = "${"%.1f".format(avgWinRatePct)}%",
            accent = AdvantageEmerald,
            modifier = Modifier.weight(1f),
          )
          MetricSummaryMiniPill(
            label = if (language == AppLanguage.TH) "เฉลี่ย Pick Rate" else "Top 5 Avg PR",
            value = "${"%.1f".format(avgPickRatePct)}%",
            accent = ArcaneCyan,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Lane Filter Rail (synchronized with Home Meta Tier Lane filter)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
          FilterChip(
            selected = selectedLane == null,
            onClick = { onSelectLane(null) },
            modifier = Modifier.testTag("top_meta_lane_ALL"),
            label = {
              Text(
                text = if (language == AppLanguage.TH) "ทุกเลน" else "All",
                style = MaterialTheme.typography.labelMedium,
              )
            },
          )
        }
        items(Lane.entries, key = { "top_lane_${it.name}" }) { lane ->
          FilterChip(
            selected = selectedLane == lane,
            onClick = { onSelectLane(if (selectedLane == lane) null else lane) },
            modifier = Modifier.testTag("top_meta_lane_${lane.name}"),
            label = {
              Text(
                text = if (language == AppLanguage.TH) lane.labelTh else lane.labelEn,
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
              tint = HextechGold,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text =
                if (language == AppLanguage.TH) "ไม่พบข้อมูล Ranked Meta ในเลนนี้"
                else "No Ranked Meta data matched this lane filter",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = { onSelectLane(null) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text(if (language == AppLanguage.TH) "แสดงทุกเลน" else "Show All Lanes")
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

