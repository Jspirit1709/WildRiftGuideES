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

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeDashboardScreen(
  state: HomeUiState,
  otaStatus: OtaCheckStatus = OtaCheckStatus.Idle,
  metaRefreshState: MetaRefreshState = MetaRefreshState.Idle,
  onSelectTierLane: (Lane?) -> Unit,
  onSelectMetaSortMode: (TopMetaSortMode) -> Unit = {},
  onSelectMetaServer: (MetaServerRegion) -> Unit = {},
  onRefreshMeta: () -> Unit = {},
  onOpenAnalyzer: (String?) -> Unit,
  onOpenChampionDetail: (String) -> Unit,
  onOpenChampions: () -> Unit = {},
  onOpenDraft: () -> Unit,
  onOpenCoach: () -> Unit,
  onOpenQuickScan: () -> Unit = {},
  onOpenPatchCenter: () -> Unit,
  onOpenSettings: () -> Unit,
  onCycleDarkTheme: () -> Unit = {},
  isOverlayHubRunning: Boolean = false,
  onToggleOverlayHub: () -> Unit = {},
) {
  val strings = LocalUiStrings.current
  val palette = LocalRiftPalette.current
  val isMiniMode = LocalInGameMiniMode.current
  val lang = state.preferences.language
  val activePatchVersion =
    state.preferences.activePatchLabel.ifBlank { state.activePatch?.version ?: "7.3f" }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("home_lazy_column"),
      contentPadding = PaddingValues(if (isMiniMode) 12.dp else 16.dp),
      verticalArrangement = Arrangement.spacedBy(if (isMiniMode) 10.dp else 14.dp),
    ) {
      // 1. Slim Top Status Strip (Patch + 1-Tap Dark Theme Cycle)
      item(key = "home_status_strip") {
        val hasOtaUpdate = otaStatus is OtaCheckStatus.UpdateReady
        val pillAccent = if (hasOtaUpdate) AdvantageEmerald else palette.textMuted
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = onOpenPatchCenter,
            shape = MaterialTheme.shapes.medium,
            color = palette.surface,
            border = minimalSurfaceBorder(if (hasOtaUpdate) AdvantageEmerald else null),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("home_active_patch_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = palette.primaryContainer,
                  border = minimalSurfaceBorder(palette.primary),
                ) {
                  Text(
                    text = "Patch $activePatchVersion",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryBright,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    maxLines = 1,
                  )
                }
                Text(
                  text =
                    when {
                      hasOtaUpdate ->
                        "OTA ${(otaStatus as OtaCheckStatus.UpdateReady).download.diff.incomingPatchVersion}"
                      lang == AppLanguage.TH -> "สถานะแพตช์ล่าสุด"
                      else -> "Latest Patch"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (hasOtaUpdate) AdvantageEmerald else palette.textMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = strings.patchCenterTitle,
                tint = pillAccent,
                modifier = Modifier.size(15.dp),
              )
            }
          }

          QuickThemeCycleShortcutTile(
            currentPreset = state.preferences.darkThemePreset,
            language = lang,
            onClick = onCycleDarkTheme,
            modifier = Modifier.testTag("home_theme_shortcut"),
          )
        }
      }

      // 2. Compact Primary Quick Actions (1v5 Analyzer + Floating Bubble Hub)
      item(key = "home_quick_actions") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = { onOpenAnalyzer(null) },
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
              ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier =
              Modifier.weight(1.15f)
                .minimumInteractiveComponentSize()
                .testTag("home_launch_analyzer_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Security,
              contentDescription = null,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (lang == AppLanguage.TH) "วิเคราะห์ 1v5" else "1v5 Analyzer",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            onClick = onToggleOverlayHub,
            shape = RoundedCornerShape(14.dp),
            color =
              if (isOverlayHubRunning) AdvantageEmerald.copy(alpha = 0.16f)
              else palette.surface,
            border =
              minimalSurfaceBorder(
                if (isOverlayHubRunning) AdvantageEmerald else palette.primary,
              ),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("home_overlay_hub_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = null,
                tint =
                  if (isOverlayHubRunning) AdvantageEmerald else palette.primaryBright,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (isOverlayHubRunning) {
                    if (lang == AppLanguage.TH) "ปิด Bubble" else "Stop Bubble"
                  } else {
                    if (lang == AppLanguage.TH) "Bubble ลอย" else "Bubble Hub"
                  },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color =
                  if (isOverlayHubRunning) AdvantageEmerald else palette.primaryBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // 3. Compact Favorites Quick Strip (only shown when user starred champions)
      if (state.favoriteChampions.isNotEmpty()) {
        item(key = "home_favorites_strip") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Default.Star,
                contentDescription = null,
                tint = HextechGold,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.favoritesTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
              )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(state.favoriteChampions, key = { it.id }) { fav ->
                HextechCard(
                  modifier = Modifier.width(172.dp).testTag("home_fav_${fav.id}"),
                  accentColor = HextechGold,
                  onClick = { onOpenChampionDetail(fav.id) },
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    ChampionCrestAvatar(champion = fav, size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = fav.displayName(lang),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      TierBadge(fav.tierRank)
                    }
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = palette.primaryContainer,
                      border = minimalSurfaceBorder(palette.primary),
                      onClick = { onOpenAnalyzer(fav.id) },
                      modifier =
                        Modifier.minimumInteractiveComponentSize()
                          .testTag("home_fav_analyze_${fav.id}"),
                    ) {
                      Text(
                        text = "1v5",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 4. Top 5 Ranked Meta & Win Rate Widget
      item(key = "home_top_meta_widget") {
        TopPlayedMetaWidget(
          entries = state.topPlayedMeta,
          selectedLane = state.selectedTierLane,
          selectedSortMode = state.selectedMetaSortMode,
          avgWinRatePct = state.topMetaAvgWinRatePct,
          avgPickRatePct = state.topMetaAvgPickRatePct,
          patchVersion = activePatchVersion,
          language = lang,
          selectedServer = state.selectedMetaServer,
          metaRefreshState = metaRefreshState,
          lastSyncedMs = state.lastMetaSyncMs,
          onSelectServer = onSelectMetaServer,
          onRefreshMeta = onRefreshMeta,
          onSelectLane = onSelectTierLane,
          onSelectSortMode = onSelectMetaSortMode,
          onOpenChampionDetail = onOpenChampionDetail,
          onOpenAnalyzer = { champId -> onOpenAnalyzer(champId) },
        )
      }

      // 5. Tier List & Win Rate Snapshot by Lane
      item(key = "home_tier_list_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.metaHighlightsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = onRefreshMeta,
              enabled = metaRefreshState !is MetaRefreshState.Refreshing,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("tierlist_refresh_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription =
                  if (lang == AppLanguage.TH) "รีเฟรช Tier List" else "Refresh Tier List",
                tint = palette.primaryBright,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = state.selectedTierLane == null,
                onClick = { onSelectTierLane(null) },
                label = { Text(if (lang == AppLanguage.TH) "ทุกเลน" else "All") },
              )
            }
            items(Lane.entries, key = { it.name }) { lane ->
              FilterChip(
                selected = state.selectedTierLane == lane,
                onClick = {
                  onSelectTierLane(if (state.selectedTierLane == lane) null else lane)
                },
                label = { Text(if (lang == AppLanguage.TH) lane.labelTh else lane.labelEn) },
              )
            }
          }
        }
      }

      items(state.topMetaChampions.take(8), key = { it.id }) { champ ->
        MetaChampionRowCard(
          champion = champ,
          language = lang,
          onOpenProfile = { onOpenChampionDetail(champ.id) },
          onAnalyzeClick = { onOpenAnalyzer(champ.id) },
        )
      }
    }
  }
}

@Composable
private fun QuickThemeCycleShortcutTile(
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
private fun MetaChampionRowCard(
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
