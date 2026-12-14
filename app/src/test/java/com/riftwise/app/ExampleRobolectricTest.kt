package com.riftwise.app

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.ai.CoachSpeechController
import com.riftwise.app.data.ai.CoachStreamEvent
import com.riftwise.app.data.ai.GeminiCoachService
import com.riftwise.app.data.ai.LiveCoachVisionService
import com.riftwise.app.data.ai.LiveScreenPhase
import com.riftwise.app.data.local.AiCoachCacheEntity
import com.riftwise.app.data.local.AppDatabase
import com.riftwise.app.data.local.DEFAULT_OTA_PUBLIC_KEY_B64
import com.riftwise.app.data.local.DEFAULT_OTA_REPO_SLUG
import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.local.SecureApiKeyStore
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppFontPreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.CustomBuildData
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.OverlaySizePreset
import com.riftwise.app.data.model.OverlayWindowRatioPreset
import com.riftwise.app.data.repository.GameDataRepository
import com.riftwise.app.data.repository.ImportResult
import com.riftwise.app.domain.engine.ChampionComboSynergyEngine
import com.riftwise.app.domain.engine.ChampionScanMatcher
import com.riftwise.app.domain.engine.ComboDifficulty
import com.riftwise.app.domain.engine.ComboSituation
import com.riftwise.app.domain.engine.RawChampionScanPayload
import com.riftwise.app.ui.viewmodel.CoachViewModel
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config


