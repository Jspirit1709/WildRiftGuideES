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



                when (geminiState) {
                  is GeminiUiState.Loading -> {
                    item(key = "gemini_loading") {
                      Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = palette.surfaceHigh,
                        border = minimalSurfaceBorder(palette.secondary),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(12.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                          CircularProgressIndicator(
                            color = palette.secondary,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                          )
                          val modelHint = geminiState.modelLabel.takeIf { it.isNotBlank() } ?: "WR-AI Coach"
                          Text(
                            text =
                              if (lang == AppLanguage.TH) "กำลังวิเคราะห์คำแนะนำ ($modelHint)..."
                              else "Analyzing matchup with $modelHint...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondary,
                          )
                        }
                      }
                    }
                  }
                  is GeminiUiState.Streaming -> {
                    item(key = "gemini_streaming") {
                      val modelHint = geminiState.modelLabel.takeIf { it.isNotBlank() } ?: "AI"
                      AdviceSpotlightCard(
                        cardId = "gemini_streaming",
                        accentColor = palette.secondary,
                        badgeText =
                          if (lang == AppLanguage.TH) "กำลังตอบ ($modelHint)..."
                          else "STREAMING ($modelHint)...",
                        title = null,
                        body = geminiState.text,
                        compact = isCompactHeight,
                        language = lang,
                        isSpeaking = false,
                      )
                    }
                  }
                  is GeminiUiState.Error -> {
                    item(key = "gemini_error") {
                      Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = palette.surface,
                        border = minimalSurfaceBorder(ThreatCrimson),
                        modifier = Modifier.fillMaxWidth().testTag("coach_error_card"),
                      ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                          Text(
                            text = geminiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ThreatCrimson,
                          )
                          Spacer(modifier = Modifier.height(10.dp))
                          FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            geminiState.suggestedFallbackModelId?.let { fallbackId ->
                              val fallbackSpec = AiModelCatalog.findById(fallbackId)
                              Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.secondaryContainer,
                                border = minimalSurfaceBorder(palette.secondary),
                                modifier =
                                  Modifier.minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSwitchModelAndRetry(fallbackId) }
                                    .testTag("coach_switch_fallback_button"),
                              ) {
                                Text(
                                  text =
                                    if (lang == AppLanguage.TH) "สลับไป ${fallbackSpec.shortBadge}"
                                    else "Switch to ${fallbackSpec.shortBadge}",
                                  style = MaterialTheme.typography.labelLarge,
                                  fontWeight = FontWeight.Bold,
                                  color = palette.secondary,
                                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                              }
                            }
                            Surface(
                              shape = RoundedCornerShape(8.dp),
                              color = palette.primaryContainer,
                              border = minimalSurfaceBorder(palette.primary),
                              modifier =
                                Modifier.minimumInteractiveComponentSize()
                                  .clip(RoundedCornerShape(8.dp))
                                  .clickable {
                                    if (geminiState.errorKind == CoachErrorKind.INVALID_KEY) {
                                      showFreeKeysSheet = true
                                    } else {
                                      showModelPicker = true
                                    }
                                  }
                                  .testTag("coach_error_open_keys_button"),
                            ) {
                              Text(
                                text =
                                  if (geminiState.errorKind == CoachErrorKind.INVALID_KEY) {
                                    if (lang == AppLanguage.TH) "แก้ Key ฟรี" else "Edit Key"
                                  } else {
                                    if (lang == AppLanguage.TH) "เปลี่ยนโมเดล / ใส่ Key" else "Models / Keys"
                                  },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryBright,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                              )
                            }
                            Surface(
                              shape = RoundedCornerShape(8.dp),
                              color = palette.surfaceHigh,
                              border = minimalSurfaceBorder(ThreatCrimson),
                              modifier =
                                Modifier.minimumInteractiveComponentSize()
                                  .clip(RoundedCornerShape(8.dp))
                                  .clickable(onClick = onRetryGemini)
                                  .testTag("coach_retry_gemini_button"),
                            ) {
                              Text(
                                text = if (lang == AppLanguage.TH) "ลองใหม่" else "Retry",
                                style = MaterialTheme.typography.labelLarge,
                                color = ThreatCrimson,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                              )
                            }
                            Surface(
                              shape = RoundedCornerShape(8.dp),
                              color = palette.primaryContainer,
                              border = minimalSurfaceBorder(palette.primary),
                              modifier =
                                Modifier.minimumInteractiveComponentSize()
                                  .clip(RoundedCornerShape(8.dp))
                                  .clickable { selectedTab = 0 }
                                  .testTag("coach_fallback_offline_button"),
                            ) {
                              Text(
                                text = strings.offlinePlaybookTab,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryBright,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                  else -> Unit
                }
              }
            }
            else -> {
              CoachLivePanel(
                liveState = liveState,
                speechState = speechState,
                isQuickCaptureActive = isQuickCaptureActive,
                language = lang,
                isCompactHeight = isCompactHeight,
                onStartCountdownCapture = onStartLiveCountdown,
                onCancelCountdown = onCancelLiveCountdown,
                onPickLiveUri = onPickLiveUri,
                onToggleAutoSpeak = onToggleAutoSpeakLive,
                onSpeakBriefing = onSpeakLiveBriefing,
                onCapturePermissionDeclined = onLivePermissionDeclined,
                onOpenAnalyzer = onOpenAnalyzer,
                onOpenDraft = onOpenDraft,
                onOpenChampionDetail = onOpenChampionDetail,
              )
            }
          }
        }
      }

      // Slim Bottom Input Dock (only shown on AI Coach tab)
      if (selectedTab == 1) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = minimalSurfaceBorder(palette.secondary),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (isCompactHeight) 2.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (messages.isNotEmpty()) {
              IconButton(
                onClick = onClearChat,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_clear_chat_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteSweep,
                  contentDescription = "Clear chat",
                  tint = palette.textSecondary,
                  modifier = Modifier.size(topIconSize),
                )
              }
            }
            OutlinedTextField(
              value = questionInput,
              onValueChange = { questionInput = it },
              modifier = Modifier.weight(1f).testTag("coach_question_input"),
              placeholder = {
                Text(
                  text =
                    if (isCompactHeight) {
                      if (lang == AppLanguage.TH) "ถามโค้ช AI..." else "Ask AI Coach..."
                    } else {
                      strings.askGeminiHint
                    },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              maxLines = if (isCompactHeight) 2 else 3,
              textStyle = MaterialTheme.typography.bodyMedium,
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = palette.secondary,
                  unfocusedBorderColor = Color.Transparent,
                  focusedTextColor = palette.textPrimary,
                  unfocusedTextColor = palette.textPrimary,
                ),
            )
            val canSend =
              questionInput.isNotBlank() &&
                geminiState !is GeminiUiState.Loading &&
                geminiState !is GeminiUiState.Streaming
            IconButton(
              onClick = {
                val q = questionInput
                questionInput = ""
                onAskGemini(q)
              },
              enabled = canSend,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_send_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = strings.sendPrompt,
                tint = if (canSend) palette.secondary else palette.textMuted,
                modifier = Modifier.size(headerIconSize),
              )
            }
          }
        }
      }
    }
  }

