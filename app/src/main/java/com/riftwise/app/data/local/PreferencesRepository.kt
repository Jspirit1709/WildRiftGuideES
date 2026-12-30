package com.riftwise.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppFontPreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.OverlayCornerAnchor
import com.riftwise.app.data.model.OverlaySizePreset
import com.riftwise.app.data.model.OverlayWindowRatioPreset
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val dataStoresByPath = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun resolvePreferencesDataStore(context: Context): DataStore<Preferences> {
  val appContext = context.applicationContext
  val targetFile = appContext.preferencesDataStoreFile("riftwise_prefs")
  return dataStoresByPath.computeIfAbsent(targetFile.absolutePath) {
    PreferenceDataStoreFactory.create(produceFile = { targetFile })
  }
}

/** Monorepo signed data-pack source (data-pack/wrai/ in RiftWise). */
const val DEFAULT_OTA_REPO_SLUG = "yooyoo78/RiftWise"

/** Base64 SPKI of the P-256 key that signs packs in [DEFAULT_OTA_REPO_SLUG]. */
const val DEFAULT_OTA_PUBLIC_KEY_B64 =
  "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEYohwBMz5erKdlvdQ+mq72dfcb7VnhkEiZcmIE+olcaw7fmc/aD2QwkAQyd6Y+9EkA+Q+ZJ4XMbmh6xs73rOTyA=="

private val Context.dataStore: DataStore<Preferences>
  get() = resolvePreferencesDataStore(this)

data class UserPreferences(
  val language: AppLanguage = AppLanguage.ES,
  val fontScaleMultiplier: Float = 1.0f,
  val highContrastCards: Boolean = false,
  val activePatchLabel: String = "7.3h",
  val lastImportedPackInfo: String = "",
  val seedRevision: Int = 0,
  val inGameMiniMode: Boolean = false,
  val selectedCoachModelId: String = "auto",
  val selectedLiveModelId: String = "auto",
  val otaRepoSlug: String = DEFAULT_OTA_REPO_SLUG,
  val otaPublicKeyBase64: String = DEFAULT_OTA_PUBLIC_KEY_B64,
  val lastAppliedOtaPackVersion: Int = 0,
  val autoCheckOtaOnLaunch: Boolean = true,
  val lastOtaCheckMs: Long = 0L,
  val lastKnownOtaTag: String = "",
  val selectedMetaServerId: String = "cn_diamond",
  val lastMetaSyncMs: Long = 0L,
  val lastKnownOfficialPatch: String = "",
  val lastOfficialCheckMs: Long = 0L,
  val darkThemePreset: AppDarkThemePreset = AppDarkThemePreset.GRAPHITE,
  val fontPreset: AppFontPreset = AppFontPreset.SYSTEM,
  val iconSizePreset: IconSizePreset = IconSizePreset.COMPACT,
  val hasSeenMiniWindowTutorial: Boolean = false,
  val overlayRatioPreset: OverlayWindowRatioPreset = OverlayWindowRatioPreset.AUTO,
  val overlaySizePreset: OverlaySizePreset = OverlaySizePreset.MEDIUM,
  val overlayWindowOpacity: Float = 0.94f,
  val overlayZeroOcclusionScan: Boolean = true,
  val overlayCornerAnchor: OverlayCornerAnchor = OverlayCornerAnchor.TOP_RIGHT,
  val overlayCountdownSeconds: Int = 2,
  val lastMyChampionId: String = "",
  val lastSelectedLaneId: String = "",
  val lastEnemyChampionId: String = "",
  val lastAllyIds: List<String> = emptyList(),
  val lastEnemyIds: List<String> = emptyList(),
  val lastSessionSavedAtMs: Long = 0L,
  val autoEndProcessMinutes: Int = 20,
  val recentChampionIds: List<String> = emptyList(),
  val customAiModelIds: List<String> = emptyList(),
  val playerName: String = "",
  val adminModeEnabled: Boolean = false,
  val autoBuildEnabled: Boolean = false,
  val bubblePositionLocked: Boolean = false,
)

