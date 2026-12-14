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
            text = if (language == AppLanguage.TH) "ค่าพลังพื้นฐาน (Stats)" else "Item Stats",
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
            if (language == AppLanguage.TH) item.passiveNameTh else item.passiveNameEn
          Text(
            text =
              if (language == AppLanguage.TH) "สกิลติดตัว / กดใช้: $passiveTitle"
              else "Passive / Active: $passiveTitle",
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
                    if (language == AppLanguage.TH) "อัปเกรดจากรองเท้าขั้น 2 (นาที 10:00+ • +1000g)"
                    else "Upgrades from Tier 2 at 10:00+ (+1000g)"
                  } else {
                    if (language == AppLanguage.TH) "อัปเกรดขั้น 3 (ปลดล็อกนาที 10:00+ • +1000g)"
                    else "10:00+ Tier 3 Upgrade (+1000g)"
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
          text = if (language == AppLanguage.TH) "จุดเด่นแก้ทาง:" else "Tactical Counter Tags:",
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
