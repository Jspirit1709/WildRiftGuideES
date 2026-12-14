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



        // Font Family & Adjustable Text Readability Controls
        item(key = "settings_font_section") {
          HextechCard(
            accentColor = palette.secondary,
            modifier = Modifier.testTag("settings_font_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Default.TextFields,
                  contentDescription = null,
                  tint = palette.secondary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = strings.fontFamilySectionTitle,
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              Text(
                text = "${(preferences.fontScaleMultiplier * 100).toInt()}%",
                style = MaterialTheme.typography.titleSmall,
                color = palette.secondary,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AppFontPreset.entries.forEach { fontOption ->
                val isSelected = preferences.fontPreset == fontOption
                FilterChip(
                  selected = isSelected,
                  onClick = { onSelectFontPreset(fontOption) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("settings_font_${fontOption.id}"),
                  label = {
                    Text(
                      text = fontOption.displayLabel(lang),
                      fontFamily = fontFamilyFor(fontOption),
                    )
                  },
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = strings.textSizeSectionTitle,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              TextScalePreset.PRESETS.forEach { preset ->
                val isSelected = abs(preferences.fontScaleMultiplier - preset.multiplier) < 0.03f
                FilterChip(
                  selected = isSelected,
                  onClick = { onChangeFontScale(preset.multiplier) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("settings_scale_${preset.id}"),
                  label = {
                    Text(if (lang == AppLanguage.TH) preset.labelTh else preset.labelEn)
                  },
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Slider(
              value = preferences.fontScaleMultiplier,
              onValueChange = onChangeFontScale,
              valueRange = 0.88f..1.30f,
              modifier = Modifier.fillMaxWidth().testTag("settings_font_slider"),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  if (lang == AppLanguage.TH) {
                    "ตัวอย่างข้อความ (${preferences.fontPreset.displayLabel(lang)}): ออก Stasis Enchant ก่อนไฟต์มังกรที่ 2 เพื่อกันอัลติของ Zed และเก็บสกิล E ไว้หนี"
                  } else {
                    "Preview (${preferences.fontPreset.displayLabel(lang)}): Prioritize Stasis Enchant before 2nd Dragon to nullify Zed's Death Mark combo."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }

        // Icon Size Preset (Compact vs Standard) for Skills, Items, Spells & Runes
        item(key = "settings_icon_size_section") {
          HextechCard(
            accentColor = palette.primary,
            modifier = Modifier.testTag("settings_icon_size_card"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.PhotoSizeSelectSmall,
                contentDescription = null,
                tint = palette.primaryBright,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.iconSizeSectionTitle,
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) {
                  "ย่อขนาดไอคอนสกิล ไอเทม สเปล และรูนให้กระชับขึ้น เพื่อเพิ่มพื้นที่อ่านชื่อและค่าพลังชัดเจน"
                } else {
                  "Reduces skill, item, spell, and rune icon frames so stat descriptions stay clean and readable."
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              IconSizePreset.entries.forEach { preset ->
                FilterChip(
                  selected = preferences.iconSizePreset == preset,
                  onClick = { onSelectIconSizePreset(preset) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("settings_icon_size_${preset.id}"),
                  label = { Text(preset.displayLabel(lang)) },
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              AbilityIconBadge(
                slot = "Q",
                iconUrl = "",
                contentDescription = "Sample skill",
                size = 44.dp,
              )
              AbilityIconBadge(
                slot = "R",
                iconUrl = "",
                contentDescription = "Sample ultimate",
                size = 44.dp,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (lang == AppLanguage.TH) "สัดส่วนไอคอนปัจจุบัน (${preferences.iconSizePreset.displayLabel(lang)})"
                    else "Live icon preview (${preferences.iconSizePreset.displayLabel(lang)})",
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.primaryBright,
                )
                Text(
                  text =
                    if (lang == AppLanguage.TH) "มีผลทันทีกับหน้าวิเคราะห์ 1v5, สกิลแชมเปี้ยน, ไอเทม, สเปล และรูน"
                    else "Applies across 1v5 Analyzer, Champion Skills, Items, Spells, and Runes.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Overlay-Hub (Curated 3-Tab Corner Bubble Card)
        item(key = "settings_overlay_hub_section") {
          HextechCard(
            accentColor = palette.primaryBright,
            modifier = Modifier.testTag("settings_overlay_hub_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text =
                    if (lang == AppLanguage.TH) "โหมด Bubble Card (การ์ดมุมจอ 3 แท็บ)"
                    else "Corner Bubble Card (Curated 3 Tabs)",
                  style = MaterialTheme.typography.titleMedium,
                  color = palette.primaryBright,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    if (lang == AppLanguage.TH) {
                      "เปิดปุ่ม Bubble ลอยมุมจอ คัดเฉพาะ 3 แท็บจำเป็น: สแกน • AI โค้ช • แก้ทาง/ของ พร้อมการ์ดสรุป 3 บรรทัดไม่บังแมพ"
                    } else {
                      "Floating corner Bubble with 3 essential cards: Scan • AI Coach • Counter & Build, tuned for 3-line readability."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = isOverlayHubRunning,
                onCheckedChange = onToggleOverlayHub,
                modifier = Modifier.testTag("settings_overlay_hub_switch"),
              )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                if (lang == AppLanguage.TH) "สัดส่วนหน้าต่าง Bubble Card (Window Ratio)"
                else "Overlay Window Ratio Preset",
              style = MaterialTheme.typography.labelLarge,
              color = palette.secondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              OverlayWindowRatioPreset.entries.forEach { preset ->
                FilterChip(
                  selected = preferences.overlayRatioPreset == preset,
                  onClick = { onSelectOverlayRatio(preset) },
                  modifier = Modifier.testTag("settings_overlay_ratio_${preset.id}"),
                  label = { Text(preset.displayLabel(lang)) },
                )
              }
            }