class PreferencesRepository(private val context: Context) {
  private object Keys {
    val LANGUAGE = stringPreferencesKey("app_language")
    val FONT_SCALE = floatPreferencesKey("font_scale_multiplier")
    val HIGH_CONTRAST = booleanPreferencesKey("high_contrast_cards")
    val ACTIVE_PATCH = stringPreferencesKey("active_patch_label")
    val LAST_IMPORT = stringPreferencesKey("last_imported_pack_info")
    val SEED_REVISION = intPreferencesKey("seed_revision")
    val IN_GAME_MINI_MODE = booleanPreferencesKey("in_game_mini_mode")
    val SELECTED_COACH_MODEL_ID = stringPreferencesKey("selected_coach_model_id")
    val SELECTED_LIVE_MODEL_ID = stringPreferencesKey("selected_live_model_id")
    val OTA_REPO_SLUG = stringPreferencesKey("ota_repo_slug")
    val OTA_PUBLIC_KEY_B64 = stringPreferencesKey("ota_public_key_b64")
    val AUTO_CHECK_OTA = booleanPreferencesKey("auto_check_ota_on_launch")
    val LAST_OTA_CHECK_MS = longPreferencesKey("last_ota_check_ms")
    val LAST_KNOWN_OTA_TAG = stringPreferencesKey("last_known_ota_tag")
    val LAST_APPLIED_OTA_PACK = intPreferencesKey("last_applied_ota_pack_version")
    val SELECTED_META_SERVER = stringPreferencesKey("selected_meta_server_id")
    val LAST_META_SYNC_MS = longPreferencesKey("last_meta_sync_ms")
    val LAST_KNOWN_OFFICIAL_PATCH = stringPreferencesKey("last_known_official_patch")
    val LAST_OFFICIAL_CHECK_MS = longPreferencesKey("last_official_check_ms")
    val DARK_THEME_PRESET = stringPreferencesKey("dark_theme_preset")
    val FONT_PRESET = stringPreferencesKey("font_preset")
    val ICON_SIZE_PRESET = stringPreferencesKey("icon_size_preset")
    val HAS_SEEN_MINI_TUTORIAL = booleanPreferencesKey("has_seen_mini_window_tutorial")
    val OVERLAY_RATIO_PRESET = stringPreferencesKey("overlay_ratio_preset")
    val OVERLAY_SIZE_PRESET = stringPreferencesKey("overlay_size_preset")
    val OVERLAY_WINDOW_OPACITY = floatPreferencesKey("overlay_window_opacity")
    val OVERLAY_ZERO_OCCLUSION_SCAN = booleanPreferencesKey("overlay_zero_occlusion_scan")
    val OVERLAY_CORNER_ANCHOR = stringPreferencesKey("overlay_corner_anchor")
    val OVERLAY_COUNTDOWN_SECONDS = intPreferencesKey("overlay_countdown_seconds")
    val LAST_MY_CHAMPION_ID = stringPreferencesKey("last_my_champion_id")
    val LAST_SELECTED_LANE_ID = stringPreferencesKey("last_selected_lane_id")
    val LAST_ENEMY_CHAMPION_ID = stringPreferencesKey("last_enemy_champion_id")
    val LAST_ALLY_IDS = stringPreferencesKey("last_ally_ids")
    val LAST_ENEMY_IDS = stringPreferencesKey("last_enemy_ids")
    val LAST_SESSION_SAVED_AT_MS = longPreferencesKey("last_session_saved_at_ms")
    val AUTO_END_PROCESS_MINUTES = intPreferencesKey("auto_end_process_minutes")
    val RECENT_CHAMPION_IDS = stringPreferencesKey("recent_champion_ids")
    val CUSTOM_AI_MODEL_IDS = stringPreferencesKey("custom_ai_model_ids")
    val PLAYER_NAME = stringPreferencesKey("player_name")
    val ADMIN_MODE_ENABLED = booleanPreferencesKey("admin_mode_enabled")
    val AUTO_BUILD_ENABLED = booleanPreferencesKey("auto_build_enabled")
    val BUBBLE_POSITION_LOCKED = booleanPreferencesKey("bubble_position_locked")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ES.code
      val language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.ES
      val recentRaw = prefs[Keys.RECENT_CHAMPION_IDS] ?: ""
      val recentList =
        recentRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      val customModelsRaw = prefs[Keys.CUSTOM_AI_MODEL_IDS] ?: ""
      val customModels =
        customModelsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      val lastAllies =
        (prefs[Keys.LAST_ALLY_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .distinct()
      val lastEnemies =
        (prefs[Keys.LAST_ENEMY_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .distinct()
      UserPreferences(
        language = language,
        fontScaleMultiplier = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
        highContrastCards = prefs[Keys.HIGH_CONTRAST] ?: false,
        activePatchLabel = prefs[Keys.ACTIVE_PATCH] ?: "7.3h",
        lastImportedPackInfo = prefs[Keys.LAST_IMPORT] ?: "",
        seedRevision = prefs[Keys.SEED_REVISION] ?: 0,
        inGameMiniMode = prefs[Keys.IN_GAME_MINI_MODE] ?: false,
        selectedCoachModelId = prefs[Keys.SELECTED_COACH_MODEL_ID] ?: "auto",
        selectedLiveModelId = prefs[Keys.SELECTED_LIVE_MODEL_ID] ?: "auto",
        otaRepoSlug = prefs[Keys.OTA_REPO_SLUG]?.takeIf { it.isNotBlank() } ?: DEFAULT_OTA_REPO_SLUG,
        otaPublicKeyBase64 =
          prefs[Keys.OTA_PUBLIC_KEY_B64]?.takeIf { it.isNotBlank() } ?: DEFAULT_OTA_PUBLIC_KEY_B64,
        lastAppliedOtaPackVersion = prefs[Keys.LAST_APPLIED_OTA_PACK] ?: 0,
        autoCheckOtaOnLaunch = prefs[Keys.AUTO_CHECK_OTA] ?: true,
        lastOtaCheckMs = prefs[Keys.LAST_OTA_CHECK_MS] ?: 0L,
        lastKnownOtaTag = prefs[Keys.LAST_KNOWN_OTA_TAG] ?: "",
        selectedMetaServerId = prefs[Keys.SELECTED_META_SERVER] ?: "cn_diamond",
        lastMetaSyncMs = prefs[Keys.LAST_META_SYNC_MS] ?: 0L,
        lastKnownOfficialPatch = prefs[Keys.LAST_KNOWN_OFFICIAL_PATCH] ?: "",
        lastOfficialCheckMs = prefs[Keys.LAST_OFFICIAL_CHECK_MS] ?: 0L,
        darkThemePreset = AppDarkThemePreset.fromId(prefs[Keys.DARK_THEME_PRESET]),
        fontPreset = AppFontPreset.fromId(prefs[Keys.FONT_PRESET]),
        iconSizePreset = IconSizePreset.fromId(prefs[Keys.ICON_SIZE_PRESET]),
        hasSeenMiniWindowTutorial = prefs[Keys.HAS_SEEN_MINI_TUTORIAL] ?: false,
        overlayRatioPreset = OverlayWindowRatioPreset.fromId(prefs[Keys.OVERLAY_RATIO_PRESET]),
        overlaySizePreset = OverlaySizePreset.fromId(prefs[Keys.OVERLAY_SIZE_PRESET]),
        overlayWindowOpacity = (prefs[Keys.OVERLAY_WINDOW_OPACITY] ?: 0.94f).coerceIn(0.60f, 1.0f),
        overlayZeroOcclusionScan = prefs[Keys.OVERLAY_ZERO_OCCLUSION_SCAN] ?: true,
        overlayCornerAnchor = OverlayCornerAnchor.fromId(prefs[Keys.OVERLAY_CORNER_ANCHOR]),
        overlayCountdownSeconds = (prefs[Keys.OVERLAY_COUNTDOWN_SECONDS] ?: 2).coerceIn(0, 3),
        lastMyChampionId = prefs[Keys.LAST_MY_CHAMPION_ID] ?: "",
        lastSelectedLaneId = prefs[Keys.LAST_SELECTED_LANE_ID] ?: "",
        lastEnemyChampionId = prefs[Keys.LAST_ENEMY_CHAMPION_ID] ?: "",
        lastAllyIds = lastAllies,
        lastEnemyIds = lastEnemies,
        lastSessionSavedAtMs = prefs[Keys.LAST_SESSION_SAVED_AT_MS] ?: 0L,
        autoEndProcessMinutes = (prefs[Keys.AUTO_END_PROCESS_MINUTES] ?: 20).coerceIn(0, 120),
        recentChampionIds = recentList,
        customAiModelIds = customModels,
        playerName = prefs[Keys.PLAYER_NAME] ?: "",
        adminModeEnabled = prefs[Keys.ADMIN_MODE_ENABLED] ?: false,
        autoBuildEnabled = prefs[Keys.AUTO_BUILD_ENABLED] ?: false,
        bubblePositionLocked = prefs[Keys.BUBBLE_POSITION_LOCKED] ?: false,
      )
    }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setFontScaleMultiplier(multiplier: Float) {
    context.dataStore.edit { it[Keys.FONT_SCALE] = multiplier.coerceIn(0.85f, 1.35f) }
  }

  suspend fun setHighContrastCards(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
  }

  suspend fun setPatchMetadata(patchVersion: String, importInfo: String) {
    context.dataStore.edit {
      it[Keys.ACTIVE_PATCH] = patchVersion
      it[Keys.LAST_IMPORT] = importInfo
    }
  }

  suspend fun setSeedRevision(revision: Int) {
    context.dataStore.edit { it[Keys.SEED_REVISION] = revision }
  }

  suspend fun setInGameMiniMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.IN_GAME_MINI_MODE] = enabled }
  }

