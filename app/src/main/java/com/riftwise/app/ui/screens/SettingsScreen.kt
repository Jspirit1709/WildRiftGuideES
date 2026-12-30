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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoSizeSelectSmall
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiModelSpec
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.ai.ExternalApiKeyStatus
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
import androidx.compose.ui.platform.LocalContext
import com.riftwise.app.ui.theme.fontFamilyFor
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.theme.riftPaletteFor
import com.riftwise.app.ui.viewmodel.ProviderKeyTestState
import kotlin.math.abs
import kotlin.math.roundToInt
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.provider.Settings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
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
  onChangeFontScale: (Float) -> Unit,
  onSelectThemePreset: (AppDarkThemePreset) -> Unit = {},
  onSelectFontPreset: (AppFontPreset) -> Unit = {},
  onSelectIconSizePreset: (IconSizePreset) -> Unit = {},
  onToggleHighContrast: (Boolean) -> Unit,
  onToggleMiniMode: (Boolean) -> Unit,
  onOpenMiniTutorial: () -> Unit = {},
  onSelectCoachModel: (String) -> Unit = {},
  onSelectLiveModel: (String) -> Unit = {},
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
  onChangeAutoEndProcessMinutes: (Int) -> Unit = {},
  onSyncAllData: () -> Unit = {},
  isSyncing: Boolean = false,
  onSetPlayerName: (String) -> Unit = {},
  onToggleAdminMode: (Boolean) -> Unit = {},
  onToggleAutoBuild: (Boolean) -> Unit = {},
  onToggleBubblePositionLocked: (Boolean) -> Unit = {},
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val strings = LocalUiStrings.current
  val palette = LocalRiftPalette.current
  val isMiniMode = LocalInGameMiniMode.current
  val inOverlay = LocalOverlayContainerMode.current
  val lang = preferences.language
  var showModelPicker by remember { mutableStateOf(false) }
  var pickModelForVision by remember { mutableStateOf(false) }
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
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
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
                if (lang == AppLanguage.ES) {
                  "Elige entre 4 temas oscuros según la iluminación y cambia rápido desde la barra de accesos de la pantalla principal"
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
                      text = preset.displayLabel(),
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
          val activeLiveSpec = AiModelCatalog.findById(preferences.selectedLiveModelId)
          HextechCard(
            accentColor = palette.secondary,
            modifier = Modifier.testTag("settings_ai_providers_card"),
          ) {
            Text(
              text =
                if (lang == AppLanguage.ES) "AI Coach & Visión: modelos gratis, claves extra y caché que ahorra tokens"
                else "AI Coach & Vision: modelos, claves y caché gratuitos",
              style = MaterialTheme.typography.titleMedium,
              color = palette.secondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) {
                  "• Modelo de análisis (Text Coach): ${activeSpec.displayName}\n" +
                    "• Modelo de escaneo de imagen en vivo (Live Vision): ${activeLiveSpec.displayName}\n" +
                    "• Claves API gratuitas configuradas: ${keyStatus.configuredExternalCount}/3 (Groq / OpenRouter / AI Studio)\n" +
                    "• Respuestas guardadas en caché local: ${cacheStats.entryCount} • repeticiones ahorradas: ${cacheStats.totalHitsSaved} (0 tokens)"
                } else {
                  "• Text Coach Model: ${activeSpec.displayName}\n" +
                    "• Live Vision Model: ${activeLiveSpec.displayName}\n" +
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
                onClick = {
                  pickModelForVision = false
                  showModelPicker = true
                },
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
                    text = if (lang == AppLanguage.ES) "Modelo de análisis (${activeSpec.displayName.take(12)})" else "Modelo de texto (${activeSpec.displayName.take(12)})\nModelo de visión",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondary,
                  )
                }
              }
              Surface(
                onClick = {
                  pickModelForVision = true
                  showModelPicker = true
                },
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceHigh,
                border = minimalSurfaceBorder(AdvantageEmerald),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("settings_select_vision_model_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Default.CameraAlt, contentDescription = null, tint = AdvantageEmerald, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (lang == AppLanguage.ES) "Modelo de visión (${activeLiveSpec.displayName.take(12)})" else "(${activeLiveSpec.displayName.take(12)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = AdvantageEmerald,
                  )
                }
              }
              Surface(
                onClick = { showKeysSheet = true },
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
                    text = if (lang == AppLanguage.ES) "Gestionar claves gratuitas" else "Administrar claves gratuitas",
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
                    text = if (lang == AppLanguage.ES) "Borrar caché de IA" else "Borrar caché de IA",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (cacheStats.entryCount > 0) ThreatCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        // Data Sync (OTA + Meta Stats)
        item(key = "settings_data_sync_section") {
          HextechCard(
            accentColor = AdvantageEmerald,
            modifier = Modifier.testTag("settings_data_sync_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text =
                    if (lang == AppLanguage.ES) "Sincronizar datos del juego"
                    else "Sync Game Data",
                  style = MaterialTheme.typography.titleMedium,
                  color = AdvantageEmerald,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    if (lang == AppLanguage.ES) {
                      "Actualiza parche OTA, estadísticas (winrate, tier, daño, vida), builds completas de 6 objetos y botas"
                    } else {
                      "Update OTA patch, stats (winrate, tier, damage, HP), full 6-item builds with boots"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              onClick = onSyncAllData,
              enabled = !isSyncing,
              shape = RoundedCornerShape(10.dp),
              color = if (isSyncing) palette.surfaceNavy else AdvantageEmerald.copy(alpha = 0.15f),
              border = minimalSurfaceBorder(AdvantageEmerald),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("settings_sync_data_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                if (isSyncing) {
                  androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = AdvantageEmerald,
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Text(
                    text = if (lang == AppLanguage.ES) "Sincronizando..." else "Syncing...",
                    style = MaterialTheme.typography.labelLarge,
                    color = AdvantageEmerald,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = AdvantageEmerald,
                    modifier = Modifier.size(17.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text =
                      if (lang == AppLanguage.ES) "Actualizar datos ahora"
                      else "Update Data Now",
                    style = MaterialTheme.typography.labelLarge,
                    color = AdvantageEmerald,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        // Player Name
        item(key = "settings_player_name_section") {
          HextechCard(
            accentColor = palette.primary,
            modifier = Modifier.testTag("settings_player_name_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = palette.primaryBright,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text =
                  if (lang == AppLanguage.ES) "Tu nombre de invocador"
                  else "Your Summoner Name",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) {
                  "La IA usará tu nombre cuando analice capturas para personalizar el análisis"
                } else {
                  "AI will use your name when analyzing screenshots for personalized coaching"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = preferences.playerName,
              onValueChange = onSetPlayerName,
              modifier = Modifier.fillMaxWidth().testTag("settings_player_name_input"),
              placeholder = {
                Text(
                  text =
                    if (lang == AppLanguage.ES) "Escribe tu nombre aquí..."
                    else "Enter your name here...",
                )
              },
              singleLine = true,
              colors =
                TextFieldDefaults.colors(
                  focusedContainerColor = palette.surfaceHigh,
                  unfocusedContainerColor = palette.surfaceHigh,
                  focusedIndicatorColor = palette.primary,
                  unfocusedIndicatorColor = palette.primary.copy(alpha = 0.5f),
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            var showSaved by remember { mutableStateOf(false) }
            Button(
              onClick = {
                showSaved = true
              },
              modifier = Modifier.fillMaxWidth(),
              colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
            ) {
              Text(
                if (showSaved)
                  if (lang == AppLanguage.ES) "✓ Guardado" else "✓ Saved"
                else
                  if (lang == AppLanguage.ES) "Aceptar" else "Accept"
              )
            }
            LaunchedEffect(showSaved) {
              if (showSaved) {
                kotlinx.coroutines.delay(2000)
                showSaved = false
              }
            }
          }
        }

        // Admin Mode Protection
        item(key = "settings_admin_mode_card") {
          HextechCard(
            accentColor = ThreatCrimson,
            modifier = Modifier.testTag("settings_admin_mode_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (lang == AppLanguage.ES) "Modo Administrador" else "Admin Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                  )
                  Text(
                    text =
                      if (lang == AppLanguage.ES) {
                        "Protege la app de que la cierren o maten el proceso. Mantiene el servicio activo permanentemente."
                      } else {
                        "Protects app from being closed or killed. Keeps service always active."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = preferences.adminModeEnabled,
                  onCheckedChange = onToggleAdminMode,
                  modifier = Modifier.testTag("settings_admin_mode_switch"),
                )
              }
            }
          }
        }

        // Auto-Build con IA
        item(key = "settings_autobuild_section") {
          HextechCard(
            accentColor = HextechGold,
            modifier = Modifier.testTag("settings_autobuild_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = HextechGold,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = if (lang == AppLanguage.ES) "Auto-Build IA" else "AI Auto-Build",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                  )
                }
                Text(
                  text =
                    if (lang == AppLanguage.ES) {
                      "Genera builds automáticamente con IA cuando cargues Wild Rift. Detecta campeones y recomienda items por fase (early/mid/late)."
                    } else {
                      "Auto-generate builds with AI when loading Wild Rift. Detects champions and recommends items by phase (early/mid/late)."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = preferences.autoBuildEnabled,
                onCheckedChange = onToggleAutoBuild,
                modifier = Modifier.testTag("settings_autobuild_switch"),
              )
            }
          }
        }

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
                      text = fontOption.displayLabel(),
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
                    Text(if (lang == AppLanguage.ES) preset.labelES else preset.labelEn)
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
                  if (lang == AppLanguage.ES) {
                    "Vista previa (${preferences.fontPreset.displayLabel()}): usa Stasis Enchant antes de la 2.ª pelea de dragón para anular la R de Zed y guarda la E para escapar"
                  } else {
                    "Preview (${preferences.fontPreset.displayLabel()}): Prioritize Stasis Enchant before 2nd Dragon to nullify Zed's Death Mark combo."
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
                if (lang == AppLanguage.ES) {
                  "Reduce el tamaño de los iconos de habilidades, objetos, hechizos y runas para dar más espacio a nombres y valores de poder"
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
                  label = { Text(preset.displayLabel()) },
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
                    if (lang == AppLanguage.ES) "Proporción de iconos actual (${preferences.iconSizePreset.displayLabel()})"
                    else "Vista previa del icono en vivo (${preferences.iconSizePreset.displayLabel()})",
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.primaryBright,
                )
                Text(
                  text =
                    if (lang == AppLanguage.ES) "Se aplica al instante en Analizador 1v5, Habilidades de campeón, Objetos, Hechizos y Runas"
                    else "Se aplica al analizador 1v5, habilidades de campeón, elementos, hechizos y runas.",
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
                    if (lang == AppLanguage.ES) "Modo Bubble Card (tarjeta de 3 pestañas en la esquina)"
                    else "Tarjeta de burbujas de esquina (3 pestañas seleccionadas)",
                  style = MaterialTheme.typography.titleMedium,
                  color = palette.primaryBright,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    if (lang == AppLanguage.ES) {
                      "Abre un botón Bubble flotante en la esquina con solo las 3 pestañas esenciales: Escanear • AI Coach • Counter/Buil, con tarjeta resumen de 3 líneas sin tapar el mapa"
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
                if (lang == AppLanguage.ES) "Proporción de la ventana Bubble Card (Window Ratio)"
                else "Preestablecido de relación de ventana de superposición",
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
                  label = { Text(preset.displayLabel()) },
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) "Tamaño compacto de la ventana"
                else "Superposición Tamaño compacto",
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
                  label = { Text(size.displayLabel()) },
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
                    if (lang == AppLanguage.ES) "Escaneo sin oclusión (oculta Bubble y tarjeta)"
                    else "Escaneo de oclusión cero (ocultar burbuja y tarjeta)",
                  style = MaterialTheme.typography.labelLarge,
                )
                Text(
                  text =
                    if (lang == AppLanguage.ES) {
                      "Oculta el botón Bubble y el panel de la tarjeta temporalmente ~0,2 s tras la cuenta atrás para que la app no salga en las capturas"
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
                if (lang == AppLanguage.ES) "Esquina donde se ancla la tarjeta flotante (Corner Anchor)"
                else "Ancla de muelle de esquina",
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
                  label = { Text(anchor.displayLabel()) },
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (lang == AppLanguage.ES) "Fijar posición de burbuja"
                    else "Lock bubble position",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text =
                    if (lang == AppLanguage.ES)
                      "La burbuja no se moverá de donde la coloques"
                    else "Bubble won't move from where you place it",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = preferences.bubblePositionLocked,
                onCheckedChange = onToggleBubblePositionLocked,
                modifier = Modifier.testTag("settings_bubble_position_locked"),
              )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) "Cuenta atrás para ocultar la app antes de escanear (Countdown)"
                else "Ocultar cuenta regresiva previa al escaneo",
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
                        sec == 0 && lang == AppLanguage.ES -> "Ocultar al instante (0 s)"
                        sec == 0 -> "Instant (0s)"
                        lang == AppLanguage.ES -> "Cuenta atrás de $sec s (recomendado)"
                        else -> "${sec}s Cuenta regresiva"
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
                  if (lang == AppLanguage.ES) "Opacidad de la ventana Bubble Card"
                  else "Opacidad de ventana de superposición",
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

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) "Auto End Process (ahorra batería + guarda la sesión)"
                else "Proceso de finalización automática (ahorro de batería + guardar sesión)",
              style = MaterialTheme.typography.labelLarge,
              color = palette.secondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (lang == AppLanguage.ES) {
                  "Guarda el último personaje/equipo y cierra Bubble y captura automáticamente tras el tiempo de inactividad elegido"
                } else {
                  "Saves recent draft/matchup session and closes Overlay & Capture automatically after idle timeout."
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf(0, 10, 20, 30).forEach { mins ->
                FilterChip(
                  selected = preferences.autoEndProcessMinutes == mins,
                  onClick = { onChangeAutoEndProcessMinutes(mins) },
                  modifier = Modifier.testTag("settings_auto_end_$mins"),
                  label = {
                    Text(
                      when {
                        mins == 0 && lang == AppLanguage.ES -> "Desactivado"
                        mins == 0 -> "Off"
                        lang == AppLanguage.ES -> "$mins min"
                        else -> "${mins}m"
                      }
                    )
                  },
                )
              }
            }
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
                    if (lang == AppLanguage.ES) "Ver la guía de la ventana pequeña y el modo burbuja"
                    else "Ver guía del modo de miniventana y burbuja",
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
                    if (lang == AppLanguage.ES) {
                      "Aumenta la definición de los bordes de las tarjetas y el contraste del texto para leerlo mejor al elegir campeón"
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
      selectedModelId =
        if (pickModelForVision) preferences.selectedLiveModelId else preferences.selectedCoachModelId,
      keyStatus = keyStatus,
      cooldownModelIds = cooldownModelIds,
      forVision = pickModelForVision,
      language = lang,
      onSelectModel = { id ->
        if (pickModelForVision) onSelectLiveModel(id) else onSelectCoachModel(id)
      },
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
