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
private fun scaledSlotSize(baseSize: Dp, minSize: Dp, applyUserIconPreset: Boolean = true): Dp {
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
    Column(
      modifier =
        Modifier.padding(
          horizontal = if (isMiniMode) 10.dp else 14.dp,
          vertical = if (isMiniMode) 9.dp else 12.dp,
        ),
      content = content,
    )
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
        text = if (language == AppLanguage.ES) "Victoria $wrText" else "WR $wrText",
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
        text = if (language == AppLanguage.ES) "Elección $prText" else "PR $prText",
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
          text = if (language == AppLanguage.ES) "Baneos $brText" else "BR $brText",
          style = MaterialTheme.typography.labelSmall,
          color = ThreatCrimson,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemDetailBottomSheet(
  item: ItemData,
  language: AppLanguage,
  onDismiss: () -> Unit,
  relatedBootItem: ItemData? = null,
  onInspectRelatedItem: ((ItemData) -> Unit)? = null,
) {
  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("item_detail_sheet"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ItemIconSlot(
          item = item,
          language = language,
          onClick = {},
          size = 64.dp,
          showCost = false,
          showName = false,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.displayName(language),
            style = MaterialTheme.typography.titleLarge,
            color = HextechGoldBright,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = minimalSurfaceBorder(HextechGold),
            ) {
              Text(
                text = "${item.cost} Gold",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = HextechGoldBright,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = minimalSurfaceBorder(ArcaneCyan),
            ) {
              Text(
                text = item.category.name,
                style = MaterialTheme.typography.labelSmall,
                color = ArcaneCyan,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_item_sheet_button"),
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
            text = if (language == AppLanguage.ES) "Estadísticas del objeto" else "Estadísticas de artículos",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = item.statsSummary(language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = ArcaneCyan,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = minimalSurfaceBorder(HextechGold),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          val passiveTitle =
            if (language == AppLanguage.ES) item.passiveNameTh else item.passiveNameEn
          Text(
            text =
              if (language == AppLanguage.ES) "Pasiva / activa: $passiveTitle"
              else "Pasivo / Activo: $passiveTitle",
            style = MaterialTheme.typography.titleSmall,
            color = HextechGoldBright,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = item.passiveDesc(language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      if (relatedBootItem != null) {
        Spacer(modifier = Modifier.height(10.dp))
        val isT3 = isTier3Boot(item.id)
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = minimalSurfaceBorder(AdvantageEmerald),
          modifier =
            Modifier.fillMaxWidth()
              .clip(MaterialTheme.shapes.medium)
              .then(
                if (onInspectRelatedItem != null) {
                  Modifier.clickable { onInspectRelatedItem(relatedBootItem) }
                } else Modifier
              )
              .testTag("item_sheet_related_boot_${relatedBootItem.id}"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ItemIconSlot(
              item = relatedBootItem,
              language = language,
              onClick = { onInspectRelatedItem?.invoke(relatedBootItem) },
              size = 44.dp,
              accentColor = if (isT3) AdvantageEmerald else HextechGoldBright,
              showCost = false,
              showName = false,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (isT3) {
                    if (language == AppLanguage.ES) "Mejora desde botas nivel 2 (minuto 10:00+ • +1000g)"
                    else "Actualizaciones desde el Nivel 2 a las 10:00+ (+1000g)"
                  } else {
                    if (language == AppLanguage.ES) "Mejora de nivel 3 (se desbloquea a los 10:00 • +1000 de oro)"
                    else "10:00+ Actualización de nivel 3 (+1000 g)\nEtiquetas de contador táctico"
                  },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AdvantageEmerald,
              )
              Text(
                text = "${relatedBootItem.displayName(language)} (${relatedBootItem.cost}g)",
                style = MaterialTheme.typography.titleSmall,
                color = HextechGoldBright,
              )
              Text(
                text = relatedBootItem.statsSummary(language),
                style = MaterialTheme.typography.labelSmall,
                color = ArcaneCyan,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (item.counterTags.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = if (language == AppLanguage.ES) "Ventajas de contraataque:" else ":",
          style = MaterialTheme.typography.labelMedium,
          color = AdvantageEmerald,
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          item.counterTags.forEach { tag ->
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = minimalSurfaceBorder(AdvantageEmerald),
            ) {
              Text(
                text = tag.name.replace('_', ' '),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = AdvantageEmerald,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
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
                  if (language == AppLanguage.ES) "Tiempo de recarga: ${spell.cooldownNote}"
                  else "Enfriamiento ${spell.cooldownNote}",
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
            text = if (language == AppLanguage.ES) "Efecto y uso" else "Efecto y uso",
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

private fun runeAccentColor(rune: RuneData): Color =
  when (rune.tree.uppercase()) {
    "PRECISION" -> HextechGold
    "DOMINATION" -> ThreatCrimson
    "RESOLVE" -> AdvantageEmerald
    "SORCERY", "INSPIRATION" -> ArcaneCyan
    else -> if (rune.slotType.equals("KEYSTONE", ignoreCase = true)) HextechGoldBright else SkillViolet
  }

fun runeSlotLabel(slotType: String, language: AppLanguage): String =
  when (slotType.uppercase()) {
    "KEYSTONE" -> if (language == AppLanguage.ES) "Runa clave principal" else "Piedra angular"
    "MINOR_1" -> if (language == AppLanguage.ES) "Runa secundaria • espacio 1" else "Menor • Ranura 1"
    "MINOR_2" -> if (language == AppLanguage.ES) "Runa secundaria • espacio 2" else "Menor • Ranura 2"
    "MINOR_3" -> if (language == AppLanguage.ES) "Runa secundaria • espacio 3" else "Menor • Ranura 3"
    else -> if (language == AppLanguage.ES) "Runa secundaria" else "Runa menor"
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
        title = if (language == AppLanguage.ES) "Runa principal (1)" else "Piedra angular (1)",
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
        if (language == AppLanguage.ES) {
          if (primaryTreeLabel.isNotBlank()) "Runa secundaria 1 • $primaryTreeLabel (3)" else "Runa secundaria 1 (3)"
        } else {
          if (primaryTreeLabel.isNotBlank()) "Minor 1 • $primaryTreeLabel (3)" else "Menor 1 (3)"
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
        if (language == AppLanguage.ES) {
          if (secondaryTreeLabel.isNotBlank()) "Runa secundaria 2 • $secondaryTreeLabel (1)" else "Runa secundaria 2 (1)"
        } else {
          if (secondaryTreeLabel.isNotBlank()) "Minor 2 • $secondaryTreeLabel (1)" else "Menor 2 (1)"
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
            badgeOverride = if (language == AppLanguage.ES) "Sec. 2" else "2do",
            modifier = Modifier.testTag("${tagPrefix}${rune.id}"),
          )
        }
      }
    }
  }
}

@Composable
private fun RuneGroupBox(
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
            text = if (language == AppLanguage.ES) "Efecto de la runa (Wild Rift)" else "Efecto de runa (Wild Rift)",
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
      text = if (language == AppLanguage.ES) damageType.labelES else damageType.labelEn,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}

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

      val pickerPalette = LocalRiftPalette.current
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val allLanesSelected = selectedLane == null
        FilterChip(
          selected = allLanesSelected,
          onClick = { selectedLane = null },
          label = { Text(if (language == AppLanguage.ES) "Todos los carriles" else "Todos los carriles") },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = pickerPalette.primaryContainer,
              selectedLabelColor = pickerPalette.primaryBright,
            ),
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = allLanesSelected,
              borderColor = pickerPalette.outline.copy(alpha = 0.55f),
              selectedBorderColor = pickerPalette.primary.copy(alpha = 0.78f),
              selectedBorderWidth = 1.dp,
            ),
        )
        Lane.entries.forEach { lane ->
          val laneSelected = selectedLane == lane
          FilterChip(
            selected = laneSelected,
            onClick = { selectedLane = if (laneSelected) null else lane },
            label = { Text(if (language == AppLanguage.ES) lane.labelES else lane.labelEn) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = pickerPalette.primaryContainer,
                selectedLabelColor = pickerPalette.primaryBright,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = laneSelected,
                borderColor = pickerPalette.outline.copy(alpha = 0.55f),
                selectedBorderColor = pickerPalette.primary.copy(alpha = 0.78f),
                selectedBorderWidth = 1.dp,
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
                      if (language == AppLanguage.ES) it.labelES else it.labelEn
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (isSelected) {
                Text(
                  text = if (language == AppLanguage.ES) "Seleccionado" else "Seleccionado",
                  style = MaterialTheme.typography.labelMedium,
                  color = HextechGoldBright,
                )
              } else if (isDisabled) {
                Text(
                  text = if (language == AppLanguage.ES) "Elegido por el rival" else "Tomado",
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

private fun buildCoilImageRequest(context: android.content.Context, url: String): ImageRequest =
  ImageRequest.Builder(context)
    .data(url)
    .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
    .addHeader("Accept", "image/*")
    .crossfade(true)
    .build()