  suspend fun setSelectedCoachModelId(modelId: String) {
    context.dataStore.edit { it[Keys.SELECTED_COACH_MODEL_ID] = modelId }
  }

  suspend fun setSelectedLiveModelId(modelId: String) {
    context.dataStore.edit { it[Keys.SELECTED_LIVE_MODEL_ID] = modelId }
  }

  suspend fun setOtaConfig(repoSlug: String, publicKeyBase64: String, autoCheckOnLaunch: Boolean) {
    context.dataStore.edit {
      it[Keys.OTA_REPO_SLUG] = repoSlug.trim()
      it[Keys.OTA_PUBLIC_KEY_B64] = publicKeyBase64.trim()
      it[Keys.AUTO_CHECK_OTA] = autoCheckOnLaunch
    }
  }

  suspend fun setLastOtaCheck(timestampMs: Long, latestTag: String) {
    context.dataStore.edit {
      it[Keys.LAST_OTA_CHECK_MS] = timestampMs
      if (latestTag.isNotBlank()) it[Keys.LAST_KNOWN_OTA_TAG] = latestTag
    }
  }

  suspend fun setLastAppliedOtaPackVersion(packVersion: Int) {
    context.dataStore.edit { it[Keys.LAST_APPLIED_OTA_PACK] = packVersion }
  }

