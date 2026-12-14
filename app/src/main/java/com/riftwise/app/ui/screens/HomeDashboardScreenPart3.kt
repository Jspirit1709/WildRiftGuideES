package com.riftwise.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.remote.MetaRefreshState
import com.riftwise.app.data.remote.MetaServerRegion
import com.riftwise.app.data.remote.OtaCheckStatus
import com.riftwise.app.domain.engine.TopMetaSortMode
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.DamageTypeBadge
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.TierBadge
import com.riftwise.app.ui.components.TopPlayedMetaWidget
import com.riftwise.app.ui.components.WinRatePillsRow
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.theme.riftPaletteFor
import com.riftwise.app.ui.viewmodel.HomeUiState


@Composable
internal fun QuickThemeCycleShortcutTile(
  currentPreset: AppDarkThemePreset,
  language: AppLanguage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.medium,
    color = palette.surface,
    border = minimalSurfaceBorder(palette.primary),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Icon(
        imageVector = Icons.Default.Palette,
        contentDescription = if (language == AppLanguage.TH) "สลับธีมมืด" else "Switch dark theme",
        tint = palette.primaryBright,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = currentPreset.shortLabel(language),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary,
        maxLines = 1,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        AppDarkThemePreset.entries.forEach { preset ->
          val dotPalette = riftPaletteFor(preset)
          val active = preset == currentPreset
          Box(
            modifier =
              Modifier.size(if (active) 7.dp else 5.dp)
                .clip(CircleShape)
                .background(if (active) dotPalette.primaryBright else palette.surfaceHighest)
          )
        }
      }
    }
  }
}

@Composable
internal fun MetaChampionRowCard(
  champion: ChampionData,
  language: AppLanguage,
  onOpenProfile: () -> Unit,
  onAnalyzeClick: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  HextechCard(
    modifier = Modifier.fillMaxWidth().testTag("meta_champ_${champion.id}"),
    onClick = onOpenProfile,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ChampionCrestAvatar(champion = champion, size = 38.dp)
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = champion.displayName(language),
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          TierBadge(champion.tierRank)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          DamageTypeBadge(champion.damageType, language)
          Text(
            text =
              champion.lanes.joinToString("/") {
                if (language == AppLanguage.TH) it.labelTh else it.labelEn
              },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        WinRatePillsRow(champion = champion, language = language)
      }
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        onClick = onAnalyzeClick,
        shape = RoundedCornerShape(10.dp),
        color = palette.primaryContainer,
        border = minimalSurfaceBorder(palette.primary),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_analyze_${champion.id}"),
      ) {
        Text(
          text = "1v5",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = palette.primaryBright,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }
}
