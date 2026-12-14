package com.riftwise.app.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.riftwise.app.data.model.AbilityInfo
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.isTier3Boot
import com.riftwise.app.data.model.tier2BootBaseId
import com.riftwise.app.data.model.tier3BootUpgradeId
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.TextPrimaryLight
import com.riftwise.app.ui.theme.minimalSurfaceBorder


sealed interface MiniInspectTarget {
  data class Item(val item: ItemData) : MiniInspectTarget

  data class Rune(val rune: RuneData) : MiniInspectTarget

  data class Spell(val spell: SpellData) : MiniInspectTarget

  data class Skill(val ability: AbilityInfo, val iconUrl: String) : MiniInspectTarget
}

/**
 * Two-stage LoLegacy-style inspection overlay:
 * Stage 1 renders a compact floating Mini Text Box with core stats & summary.
 * Stage 2 expands into the full detail Bottom Sheet when the user taps "Expand".
 */
@Composable
fun MiniInspectHost(
  target: MiniInspectTarget?,
  language: AppLanguage,
  onDismiss: () -> Unit,
  itemsById: Map<String, ItemData> = emptyMap(),
) {
  var currentTarget by remember(target) { mutableStateOf(target) }
  var expandedTarget by remember { mutableStateOf<MiniInspectTarget?>(null) }

  LaunchedEffect(target) {
    currentTarget = target
    if (target == null) {
      expandedTarget = null
    } else if (expandedTarget != null && expandedTarget != target) {
      expandedTarget = null
    }
  }

  val activeTarget = currentTarget
  val resolveRelatedBoot: (ItemData) -> ItemData? = { item ->
    val relatedId = tier3BootUpgradeId(item.id) ?: tier2BootBaseId(item.id)
    relatedId?.let { itemsById[it] }
  }

  val activeExpanded = expandedTarget
  if (activeExpanded != null) {
    val closeAll = {
      expandedTarget = null
      currentTarget = null
      onDismiss()
    }
    when (activeExpanded) {
      is MiniInspectTarget.Item ->
        ItemDetailBottomSheet(
          item = activeExpanded.item,
          language = language,
          onDismiss = closeAll,
          relatedBootItem = resolveRelatedBoot(activeExpanded.item),
          onInspectRelatedItem = { related ->
            val next = MiniInspectTarget.Item(related)
            currentTarget = next
            expandedTarget = next
          },
        )
      is MiniInspectTarget.Rune ->
        RuneDetailBottomSheet(rune = activeExpanded.rune, language = language, onDismiss = closeAll)
      is MiniInspectTarget.Spell ->
        SpellDetailBottomSheet(spell = activeExpanded.spell, language = language, onDismiss = closeAll)
      is MiniInspectTarget.Skill ->
        SkillDetailBottomSheet(
          ability = activeExpanded.ability,
          iconUrl = activeExpanded.iconUrl,
          language = language,
          onDismiss = closeAll,
        )
    }
  } else if (activeTarget != null) {
    val relatedBoot =
      (activeTarget as? MiniInspectTarget.Item)?.let { resolveRelatedBoot(it.item) }
    MiniInfoBoxDialog(
      target = activeTarget,
      language = language,
      relatedBootItem = relatedBoot,
      onExpand = { expandedTarget = activeTarget },
      onDismiss = onDismiss,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
