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
fun WildRiftRuneLoadoutStrip(
  keystone: RuneData?,
  minorRunes: List<RuneData>,
  language: AppLanguage,
  onInspectRune: (RuneData) -> Unit,
  tagPrefix: String,
  compact: Boolean = false,
) {
  val primaryMinors = minorRunes.take(3)
  val secondaryMinors = minorRunes.drop(3).take(1)
  val primaryTreeLabel =
    primaryMinors.firstOrNull()?.tree?.lowercase()?.replaceFirstChar { it.uppercase() }.orEmpty()
  val secondaryTreeLabel =
    secondaryMinors.firstOrNull()?.tree?.lowercase()?.replaceFirstChar { it.uppercase() }.orEmpty()

  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    keystone?.let { ks ->
      RuneGroupBox(
        title = if (language == AppLanguage.TH) "รูนหลัก (1)" else "Keystone (1)",
        accent = runeAccentColor(ks),
      ) {
        RuneIconSlot(
          rune = ks,
          language = language,
          onClick = { onInspectRune(ks) },
          size = if (compact) 36.dp else 44.dp,
          showLabel = !compact,
          badgeOverride = "★",
          modifier = Modifier.testTag("${tagPrefix}${ks.id}"),
        )
      }
    }

    if (primaryMinors.isNotEmpty()) {
      val primaryTitle =
        if (language == AppLanguage.TH) {
          if (primaryTreeLabel.isNotBlank()) "รูนรอง 1 • $primaryTreeLabel (3)" else "รูนรอง 1 (3)"
        } else {
          if (primaryTreeLabel.isNotBlank()) "Minor 1 • $primaryTreeLabel (3)" else "Minor 1 (3)"
        }
      RuneGroupBox(
        title = primaryTitle,
        accent = primaryMinors.firstOrNull()?.let { runeAccentColor(it) } ?: SkillViolet,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
          primaryMinors.forEachIndexed { idx, rune ->
            RuneIconSlot(
              rune = rune,
              language = language,
              onClick = { onInspectRune(rune) },
              size = if (compact) 32.dp else 38.dp,
              showLabel = !compact,
              badgeOverride = "${idx + 1}",
              modifier = Modifier.testTag("${tagPrefix}${rune.id}"),
            )
          }
        }
      }
    }

    if (secondaryMinors.isNotEmpty()) {
      val secTitle =
        if (language == AppLanguage.TH) {
          if (secondaryTreeLabel.isNotBlank()) "รูนรอง 2 • $secondaryTreeLabel (1)" else "รูนรอง 2 (1)"
        } else {
          if (secondaryTreeLabel.isNotBlank()) "Minor 2 • $secondaryTreeLabel (1)" else "Minor 2 (1)"
        }
      RuneGroupBox(
        title = secTitle,
        accent = secondaryMinors.firstOrNull()?.let { runeAccentColor(it) } ?: ArcaneCyan,
      ) {
        secondaryMinors.forEach { rune ->
          RuneIconSlot(
            rune = rune,
            language = language,
            onClick = { onInspectRune(rune) },
            size = if (compact) 32.dp else 38.dp,
            showLabel = !compact,
            badgeOverride = if (language == AppLanguage.TH) "รอง2" else "2nd",
            modifier = Modifier.testTag("${tagPrefix}${rune.id}"),
          )
        }
      }
    }
  }
}

@Composable
internal fun RuneGroupBox(
  title: String,
  accent: Color,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = minimalSurfaceBorder(accent),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.Start,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      content()
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuneDetailBottomSheet(
  rune: RuneData,
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val accentColor = runeAccentColor(rune)

  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("rune_detail_sheet"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RuneIconSlot(
          rune = rune,
          language = language,
          onClick = {},
          size = 62.dp,
          showLabel = false,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = rune.displayName(language),
            style = MaterialTheme.typography.titleLarge,
            color = accentColor,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = minimalSurfaceBorder(accentColor),
            ) {
              Text(
                text = runeSlotLabel(rune.slotType, language),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            if (rune.tree.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = minimalSurfaceBorder(),
              ) {
                Text(
                  text = rune.tree,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_rune_sheet_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = minimalSurfaceBorder(accentColor),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = if (language == AppLanguage.TH) "เอฟเฟกต์รูน (Wild Rift)" else "Rune Effect (Wild Rift)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = rune.desc(language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
fun TierBadge(tierRank: TierRank, modifier: Modifier = Modifier) {
  val palette = LocalRiftPalette.current
  val accent =
    when (tierRank) {
      TierRank.S_PLUS -> palette.primaryBright
      TierRank.S -> palette.secondary
      TierRank.A -> AdvantageEmerald
      TierRank.B -> palette.textMuted
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = if (tierRank == TierRank.B) palette.surfaceHigh else accent.copy(alpha = 0.14f),
    border = minimalSurfaceBorder(accent),
  ) {
    Text(
      text = tierRank.label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = accent,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun DamageTypeBadge(damageType: DamageType, language: AppLanguage) {
  val palette = LocalRiftPalette.current
  val color =
    when (damageType) {
      DamageType.AD -> WarningAmber
      DamageType.AP -> palette.secondary
      DamageType.HYBRID -> palette.primary
      DamageType.TRUE -> SkillViolet
    }
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = palette.surfaceHigh,
    border = minimalSurfaceBorder(color),
  ) {
    Text(
      text = if (language == AppLanguage.TH) damageType.labelTh else damageType.labelEn,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}

