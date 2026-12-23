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
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiProviderId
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachScreen(
  state: CoachUiState,
  geminiState: GeminiUiState,
  messages: List<CoachChatMessage>,
  speechState: CoachSpeechState,
  liveState: LiveCoachUiState,
  isQuickCaptureActive: Boolean,
  preferences: UserPreferences = UserPreferences(),
  keyTestStates: Map<AiProviderId, ProviderKeyTestState> = emptyMap(),
  openLiveTabRequest: Boolean = false,
  onConsumeOpenLiveTabRequest: () -> Unit = {},
  onSelectChampion: (ChampionData) -> Unit,
  onSelectLane: (Lane) -> Unit,
  onSelectThemePreset: (AppDarkThemePreset) -> Unit = {},
  onSelectFontPreset: (AppFontPreset) -> Unit = {},
  onChangeFontScale: (Float) -> Unit = {},
  onSelectIconSizePreset: (IconSizePreset) -> Unit = {},
  onToggleHighContrast: (Boolean) -> Unit = {},
  onSelectCoachModel: (String) -> Unit = {},
  onSelectLiveModel: (String) -> Unit = {},
  onRefreshModels: () -> Unit = {},
  onAddCustomModel: (AiProviderId, String, Boolean) -> Unit = { _, _, _ -> },
  onRemoveCustomModel: (String) -> Unit = {},
  onSaveAndTestApiKey: (AiProviderId, String) -> Unit = { _, _ -> },
  onClearApiKey: (AiProviderId) -> Unit = {},
  onClearAiCache: () -> Unit = {},
  onAskGemini: (String) -> Unit,
  onRegenerateQuestion: (String) -> Unit = {},
  onSwitchModelAndRetry: (String) -> Unit = {},
  onRetryGemini: () -> Unit,
  onClearChat: () -> Unit,
  onToggleSpeak: (id: String, text: String) -> Unit,
  onClearSpeechError: () -> Unit,
  onLiveModeVisible: (Boolean) -> Unit,
  onStartLiveCountdown: (() -> Unit) -> Unit,
  onCancelLiveCountdown: () -> Unit,
  onPickLiveUri: (Uri) -> Unit,
  onToggleAutoSpeakLive: () -> Unit,
  onSpeakLiveBriefing: () -> Unit,
  onLivePermissionDeclined: (String) -> Unit,
  onOpenAnalyzer: () -> Unit,
  onOpenDraft: () -> Unit,
  onOpenChampionDetail: (String) -> Unit = {},
) {
  val strings = LocalUiStrings.current
  val palette = LocalRiftPalette.current
  val isMiniMode = LocalInGameMiniMode.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val champAvatarSize = if (compactIcons) 22.dp else 28.dp
  val topIconSize = if (compactIcons) 15.dp else 19.dp
  val headerIconSize = if (compactIcons) 18.dp else 22.dp
  val highContrast = preferences.highContrastCards
  val lang = state.language
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedPromptCategory by remember { mutableStateOf(CoachPromptCategory.ALL) }
  var showChampPicker by remember { mutableStateOf(false) }
  var showModelPicker by remember { mutableStateOf(false) }
  var showFreeKeysSheet by remember { mutableStateOf(false) }
  var showCacheInfoDialog by remember { mutableStateOf(false) }
  var showAppearanceSheet by remember { mutableStateOf(false) }
  var laneMenuExpanded by remember { mutableStateOf(false) }
  var questionInput by remember { mutableStateOf("") }
  val clipboardManager = LocalClipboardManager.current
  val coroutineScope = rememberCoroutineScope()

  LaunchedEffect(openLiveTabRequest) {
    if (openLiveTabRequest) {
      selectedTab = 2
      onConsumeOpenLiveTabRequest()
    }
  }

  LaunchedEffect(selectedTab) { onLiveModeVisible(selectedTab == 2) }
  DisposableEffect(Unit) { onDispose { onLiveModeVisible(false) } }

  BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    val isCompactHeight = isMiniMode || maxHeight < 520.dp
    val showSegmentIcons = maxWidth >= 430.dp
    val outerPad = if (isCompactHeight) 8.dp else 14.dp

    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 780.dp)
          .padding(horizontal = outerPad, vertical = if (isCompactHeight) 3.dp else 10.dp),
      verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 10.dp),
    ) {
      // Clean borderless control bar + Quick Appearance Customizer
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surfaceNavy,
        border = minimalSurfaceBorder(),
        modifier = Modifier.fillMaxWidth().testTag("coach_compact_topbar"),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 6.dp, vertical = if (isCompactHeight) 2.dp else 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val selectedChamp = state.selectedChampion
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.surface,
            border = minimalSurfaceBorder(),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = selectedChamp != null) { showChampPicker = true }
                .testTag("coach_select_champion"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              if (selectedChamp != null) {
                ChampionCrestAvatar(champion = selectedChamp, size = champAvatarSize)
                Text(
                  text = selectedChamp.displayName(lang),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              } else {
                Text(
                  text = strings.selectYourChampion,
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
              Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = strings.selectYourChampion,
                tint = palette.textSecondary,
                modifier = Modifier.size(topIconSize),
              )
            }
          }

          Box {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surface,
              border = minimalSurfaceBorder(),
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { laneMenuExpanded = true }
                  .testTag("coach_select_lane_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (lang == AppLanguage.ES) state.selectedLane.labelES else state.selectedLane.labelEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textPrimary,
                  maxLines = 1,
                )
                Icon(
                  imageVector = Icons.Default.ArrowDropDown,
                  contentDescription = strings.selectLane,
                  tint = palette.textSecondary,
                  modifier = Modifier.size(topIconSize),
                )
              }
            }
            DropdownMenu(
              expanded = laneMenuExpanded,
              onDismissRequest = { laneMenuExpanded = false },
            ) {
              Lane.entries.forEach { lane ->
                val isSelectedLane = lane == state.selectedLane
                DropdownMenuItem(
                  text = {
                    Text(
                      text = if (lang == AppLanguage.ES) lane.labelES else lane.labelEn,
                      color = if (isSelectedLane) palette.primaryBright else palette.textPrimary,
                      fontWeight = if (isSelectedLane) FontWeight.Bold else FontWeight.Normal,
                    )
                  },
                  trailingIcon =
                    if (isSelectedLane) {
                      {
                        Icon(
                          imageVector = Icons.Default.Check,
                          contentDescription = null,
                          tint = palette.primaryBright,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    } else null,
                  onClick = {
                    onSelectLane(lane)
                    laneMenuExpanded = false
                  },
                  modifier = Modifier.testTag("coach_lane_option_${lane.name}"),
                )
              }
            }
          }

          // 3-Way Segmented Mode Toggle (Playbook | AI | Live)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.surface,
            border = minimalSurfaceBorder(),
          ) {
            Row(
              modifier = Modifier.padding(2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CompactModeSegment(
                selected = selectedTab == 0,
                label = if (lang == AppLanguage.ES) "Guía" else "Guía",
                showIcon = showSegmentIcons,
                icon = Icons.AutoMirrored.Filled.MenuBook,
                iconSize = topIconSize,
                accentColor = palette.primary,
                contentDescription = strings.offlinePlaybookTab,
                onClick = { selectedTab = 0 },
                modifier = Modifier.testTag("coach_offline_tab"),
              )
              CompactModeSegment(
                selected = selectedTab == 1,
                label = "AI",
                showIcon = showSegmentIcons,
                icon = Icons.Default.AutoAwesome,
                iconSize = topIconSize,
                accentColor = palette.secondary,
                contentDescription = strings.geminiCoachTab,
                onClick = { selectedTab = 1 },
                modifier = Modifier.testTag("coach_gemini_tab"),
              )
              CompactModeSegment(
                selected = selectedTab == 2,
                label = if (lang == AppLanguage.ES) "En vivo" else "En Vivo",
                showIcon = showSegmentIcons,
                icon = Icons.Default.Visibility,
                iconSize = topIconSize,
                accentColor = AdvantageEmerald,
                contentDescription = if (lang == AppLanguage.ES) "Modo Live Coach" else "Modo entrenador en vivo",
                onClick = { selectedTab = 2 },
                modifier = Modifier.testTag("coach_live_tab"),
              )
            }
          }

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
                  if (lang == AppLanguage.ES) "Personalizar apariencia del AI Coach"
                  else "Personaliza la apariencia del entrenador AI",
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
            text = if (lang == AppLanguage.ES) "Contexto:" else "Contexto:",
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
                    if (lang == AppLanguage.ES) "Sin enemigos • Elige en 1v5"
                    else "No hay enemigos establecidos • Elige en 1v5",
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
                  if (lang == AppLanguage.ES) "Recuerda ${state.journalGameCount} partidas"
                  else "${state.journalGameCount} coincidencias",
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

      // AI Model Switcher, Cache Counter & Free API Keys Bar (accessible across all Coach tabs)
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
                            if (lang == AppLanguage.ES) "Guía táctica y consejos"
                            else "Guía táctica y consejos",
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

                    if (state.enemyContext.isNotEmpty()) {
                      Text(
                        text =
                          (if (lang == AppLanguage.ES) "Enfrenta: " else "Enfrentamiento vs.") +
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
                          if (lang == AppLanguage.ES) listOf("Inicio", "Medio", "Final")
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
                      0 -> if (lang == AppLanguage.ES) "EARLY • Inicio" else "FASE TEMPRANA"
                      1 -> if (lang == AppLanguage.ES) "MID • Medio" else "FASE MEDIA"
                      else -> if (lang == AppLanguage.ES) "LATE • Final" else "FASE TARDÍA"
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
                          text = if (lang == AppLanguage.ES) cat.labelES else cat.labelEn,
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
                        if (lang == AppLanguage.ES) "Listo para analizar tu matchup al instante"
                        else "Listo para el entrenamiento de enfrentamientos en vivo",
                      body =
                        if (lang == AppLanguage.ES) {
                          val champName = state.selectedChampion?.displayName(lang) ?: ""
                          val laneLabel = state.selectedLane.labelES
                          "Toca cualquier chip de estrategia de arriba para preguntar con 1 toque, o escribe una pregunta sobre el plan de $champName ($laneLabel) abajo"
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
                          if (lang == AppLanguage.ES) "Caché • 0 tokens" else "En caché • 0 tokens"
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
                              if (lang == AppLanguage.ES) "Analizando consejos ($modelHint)..."
                              else "Analizando emparejamiento con $modelHint...",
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
                          if (lang == AppLanguage.ES) "Respondiendo ($modelHint)..."
                          else "TRANSMISIÓN ($modelHint)...",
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
                                    if (lang == AppLanguage.ES) "Cambiar a ${fallbackSpec.shortBadge}"
                                    else "Cambiar a ${fallbackSpec.shortBadge}",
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
                                    if (lang == AppLanguage.ES) "Editar clave gratuita" else "Editar clave"
                                  } else {
                                    if (lang == AppLanguage.ES) "Cambiar modelo / añadir clave" else "Modelos / Teclas"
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
                                text = if (lang == AppLanguage.ES) "Intentar de nuevo" else "Reintentar",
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
                      if (lang == AppLanguage.ES) "Pregunta al entrenador de IA…" else "Pregúntele al entrenador de IA..."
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

  if (showChampPicker) {
    ChampionPickerBottomSheet(
      title = strings.selectYourChampion,
      champions = state.allChampions,
      selectedIds = setOfNotNull(state.selectedChampion?.id),
      language = lang,
      onSelectChampion = {
        onSelectChampion(it)
        showChampPicker = false
      },
      onDismiss = { showChampPicker = false },
    )
  }

  if (showModelPicker) {
    val forVision = selectedTab == 2
    ModelPickerBottomSheet(
      selectedModelId =
        if (forVision) state.selectedLiveModelId else state.selectedCoachModelId,
      keyStatus = state.keyStatus,
      cooldownModelIds = state.cooldownModelIds,
      forVision = forVision,
      language = lang,
      onSelectModel = { modelId ->
        if (forVision) onSelectLiveModel(modelId) else onSelectCoachModel(modelId)
      },
      onOpenApiKeys = { showFreeKeysSheet = true },
      onDismiss = { showModelPicker = false },
      availableModels = state.availableModels,
      customModelIds = state.customAiModelIds.toSet(),
      isRefreshingModels = state.isRefreshingModels,
      modelRefreshMessage = state.modelRefreshMessage,
      onRefreshModels = onRefreshModels,
      onAddCustomModel = { prov, rawId -> onAddCustomModel(prov, rawId, forVision) },
      onRemoveCustomModel = onRemoveCustomModel,
    )
  }

  if (showFreeKeysSheet) {
    FreeApiKeysBottomSheet(
      keyStatus = state.keyStatus,
      keyTestStates = keyTestStates,
      language = lang,
      onSaveAndTestKey = onSaveAndTestApiKey,
      onClearKey = onClearApiKey,
      onDismiss = { showFreeKeysSheet = false },
    )
  }

  if (showAppearanceSheet) {
    CoachAppearanceQuickSheet(
      preferences = preferences,
      onSelectThemePreset = onSelectThemePreset,
      onSelectFontPreset = onSelectFontPreset,
      onChangeFontScale = onChangeFontScale,
      onSelectIconSizePreset = onSelectIconSizePreset,
      onToggleHighContrast = onToggleHighContrast,
      onDismiss = { showAppearanceSheet = false },
    )
  }

  if (showCacheInfoDialog) {
    com.riftwise.app.ui.components.AdaptiveAlertDialog(
      onDismissRequest = { showCacheInfoDialog = false },
      containerColor = palette.surfaceNavy,
      titleContentColor = palette.primaryBright,
      textContentColor = palette.textPrimary,
      title = {
        Text(
          text =
            if (lang == AppLanguage.ES) "Guardar respuestas para ahorrar tokens"
            else "Caché de respuesta para ahorro de tokens",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text =
            if (lang == AppLanguage.ES) {
              "Respuestas guardadas en el dispositivo: ${state.cacheStats.entryCount}\n" +
                "Consultas repetidas a la IA ahorradas: ${state.cacheStats.totalHitsSaved} (0 tokens)\n\n" +
                "Si repites una pregunta con los mismos campeones, carril, rivales y parche, recibirás una respuesta inmediata sin gastar cuota"
            } else {
              "Cached answers on device: ${state.cacheStats.entryCount} entries\n" +
                "Repeated hits served free: ${state.cacheStats.totalHitsSaved}x (0 tokens)\n\n" +
                "Repeated questions for the same champion, lane, enemies, and patch load instantly without spending quota."
            },
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        TextButton(onClick = { showCacheInfoDialog = false }) {
          Text(if (lang == AppLanguage.ES) "Cerrar" else "Cerrar", color = palette.secondary)
        }
      },
      dismissButton =
        if (state.cacheStats.entryCount > 0) {
          {
            TextButton(
              onClick = {
                onClearAiCache()
                showCacheInfoDialog = false
              },
              modifier = Modifier.testTag("coach_clear_cache_confirm_button"),
            ) {
              Text(if (lang == AppLanguage.ES) "Borrar toda la caché" else "Borrar caché", color = ThreatCrimson)
            }
          }
        } else null,
    )
  }
}

@Composable
private fun CompactModeSegment(
  selected: Boolean,
  label: String,
  showIcon: Boolean,
  icon: ImageVector,
  iconSize: androidx.compose.ui.unit.Dp,
  accentColor: Color,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = if (selected) palette.surfaceHigh else Color.Transparent,
    border = minimalSurfaceBorder(if (selected) accentColor else null),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (showIcon) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (selected) accentColor else palette.textMuted,
          modifier = Modifier.size(iconSize),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) accentColor else palette.textMuted,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun AdviceSpotlightCard(
  cardId: String,
  accentColor: Color,
  badgeText: String,
  cachedBadgeText: String? = null,
  title: String?,
  body: String,
  compact: Boolean,
  language: AppLanguage,
  isSpeaking: Boolean,
  onToggleSpeak: (() -> Unit)? = null,
  onCopy: (() -> Unit)? = null,
  onRefresh: (() -> Unit)? = null,
) {
  val palette = LocalRiftPalette.current
  val prefs = LocalUserPrefs.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val actionIconSize = if (compactIcons) 16.dp else 21.dp
  val speakIconSize = if (compactIcons) 18.dp else 22.dp
  val borderStroke =
    when {
      isSpeaking -> BorderStroke(1.25.dp, palette.primaryBright.copy(alpha = 0.85f))
      prefs.highContrastCards -> BorderStroke(1.4.dp, palette.outlineHighContrast)
      else -> null
    }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = palette.surface,
    tonalElevation = 0.dp,
    border = borderStroke,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
      Box(
        modifier =
          Modifier.width(3.dp)
            .fillMaxHeight()
            .background(if (isSpeaking) palette.primaryBright else accentColor.copy(alpha = 0.85f))
      )
      Column(
        modifier = Modifier.weight(1f).padding(if (compact) 11.dp else 15.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(accentColor),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accentColor))
                Text(
                  text = badgeText,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = accentColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (!cachedBadgeText.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = palette.surfaceHigh,
                border = minimalSurfaceBorder(AdvantageEmerald),
                modifier = Modifier.testTag("coach_cached_badge_$cardId"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = AdvantageEmerald,
                    modifier = Modifier.size(if (compactIcons) 11.dp else 14.dp),
                  )
                  Text(
                    text = cachedBadgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AdvantageEmerald,
                    maxLines = 1,
                  )
                }
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (onRefresh != null) {
              IconButton(
                onClick = onRefresh,
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("coach_refresh_button_$cardId"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription =
                    if (language == AppLanguage.ES) "Preguntar a la IA sin usar la caché"
                    else "Preguntar nuevo (evitar caché)",
                  tint = palette.textSecondary,
                  modifier = Modifier.size(actionIconSize),
                )
              }
            }
            if (onToggleSpeak != null) {
              IconButton(
                onClick = onToggleSpeak,
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("coach_speak_button_$cardId"),
              ) {
                Icon(
                  imageVector =
                    if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription =
                    if (isSpeaking) {
                      if (language == AppLanguage.ES) "Detener lectura en voz alta" else "Deja de hablar"
                    } else {
                      if (language == AppLanguage.ES) "Escuchar la respuesta" else "Escucha consejos"
                    },
                  tint = if (isSpeaking) palette.primaryBright else accentColor,
                  modifier = Modifier.size(speakIconSize),
                )
              }
            }
            if (onCopy != null) {
              IconButton(
                onClick = onCopy,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = "Copy advice",
                  tint = palette.textSecondary,
                  modifier = Modifier.size(actionIconSize),
                )
              }
            }
          }
        }

        if (!title.isNullOrBlank()) {
          Text(
            text = title,
            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor,
          )
        }

        CoachFormattedAdviceBody(
          rawText = body,
          accentColor = accentColor,
          compact = compact,
        )
      }
    }
  }
}

private fun phaseAccentColor(index: Int, palette: RiftThemePalette): Color =
  when (index) {
    0 -> palette.primary
    1 -> palette.secondary
    else -> AdvantageEmerald
  }
