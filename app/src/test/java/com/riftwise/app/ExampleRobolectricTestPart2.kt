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


    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_item_essence_reaver"))
    composeTestRule.onNodeWithTag("detail_item_essence_reaver").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_info_box").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_box_expand_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("item_detail_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_item_sheet_button").performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `cuj catalog tabs browse items and runes with mini box and detail sheets`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()

    // Items Catalog Tab -> Mini Box -> Expand -> Item Detail Sheet
    composeTestRule.onNodeWithTag("catalog_tab_items").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("items_catalog_lazy_column")
      .performScrollToNode(hasTestTag("catalog_item_kaenic_rookern"))
    composeTestRule.onNodeWithTag("catalog_item_kaenic_rookern").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_info_box").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_box_expand_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("item_detail_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_item_sheet_button").performClick()
    composeTestRule.waitForIdle()

    // Runes Catalog Tab -> Mini Box -> Expand -> Rune Detail Sheet
    composeTestRule.onNodeWithTag("catalog_tab_runes").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("runes_catalog_lazy_column")
      .performScrollToNode(hasTestTag("catalog_rune_dark_harvest"))
    composeTestRule.onNodeWithTag("catalog_rune_dark_harvest").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_info_box").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_box_expand_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("rune_detail_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_rune_sheet_button").performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `repository persists and deletes custom builds cleanly`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val prefs = PreferencesRepository(context)
      val repo = GameDataRepository(context, db.gameDao(), prefs)
      repo.ensureSeeded()

      val buildId =
        repo.saveCustomBuild(
          CustomBuildData(
            name = "Jinx Crit Melt",
            championId = "jinx",
            lane = Lane.DRAGON,
            starterItemId = "long_sword",
            coreItemIds = listOf("yun_tal_wildarrows", "runaans_hurricane", "infinity_edge", "mortal_reminder"),
            bootsId = "berserkers_greaves",
            enchantId = "quicksilver_enchant",
            keystoneId = "lethal_tempo",
            minorRuneIds = listOf("brutal", "cut_down", "legend_bloodline", "bone_plating"),
            spellIds = listOf("flash", "barrier"),
            notes = "Anti-tank hypercarry build",
          )
        )
      val savedList = repo.customBuilds.first()
      assertEquals(1, savedList.size)
      assertEquals("Jinx Crit Melt", savedList.first().name)
      assertEquals("yun_tal_wildarrows", savedList.first().coreItemIds.first())

      repo.deleteCustomBuild(buildId)
      assertTrue(repo.customBuilds.first().isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun `cuj custom builds tab creates edits and displays custom item set`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("catalog_tab_custom_builds").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("create_custom_build_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("custom_build_editor_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_build_name_input").performTextClearance()
    composeTestRule.onNodeWithTag("custom_build_name_input").performTextInput("My WR 7.3f Test Build")
    composeTestRule.onNodeWithTag("custom_build_save_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("My WR 7.3f Test Build").assertIsDisplayed()
  }

  @Test
  fun `cuj coach screen keeps advice spotlight prominent in normal and mini mode`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_coach").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("coach_compact_topbar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_advice_spotlight").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_playbook_list").assertIsDisplayed()
    composeTestRule.waitUntil(timeoutMillis = 8000) {
      composeTestRule
        .onAllNodes(hasTestTag("coach_speak_button_playbook_0"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeTestRule
      .onNodeWithTag("coach_playbook_list")
      .performScrollToNode(hasTestTag("coach_speak_button_playbook_0"))
    composeTestRule.onNodeWithTag("coach_speak_button_playbook_0").assertIsDisplayed()

    // Change lane via compact dropdown pill
    composeTestRule.onNodeWithTag("coach_select_lane_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_lane_option_JUNGLE").performClick()
    composeTestRule.waitForIdle()

    // Toggle Mini-Window mode, dismiss first-time tutorial, and ensure spotlight advice stays visible
    composeTestRule.onNodeWithTag("topbar_mini_mode_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_tutorial_skip").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_advice_spotlight").assertIsDisplayed()

    // Switch to Gemini AI Coach tab and verify curated quick prompts + in-screen Model Switcher bar
    composeTestRule.onNodeWithTag("coach_gemini_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_model_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_model_selector_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_api_keys_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_cache_stats_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_chat_list").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("coach_chat_list")
      .performScrollToNode(hasTestTag("coach_quick_prompt_0"))
    composeTestRule.onNodeWithTag("coach_quick_prompt_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_question_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_send_button").assertIsDisplayed()

    // Open in-screen Model Picker sheet & close
    composeTestRule.onNodeWithTag("coach_model_selector_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("model_picker_sheet").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("model_picker_lazy_column")
      .performScrollToNode(hasTestTag("model_option_firebase:gemini-3.5-flash-lite"))
    composeTestRule.onNodeWithTag("model_option_firebase:gemini-3.5-flash-lite").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_model_picker_button").performClick()
    composeTestRule.waitForIdle()

    // Open Free API Keys sheet from AI Coach & verify Groq / OpenRouter / AI Studio inputs
    composeTestRule.onNodeWithTag("coach_api_keys_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("free_api_keys_sheet").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("free_keys_lazy_column")
      .performScrollToNode(hasTestTag("api_key_input_GROQ"))
    composeTestRule.onNodeWithTag("api_key_input_GROQ").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("free_keys_lazy_column")
      .performScrollToNode(hasTestTag("api_key_input_OPENROUTER"))
    composeTestRule.onNodeWithTag("api_key_input_OPENROUTER").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("free_keys_lazy_column")
      .performScrollToNode(hasTestTag("api_key_input_GOOGLE_AI_STUDIO"))
    composeTestRule.onNodeWithTag("api_key_input_GOOGLE_AI_STUDIO").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_free_keys_button").performClick()
    composeTestRule.waitForIdle()

    // Switch to Live Coach tab and verify on-demand manual capture controls & voice toggle
    composeTestRule.onNodeWithTag("coach_live_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_model_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_live_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_live_capture_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_live_pick_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("coach_live_autospeak_toggle").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("coach_live_empty_card").assertIsDisplayed()
  }

  @Test
  fun `champion scan matcher skips unpicked slots and resolves wild rift roster`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val prefs = PreferencesRepository(context)
      val repo = GameDataRepository(context, db.gameDao(), prefs)
      repo.ensureSeeded()
      val catalog = repo.champions.first()

      val matcher = ChampionScanMatcher()
      val result =
        matcher.resolve(
          RawChampionScanPayload(
            screenType = "CHAMP_SELECT",
            myChampionName = "Kai'Sa",
            detectedLane = "DRAGON",
            allies = listOf("Kai'Sa", "Picking...", "Lee Sin", ""),
            enemies = listOf("Dr. Mundo", "empty", "Ahri", "กำลังเลือก..."),
            skippedEmptySlots = 4,
            confidenceNote = "Partial draft captured",
          ),
          catalog,
        )

      assertEquals("kaisa", result.myChampion?.id)
      assertEquals(Lane.DRAGON, result.detectedLane)
      assertEquals(listOf("kaisa", "lee_sin"), result.allies.map { it.id })
      assertEquals(listOf("dr_mundo", "ahri"), result.enemies.map { it.id })
      assertTrue(result.skippedUnpickedCount >= 6)
    } finally {
      db.close()
    }
  }

  @Test
  fun `app container applyDetectedRoster syncs 1v5 draft and ai coach contexts`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)

    container.applyDetectedRoster(
      myChampionId = "jinx",
      lane = Lane.DRAGON,
      allyIds = listOf("jinx", "lulu"),
      enemyIds = listOf("draven", "thresh", "zed"),
    )

    val matchup = container.sharedMatchupContext.value
    val draft = container.sharedDraftContext.value
    assertEquals("jinx", matchup.myChampionId)
    assertEquals(Lane.DRAGON, matchup.lane)
    assertEquals(listOf("draven", "thresh", "zed"), matchup.enemyIds)
    assertEquals(listOf("jinx", "lulu"), draft.allyIds)
    assertEquals(listOf("draven", "thresh", "zed"), draft.enemyIds)
    assertTrue(matchup.externalUpdateSeq > 0L)
    assertEquals(matchup.externalUpdateSeq, draft.externalUpdateSeq)
  }

  @Test
  fun `cuj topbar quick scan opens capture and picker sheet`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("topbar_quick_scan_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("quick_scan_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_scan_start_capture_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_scan_pick_image_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_scan_close_button").performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `coach speech sanitizer strips markdown and cleans bullets`() {
    val raw =
      """
      ### แผนต้นเกม **Ahri**
      - เก็บสกิล 1 เคลียร์เวฟ
      • ระวัง *Zed* เลเวล 5 `Shadow`
      """.trimIndent()
    val cleaned = CoachSpeechController.sanitizeForSpeech(raw)
    assertTrue(!cleaned.contains("**"))
    assertTrue(!cleaned.contains("###"))
    assertTrue(!cleaned.contains("`"))
    assertTrue(cleaned.contains("Ahri"))
    assertTrue(cleaned.contains("Zed"))
  }