@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun resetSharedPreferences() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    Coil.setImageLoader(
      ImageLoader.Builder(context)
        .okHttpClient {
          OkHttpClient.Builder()
            .addInterceptor { throw IOException("Network image loading disabled in Robolectric") }
            .build()
        }
        .build()
    )
    val container = AppContainer.getInstance(context)
    val repo = container.preferencesRepository
    runBlocking {
      container.gameDataRepository.ensureSeeded()
      repo.setLanguage(AppLanguage.TH)
      repo.setInGameMiniMode(false)
      repo.setHasSeenMiniWindowTutorial(false)
      repo.setDarkThemePreset(AppDarkThemePreset.HEXTECH_OBSIDIAN)
      repo.setFontPreset(AppFontPreset.NOTO_SANS_THAI)
      repo.setFontScaleMultiplier(1.0f)
      repo.setIconSizePreset(IconSizePreset.COMPACT)
      repo.setHighContrastCards(false)
      repo.setOverlayRatioPreset(OverlayWindowRatioPreset.AUTO)
      repo.setOverlaySizePreset(OverlaySizePreset.MEDIUM)
      repo.setOverlayWindowOpacity(0.94f)
      repo.setOverlayZeroOcclusionScan(true)
      repo.setOtaConfig(DEFAULT_OTA_REPO_SLUG, DEFAULT_OTA_PUBLIC_KEY_B64, false)
    }
    composeTestRule.waitForIdle()
  }

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("WR-AI", appName)
    val googleAppIdRes =
      context.resources.getIdentifier("google_app_id", "string", context.packageName)
    if (googleAppIdRes != 0) {
      assertTrue(
        "FirebaseApp should initialize from google-services.json resources",
        com.google.firebase.FirebaseApp.getApps(context).isNotEmpty(),
      )
    }
  }

  @Test
  fun `room repository seeds Patch 7_3f and validates integrity`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val prefs = PreferencesRepository(context)
      val repo = GameDataRepository(context, db.gameDao(), prefs)
      repo.ensureSeeded()

      val champs = repo.champions.first()
      val items = repo.items.first()
      assertTrue(champs.size >= 120)
      assertTrue(items.size >= 65)

      val validation = repo.validateCurrentDatabase()
      assertTrue(validation.isValid)

      // Toggle favorite persistence
      repo.toggleFavorite("sylas", currentlyFavorite = false)
      assertTrue("sylas" in repo.favoriteChampionIds.first())
    } finally {
      db.close()
    }
  }

  @Test
  fun `repository imports incremental Patch JSON dynamically`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val prefs = PreferencesRepository(context)
      val repo = GameDataRepository(context, db.gameDao(), prefs)
      repo.ensureSeeded()

      val customPatch =
        """
        {
          "packVersion": 1,
          "patchVersion": "7.4a",
          "lastUpdated": "2026-12-01",
          "sourceLabel": "Custom Patch 7.4a",
          "items": [
            {
              "id": "horizon_focus",
              "nameEn": "Horizon Focus",
              "nameTh": "Horizon Focus",
              "category": "OFFENSIVE",
              "cost": 2900,
              "statsSummaryEn": "+80 AP, +15 AH",
              "statsSummaryTh": "+80 AP, +15 เร่งสกิล",
              "passiveNameEn": "Hypershot",
              "passiveNameTh": "เปิดวิชั่นและเพิ่มแรงสกิลระยะไกล",
              "passiveDescEn": "Amplifies long-range ability damage.",
              "passiveDescTh": "เพิ่มดาเมจสกิลระยะไกลและเปิดเผยตำแหน่งศัตรู",
              "counterTags": ["MAGIC_PEN"],
              "damageAffinity": "AP",
              "patchVersion": "7.4a",
              "sourceType": "CUSTOM_USER_PACK"
            }
          ]
        }
        """.trimIndent()

      val result = repo.importPatchJson(customPatch)
      assertTrue(result is ImportResult.Success)
      assertTrue(repo.items.first().any { it.id == "horizon_focus" })
    } finally {
      db.close()
    }
  }

  @Test
  fun `cuj home to 1v5 analyzer preset produces threat and smart build`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_launch_analyzer_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Scroll to Step 2 and apply 5-enemy preset
    composeTestRule.onNodeWithTag("analyzer_lazy_column").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("preset_heal_burst").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Threat Spotlight is visible on Tab 0
    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("top_threat_card"))
    composeTestRule.onNodeWithTag("top_threat_card").assertIsDisplayed()

    // Switch to Smart Build tab
    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("analyzer_report_tab_1"))
    composeTestRule.onNodeWithTag("analyzer_report_tab_1").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("first_rush_item_card"))
    composeTestRule.onNodeWithTag("first_rush_item_card").assertIsDisplayed()
  }

  @Test
  fun `cuj settings switches Thai default to English cleanly`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("topbar_settings_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_lang_en").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_title_text").assertIsDisplayed()

    // Switch back to Thai
    composeTestRule.onNodeWithTag("settings_lang_th").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_title_text").assertIsDisplayed()

    // Toggle In-Game Mini-Window Mode in Settings (dismiss first-time tutorial overlay)
    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_mini_mode_switch"))
    composeTestRule.onNodeWithTag("settings_mini_mode_switch").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_tutorial_skip").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_back_button").performClick()
    composeTestRule.waitForIdle()

    // TopBar mini-mode toggle remains accessible
    composeTestRule.onNodeWithTag("topbar_mini_mode_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `cuj analyzer item and spell icon taps open mini box then detail sheets`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_launch_analyzer_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("analyzer_lazy_column").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("preset_heal_burst").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Switch to Smart Build tab and tap Rush Item Icon -> Stage 1 Mini Info Box -> Expand -> Stage 2 Sheet
    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("analyzer_report_tab_1"))
    composeTestRule.onNodeWithTag("analyzer_report_tab_1").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("analyzer_rush_item_icon"))
    composeTestRule.onNodeWithTag("analyzer_rush_item_icon").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("mini_info_box").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_box_expand_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("item_detail_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_item_sheet_button").performClick()
    composeTestRule.waitForIdle()

    // Switch to Runes & Plan tab and tap Flash Spell Icon -> Stage 1 Mini Info Box -> Expand -> Stage 2 Sheet
    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("analyzer_report_tab_2"))
    composeTestRule.onNodeWithTag("analyzer_report_tab_2").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("analyzer_spell_flash"))
    composeTestRule.onNodeWithTag("analyzer_spell_flash").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("mini_info_box").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_box_expand_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("spell_detail_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_spell_sheet_button").performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `cuj champions sort by winrate and inspect smolder kit and item`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sort_winrate_chip").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("champions_lazy_column")
      .performScrollToNode(hasTestTag("champ_card_smolder"))
    composeTestRule.onNodeWithTag("champ_card_smolder").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Verify 3-Phase Game Plan card
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_game_plan_title"))
    composeTestRule.onNodeWithTag("detail_game_plan_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("game_plan_tab_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("game_plan_content_1").assertIsDisplayed()

    // Verify Skill Strip + Mini Box -> Skill Detail Sheet
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_skill_title"))
    composeTestRule.onNodeWithTag("detail_skill_title").assertIsDisplayed()

    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasText("Super Scorcher Breath", substring = true))
    composeTestRule.onNode(hasText("Super Scorcher Breath", substring = true)).assertIsDisplayed()

    composeTestRule.onNodeWithTag("detail_skill_Q").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_info_box").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_box_expand_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("skill_detail_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_skill_sheet_button").performClick()
    composeTestRule.waitForIdle()