  suspend fun setSelectedMetaServerId(serverId: String) {
    context.dataStore.edit { it[Keys.SELECTED_META_SERVER] = serverId }
  }

  suspend fun setMetaSyncTimestamp(timestampMs: Long) {
    context.dataStore.edit { it[Keys.LAST_META_SYNC_MS] = timestampMs }
  }

  suspend fun setOfficialPatchCheck(officialPatch: String, timestampMs: Long) {
    context.dataStore.edit {
      it[Keys.LAST_KNOWN_OFFICIAL_PATCH] = officialPatch
      it[Keys.LAST_OFFICIAL_CHECK_MS] = timestampMs
    }
  }

  suspend fun setDarkThemePreset(preset: AppDarkThemePreset) {
    context.dataStore.edit { it[Keys.DARK_THEME_PRESET] = preset.id }
  }

  suspend fun setFontPreset(preset: AppFontPreset) {
    context.dataStore.edit { it[Keys.FONT_PRESET] = preset.id }
  }

  suspend fun setIconSizePreset(preset: IconSizePreset) {
    context.dataStore.edit { it[Keys.ICON_SIZE_PRESET] = preset.id }
  }

  suspend fun setHasSeenMiniWindowTutorial(seen: Boolean) {
    context.dataStore.edit { it[Keys.HAS_SEEN_MINI_TUTORIAL] = seen }
  }

  suspend fun setOverlayRatioPreset(preset: OverlayWindowRatioPreset) {
    context.dataStore.edit { it[Keys.OVERLAY_RATIO_PRESET] = preset.id }
  }

  suspend fun setOverlaySizePreset(preset: OverlaySizePreset) {
    context.dataStore.edit { it[Keys.OVERLAY_SIZE_PRESET] = preset.id }
  }

