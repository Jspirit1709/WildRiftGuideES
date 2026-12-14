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



      // Core Items Section (1..5 items with reorder & swap/remove)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (language == AppLanguage.TH) "ไอเทมหลัก (${coreIds.size}/5 ชิ้น)"
            else "Core Items (${coreIds.size}/5)",
          style = MaterialTheme.typography.labelMedium,
          color = HextechGoldBright,
        )
        if (coreIds.size < 5) {
          OutlinedButton(
            onClick = { activeSlotTarget = EditorSlotTarget.CoreSlot(null) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("editor_add_core_item"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (language == AppLanguage.TH) "เพิ่มไอเทม" else "Add Item")
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        coreIds.forEachIndexed { idx, itemId ->
          val item = itemsById[itemId]
          if (item != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("editor_core_row_$idx"),
            ) {
              Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                ItemIconSlot(
                  item = item,
                  language = language,
                  onClick = { activeSlotTarget = EditorSlotTarget.CoreSlot(idx) },
                  size = 44.dp,
                  badgeText = "#${idx + 1}",
                  showCost = false,
                  showName = false,
                  modifier = Modifier.testTag("editor_core_slot_$idx"),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                  modifier =
                    Modifier.weight(1f).clickable { activeSlotTarget = EditorSlotTarget.CoreSlot(idx) }
                ) {
                  Text(
                    text = item.displayName(language),
                    style = MaterialTheme.typography.titleSmall,
                    color = HextechGoldBright,
                  )
                  Text(
                    text = "${item.cost}g • ${item.statsSummary(language)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcaneCyan,
                    maxLines = 1,
                  )
                }
                if (idx > 0) {
                  IconButton(
                    onClick = {
                      val list = coreIds.toMutableList()
                      val tmp = list[idx - 1]
                      list[idx - 1] = list[idx]
                      list[idx] = tmp
                      coreIds = list
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.ArrowBack,
                      contentDescription = "Move earlier",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                if (idx < coreIds.lastIndex) {
                  IconButton(
                    onClick = {
                      val list = coreIds.toMutableList()
                      val tmp = list[idx + 1]
                      list[idx + 1] = list[idx]
                      list[idx] = tmp
                      coreIds = list
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.ArrowForward,
                      contentDescription = "Move later",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                if (coreIds.size > 1) {
                  IconButton(
                    onClick = { coreIds = coreIds.filterIndexed { i, _ -> i != idx } },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("editor_remove_core_$idx"),
                  ) {
                    Icon(
                      Icons.Default.Close,
                      contentDescription = "Remove item",
                      tint = ThreatCrimson,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Runes (1 Keystone + 3 Primary Minor + 1 Secondary Minor) & Spells
      Text(
        text =
          if (language == AppLanguage.TH) "รูน: หลัก (1) • รอง 1 (3 ช่อง) • รอง 2 (1 ช่อง) และ Spells"
          else "Runes: Keystone (1) • Primary (3) • Secondary (1) & Spells",
        style = MaterialTheme.typography.labelMedium,
        color = SkillViolet,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        runesById[keystoneId]?.let { ks ->
          RuneIconSlot(
            rune = ks,
            language = language,
            onClick = { activeSlotTarget = EditorSlotTarget.Keystone },
            size = 44.dp,
            badgeOverride = "★",
            modifier = Modifier.testTag("editor_slot_keystone"),
          )
        }
        minorRuneIds.take(3).forEachIndexed { idx, rId ->
          runesById[rId]?.let { mr ->
            RuneIconSlot(
              rune = mr,
              language = language,
              onClick = { activeSlotTarget = EditorSlotTarget.MinorRune(idx) },
              size = 38.dp,
              badgeOverride = "${idx + 1}",
              modifier = Modifier.testTag("editor_slot_minor_$idx"),
            )
          }
        }
        minorRuneIds.getOrNull(3)?.let { rId ->
          runesById[rId]?.let { mr ->
            RuneIconSlot(
              rune = mr,
              language = language,
              onClick = { activeSlotTarget = EditorSlotTarget.MinorRune(3) },
              size = 38.dp,
              badgeOverride = if (language == AppLanguage.TH) "รอง2" else "2nd",
              modifier = Modifier.testTag("editor_slot_minor_3"),
            )
          }
        }
        spellIds.forEachIndexed { idx, sId ->
          spellsById[sId]?.let { sp ->
            SpellIconSlot(
              spell = sp,
              language = language,
              onClick = { activeSlotTarget = EditorSlotTarget.SpellSlot(idx) },
              size = 38.dp,
              modifier = Modifier.testTag("editor_slot_spell_$idx"),
            )
          }
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        modifier = Modifier.fillMaxWidth().testTag("custom_build_notes_input"),
        label = {
          Text(if (language == AppLanguage.TH) "โน้ตแทคติคส่วนตัว (ไม่บังคับ)" else "Tactical Notes (Optional)")
        },
        maxLines = 2,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier =
            Modifier.weight(1f).minimumInteractiveComponentSize().testTag("custom_build_cancel_button"),
        ) {
          Text(if (language == AppLanguage.TH) "ยกเลิก" else "Cancel")
        }
        Button(
          onClick = {
            val finalName =
              buildName.trim().ifBlank {
                "${selectedChamp?.nameEn ?: "Custom"} Build"
              }
            onSave(
              initialBuild.copy(
                name = finalName,
                championId = selectedChamp?.id ?: selectedChampionId,
                lane = selectedLane,
                starterItemId = starterId,
                coreItemIds = coreIds,
                bootsId = bootsId,
                enchantId = enchantId,
                keystoneId = keystoneId,
                minorRuneIds = minorRuneIds,
                spellIds = spellIds,
                notes = notes.trim(),
              )
            )
          },
          modifier =
            Modifier.weight(1f).minimumInteractiveComponentSize().testTag("custom_build_save_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = HextechGold,
              contentColor = Color(0xFF0A0F1A),
            ),
        ) {
          Icon(Icons.Default.Save, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (language == AppLanguage.TH) "บันทึกเซ็ต" else "Save Build",
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    }
  }

  if (showChampPicker) {
    ChampionPickerBottomSheet(
      title = if (language == AppLanguage.TH) "เลือกแชมเปี้ยนสำหรับเซ็ตนี้" else "Select Champion",
      champions = allChampions,
      selectedIds = setOf(selectedChampionId),
      language = language,
      onSelectChampion = { champ ->
        selectedChampionId = champ.id
        selectedLane = champ.lanes.firstOrNull() ?: selectedLane
        showChampPicker = false
      },
      onDismiss = { showChampPicker = false },
    )
  }

  when (val target = activeSlotTarget) {
    EditorSlotTarget.Starter -> {
      ItemPickerBottomSheet(
        title = if (language == AppLanguage.TH) "เลือกไอเทมเริ่มต้น" else "Select Starter Item",
        items = allItemsList,
        initialCategory = ItemCategory.STARTER,
        selectedIds = setOf(starterId),
        language = language,
        onSelectItem = { item ->
          starterId = item.id
          activeSlotTarget = null
        },
        onDismiss = { activeSlotTarget = null },
      )
    }

    is EditorSlotTarget.CoreSlot -> {
      ItemPickerBottomSheet(
        title = if (language == AppLanguage.TH) "เลือกไอเทมหลัก (Core / Counter)" else "Select Core Item",
        items = allItemsList.filter { it.category != ItemCategory.BOOTS && it.category != ItemCategory.STARTER },
        initialCategory = null,
        selectedIds = coreIds.toSet(),
        language = language,
        onSelectItem = { item ->
          coreIds =
            if (target.index == null) {
              if (item.id !in coreIds) (coreIds + item.id).take(5) else coreIds
            } else {
              coreIds.toMutableList().apply { set(target.index, item.id) }
            }
          activeSlotTarget = null
        },
        onDismiss = { activeSlotTarget = null },
      )
    }

