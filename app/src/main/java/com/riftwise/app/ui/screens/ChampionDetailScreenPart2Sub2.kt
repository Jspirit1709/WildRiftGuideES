package com.riftwise.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.CustomBuildData
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.tier3BootUpgradeId
import com.riftwise.app.data.remote.DDragonIconResolver
import com.riftwise.app.ui.components.AbilityIconBadge
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.CustomBuildEditorSheet
import com.riftwise.app.ui.components.DamageTypeBadge
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.ItemIconSlot
import com.riftwise.app.ui.components.MiniInspectHost
import com.riftwise.app.ui.components.MiniInspectTarget
import com.riftwise.app.ui.components.PatchBadgePill
import com.riftwise.app.ui.components.SpellIconSlot
import com.riftwise.app.ui.components.TierBadge
import com.riftwise.app.ui.components.WildRiftRuneLoadoutStrip
import com.riftwise.app.ui.components.WinRatePillsRow
import com.riftwise.app.ui.components.buildDefaultCustomDraft
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.ChampionsUiState



            Spacer(modifier = Modifier.height(6.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border =
                minimalSurfaceBorder(
                  if (laneLoadout.isOffMetaLane) palette.secondary.copy(alpha = 0.55f)
                  else palette.primary.copy(alpha = 0.55f),
                ),
              modifier = Modifier.fillMaxWidth().testTag("detail_lane_condition"),
            ) {
              Text(
                text =
                  if (lang == AppLanguage.TH) laneLoadout.conditionNoteTh
                  else laneLoadout.conditionNoteEn,
                style = MaterialTheme.typography.bodySmall,
                color = if (laneLoadout.isOffMetaLane) palette.secondary else palette.primaryBright,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val starterItem = state.itemsById[laneLoadout.starterItemId]
            val coreItems = laneLoadout.coreItemIds.mapNotNull { state.itemsById[it] }
            val bootsItem = state.itemsById[laneLoadout.bootsId]
            val tier3BootsItem =
              bootsItem?.let { tier3BootUpgradeId(it.id) }?.let { state.itemsById[it] }
            val enchantItem = state.itemsById[laneLoadout.enchantId]
            val keystone = state.runesById[laneLoadout.keystoneId]
            val minorRunes = laneLoadout.minorRuneIds.mapNotNull { state.runesById[it] }
            val spells = laneLoadout.spellIds.mapNotNull { state.spellsById[it] }

            Text(
              text =
                if (lang == AppLanguage.TH) "เริ่มต้น & ไอเทมหลัก (${selectedLane.labelTh}):"
                else "Starter & Core Build (${selectedLane.labelEn}):",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
              modifier = Modifier.testTag("detail_build_items_row"),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              starterItem?.let { item ->
                item(key = "starter_${selectedLane.name}_${item.id}") {
                  ItemIconSlot(
                    item = item,
                    language = lang,
                    onClick = { miniInspectTarget = MiniInspectTarget.Item(item) },
                    accentColor = palette.secondary,
                    badgeText = "Start",
                    badgeColor = palette.secondary,
                    showCost = true,
                    showName = true,
                    modifier = Modifier.testTag("detail_item_${item.id}"),
                  )
                }
              }
              items(
                coreItems.size,
                key = { idx -> "core_${selectedLane.name}_${idx}_${coreItems[idx].id}" },
              ) { idx ->
                val item = coreItems[idx]
                ItemIconSlot(
                  item = item,
                  language = lang,
                  onClick = { miniInspectTarget = MiniInspectTarget.Item(item) },
                  accentColor = palette.primary,
                  badgeText = "#${idx + 1}",
                  badgeColor = palette.primary,
                  showCost = true,
                  showName = true,
                  modifier = Modifier.testTag("detail_item_${item.id}"),
                )
              }
              bootsItem?.let { item ->
                item(key = "boots_${selectedLane.name}_${item.id}") {
                  ItemIconSlot(
                    item = item,
                    language = lang,
                    onClick = { miniInspectTarget = MiniInspectTarget.Item(item) },
                    accentColor = AdvantageEmerald,
                    badgeText = if (lang == AppLanguage.TH) "รองเท้า" else "Boots",
                    badgeColor = AdvantageEmerald,
                    showCost = true,
                    showName = true,
                    modifier = Modifier.testTag("detail_item_${item.id}"),
                  )
                }
              }
              enchantItem?.let { item ->
                item(key = "enchant_${selectedLane.name}_${item.id}") {
                  ItemIconSlot(
                    item = item,
                    language = lang,
                    onClick = { miniInspectTarget = MiniInspectTarget.Item(item) },
                    accentColor = SkillViolet,
                    badgeText = "Active",
                    badgeColor = SkillViolet,
                    showCost = true,
                    showName = true,
                    modifier = Modifier.testTag("detail_item_${item.id}"),
                  )
                }
              }
              tier3BootsItem?.let { t3Item ->
                item(key = "boots_t3_${selectedLane.name}_${t3Item.id}") {
                  ItemIconSlot(
                    item = t3Item,
                    language = lang,
                    onClick = { miniInspectTarget = MiniInspectTarget.Item(t3Item) },
                    accentColor = palette.primaryBright,
                    badgeText = if (lang == AppLanguage.TH) "10น.+ T3" else "10m+ T3",
                    badgeColor = palette.primary,
                    showCost = true,
                    showName = true,
                    modifier = Modifier.testTag("detail_item_${t3Item.id}"),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) "รูน (รูนหลัก 1 + รูนรอง1 3 + รูนรอง2 1):"
                else "Runes (1 Keystone + 3 Primary + 1 Secondary):",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            WildRiftRuneLoadoutStrip(
              keystone = keystone,
              minorRunes = minorRunes,
              language = lang,
              onInspectRune = { rune -> miniInspectTarget = MiniInspectTarget.Rune(rune) },
              tagPrefix = "detail_rune_",
            )

            if (spells.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "Summoner Spells:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                spells.forEach { spell ->
                  SpellIconSlot(
                    spell = spell,
                    language = lang,
                    onClick = { miniInspectTarget = MiniInspectTarget.Spell(spell) },
                    modifier = Modifier.testTag("detail_spell_${spell.id}"),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = { editingCustomBuild = buildDefaultCustomDraft(champion, selectedLane) },
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("detail_customize_build_button"),
            ) {
              Icon(Icons.Default.Build, contentDescription = null, tint = palette.primary)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (lang == AppLanguage.TH) "จัดเซ็ตไอเทมเอง (${selectedLane.labelTh})"
                  else "Customize ${selectedLane.labelEn} Build",
                color = palette.primaryBright,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        // 3-Phase Game Plan Card
        item { ChampionGamePlanCard(champion = champion, lang = lang) }

        // Team Combo Synergy Partners
        item {
          ChampionTeamSynergyCard(
            champion = champion,
            allChampions = state.allChampions,
            lang = lang,
            onOpenChampionDetail = onOpenChampionDetail,
          )
        }

        // Strengths & Weaknesses
        item {
          HextechCard {
            Text(
              text = if (lang == AppLanguage.TH) "จุดแข็ง & จุดอ่อน" else "Strengths & Weaknesses",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            champion.strengths(lang).forEach { s ->
              Text(
                text = "+ $s",
                style = MaterialTheme.typography.bodySmall,
                color = AdvantageEmerald,
                modifier = Modifier.padding(vertical = 2.dp),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            champion.weaknesses(lang).forEach { w ->
              Text(
                text = "− $w",
                style = MaterialTheme.typography.bodySmall,
                color = ThreatCrimson,
                modifier = Modifier.padding(vertical = 2.dp),
              )
            }
          }
        }

        if (champCustomBuilds.isNotEmpty()) {
          item {
            Text(
              text =
                if (lang == AppLanguage.TH) "เซ็ตไอเทมของฉัน (${champCustomBuilds.size})"
                else "My Custom Builds (${champCustomBuilds.size})",
              style = MaterialTheme.typography.titleMedium,
              color = palette.primaryBright,
            )
          }
          items(champCustomBuilds, key = { "detail_cb_${it.id}" }) { cb ->
            CustomBuildCard(
              build = cb,
              champion = champion,
              itemsById = state.itemsById,
              runesById = state.runesById,
              spellsById = state.spellsById,
              language = lang,
              onEdit = { editingCustomBuild = cb },
              onDuplicate = {
                onSaveCustomBuild(cb.copy(id = 0L, name = "${cb.name} (Copy)"))
              },
              onDelete = { onDeleteCustomBuild(cb.id) },
              onInspectItem = { miniInspectTarget = MiniInspectTarget.Item(it) },
              onInspectRune = { miniInspectTarget = MiniInspectTarget.Rune(it) },
              onInspectSpell = { miniInspectTarget = MiniInspectTarget.Spell(it) },
              onOpenChampionDetail = onOpenChampionDetail,
            )
          }
        }

        // Counters & Favorable Matchups
        item {
          ChampionCountersCard(
            champion = champion,
            champMap = champMap,
            lang = lang,
            onOpenChampionDetail = onOpenChampionDetail,
          )
        }
      }
    }
  }

