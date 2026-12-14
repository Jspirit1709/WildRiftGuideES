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





                shape = RoundedCornerShape(10.dp),
                color = palette.primaryContainer,
                border = minimalSurfaceBorder(palette.primary),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("settings_manage_keys_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Default.Key, contentDescription = null, tint = palette.primaryBright, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (lang == AppLanguage.TH) "จัดการ Free Keys" else "Manage Free Keys",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryBright,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
              Surface(
                onClick = { if (cacheStats.entryCount > 0) onClearAiCache() },
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceHigh,
                border =
                  minimalSurfaceBorder(
                    if (cacheStats.entryCount > 0) ThreatCrimson else null
                  ),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("settings_clear_cache_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Default.DeleteSweep,
                    contentDescription = null,
                    tint = if (cacheStats.entryCount > 0) ThreatCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (lang == AppLanguage.TH) "ล้างแคช AI" else "Clear AI Cache",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (cacheStats.entryCount > 0) ThreatCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

