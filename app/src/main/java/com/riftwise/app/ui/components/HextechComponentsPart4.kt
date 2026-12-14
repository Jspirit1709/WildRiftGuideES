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
fun SpellDetailBottomSheet(
  spell: SpellData,
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("spell_detail_sheet"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SpellIconSlot(
          spell = spell,
          language = language,
          onClick = {},
          size = 60.dp,
          showLabel = false,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = spell.displayName(language),
            style = MaterialTheme.typography.titleLarge,
            color = ArcaneCyan,
          )
          if (spell.cooldownNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = minimalSurfaceBorder(ArcaneCyan),
            ) {
              Text(
                text =
                  if (language == AppLanguage.TH) "คูลดาวน์ ${spell.cooldownNote}"
                  else "Cooldown ${spell.cooldownNote}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ArcaneCyan,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_spell_sheet_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = minimalSurfaceBorder(ArcaneCyan),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = if (language == AppLanguage.TH) "ความสามารถและการใช้งาน" else "Effect & Usage",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = spell.desc(language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

internal fun runeAccentColor(rune: RuneData): Color =
  when (rune.tree.uppercase()) {
    "PRECISION" -> HextechGold
    "DOMINATION" -> ThreatCrimson
    "RESOLVE" -> AdvantageEmerald
    "SORCERY", "INSPIRATION" -> ArcaneCyan
    else -> if (rune.slotType.equals("KEYSTONE", ignoreCase = true)) HextechGoldBright else SkillViolet
  }

fun runeSlotLabel(slotType: String, language: AppLanguage): String =
  when (slotType.uppercase()) {
    "KEYSTONE" -> if (language == AppLanguage.TH) "รูนหลัก (Keystone)" else "Keystone"
    "MINOR_1" -> if (language == AppLanguage.TH) "รูนรอง • ช่อง 1" else "Minor • Slot 1"
    "MINOR_2" -> if (language == AppLanguage.TH) "รูนรอง • ช่อง 2" else "Minor • Slot 2"
    "MINOR_3" -> if (language == AppLanguage.TH) "รูนรอง • ช่อง 3" else "Minor • Slot 3"
    else -> if (language == AppLanguage.TH) "รูนรอง" else "Minor Rune"
  }

@Composable
fun RuneIconSlot(
  rune: RuneData,
  language: AppLanguage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
  showLabel: Boolean = true,
  reserveBadgeSpace: Boolean = showLabel,
  badgeOverride: String? = null,
) {
  val palette = LocalRiftPalette.current
  val isCompactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val effectiveSize = scaledSlotSize(baseSize = size, minSize = 28.dp)
  val isKeystone = rune.slotType.equals("KEYSTONE", ignoreCase = true)
  val accentColor = runeAccentColor(rune)
  val topBadge = badgeOverride ?: if (isKeystone) "★" else null
  val initials =
    rune.nameEn
      .split(" ", "'", "-", ":")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .take(2)

  Column(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(if (isCompactIcons) 1.dp else 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (topBadge != null || reserveBadgeSpace) {
      Box(
        modifier = Modifier.width(effectiveSize).height(if (isCompactIcons) 14.dp else 16.dp),
        contentAlignment = Alignment.BottomStart,
      ) {
        if (topBadge != null) {
          Surface(
            shape = RoundedCornerShape(5.dp),
            color = accentColor,
          ) {
            Text(
              text = topBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = palette.background,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
    }

    val highContrast = LocalUserPrefs.current.highContrastCards
    Box(
      modifier =
        Modifier.size(effectiveSize)
          .clip(CircleShape)
          .background(palette.surfaceHigh)
          .then(
            if (highContrast || isKeystone) {
              Modifier.border(
                if (isKeystone) 1.5.dp else 1.2.dp,
                accentColor.copy(alpha = if (highContrast) 0.85f else 0.5f),
                CircleShape,
              )
            } else {
              Modifier
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      val fallback: @Composable () -> Unit = {
        Text(
          text = initials,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = accentColor,
        )
      }
      if (rune.iconUrl.isNotBlank()) {
        SubcomposeAsyncImage(
          model = buildCoilImageRequest(LocalContext.current, rune.iconUrl),
          contentDescription = rune.displayName(language),
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().padding(2.dp).clip(CircleShape),
          loading = { fallback() },
          error = { fallback() },
        )
      } else {
        fallback()
      }
    }

    if (showLabel) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = rune.displayName(language),
        style = MaterialTheme.typography.labelSmall,
        color = if (isKeystone) palette.primaryBright else MaterialTheme.colorScheme.onSurface,
        fontWeight = if (isKeystone) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(effectiveSize + 16.dp),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
