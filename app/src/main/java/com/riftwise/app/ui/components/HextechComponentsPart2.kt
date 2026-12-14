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
fun SpellIconSlot(
  spell: SpellData,
  language: AppLanguage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 40.dp,
  showLabel: Boolean = true,
) {
  val palette = LocalRiftPalette.current
  val isCompactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val effectiveSize = scaledSlotSize(baseSize = size, minSize = 28.dp)
  val initials = spell.nameEn.take(2).uppercase()
  Column(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(if (isCompactIcons) 1.dp else 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    val highContrast = LocalUserPrefs.current.highContrastCards
    Box(
      modifier =
        Modifier.size(effectiveSize)
          .clip(RoundedCornerShape(if (isCompactIcons) 8.dp else 10.dp))
          .background(palette.surfaceHigh)
          .then(
            if (highContrast) {
              Modifier.border(
                1.25.dp,
                palette.secondary.copy(alpha = 0.72f),
                RoundedCornerShape(if (isCompactIcons) 8.dp else 10.dp),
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
          color = palette.secondary,
        )
      }
      if (spell.iconUrl.isNotBlank()) {
        SubcomposeAsyncImage(
          model = buildCoilImageRequest(LocalContext.current, spell.iconUrl),
          contentDescription = spell.displayName(language),
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxSize().clip(RoundedCornerShape(if (isCompactIcons) 8.dp else 10.dp)),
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
        text = spell.displayName(language),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (spell.cooldownNote.isNotBlank()) {
        Text(
          text = spell.cooldownNote,
          style = MaterialTheme.typography.labelSmall,
          color = palette.secondary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun AbilityIconBadge(
  slot: String,
  iconUrl: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  size: Dp = 40.dp,
  onClick: (() -> Unit)? = null,
) {
  val palette = LocalRiftPalette.current
  val isCompactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val effectiveSize = scaledSlotSize(baseSize = size, minSize = 28.dp)
  val displaySlot =
    when (slot.uppercase()) {
      "1" -> "Q"
      "2" -> "W"
      "3" -> "E"
      "4" -> "R"
      else -> slot.uppercase()
    }
  val slotColor =
    when (displaySlot) {
      "P" -> palette.secondary
      "R" -> palette.primary
      else -> palette.tertiary
    }

  Column(
    modifier =
      modifier
        .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
        .clip(RoundedCornerShape(10.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    horizontalAlignment = Alignment.Start,
  ) {
    val highContrast = LocalUserPrefs.current.highContrastCards
    Surface(
      shape = RoundedCornerShape(5.dp),
      color = palette.surfaceHigh,
      border = minimalSurfaceBorder(slotColor),
    ) {
      Text(
        text = displaySlot,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = slotColor,
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
      )
    }

    Spacer(modifier = Modifier.height(2.dp))

    Box(
      modifier =
        Modifier.size(effectiveSize)
          .clip(RoundedCornerShape(if (isCompactIcons) 8.dp else 10.dp))
          .background(palette.surfaceHigh)
          .then(
            if (highContrast) {
              Modifier.border(
                1.2.dp,
                slotColor.copy(alpha = 0.7f),
                RoundedCornerShape(if (isCompactIcons) 8.dp else 10.dp),
              )
            } else {
              Modifier
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      val fallback: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = slotColor.copy(alpha = 0.75f),
            modifier = Modifier.size(if (isCompactIcons) 13.dp else 16.dp),
          )
          Text(
            text = displaySlot,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = slotColor,
          )
        }
      }
      if (iconUrl.isNotBlank()) {
        SubcomposeAsyncImage(
          model = buildCoilImageRequest(LocalContext.current, iconUrl),
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxSize().clip(RoundedCornerShape(if (isCompactIcons) 8.dp else 10.dp)),
          loading = { fallback() },
          error = { fallback() },
        )
      } else {
        fallback()
      }
    }
  }
}

@Composable
fun WinRatePillsRow(
  champion: ChampionData,
  language: AppLanguage,
  showBanRate: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  val wrColor =
    when {
      champion.winRatePct >= 51.5 -> AdvantageEmerald
      champion.winRatePct >= 50.0 -> palette.secondary
      else -> WarningAmber
    }
  val wrText = String.format(Locale.US, "%.1f%%", champion.winRatePct)
  val prText = String.format(Locale.US, "%.1f%%", champion.pickRatePct)
  val brText = String.format(Locale.US, "%.1f%%", champion.banRatePct)

  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = RoundedCornerShape(6.dp),
      color = palette.surfaceHigh,
      border = minimalSurfaceBorder(wrColor),
    ) {
      Text(
        text = if (language == AppLanguage.TH) "ชนะ $wrText" else "WR $wrText",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = wrColor,
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
      )
    }
    Surface(
      shape = RoundedCornerShape(6.dp),
      color = palette.surfaceHigh,
      border = minimalSurfaceBorder(),
    ) {
      Text(
        text = if (language == AppLanguage.TH) "หยิบ $prText" else "PR $prText",
        style = MaterialTheme.typography.labelSmall,
        color = palette.textMuted,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      )
    }
    if (showBanRate) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(ThreatCrimson),
      ) {
        Text(
          text = if (language == AppLanguage.TH) "แบน $brText" else "BR $brText",
          style = MaterialTheme.typography.labelSmall,
          color = ThreatCrimson,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
