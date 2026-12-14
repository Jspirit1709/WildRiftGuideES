package com.riftwise.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.ai.AiModelCatalog
import com.riftwise.app.ai.AiProviderId
import com.riftwise.app.ai.CoachErrorKind
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppFontPreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.Lane
import com.riftwise.app.ui.components.AiEngineControlStrip
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.ChampionPickerBottomSheet
import com.riftwise.app.ui.components.CoachAppearanceQuickSheet
import com.riftwise.app.ui.components.CoachFormattedAdviceBody
import com.riftwise.app.ui.components.FreeApiKeysBottomSheet
import com.riftwise.app.ui.components.ModelPickerBottomSheet
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.RiftThemePalette
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.CoachChatMessage
import com.riftwise.app.ui.viewmodel.CoachPromptCategory
import com.riftwise.app.ui.viewmodel.CoachUiState
import com.riftwise.app.ui.viewmodel.GeminiUiState
import com.riftwise.app.ui.viewmodel.LiveCoachUiState
import com.riftwise.app.ui.viewmodel.ProviderKeyTestState
import kotlinx.coroutines.launch



                    if (state.enemyContext.isNotEmpty()) {
                      Text(
                        text =
                          (if (lang == AppLanguage.TH) "รับมือ: " else "Matchup vs ") +
                            state.enemyContext.joinToString(", ") { it.displayName(lang) },
                        style = MaterialTheme.typography.labelMedium,
                        color = ThreatCrimson,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    if (playbookSections.isNotEmpty()) {
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        val jumpLabels =
                          if (lang == AppLanguage.TH) listOf("ต้นเกม", "กลางเกม", "ท้ายเกม")
                          else listOf("Early", "Mid", "Late")
                        playbookSections.forEachIndexed { idx, _ ->
                          val chipColor = phaseAccentColor(idx, palette)
                          Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceHigh,
                            border = minimalSurfaceBorder(chipColor),
                            modifier =
                              Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                coroutineScope.launch {
                                  playbookListState.animateScrollToItem(idx + 1)
                                }
                              },
                          ) {
                            Text(
                              text = jumpLabels.getOrElse(idx) { "${idx + 1}" },
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.SemiBold,
                              color = chipColor,
                              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                }

                itemsIndexed(playbookSections, key = { idx, sec -> "${idx}_${sec.titleEn}" }) { index, section ->
                  val cardId = "playbook_$index"
                  val phaseAccent = phaseAccentColor(index, palette)
                  val phaseBadge =
                    when (index) {
                      0 -> if (lang == AppLanguage.TH) "EARLY • ต้นเกม" else "EARLY PHASE"
                      1 -> if (lang == AppLanguage.TH) "MID • กลางเกม" else "MID PHASE"
                      else -> if (lang == AppLanguage.TH) "LATE • ท้ายเกม" else "LATE PHASE"
                    }
                  val titleText = section.title(lang)
                  val bodyText = section.body(lang)

                  AdviceSpotlightCard(
                    cardId = cardId,
                    accentColor = phaseAccent,
                    badgeText = phaseBadge,
                    title = titleText,
                    body = bodyText,
                    compact = isCompactHeight,
                    language = lang,
                    isSpeaking = speechState.isSpeaking && speechState.activeMessageId == cardId,
                    onToggleSpeak = { onToggleSpeak(cardId, "$titleText. $bodyText") },
                  )
                }
              }
            }
            1 -> {
              val chatListState = rememberLazyListState()
              val isBusy =
                geminiState is GeminiUiState.Loading || geminiState is GeminiUiState.Streaming
              val visiblePrompts =
                remember(state.quickPrompts, selectedPromptCategory) {
                  if (selectedPromptCategory == CoachPromptCategory.ALL) {
                    state.quickPrompts
                  } else {
                    state.quickPrompts.filter { it.category == selectedPromptCategory }
                  }
                }

              LaunchedEffect(messages.size, geminiState) {
                if (messages.isNotEmpty() || geminiState !is GeminiUiState.Idle) {
                  val targetIdx = (chatListState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                  chatListState.animateScrollToItem(targetIdx)
                }
              }

              LazyColumn(
                state = chatListState,
                modifier = Modifier.fillMaxSize().testTag("coach_chat_list"),
                contentPadding =
                  PaddingValues(
                    horizontal = if (isCompactHeight) 8.dp else 12.dp,
                    vertical = if (isCompactHeight) 5.dp else 12.dp,
                  ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 5.dp else 10.dp),
              ) {
                item(key = "prompt_categories_row") {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(CoachPromptCategory.entries) { _, cat ->
                      val selectedCat = selectedPromptCategory == cat
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color =
                          if (selectedCat) palette.primaryContainer
                          else palette.surfaceHigh,
                        border =
                          minimalSurfaceBorder(
                            if (selectedCat) palette.primaryBright else null
                          ),
                        modifier =
                          Modifier.clip(RoundedCornerShape(999.dp))
                            .clickable { selectedPromptCategory = cat }
                            .testTag("coach_prompt_cat_${cat.name}"),
                      ) {
                        Text(
                          text = if (lang == AppLanguage.TH) cat.labelTh else cat.labelEn,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = if (selectedCat) FontWeight.Bold else FontWeight.Medium,
                          color = if (selectedCat) palette.primaryBright else palette.textSecondary,
                          modifier =
                            Modifier.padding(
                              horizontal = 10.dp,
                              vertical = if (isCompactHeight) 3.dp else 5.dp,
                            ),
                        )
                      }
                    }
                  }
                }

                item(key = "quick_prompts_row") {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(visiblePrompts, key = { _, p -> p.id }) { idx, prompt ->
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surfaceHigh,
                        border = minimalSurfaceBorder(palette.secondary),
                        modifier =
                          Modifier.clip(RoundedCornerShape(999.dp))
                            .clickable(enabled = !isBusy) { onAskGemini(prompt.fullQuestion) }
                            .testTag("coach_quick_prompt_$idx"),
                      ) {
                        Text(
                          text = prompt.shortLabel,
                          style = MaterialTheme.typography.labelMedium,
                          color = if (isBusy) palette.textMuted else palette.secondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier =
                            Modifier.padding(
                              horizontal = 10.dp,
                              vertical = if (isCompactHeight) 4.dp else 6.dp,
                            ),
                        )
                      }
                    }
                  }
                }

                if (messages.isEmpty() && geminiState is GeminiUiState.Idle) {
                  item(key = "gemini_empty_spotlight") {
                    AdviceSpotlightCard(
                      cardId = "gemini_welcome",
                      accentColor = palette.secondary,
                      badgeText = "WR-AI COACH • PATCH ${state.activePatchVersion}",
                      title =
                        if (lang == AppLanguage.TH) "พร้อมวิเคราะห์แมตช์อัปให้คุณทันที"
                        else "Ready for Live Matchup Coaching",
                      body =
                        if (lang == AppLanguage.TH) {
                          val champName = state.selectedChampion?.displayName(lang) ?: ""
                          val laneLabel = state.selectedLane.labelTh
                          "กดปุ่มคำถามกลยุทธ์ด้านบนเพื่อถามทันทีในคลิกเดียว หรือพิมพ์ถามแผนเล่น $champName ($laneLabel) ด้านล่าง"
                        } else {
                          val champName = state.selectedChampion?.displayName(lang) ?: ""
                          val laneLabel = state.selectedLane.labelEn
                          "Tap any categorized strategy chip above to ask in 1 tap, or ask a custom question for $champName ($laneLabel)."
                        },
                      compact = isCompactHeight,
                      language = lang,
                      isSpeaking = false,
                    )
                  }
                }

                itemsIndexed(messages, key = { _, msg -> msg.id }) { _, msg ->
                  if (msg.isUser) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                      Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.primaryContainer,
                        border = minimalSurfaceBorder(palette.primary),
                        modifier = Modifier.widthIn(max = 300.dp),
                      ) {
                        val userMsgStyle = MaterialTheme.typography.bodyMedium
                        Text(
                          text = msg.text,
                          style = userMsgStyle.copy(lineHeight = userMsgStyle.fontSize * 1.42f),
                          color = palette.primaryBright,
                          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                      }
                    }
                  } else {
                    val activeModelBadge =
                      msg.modelLabel.ifBlank { "WR-AI COACH" } +
                        if (msg.isFallbackUsed) " (Fallback)" else ""
                    AdviceSpotlightCard(
                      cardId = msg.id,
                      accentColor = palette.secondary,
                      badgeText = activeModelBadge,
                      cachedBadgeText =
                        if (msg.fromCache) {
                          if (lang == AppLanguage.TH) "แคช • 0 โทเคน" else "Cached • 0 Tokens"
                        } else null,
                      title = null,
                      body = msg.text,
                      compact = isCompactHeight,
                      language = lang,
                      isSpeaking = speechState.isSpeaking && speechState.activeMessageId == msg.id,
                      onToggleSpeak = { onToggleSpeak(msg.id, msg.text) },
                      onCopy = { clipboardManager.setText(AnnotatedString(msg.text)) },
                      onRefresh =
                        if (!isBusy && msg.questionText.isNotBlank()) {
                          { onRegenerateQuestion(msg.questionText) }
                        } else null,
                    )
                  }
                }

