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


@Composable
internal fun TopMetaChampionRow(
  entry: TopMetaChampionEntry,
  isExpanded: Boolean,
  isMiniMode: Boolean,
  language: AppLanguage,
  onToggleExpand: () -> Unit,
  onOpenKit: () -> Unit,
  onOpenAnalyzer: () -> Unit,
) {
  val champ = entry.champion
  val rankColor =
    when (entry.rank) {
      1 -> HextechGoldBright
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

  val palette = LocalRiftPalette.current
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
                  if (language == AppLanguage.TH) it.labelTh else it.labelEn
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
                    if (language == AppLanguage.TH) {
                      "คุณเล่น ${entry.personalGames} เกม (${entry.personalWinRatePct}% WR)"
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
            contentDescription = if (isExpanded) "Collapse meta row" else "Expand meta row",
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
              label = if (language == AppLanguage.TH) "ต้นเกม" else "Early",
              score = champ.earlyPower,
            )
            PhaseScoreChip(
              label = if (language == AppLanguage.TH) "กลางเกม" else "Mid",
              score = champ.midPower,
            )
            PhaseScoreChip(
              label = if (language == AppLanguage.TH) "ท้ายเกม" else "Late",
              score = champ.latePower,
            )
            PhaseScoreChip(
              label = if (language == AppLanguage.TH) "CC" else "CC",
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
                if (language == AppLanguage.TH) {
                  "ความยาก ${champ.difficulty}/3 • แพตช์ ${champ.patchVersion}"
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
                text = if (language == AppLanguage.TH) "ดูสกิล & บิลด์" else "View Kit",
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

