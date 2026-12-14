package com.riftwise.app.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.capture.QuickScanCoordinator
import com.riftwise.app.capture.QuickScanUiState
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.LaneDifficulty
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.ItemIconSlot
import com.riftwise.app.ui.components.RuneIconSlot
import com.riftwise.app.ui.components.SpellIconSlot
import com.riftwise.app.ui.components.rememberSafePickVisualMediaLauncher
import com.riftwise.app.ui.components.rememberSafeScreenCaptureStarter
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.AnalyzerUiState
import com.riftwise.app.ui.viewmodel.CoachUiState
import com.riftwise.app.ui.viewmodel.GeminiUiState
import com.riftwise.app.ui.viewmodel.LiveCoachUiState



    // 3. 6-Slot Build Icon Row + Rune & Spell Badges + Inline 2-Line Tooltip
    val build = state.smartBuild
    if (build != null) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(HextechGold),
        modifier = Modifier.fillMaxWidth().testTag("overlay_counter_build_strip"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(11.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text =
                if (lang == AppLanguage.TH) "ไอเทมแนะนำ (แตะไอคอนดูเหตุผล)"
                else "Counter Build (Tap icon)",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = HextechGoldBright,
            )
            Surface(
              onClick = onAskCoach,
              shape = RoundedCornerShape(8.dp),
              color = palette.surfaceHighest,
              border = minimalSurfaceBorder(palette.secondary),
              modifier = Modifier.testTag("overlay_counter_ask_coach_button"),
            ) {
              Text(
                text = if (lang == AppLanguage.TH) "ถามโค้ช" else "Ask AI",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.secondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          val entries =
            remember(build) {
              buildList {
                add(build.recommendedBoots)
                add(build.recommendedEnchant)
                addAll(build.prioritizedItems.take(4))
              }.distinctBy { it.item.id }
            }

          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("overlay_counter_build_row"),
          ) {
            items(entries, key = { it.item.id }) { entry ->
              ItemIconSlot(
                item = entry.item,
                size = 38.dp,
                accentColor =
                  when {
                    inspectedItem?.id == entry.item.id -> palette.primaryBright
                    entry.isAdapted -> HextechGold
                    else -> palette.outline
                  },
                showCost = false,
                showName = false,
                language = lang,
                modifier = Modifier.testTag("overlay_build_item_${entry.item.id}"),
                onClick = {
                  inspectedRune = null
                  inspectedSpell = null
                  inspectedItem = entry.item
                  inspectedNote = entry.reason(lang)
                },
              )
            }
            build.keystone?.let { rune ->
              item(key = "rune_${rune.id}") {
                RuneIconSlot(
                  rune = rune,
                  size = 36.dp,
                  showLabel = false,
                  language = lang,
                  modifier = Modifier.testTag("overlay_build_rune_${rune.id}"),
                  onClick = {
                    inspectedItem = null
                    inspectedSpell = null
                    inspectedRune = rune
                    inspectedNote = rune.desc(lang)
                  },
                )
              }
            }
            items(build.spells.take(2), key = { "spell_${it.id}" }) { spell ->
              SpellIconSlot(
                spell = spell,
                size = 34.dp,
                showLabel = false,
                language = lang,
                modifier = Modifier.testTag("overlay_build_spell_${spell.id}"),
                onClick = {
                  inspectedItem = null
                  inspectedRune = null
                  inspectedSpell = spell
                  inspectedNote = spell.desc(lang)
                },
              )
            }
          }

          // Inline 2-Line Tooltip Banner (No modal window needed)
          val activeTitle =
            when {
              inspectedItem != null ->
                "${inspectedItem!!.displayName(lang)} • ${inspectedItem!!.cost}g"
              inspectedRune != null -> inspectedRune!!.displayName(lang)
              inspectedSpell != null ->
                listOfNotNull(
                  inspectedSpell!!.displayName(lang),
                  inspectedSpell!!.cooldownNote.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
              else -> null
            }
          if (activeTitle != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHighest,
              border = minimalSurfaceBorder(palette.primary),
              modifier = Modifier.fillMaxWidth().testTag("overlay_counter_item_tooltip"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = activeTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = inspectedNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(
                  onClick = {
                    inspectedItem = null
                    inspectedRune = null
                    inspectedSpell = null
                  },
                  modifier = Modifier.size(24.dp),
                ) {
                  Icon(
                    Icons.Default.Close,
                    contentDescription = "Close tooltip",
                    tint = palette.textMuted,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    // 4. Compact Counter Picks by Lane & Teamfight/Missing-Role Picks
    if (
      draftReport != null &&
        (draftReport.laneCounterPicks.isNotEmpty() || draftReport.teamNeedPicks.isNotEmpty())
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(SkillViolet),
        modifier = Modifier.fillMaxWidth().testTag("overlay_counter_picks_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(11.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (draftReport.laneCounterPicks.isNotEmpty()) {
            Text(
              text =
                if (lang == AppLanguage.TH) "ตัวแก้ทางศัตรู (แยกตามเลน)"
                else "Lane Counters",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = ThreatCrimson,
            )
            draftReport.laneCounterPicks.forEach { group ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text =
                    when (group.lane) {
                      Lane.BARON -> if (lang == AppLanguage.TH) "บารอน" else "Baron"
                      Lane.JUNGLE -> if (lang == AppLanguage.TH) "ป่า" else "JG"
                      Lane.MID -> if (lang == AppLanguage.TH) "กลาง" else "Mid"
                      Lane.DRAGON -> if (lang == AppLanguage.TH) "มังกร" else "Duo"
                      Lane.SUPPORT -> if (lang == AppLanguage.TH) "ซัพ" else "Sup"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = HextechGold,
                  modifier = Modifier.width(38.dp),
                )
                ChampionCrestAvatar(champion = group.targetEnemy, size = 18.dp)
                Text(
                  text = "➔",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
                LazyRow(
                  modifier = Modifier.weight(1f),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  items(group.counters, key = { "ov_cnt_${group.lane.name}_${it.champion.id}" }) { c ->
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = AdvantageEmerald.copy(alpha = 0.14f),
                      border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.5f)),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        ChampionCrestAvatar(champion = c.champion, size = 16.dp)
                        Text(
                          text = c.champion.displayName(lang),
                          style = MaterialTheme.typography.labelSmall,
                          color = palette.textPrimary,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

