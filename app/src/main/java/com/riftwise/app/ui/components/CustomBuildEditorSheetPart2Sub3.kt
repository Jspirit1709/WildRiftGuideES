package com.riftwise.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.CustomBuildData
import com.riftwise.app.data.model.ItemCategory
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.resolveLegacyItemId
import com.riftwise.app.data.model.resolveLegacyRuneId
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.minimalSurfaceBorder



    EditorSlotTarget.Boots -> {
      ItemPickerBottomSheet(
        title = if (language == AppLanguage.TH) "เลือกรองเท้า" else "Select Boots",
        items = allItemsList.filter { it.category == ItemCategory.BOOTS },
        initialCategory = ItemCategory.BOOTS,
        selectedIds = setOf(bootsId),
        language = language,
        onSelectItem = { item ->
          bootsId = item.id
          activeSlotTarget = null
        },
        onDismiss = { activeSlotTarget = null },
      )
    }

    EditorSlotTarget.Enchant -> {
      ItemPickerBottomSheet(
        title = if (language == AppLanguage.TH) "เลือกไอเทมกดใช้ (Active)" else "Select Active Item",
        items = allItemsList.filter { it.category == ItemCategory.ENCHANTMENT },
        initialCategory = ItemCategory.ENCHANTMENT,
        selectedIds = setOf(enchantId),
        language = language,
        onSelectItem = { item ->
          enchantId = item.id
          activeSlotTarget = null
        },
        onDismiss = { activeSlotTarget = null },
      )
    }

    EditorSlotTarget.Keystone -> {
      RunePickerBottomSheet(
        title = if (language == AppLanguage.TH) "เลือก Keystone รูนหลัก" else "Select Keystone",
        runes = allRunesList,
        keystonesOnly = true,
        selectedIds = setOf(keystoneId),
        language = language,
        onSelectRune = { rune ->
          keystoneId = rune.id
          activeSlotTarget = null
        },
        onDismiss = { activeSlotTarget = null },
      )
    }

    is EditorSlotTarget.MinorRune -> {
      val isSecondarySlot = target.index >= 3
      val primaryTree =
        minorRuneIds.take(3).firstNotNullOfOrNull { runesById[it]?.tree?.takeIf { t -> t.isNotBlank() } }
      val requiredSlot =
        if (!isSecondarySlot) "MINOR_${(target.index + 1).coerceIn(1, 3)}" else null
      val pickerTitle =
        if (isSecondarySlot) {
          if (language == AppLanguage.TH) "เลือกรูนรอง 2 (1 ช่อง ต่างสาย)" else "Select Secondary Rune (1 Slot)"
        } else {
          if (language == AppLanguage.TH) "เลือกรูนรอง 1 ช่อง ${target.index + 1}" else "Select Primary Minor Slot ${target.index + 1}"
        }
      RunePickerBottomSheet(
        title = pickerTitle,
        runes = allRunesList,
        keystonesOnly = false,
        selectedIds = setOfNotNull(minorRuneIds.getOrNull(target.index)),
        requiredSlotType = requiredSlot,
        initialTree = if (!isSecondarySlot) primaryTree else null,
        excludedTree = if (isSecondarySlot) primaryTree else null,
        language = language,
        onSelectRune = { rune ->
          val mutable = minorRuneIds.toMutableList()
          while (mutable.size <= target.index) mutable.add(rune.id)
          mutable[target.index] = rune.id
          if (!isSecondarySlot) {
            // Keep Primary Slots 1-3 coherent with the newly chosen rune's tree when switching trees
            val chosenTree = rune.tree
            if (chosenTree.isNotBlank()) {
              for (slotIdx in 0..2) {
                val cur = runesById[mutable[slotIdx]]
                if (cur == null || !cur.tree.equals(chosenTree, ignoreCase = true)) {
                  val slotName = "MINOR_${slotIdx + 1}"
                  val replacement =
                    allRunesList.firstOrNull {
                      it.tree.equals(chosenTree, ignoreCase = true) &&
                        it.slotType.equals(slotName, ignoreCase = true)
                    }
                  if (replacement != null) mutable[slotIdx] = replacement.id
                }
              }
              val secRune = runesById[mutable.getOrNull(3)]
              if (secRune != null && secRune.tree.equals(chosenTree, ignoreCase = true)) {
                val altSec =
                  allRunesList.firstOrNull {
                    !it.slotType.equals("KEYSTONE", ignoreCase = true) &&
                      !it.tree.equals(chosenTree, ignoreCase = true)
                  }
                if (altSec != null && mutable.size > 3) mutable[3] = altSec.id
              }
            }
          }
          minorRuneIds = mutable.take(4)
          activeSlotTarget = null
        },
        onDismiss = { activeSlotTarget = null },
      )
    }

    is EditorSlotTarget.SpellSlot -> {
      SpellPickerBottomSheet(
        title = if (language == AppLanguage.TH) "เลือก Summoner Spell" else "Select Summoner Spell",
        spells = allSpellsList,
        selectedIds = spellIds.toSet(),
        language = language,
        onSelectSpell = { spell ->
          val mutable = spellIds.toMutableList()
          if (target.index < mutable.size) mutable[target.index] = spell.id else mutable.add(spell.id)
          spellIds = mutable.distinct().take(2)
          activeSlotTarget = null
        },
        onDismiss = { activeSlotTarget = null },
      )
    }

    null -> Unit
  }
}

