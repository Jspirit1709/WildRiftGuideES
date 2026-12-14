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



          // In-Screen Quick Appearance Customizer Button (Synced with Settings)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.surfaceHigh,
            border = minimalSurfaceBorder(palette.primary),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showAppearanceSheet = true }
                .testTag("coach_quick_appearance_button"),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Palette,
                contentDescription =
                  if (lang == AppLanguage.TH) "ปรับสี ฟอนต์ และขนาด AI Coach"
                  else "Customize AI Coach appearance",
                tint = palette.primaryBright,
                modifier = Modifier.size(topIconSize),
              )
            }
          }
        }
      }

      // Live Matchup Context Summary Bar (Active Champion + Lane + Enemy Threats + Journal Memory)
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.surface,
        border = minimalSurfaceBorder(),
        modifier = Modifier.fillMaxWidth().testTag("coach_matchup_summary_bar"),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 3.dp else 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = if (lang == AppLanguage.TH) "บริบท:" else "Context:",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.textMuted,
            maxLines = 1,
          )
          if (state.enemyContext.isNotEmpty()) {
            Text(
              text = "vs",
              style = MaterialTheme.typography.labelSmall,
              color = ThreatCrimson,
              fontWeight = FontWeight.Bold,
            )
            LazyRow(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              itemsIndexed(state.enemyContext, key = { _, e -> e.id }) { _, enemy ->
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = palette.surfaceHigh,
                  border = minimalSurfaceBorder(ThreatCrimson),
                  modifier =
                    Modifier.clip(RoundedCornerShape(999.dp))
                      .clickable { onOpenChampionDetail(enemy.id) },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    ChampionCrestAvatar(
                      champion = enemy,
                      size = if (compactIcons) 16.dp else 20.dp,
                    )
                    Text(
                      text = enemy.displayName(lang),
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.textPrimary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          } else {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(palette.secondary),
              modifier =
                Modifier.weight(1f, fill = false)
                  .clip(RoundedCornerShape(999.dp))
                  .clickable(onClick = onOpenAnalyzer)
                  .testTag("coach_context_add_enemies"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Security,
                  contentDescription = null,
                  tint = palette.secondary,
                  modifier = Modifier.size(if (compactIcons) 12.dp else 15.dp),
                )
                Text(
                  text =
                    if (lang == AppLanguage.TH) "ยังไม่ระบุศัตรู • แตะเลือกใน 1v5"
                    else "No enemies set • Pick in 1v5",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.secondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(modifier = Modifier.weight(1f))
          }

          if (state.journalGameCount > 0) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(AdvantageEmerald),
              modifier = Modifier.testTag("coach_journal_memory_badge"),
            ) {
              Text(
                text =
                  if (lang == AppLanguage.TH) "จำ ${state.journalGameCount} เกม"
                  else "${state.journalGameCount} matches",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = AdvantageEmerald,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      // AI Model Switcher, Cache Counter & Free API Keys Bar (visible on AI & Live tabs)
      if (selectedTab == 1 || selectedTab == 2) {
        AiEngineControlStrip(
          selectedModelId =
            if (selectedTab == 2) state.selectedLiveModelId else state.selectedCoachModelId,
          keyStatus = state.keyStatus,
          cacheStats = state.cacheStats,
          cooldownModelIds = state.cooldownModelIds,
          forVision = selectedTab == 2,
          language = lang,
          onOpenModelPicker = { showModelPicker = true },
          onOpenApiKeys = { showFreeKeysSheet = true },
          onOpenCacheInfo = { showCacheInfoDialog = true },
        )
      }

      // Optional TTS error banner (only shown if device TTS fails)
      speechState.errorMessage?.let { speechErr ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(WarningAmber),
          modifier = Modifier.fillMaxWidth().testTag("coach_tts_error_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = speechErr,
              style = MaterialTheme.typography.labelSmall,
              color = WarningAmber,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = onClearSpeechError,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Dismiss speech error",
                tint = WarningAmber,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // HERO SPOTLIGHT ADVICE VIEWPORT — Clean Modern Minimal Dark layered canvas
      val spotlightAccent =
        when (selectedTab) {
          0 -> palette.primary
          1 -> palette.secondary
          else -> AdvantageEmerald
        }
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surfaceNavy,
        tonalElevation = 0.dp,
        border = minimalSurfaceBorder(spotlightAccent),
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("coach_advice_spotlight"),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          when (selectedTab) {
            0 -> {
              val playbookListState = rememberLazyListState()
              val playbookSections = state.offlinePlaybook

              LazyColumn(
                state = playbookListState,
                modifier = Modifier.fillMaxSize().testTag("coach_playbook_list"),
                contentPadding =
                  PaddingValues(
                    horizontal = if (isCompactHeight) 8.dp else 12.dp,
                    vertical = if (isCompactHeight) 6.dp else 12.dp,
                  ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp),
              ) {
                item(key = "playbook_header") {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.MenuBook,
                          contentDescription = null,
                          tint = palette.primaryBright,
                          modifier = Modifier.size(headerIconSize),
                        )
                        Text(
                          text =
                            if (lang == AppLanguage.TH) "คู่มือและคำแนะนำการเล่น"
                            else "Tactical Playbook & Advice",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = palette.primaryBright,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surfaceHigh,
                        border = minimalSurfaceBorder(palette.primary),
                      ) {
                        Text(
                          text = "Patch ${state.activePatchVersion}",
                          style = MaterialTheme.typography.labelSmall,
                          color = palette.primaryBright,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                      }
                    }

