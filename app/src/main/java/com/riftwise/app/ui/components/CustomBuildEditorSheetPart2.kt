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



@Composable
fun CustomBuildEditorSheet(
  initialBuild: CustomBuildData,
  allChampions: List<ChampionData>,
  itemsById: Map<String, ItemData>,
  runesById: Map<String, RuneData>,
  spellsById: Map<String, SpellData>,
  language: AppLanguage,
  onSave: (CustomBuildData) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  var selectedChampionId by remember(initialBuild.id, initialBuild.championId) {
    mutableStateOf(initialBuild.championId)
  }
  var buildName by remember(initialBuild.id, initialBuild.name) {
    mutableStateOf(initialBuild.name)
  }
  var selectedLane by remember(initialBuild.id, initialBuild.lane) {
    mutableStateOf(initialBuild.lane)
  }
  var starterId by remember(initialBuild.id, initialBuild.starterItemId) {
    mutableStateOf(resolveLegacyItemId(initialBuild.starterItemId))
  }
  var coreIds by remember(initialBuild.id, initialBuild.coreItemIds) {
    mutableStateOf(initialBuild.coreItemIds.map(::resolveLegacyItemId).distinct().take(5))
  }
  var bootsId by remember(initialBuild.id, initialBuild.bootsId) {
    mutableStateOf(resolveLegacyItemId(initialBuild.bootsId))
  }
  var enchantId by remember(initialBuild.id, initialBuild.enchantId) {
    mutableStateOf(resolveLegacyItemId(initialBuild.enchantId))
  }
  var keystoneId by remember(initialBuild.id, initialBuild.keystoneId) {
    mutableStateOf(resolveLegacyRuneId(initialBuild.keystoneId))
  }
  var minorRuneIds by remember(initialBuild.id, initialBuild.minorRuneIds) {
    val resolved = initialBuild.minorRuneIds.map(::resolveLegacyRuneId).take(4).toMutableList()
    val fallbackDefaults = listOf("triumph", "coup_de_grace", "legend_alacrity", "bone_plating")
    while (resolved.size < 4) {
      val nextFallback = fallbackDefaults.firstOrNull { it !in resolved } ?: "bone_plating"
      resolved.add(nextFallback)
    }
    mutableStateOf(resolved.toList())
  }
  var spellIds by remember(initialBuild.id, initialBuild.spellIds) {
    mutableStateOf(initialBuild.spellIds.take(2))
  }
  var notes by remember(initialBuild.id, initialBuild.notes) {
    mutableStateOf(initialBuild.notes)
  }

  var showChampPicker by remember { mutableStateOf(false) }
  var activeSlotTarget by remember { mutableStateOf<EditorSlotTarget?>(null) }

  val champMap = remember(allChampions) { allChampions.associateBy { it.id } }
  val selectedChamp = champMap[selectedChampionId] ?: allChampions.firstOrNull()
  val allItemsList = remember(itemsById) { itemsById.values.toList() }
  val allRunesList = remember(runesById) { runesById.values.toList() }
  val allSpellsList = remember(spellsById) { spellsById.values.toList() }

  val totalGoldCost =
    remember(starterId, coreIds, bootsId, enchantId, itemsById) {
      val starterCost = itemsById[starterId]?.cost ?: 0
      val coreCost = coreIds.sumOf { itemsById[it]?.cost ?: 0 }
      val bootsCost = itemsById[bootsId]?.cost ?: 0
      val enchantCost = itemsById[enchantId]?.cost ?: 0
      starterCost + coreCost + bootsCost + enchantCost
    }

  val counterCoverage =
    remember(coreIds, bootsId, enchantId, itemsById) {
      (coreIds + bootsId + enchantId)
        .mapNotNull { itemsById[it] }
        .flatMap { it.counterTags }
        .distinct()
    }

  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("custom_build_editor_sheet"),
  ) {
    ProvideSafeTextToolbar {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(max = 680.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (initialBuild.id == 0L) {
              if (language == AppLanguage.TH) "สร้างเซ็ตไอเทมเอง" else "Create Custom Build"
            } else {
              if (language == AppLanguage.TH) "แก้ไขเซ็ตไอเทม" else "Edit Custom Build"
            },
          style = MaterialTheme.typography.titleLarge,
          color = HextechGoldBright,
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("custom_build_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      val palette = LocalRiftPalette.current
      // Champion selector card
      selectedChamp?.let { champ ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.55f)),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { showChampPicker = true }
              .testTag("custom_build_pick_champion"),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ChampionCrestAvatar(champion = champ, size = 42.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = champ.displayName(language),
                style = MaterialTheme.typography.titleSmall,
                color = HextechGoldBright,
              )
              Text(
                text = if (language == AppLanguage.TH) "แตะเพื่อเปลี่ยนแชมเปี้ยน" else "Tap to change champion",
                style = MaterialTheme.typography.labelSmall,
                color = ArcaneCyan,
              )
            }
            Icon(Icons.Default.SwapHoriz, contentDescription = "Change champion", tint = HextechGold)
          }
        }
      }

      // Build Name & Notes
      OutlinedTextField(
        value = buildName,
        onValueChange = { buildName = it },
        modifier = Modifier.fillMaxWidth().testTag("custom_build_name_input"),
        label = {
          Text(if (language == AppLanguage.TH) "ชื่อเซ็ต (เช่น Jinx เจาะแทงค์)" else "Build Name")
        },
        singleLine = true,
      )

      // Lane Selector
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Lane.entries.forEach { lane ->
          FilterChip(
            selected = selectedLane == lane,
            onClick = { selectedLane = lane },
            modifier = Modifier.testTag("custom_build_lane_${lane.name}"),
            label = { Text(if (language == AppLanguage.TH) lane.labelTh else lane.labelEn) },
          )
        }
      }

      // Summary bar: Gold & Tags
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (language == AppLanguage.TH) "ราคารวมทั้งเซ็ต" else "Total Build Gold",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${totalGoldCost}g",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = HextechGoldBright,
              modifier = Modifier.testTag("custom_build_total_gold"),
            )
          }
          if (counterCoverage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              counterCoverage.take(6).forEach { tag ->
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = AdvantageEmerald.copy(alpha = 0.14f),
                  border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.45f)),
                ) {
                  Text(
                    text = tag.name.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdvantageEmerald,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Starter, Boots, Active Row
      Text(
        text =
          if (language == AppLanguage.TH) "เริ่มต้น • รองเท้า • ไอเทมกดใช้ (แตะเพื่อเปลี่ยน)"
          else "Starter • Boots • Active Item (Tap to change)",
        style = MaterialTheme.typography.labelMedium,
        color = ArcaneCyan,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        itemsById[starterId]?.let { item ->
          ItemIconSlot(
            item = item,
            language = language,
            onClick = { activeSlotTarget = EditorSlotTarget.Starter },
            accentColor = ArcaneCyan,
            badgeText = "Start",
            badgeColor = ArcaneCyan,
            showCost = true,
            showName = true,
            modifier = Modifier.testTag("editor_slot_starter"),
          )
        }
        itemsById[bootsId]?.let { item ->
          ItemIconSlot(
            item = item,
            language = language,
            onClick = { activeSlotTarget = EditorSlotTarget.Boots },
            accentColor = HextechGold,
            badgeText = if (language == AppLanguage.TH) "รองเท้า" else "Boots",
            badgeColor = HextechGold,
            showCost = true,
            showName = true,
            modifier = Modifier.testTag("editor_slot_boots"),
          )
        }
        itemsById[enchantId]?.let { item ->
          ItemIconSlot(
            item = item,
            language = language,
            onClick = { activeSlotTarget = EditorSlotTarget.Enchant },
            accentColor = SkillViolet,
            badgeText = "Active",
            badgeColor = SkillViolet,
            showCost = true,
            showName = true,
            modifier = Modifier.testTag("editor_slot_enchant"),
          )
        }
      }

