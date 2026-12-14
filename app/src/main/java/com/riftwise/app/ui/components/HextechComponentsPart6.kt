package com.riftwise.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.TierRank
import com.riftwise.app.data.model.isTier3Boot
import com.riftwise.app.data.remote.DDragonIconResolver
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.HextechSurface
import com.riftwise.app.ui.theme.HextechSurfaceHigh
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import java.util.Locale


@Composable
fun TacticalMeterBar(
  label: String,
  valuePercent: Int,
  barColor: Color,
  trailingLabel: String = "$valuePercent%",
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = trailingLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = barColor,
      )
    }
    Spacer(modifier = Modifier.height(5.dp))
    LinearProgressIndicator(
      progress = { (valuePercent.coerceIn(0, 100)) / 100f },
      modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
      color = barColor,
      trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
  }
}

@Composable
fun PatchBadgePill(patchVersion: String, sourceLabel: String) {
  val palette = LocalRiftPalette.current
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = palette.surfaceHigh,
    border = minimalSurfaceBorder(palette.primary),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier.size(6.dp).clip(CircleShape).background(AdvantageEmerald)
      )
      Text(
        text = "Patch $patchVersion • $sourceLabel",
        style = MaterialTheme.typography.labelSmall,
        color = palette.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChampionPickerBottomSheet(
  title: String,
  champions: List<ChampionData>,
  selectedIds: Set<String>,
  disabledIds: Set<String> = emptySet(),
  language: AppLanguage,
  onSelectChampion: (ChampionData) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalUiStrings.current
  var query by remember { mutableStateOf("") }
  var selectedLane by remember { mutableStateOf<Lane?>(null) }

  val filtered =
    remember(champions, query, selectedLane) {
      champions.filter { champ ->
        val matchesQ =
          query.isBlank() ||
            champ.nameEn.contains(query.trim(), ignoreCase = true) ||
            champ.nameTh.contains(query.trim(), ignoreCase = true)
        val matchesLane = selectedLane == null || selectedLane in champ.lanes
        matchesQ && matchesLane
      }
    }

  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    ProvideSafeTextToolbar {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_picker_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth().testTag("picker_search_input"),
        placeholder = { Text(strings.searchChampionHint) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
      )

      Spacer(modifier = Modifier.height(8.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FilterChip(
          selected = selectedLane == null,
          onClick = { selectedLane = null },
          label = { Text(if (language == AppLanguage.TH) "ทุกเลน" else "All Lanes") },
        )
        Lane.entries.forEach { lane ->
          FilterChip(
            selected = selectedLane == lane,
            onClick = { selectedLane = if (selectedLane == lane) null else lane },
            label = { Text(if (language == AppLanguage.TH) lane.labelTh else lane.labelEn) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = HextechGold.copy(alpha = 0.25f),
                selectedLabelColor = HextechGoldBright,
              ),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filtered, key = { it.id }) { champ ->
          val isSelected = champ.id in selectedIds
          val isDisabled = champ.id in disabledIds
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(enabled = !isDisabled) { onSelectChampion(champ) }
                .testTag("picker_champ_${champ.id}"),
            color =
              when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                isDisabled -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
              },
            border = minimalSurfaceBorder(if (isSelected) MaterialTheme.colorScheme.primary else null),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ChampionCrestAvatar(champion = champ, size = 42.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = champ.displayName(language),
                    style = MaterialTheme.typography.titleSmall,
                    color =
                      if (isDisabled) MaterialTheme.colorScheme.onSurfaceVariant
                      else MaterialTheme.colorScheme.onSurface,
                  )
                  TierBadge(champ.tierRank)
                }
                Text(
                  text =
                    champ.lanes.joinToString(" • ") {
                      if (language == AppLanguage.TH) it.labelTh else it.labelEn
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (isSelected) {
                Text(
                  text = if (language == AppLanguage.TH) "เลือกแล้ว" else "Selected",
                  style = MaterialTheme.typography.labelMedium,
                  color = HextechGoldBright,
                )
              } else if (isDisabled) {
                Text(
                  text = if (language == AppLanguage.TH) "ฝั่งตรงข้าม" else "Taken",
                  style = MaterialTheme.typography.labelSmall,
                  color = ThreatCrimson,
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

internal fun buildCoilImageRequest(context: android.content.Context, url: String): ImageRequest =
  ImageRequest.Builder(context)
    .data(url)
    .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
    .addHeader("Accept", "image/*")
    .crossfade(true)
    .build()