  suspend fun setOverlayWindowOpacity(opacity: Float) {
    context.dataStore.edit { it[Keys.OVERLAY_WINDOW_OPACITY] = opacity.coerceIn(0.60f, 1.0f) }
  }

  suspend fun setOverlayZeroOcclusionScan(enabled: Boolean) {
    context.dataStore.edit { it[Keys.OVERLAY_ZERO_OCCLUSION_SCAN] = enabled }
  }

  suspend fun setOverlayCornerAnchor(anchor: OverlayCornerAnchor) {
    context.dataStore.edit { it[Keys.OVERLAY_CORNER_ANCHOR] = anchor.id }
  }

  suspend fun setOverlayCountdownSeconds(seconds: Int) {
    context.dataStore.edit { it[Keys.OVERLAY_COUNTDOWN_SECONDS] = seconds.coerceIn(0, 3) }
  }

  suspend fun setLastMyChampAndLane(championId: String?, lane: Lane) {
    context.dataStore.edit { prefs ->
      if (!championId.isNullOrBlank()) {
        prefs[Keys.LAST_MY_CHAMPION_ID] = championId
        val existing =
          (prefs[Keys.RECENT_CHAMPION_IDS] ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != championId }
        prefs[Keys.RECENT_CHAMPION_IDS] = (listOf(championId) + existing).joinToString(",")
      }
      prefs[Keys.LAST_SELECTED_LANE_ID] = lane.name
    }
  }

  suspend fun setLastSelectedLane(lane: Lane) {
    context.dataStore.edit { it[Keys.LAST_SELECTED_LANE_ID] = lane.name }
  }

  suspend fun setAutoEndProcessMinutes(minutes: Int) {
    context.dataStore.edit { it[Keys.AUTO_END_PROCESS_MINUTES] = minutes.coerceIn(0, 120) }
  }

  suspend fun saveRecentSessionSnapshot(
    myChampionId: String?,
    lane: Lane,
    enemyChampionId: String?,
    allyIds: List<String>,
    enemyIds: List<String>,
    savedAtMs: Long = System.currentTimeMillis(),
  ) {
    context.dataStore.edit { prefs ->
      val cleanMy = myChampionId?.takeIf { it.isNotBlank() }
      if (cleanMy != null) {
        prefs[Keys.LAST_MY_CHAMPION_ID] = cleanMy
      }
      prefs[Keys.LAST_SELECTED_LANE_ID] = lane.name
      prefs[Keys.LAST_ENEMY_CHAMPION_ID] = enemyChampionId?.trim().orEmpty()
      prefs[Keys.LAST_ALLY_IDS] =
        allyIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5).joinToString(",")
      prefs[Keys.LAST_ENEMY_IDS] =
        enemyIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5).joinToString(",")
      prefs[Keys.LAST_SESSION_SAVED_AT_MS] = savedAtMs
    }
  }

  suspend fun addCustomAiModelId(fullModelId: String) {
    val clean = fullModelId.trim()
    if (clean.isEmpty()) return
    context.dataStore.edit { prefs ->
      val existing =
        (prefs[Keys.CUSTOM_AI_MODEL_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() && it != clean }
      prefs[Keys.CUSTOM_AI_MODEL_IDS] = (listOf(clean) + existing).joinToString(",")
    }
  }

  suspend fun removeCustomAiModelId(fullModelId: String) {
    val clean = fullModelId.trim()
    context.dataStore.edit { prefs ->
      val remaining =
        (prefs[Keys.CUSTOM_AI_MODEL_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() && it != clean }
      prefs[Keys.CUSTOM_AI_MODEL_IDS] = remaining.joinToString(",")
    }
  }

  suspend fun setPlayerName(name: String) {
    context.dataStore.edit { it[Keys.PLAYER_NAME] = name.trim() }
  }

  suspend fun setAdminModeEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.ADMIN_MODE_ENABLED] = enabled }
  }

  suspend fun setAutoBuildEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_BUILD_ENABLED] = enabled }
  }

  suspend fun setBubblePositionLocked(locked: Boolean) {
    context.dataStore.edit { it[Keys.BUBBLE_POSITION_LOCKED] = locked }
  }
}
