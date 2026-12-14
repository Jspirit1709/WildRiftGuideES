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



            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) "ขนาดความกะทัดรัดของหน้าต่าง"
                else "Overlay Compact Size",
              style = MaterialTheme.typography.labelLarge,
              color = palette.secondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OverlaySizePreset.entries.forEach { size ->
                FilterChip(
                  selected = preferences.overlaySizePreset == size,
                  onClick = { onSelectOverlaySize(size) },
                  modifier = Modifier.testTag("settings_overlay_size_${size.id}"),
                  label = { Text(size.displayLabel(lang)) },
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text =
                    if (lang == AppLanguage.TH) "สแกนไร้การบดบัง (ซ่อนทั้ง Bubble และการ์ด)"
                    else "Zero-Occlusion Scan (Hide Bubble & Card)",
                  style = MaterialTheme.typography.labelLarge,
                )
                Text(
                  text =
                    if (lang == AppLanguage.TH) {
                      "ซ่อนทั้งปุ่ม Bubble และแผงการ์ดชั่วคราว ~0.2 วิ หลังนับถอยหลัง เพื่อไม่ให้ภาพแอพติดในสกรีนช็อต"
                    } else {
                      "Temporarily hides both Bubble & Card right before capture so the overlay never occludes Wild Rift."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = preferences.overlayZeroOcclusionScan,
                onCheckedChange = onToggleOverlayZeroOcclusion,
                modifier = Modifier.testTag("settings_overlay_zero_occlusion_switch"),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) "มุมยึดการ์ดลอยบนจอ (Corner Anchor)"
                else "Corner Dock Anchor",
              style = MaterialTheme.typography.labelLarge,
              color = palette.secondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              OverlayCornerAnchor.entries.forEach { anchor ->
                FilterChip(
                  selected = preferences.overlayCornerAnchor == anchor,
                  onClick = { onSelectOverlayCorner(anchor) },
                  modifier = Modifier.testTag("settings_overlay_corner_${anchor.id}"),
                  label = { Text(anchor.displayLabel(lang)) },
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) "นับถอยหลังซ่อนแอพก่อนสแกน (Countdown)"
                else "Pre-Scan Countdown Hide",
              style = MaterialTheme.typography.labelLarge,
              color = palette.secondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(0, 2).forEach { sec ->
                FilterChip(
                  selected = preferences.overlayCountdownSeconds == sec,
                  onClick = { onChangeOverlayCountdown(sec) },
                  modifier = Modifier.testTag("settings_overlay_countdown_$sec"),
                  label = {
                    Text(
                      when {
                        sec == 0 && lang == AppLanguage.TH -> "ซ่อนทันที (0 วิ)"
                        sec == 0 -> "Instant (0s)"
                        lang == AppLanguage.TH -> "นับถอยหลัง $sec วิ (แนะนำ)"
                        else -> "${sec}s Countdown"
                      }
                    )
                  },
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  if (lang == AppLanguage.TH) "ความทึบหน้าต่าง Bubble Card"
                  else "Overlay Window Opacity",
                style = MaterialTheme.typography.labelLarge,
              )
              Text(
                text = "${(preferences.overlayWindowOpacity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryBright,
              )
            }
            Slider(
              value = preferences.overlayWindowOpacity,
              onValueChange = onChangeOverlayOpacity,
              valueRange = 0.65f..1.0f,
              modifier = Modifier.fillMaxWidth().testTag("settings_overlay_opacity_slider"),
            )
          }
        }

        // In-Game Mini-Window Mode
        item(key = "settings_mini_mode_section") {
          HextechCard(accentColor = palette.secondary) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text = strings.miniModeTitle,
                  style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = strings.miniModeDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = preferences.inGameMiniMode,
                onCheckedChange = onToggleMiniMode,
                modifier = Modifier.testTag("settings_mini_mode_switch"),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              onClick = onOpenMiniTutorial,
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(palette.secondary),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("settings_mini_tutorial_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                  contentDescription = null,
                  tint = palette.secondary,
                  modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text =
                    if (lang == AppLanguage.TH) "ดูคู่มือวิธีใช้ Mini-Window & Bubble Mode"
                    else "View Mini-Window & Bubble Mode Guide",
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.secondary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        // High-Contrast Card Borders
        item(key = "settings_contrast_section") {
          HextechCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text = strings.contrastSectionTitle,
                  style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    if (lang == AppLanguage.TH) {
                      "เพิ่มความชัดของเส้นขอบการ์ดและคอนทราสต์ตัวอักษรเพื่อให้อ่านไวขณะเลือกตัวละคร"
                    } else {
                      "Boosts card rim borders and separation for fast scanning under draft timers."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = preferences.highContrastCards,
                onCheckedChange = onToggleHighContrast,
                modifier = Modifier.testTag("settings_contrast_switch"),
              )
            }
          }
        }
      }
    }
  }

  if (showModelPicker) {
    ModelPickerBottomSheet(
      selectedModelId = preferences.selectedCoachModelId,
      keyStatus = keyStatus,
      cooldownModelIds = cooldownModelIds,
      forVision = false,
      language = lang,
      onSelectModel = onSelectCoachModel,
      onOpenApiKeys = { showKeysSheet = true },
      onDismiss = { showModelPicker = false },
      availableModels = availableModels,
      customModelIds = customModelIds,
      isRefreshingModels = isRefreshingModels,
      modelRefreshMessage = modelRefreshMessage,
      onRefreshModels = onRefreshModels,
      onAddCustomModel = onAddCustomModel,
      onRemoveCustomModel = onRemoveCustomModel,
    )
  }

  if (showKeysSheet) {
    FreeApiKeysBottomSheet(
      keyStatus = keyStatus,
      keyTestStates = keyTestStates,
      language = lang,
      onSaveAndTestKey = onSaveAndTestApiKey,
      onClearKey = onClearApiKey,
      onDismiss = { showKeysSheet = false },
    )
  }
}
