package com.riftwise.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoSizeSelectSmall
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import com.riftwise.app.ai.AiModelCatalog
import com.riftwise.app.ai.AiModelSpec
import com.riftwise.app.ai.AiProviderId
import com.riftwise.app.ai.ExternalApiKeyStatus
import com.riftwise.app.data.local.CoachCacheStats
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppFontPreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.OverlayCornerAnchor
import com.riftwise.app.data.model.OverlaySizePreset
import com.riftwise.app.data.model.OverlayWindowRatioPreset
import com.riftwise.app.data.model.TextScalePreset
import com.riftwise.app.ui.components.AbilityIconBadge
import com.riftwise.app.ui.components.FreeApiKeysBottomSheet
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.LocalOverlayContainerMode
import com.riftwise.app.ui.components.ModelPickerBottomSheet
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.fontFamilyFor
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.theme.riftPaletteFor
import com.riftwise.app.ui.viewmodel.ProviderKeyTestState
import kotlin.math.abs
import kotlin.math.roundToInt





fun SettingsScreen(
  preferences: UserPreferences,
  keyStatus: ExternalApiKeyStatus = ExternalApiKeyStatus(),
  keyTestStates: Map<AiProviderId, ProviderKeyTestState> = emptyMap(),
  cacheStats: CoachCacheStats = CoachCacheStats(),
  cooldownModelIds: Set<String> = emptySet(),
  availableModels: List<AiModelSpec> = AiModelCatalog.allKnownModels(),
  customModelIds: Set<String> = emptySet(),
  isRefreshingModels: Boolean = false,
  modelRefreshMessage: String? = null,
  onSelectLanguage: (AppLanguage) -> Unit,
  onChangeFontScale: (Float) -> Unit,
  onSelectThemePreset: (AppDarkThemePreset) -> Unit = {},
  onSelectFontPreset: (AppFontPreset) -> Unit = {},
  onSelectIconSizePreset: (IconSizePreset) -> Unit = {},
  onToggleHighContrast: (Boolean) -> Unit,
  onToggleMiniMode: (Boolean) -> Unit,
  onOpenMiniTutorial: () -> Unit = {},
  onSelectCoachModel: (String) -> Unit = {},
  onRefreshModels: () -> Unit = {},
  onAddCustomModel: (AiProviderId, String) -> Unit = { _, _ -> },
  onRemoveCustomModel: (String) -> Unit = {},
  onSaveAndTestApiKey: (AiProviderId, String) -> Unit = { _, _ -> },
  onClearApiKey: (AiProviderId) -> Unit = {},
  onClearAiCache: () -> Unit = {},
  isOverlayHubRunning: Boolean = false,
  onToggleOverlayHub: (Boolean) -> Unit = {},
  onSelectOverlayRatio: (OverlayWindowRatioPreset) -> Unit = {},
  onSelectOverlaySize: (OverlaySizePreset) -> Unit = {},
  onSelectOverlayCorner: (OverlayCornerAnchor) -> Unit = {},
  onChangeOverlayOpacity: (Float) -> Unit = {},
  onToggleOverlayZeroOcclusion: (Boolean) -> Unit = {},
  onChangeOverlayCountdown: (Int) -> Unit = {},
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val strings = LocalUiStrings.current
  val palette = LocalRiftPalette.current
  val isMiniMode = LocalInGameMiniMode.current
  val inOverlay = LocalOverlayContainerMode.current
  val lang = preferences.language
  var showModelPicker by remember { mutableStateOf(false) }
  var showKeysSheet by remember { mutableStateOf(false) }

  Scaffold(
    contentWindowInsets =
      if (isMiniMode) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
      else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
    topBar = {
      TopAppBar(
        windowInsets =
          if (isMiniMode) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
          else TopAppBarDefaults.windowInsets,
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = palette.textPrimary,
          ),
        title = { Text(strings.settingsTitle, modifier = Modifier.testTag("settings_title_text")) },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).testTag("settings_lazy_column"),
        contentPadding = PaddingValues(if (isMiniMode) 10.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (isMiniMode) 10.dp else 14.dp),
      ) {
        // Language Selector (Thai default + English)
        item(key = "settings_lang_section") {
          HextechCard(accentColor = palette.primary) {
            Text(text = strings.languageSectionTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              AppLanguage.entries.forEach { option ->
                FilterChip(
                  selected = preferences.language == option,
                  onClick = { onSelectLanguage(option) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("settings_lang_${option.code}"),
                  label = { Text(option.displayLabel) },
                )
              }
            }
          }
        }

        // 4 Dark GUI Theme Modes
        item(key = "settings_theme_section") {
          HextechCard(
            accentColor = palette.primary,
            modifier = Modifier.testTag("settings_theme_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = palette.primaryBright,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.themeSectionTitle,
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) {
                  "เลือกโทนมืดได้ 4 รูปแบบตามสภาพแสง และสลับด่วนจากแถบทางลัดบนหน้าหลักได้"
                } else {
                  "Pick from 4 dark palettes or cycle quickly via the Home shortcut tile."
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AppDarkThemePreset.entries.forEach { preset ->
                val p = riftPaletteFor(preset)
                val selected = preferences.darkThemePreset == preset
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) p.surfaceHigh else p.surfaceNavy,
                  border =
                    if (selected) BorderStroke(1.25.dp, p.primaryBright.copy(alpha = 0.72f))
                    else minimalSurfaceBorder(),
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .semantics { this.selected = selected }
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { onSelectThemePreset(preset) }
                      .testTag("settings_theme_${preset.id}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(14.dp)
                          .clip(CircleShape)
                          .background(p.primary)
                          .border(1.dp, p.textPrimary.copy(alpha = 0.5f), CircleShape)
                    )
                    Box(
                      modifier =
                        Modifier.size(12.dp)
                          .clip(CircleShape)
                          .background(p.secondary)
                    )
                    Text(
                      text = preset.displayLabel(lang),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = if (selected) p.primaryBright else p.textPrimary,
                    )
                    if (selected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = p.primaryBright,
                        modifier = Modifier.size(15.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // AI Coach Free Models, External Keys & Persistent Cache
        item(key = "settings_ai_providers_section") {
          val activeSpec = AiModelCatalog.findById(preferences.selectedCoachModelId)
          HextechCard(
            accentColor = palette.secondary,
            modifier = Modifier.testTag("settings_ai_providers_card"),
          ) {
            Text(
              text =
                if (lang == AppLanguage.TH) "AI Coach: โมเดลฟรี, Key เสริม & แคชประหยัดโทเคน"
                else "AI Coach: Free Models, Keys & Response Cache",
              style = MaterialTheme.typography.titleMedium,
              color = palette.secondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) {
                  "• โมเดลที่เลือก: ${activeSpec.displayName}\n" +
                    "• Free API Key ที่ใส่แล้ว: ${keyStatus.configuredExternalCount}/3 (Groq / OpenRouter / AI Studio)\n" +
                    "• คำตอบที่แคชลงเครื่อง: ${cacheStats.entryCount} รายการ • ประหยัดซ้ำแล้ว ${cacheStats.totalHitsSaved} ครั้ง (0 โทเคน)"
                } else {
                  "• Active Model: ${activeSpec.displayName}\n" +
                    "• External Free Keys: ${keyStatus.configuredExternalCount}/3 (Groq / OpenRouter / AI Studio)\n" +
                    "• Persistent Cache: ${cacheStats.entryCount} answers saved • ${cacheStats.totalHitsSaved} repeat hits served free"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                onClick = { showModelPicker = true },
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceHigh,
                border = minimalSurfaceBorder(palette.secondary),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("settings_select_model_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (lang == AppLanguage.TH) "เลือกโมเดล AI" else "Select AI Model",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondary,
                  )
                }
              }
              Surface(
                onClick = { showKeysSheet = true },
