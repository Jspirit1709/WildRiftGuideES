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
internal fun scaledSlotSize(baseSize: Dp, minSize: Dp, applyUserIconPreset: Boolean = true): Dp {
  val iconPreset = LocalIconSizePreset.current
  val isMiniMode = LocalInGameMiniMode.current
  val userFactor = if (applyUserIconPreset) iconPreset.scale else 1.0f
  val miniFactor = if (isMiniMode) 0.86f else 1.0f
  return (baseSize * userFactor * miniFactor).coerceAtLeast(minSize)
}

@Composable
fun HextechCard(
  modifier: Modifier = Modifier,
  accentColor: Color? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isMiniMode = LocalInGameMiniMode.current
  val borderStroke = minimalSurfaceBorder(accentColor = accentColor, width = 1.2.dp)

  Surface(
    modifier =
      modifier.then(
        if (onClick != null) Modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick) else Modifier
      ),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 0.dp,
    border = borderStroke,
  ) {
    Column(modifier = Modifier.padding(if (isMiniMode) 10.dp else 14.dp), content = content)
  }
}

@Composable
fun ChampionCrestAvatar(
  champion: ChampionData,
  size: Dp = 40.dp,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val lang = LocalUserPrefs.current.language
  val palette = LocalRiftPalette.current
  val isCompactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val isMiniMode = LocalInGameMiniMode.current
  val avatarFactor = (if (isCompactIcons) 0.90f else 1.0f) * (if (isMiniMode) 0.86f else 1.0f)
  val effectiveSize = (size * avatarFactor).coerceAtLeast(28.dp)
  val ringColors =
    when (champion.damageType) {
      DamageType.AD -> listOf(palette.primary, Color(0xFFB45309))
      DamageType.AP -> listOf(palette.secondary, Color(0xFF1D4ED8))
      DamageType.TRUE -> listOf(Color(0xFFF8FAFC), SkillViolet)
      DamageType.HYBRID -> listOf(palette.primary, palette.secondary)
    }

  val initials =
    champion.nameEn
      .split(" ", "'", ".")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .take(2)

  val imageUrl =
    champion.portraitUrl.ifBlank {
      DDragonIconResolver.championPortraitUrl(champion.id, champion.nameEn)
    }

  val highContrast = LocalUserPrefs.current.highContrastCards
  Box(
    modifier =
      modifier
        .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
        .size(effectiveSize)
        .clip(CircleShape)
        .background(palette.surfaceHigh)
        .then(
          if (highContrast) Modifier.border(1.5.dp, Brush.linearGradient(ringColors), CircleShape)
          else Modifier.border(1.dp, ringColors.first().copy(alpha = 0.45f), CircleShape)
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    contentAlignment = Alignment.Center,
  ) {
    val fallbackContent: @Composable () -> Unit = {
      Text(
        text = initials,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = ringColors.first(),
      )
    }
    SubcomposeAsyncImage(
      model = buildCoilImageRequest(LocalContext.current, imageUrl),
      contentDescription = champion.displayName(lang),
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize().clip(CircleShape),
      loading = { fallbackContent() },
      error = { fallbackContent() },
    )
  }
}

@Composable
fun ItemIconSlot(
  item: ItemData,
  language: AppLanguage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  accentColor: Color = HextechGold,
  badgeText: String? = null,
  badgeColor: Color = accentColor,
  reserveBadgeSpace: Boolean = !badgeText.isNullOrBlank(),
  showCost: Boolean = true,
  showName: Boolean = false,
) {
  val palette = LocalRiftPalette.current
  val isCompactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val effectiveSize = scaledSlotSize(baseSize = size, minSize = 30.dp)
  val resolvedAccent = if (accentColor == HextechGold) palette.primary else accentColor
  val initials =
    item.nameEn
      .split(" ", "'", "-")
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
    if (!badgeText.isNullOrBlank() || reserveBadgeSpace) {
      Box(
        modifier =
          Modifier.width(effectiveSize)
            .height(if (isCompactIcons) 15.dp else 18.dp),
        contentAlignment = Alignment.BottomStart,
      ) {
        if (!badgeText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(5.dp),
            color = if (badgeColor == HextechGold) palette.primary else badgeColor,
          ) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = palette.background,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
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
          .clip(RoundedCornerShape(if (isCompactIcons) 8.dp else 10.dp))
          .background(palette.surfaceHigh)
          .then(
            if (highContrast) {
              Modifier.border(
                1.25.dp,
                resolvedAccent.copy(alpha = 0.72f),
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
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = resolvedAccent.copy(alpha = 0.7f),
            modifier = Modifier.size(if (isCompactIcons) 13.dp else 16.dp),
          )
          Text(
            text = initials,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = resolvedAccent,
          )
        }
      }
      if (item.iconUrl.isNotBlank()) {
        SubcomposeAsyncImage(
          model = buildCoilImageRequest(LocalContext.current, item.iconUrl),
          contentDescription = item.displayName(language),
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

    if (showCost) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "${item.cost}g",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = palette.primaryBright,
        maxLines = 1,
      )
    }

    if (showName) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = item.displayName(language),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(effectiveSize + 14.dp),
      )
    }
  }
}

