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
            if (lang == AppLanguage.TH) "แคชคำตอบประหยัดโทเคน"
            else "Token-Saving Response Cache",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text =
            if (lang == AppLanguage.TH) {
              "คำตอบที่บันทึกในเครื่อง: ${state.cacheStats.entryCount} รายการ\n" +
                "ช่วยประหยัดการเรียก AI ซ้ำ: ${state.cacheStats.totalHitsSaved} ครั้ง (0 โทเคน)\n\n" +
                "เมื่อถามคำถามเดิมในแชมเปี้ยน/เลน/ศัตรู/แพตช์เดิมซ้ำ ระบบจะตอบทันทีโดยไม่เปลืองโควตา"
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
          Text(if (lang == AppLanguage.TH) "ปิด" else "Close", color = palette.secondary)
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
              Text(if (lang == AppLanguage.TH) "ล้างแคชทั้งหมด" else "Clear Cache", color = ThreatCrimson)
            }
          }
        } else null,
    )
  }
}

