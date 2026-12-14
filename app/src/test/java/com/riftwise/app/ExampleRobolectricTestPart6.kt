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


    // Top bar '?' replay button is visible while Mini-Window is active
    composeTestRule.onNodeWithTag("topbar_mini_tutorial_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_tutorial_overlay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_tutorial_skip").performClick()
    composeTestRule.waitForIdle()

    // Persist seen flag in DataStore
    val appContext = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = AppContainer.getInstance(appContext).preferencesRepository
    var persisted = false
    val deadline = System.currentTimeMillis() + 15_000L
    while (!persisted && System.currentTimeMillis() < deadline) {
      composeTestRule.waitForIdle()
      val prefs = runBlocking(Dispatchers.IO) { prefsRepo.preferencesFlow.first() }
      persisted = prefs.inGameMiniMode && prefs.hasSeenMiniWindowTutorial
      if (!persisted) Thread.sleep(50)
    }
    assertTrue("Expected mini window tutorial flags to persist", persisted)

    // Replay from Settings Mini-Window card
    composeTestRule.onNodeWithTag("topbar_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_mini_tutorial_button"))
    composeTestRule.onNodeWithTag("settings_mini_tutorial_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_tutorial_overlay").assertIsDisplayed()
  }

  @Test
  fun `cuj champion detail displays basic medium hard combos and team synergy partners with navigation`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("champions_search_input").performTextInput("Yasuo")
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("champions_lazy_column")
      .performScrollToNode(hasTestTag("champ_card_yasuo"))
    composeTestRule.onNodeWithTag("champ_card_yasuo").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Verify Basic-Hard Combos section & switch tabs
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_combos_card"))
    composeTestRule.onNodeWithTag("detail_combos_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("combo_tab_MEDIUM").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("combo_entry_yas_m_solo").assertIsDisplayed()
    composeTestRule.onNodeWithTag("combo_tab_HARD").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("combo_entry_yas_h_tf").assertIsDisplayed()

    // Verify Team Synergy Partners card and tap Malphite partner to open Malphite profile
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_synergy_card"))
    composeTestRule.onNodeWithTag("detail_synergy_card").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_synergy_malphite"))
    composeTestRule.onNodeWithTag("detail_synergy_malphite").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("champion_detail_lazy_column").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_combos_card"))
    composeTestRule.onNodeWithTag("detail_combos_card").assertIsDisplayed()
  }

  @Test
  fun `unit coach quick prompts cover all tactical categories in both languages`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val repo = GameDataRepository(context, db.gameDao(), PreferencesRepository(context))
      repo.ensureSeeded()
      val champs = repo.champions.first()
      val ahri = champs.first { it.id == "ahri" }
      val zed = champs.first { it.id == "zed" }

      val thPrompts =
        CoachViewModel.buildQuickPrompts(
          champion = ahri,
          lane = Lane.MID,
          enemies = listOf(zed),
          language = AppLanguage.TH,
        )
      val enPrompts =
        CoachViewModel.buildQuickPrompts(
          champion = ahri,
          lane = Lane.MID,
          enemies = listOf(zed),
          language = AppLanguage.EN,
        )

      assertEquals(7, thPrompts.size)
      assertEquals(7, enPrompts.size)
      val expectedCategories =
        setOf(
          com.riftwise.app.ui.viewmodel.CoachPromptCategory.LANING,
          com.riftwise.app.ui.viewmodel.CoachPromptCategory.BUILD_COUNTER,
          com.riftwise.app.ui.viewmodel.CoachPromptCategory.OBJECTIVES,
          com.riftwise.app.ui.viewmodel.CoachPromptCategory.COMEBACK,
        )
      assertEquals(expectedCategories, thPrompts.map { it.category }.toSet())
      assertEquals(expectedCategories, enPrompts.map { it.category }.toSet())
      assertTrue(thPrompts.any { it.shortLabel.contains("Zed", ignoreCase = true) })
      assertTrue(enPrompts.any { it.shortLabel.contains("Zed", ignoreCase = true) })
    } finally {
      db.close()
    }
  }

  @Test
  fun `cuj coach screen quick appearance syncs theme font scale icon size and categorized prompts`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_coach").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Context summary bar and spotlight viewport are visible on AI Coach
    composeTestRule.onNodeWithTag("coach_matchup_summary_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_advice_spotlight").assertIsDisplayed()

    // Open in-screen Quick Appearance sheet from Coach top bar
    composeTestRule.onNodeWithTag("coach_quick_appearance_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_appearance_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_appearance_preview_card").assertIsDisplayed()

    // Change dark theme, font, text scale, icon size, and high-contrast border inside AI Coach
    composeTestRule
      .onNodeWithTag("coach_appearance_lazy_column")
      .performScrollToNode(hasTestTag("coach_quick_theme_void_abyss"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_quick_theme_void_abyss").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("coach_appearance_lazy_column")
      .performScrollToNode(hasTestTag("coach_quick_font_kanit"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_quick_font_kanit").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("coach_appearance_lazy_column")
      .performScrollToNode(hasTestTag("coach_quick_scale_large"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_quick_scale_large").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("coach_appearance_lazy_column")
      .performScrollToNode(hasTestTag("coach_quick_icon_standard"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_quick_icon_standard").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("coach_appearance_lazy_column")
      .performScrollToNode(hasTestTag("coach_quick_high_contrast"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_quick_high_contrast").performClick()
    composeTestRule.waitForIdle()

    // Verify PreferencesRepository persisted all changes bi-directionally
    val appContext = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = AppContainer.getInstance(appContext).preferencesRepository
    var persisted = false
    val deadline = System.currentTimeMillis() + 20_000L
    while (!persisted && System.currentTimeMillis() < deadline) {
      composeTestRule.waitForIdle()
      val prefs = runBlocking(Dispatchers.IO) { prefsRepo.preferencesFlow.first() }
      persisted =
        prefs.darkThemePreset == AppDarkThemePreset.VOID_ABYSS &&
          prefs.fontPreset == AppFontPreset.KANIT &&
          prefs.fontScaleMultiplier >= 1.1f &&
          prefs.iconSizePreset == IconSizePreset.STANDARD &&
          prefs.highContrastCards
      if (!persisted) Thread.sleep(50)
    }
    assertTrue("Expected coach appearance preferences to persist", persisted)

    // Dismiss sheet & switch to AI tab to test categorized 1-click strategy prompts
    composeTestRule
      .onNodeWithTag("coach_appearance_lazy_column")
      .performScrollToNode(hasTestTag("close_coach_appearance_button"))
    composeTestRule.onNodeWithTag("close_coach_appearance_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("coach_gemini_tab").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_prompt_cat_BUILD_COUNTER").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_quick_prompt_0").assertIsDisplayed()
  }

  @Test
  fun `cuj overlay hub shortcuts and settings persist ratio size and zero occlusion`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("topbar_overlay_hub_button").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_overlay_hub_button"))
    composeTestRule.onNodeWithTag("home_overlay_hub_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("topbar_settings_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_overlay_hub_card"))
    composeTestRule.onNodeWithTag("settings_overlay_hub_card").assertIsDisplayed()

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_overlay_ratio_compact_wide"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_overlay_ratio_compact_wide").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_overlay_size_small"))
    composeTestRule.onNodeWithTag("settings_overlay_size_small").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_overlay_zero_occlusion_switch"))
    composeTestRule.onNodeWithTag("settings_overlay_zero_occlusion_switch").performClick()
    composeTestRule.waitForIdle()

    val appContext = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = AppContainer.getInstance(appContext).preferencesRepository
    var persisted = false
    val deadline = System.currentTimeMillis() + 20_000L
    while (!persisted && System.currentTimeMillis() < deadline) {
      composeTestRule.waitForIdle()
      val prefs = runBlocking(Dispatchers.IO) { prefsRepo.preferencesFlow.first() }
      persisted =
        prefs.overlayRatioPreset == OverlayWindowRatioPreset.COMPACT_WIDE &&
          prefs.overlaySizePreset == OverlaySizePreset.SMALL &&
          !prefs.overlayZeroOcclusionScan
      if (!persisted) Thread.sleep(50)
    }
    assertTrue("Expected overlay hub settings preferences to persist", persisted)
  }
}
