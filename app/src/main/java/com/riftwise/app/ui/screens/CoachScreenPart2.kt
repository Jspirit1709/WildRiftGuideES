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
                  text = if (lang == AppLanguage.TH) state.selectedLane.labelTh else state.selectedLane.labelEn,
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
                      text = if (lang == AppLanguage.TH) lane.labelTh else lane.labelEn,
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
                label = if (lang == AppLanguage.TH) "คู่มือ" else "Guide",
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
                label = if (lang == AppLanguage.TH) "สด" else "Live",
                showIcon = showSegmentIcons,
                icon = Icons.Default.Visibility,
                iconSize = topIconSize,
                accentColor = AdvantageEmerald,
                contentDescription = if (lang == AppLanguage.TH) "โหมด Live Coach" else "Live Coach Mode",
                onClick = { selectedTab = 2 },
                modifier = Modifier.testTag("coach_live_tab"),
              )
            }
          }

