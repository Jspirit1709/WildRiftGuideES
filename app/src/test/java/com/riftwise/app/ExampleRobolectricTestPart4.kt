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


              override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
          )
          .build()
      )

    v4OpenHelper.writableDatabase.use { rawDb ->
      rawDb.execSQL("INSERT INTO favorite_champions (championId, addedAt) VALUES ('sylas', 1700000000000)")
      rawDb.execSQL(
        "INSERT INTO saved_matchups (myChampionId, lane, enemyIds, label, savedAt) VALUES ('darius', 'BARON', '[\"malphite\"]', 'Top vs Malphite', 1700000000000)"
      )
      rawDb.execSQL(
        """
        INSERT INTO custom_builds (name, championId, lane, starterItemId, coreItemIds, bootsId, enchantId, keystoneId, minorRuneIds, spellIds, notes, updatedAt)
        VALUES ('My Saved Akshan Set', 'akshan', 'MID', 'long_sword', '["botrk","collector","infinity_edge","mortal_reminder"]', 'berserkers_greaves', 'stasis_enchant', 'press_the_attack', '["brutal","coup_de_grace","alacrity"]', '["flash","ignite"]', 'Keep user notes', 1700000000000)
        """.trimIndent()
      )
    }
    v4OpenHelper.close()

    val migratedDb =
      Room.databaseBuilder(context, AppDatabase::class.java, dbName)
        .addMigrations(AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7)
        .allowMainThreadQueries()
        .build()

    try {
      val prefs = PreferencesRepository(context)
      val repo = GameDataRepository(context, migratedDb.gameDao(), prefs)
      repo.ensureSeeded()

      val champs = repo.champions.first()
      assertTrue("Expected 144 champions after v4->v6 seed refresh, got ${champs.size}", champs.size >= 144)
      assertTrue(champs.any { it.id == "chogath" })
      assertTrue(champs.any { it.id == "norra" })

      val savedBuilds = repo.customBuilds.first()
      assertEquals(1, savedBuilds.size)
      assertEquals("My Saved Akshan Set", savedBuilds.first().name)
      assertEquals("Keep user notes", savedBuilds.first().notes)

      val favs = repo.favoriteChampionIds.first()
      assertTrue("sylas" in favs)

      val matchups = repo.savedMatchups.first()
      assertEquals(1, matchups.size)
      assertEquals("Top vs Malphite", matchups.first().label)
    } finally {
      migratedDb.close()
      context.deleteDatabase(dbName)
    }
  }

  @Test
  fun `secure api key store saves masks and clears external provider keys`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SecureApiKeyStore(context)
    AiProviderId.entries.filter { it.requiresApiKey }.forEach { store.clearKey(it) }

    store.saveKey(AiProviderId.GROQ, "gsk_test_1234567890abcd")
    store.saveKey(AiProviderId.OPENROUTER, "sk-or-v1-abcdef123456")

    assertEquals("gsk_test_1234567890abcd", store.getKey(AiProviderId.GROQ))
    assertEquals("sk-or-v1-abcdef123456", store.getKey(AiProviderId.OPENROUTER))
    assertTrue(store.keyStatusFlow.value.hasGroqKey)
    assertTrue(store.keyStatusFlow.value.hasOpenRouterKey)
    assertTrue(!store.keyStatusFlow.value.hasAiStudioKey)
    assertEquals(2, store.keyStatusFlow.value.configuredExternalCount)
    assertTrue(store.keyStatusFlow.value.groqPreview.contains("abcd"))

    store.clearKey(AiProviderId.GROQ)
    assertEquals(null, store.getKey(AiProviderId.GROQ))
    assertEquals(1, store.keyStatusFlow.value.configuredExternalCount)
    store.clearKey(AiProviderId.OPENROUTER)
  }

  @Test
  fun `persistent room ai coach cache serves repeated questions at 0 tokens across service instances`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
      try {
        val prefs = PreferencesRepository(context)
        val repo = GameDataRepository(context, db.gameDao(), prefs)
        repo.ensureSeeded()
        val ahri = repo.champions.first().first { it.id == "ahri" }
        val zed = repo.champions.first().first { it.id == "zed" }
        val question = "ช่วง Lv 1-3 ควรเทรด Zed ยังไง?"
        val cacheKey =
          GeminiCoachService.buildCacheKey(
            question = question,
            champion = ahri,
            lane = Lane.MID,
            enemies = listOf(zed),
            patchVersion = "7.3f",
            language = AppLanguage.TH,
          )

        val now = System.currentTimeMillis()
        db.gameDao()
          .upsertCoachCacheEntry(
            AiCoachCacheEntity(
              cacheKey = cacheKey,
              normalizedQuestion = GeminiCoachService.normalizeQuestion(question),
              championId = ahri.id,
              lane = Lane.MID.name,
              patchVersion = "7.3f",
              languageCode = AppLanguage.TH.code,
              responseText = "• เก็บ Charm ไว้สวนตอน Zed พุ่ง R\n• ออก Stasis Enchant ชิ้นแรก",
              modelId = AiModelCatalog.GROQ_LLAMA_70B.id,
              modelLabel = AiModelCatalog.GROQ_LLAMA_70B.displayName,
              createdAt = now,
              lastAccessedAt = now,
              hitCount = 0,
            )
          )

        // Fresh GeminiCoachService instance (simulating cold app restart with empty memory cache)
        val freshService = GeminiCoachService(context = null, gameDao = db.gameDao())
        val events = mutableListOf<CoachStreamEvent>()
        freshService
          .streamCoachingAdvice(
            question = "  ช่วง   Lv 1-3 ควรเทรด Zed ยังไง? ",
            champion = ahri,
            lane = Lane.MID,
            enemies = listOf(zed),
            patchVersion = "7.3f",
            language = AppLanguage.TH,
          )
          .collect { events += it }

        assertEquals(1, events.size)
        val completed = events.single() as CoachStreamEvent.Completed
        assertTrue(completed.fromCache)
        assertTrue(completed.finalText.contains("Stasis Enchant"))
        assertEquals(AiModelCatalog.GROQ_LLAMA_70B.displayName, completed.modelLabel)

        val stats = db.gameDao().observeCoachCacheStats().first()
        assertEquals(1, stats.entryCount)
        assertEquals(1, stats.totalHitsSaved)

        freshService.clearPersistentCache()
        assertEquals(0, db.gameDao().observeCoachCacheStats().first().entryCount)
      } finally {
        db.close()
      }
    }

  @Test
  fun `cuj journal tab opens post game review saves match and displays stats`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("catalog_tab_journal").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("journal_scan_post_game_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("post_game_review_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_game_accuracy_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_game_save_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("post_game_close_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("journal_summary_card").assertIsDisplayed()
  }

  @Test
  fun `cuj analyzer shows matchup confidence badge for analyzed enemy`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_launch_analyzer_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("analyzer_lazy_column").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("preset_heal_burst").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("matchup_card_soraka"))
    composeTestRule.onNodeWithTag("matchup_badge_soraka", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `cuj patch center displays signed ota config and check controls`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("topbar_drawer_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("drawer_command_center_card").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("game_hub_drawer_list")
      .performScrollToNode(hasTestTag("drawer_patch_item"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("drawer_patch_item").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("patch_overview_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("patch_open_notes_sheet_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("patch_open_ota_sheet_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("patch_ota_config_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ota_config_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ota_repo_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ota_pubkey_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ota_check_button").assertIsDisplayed()
  }

  @Test
  fun `drawer closes on close button and ON_PAUSE without restoring open state`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("topbar_drawer_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("drawer_command_center_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("drawer_close_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("drawer_command_center_card").assertIsNotDisplayed()

    composeTestRule.onNodeWithTag("topbar_drawer_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("drawer_command_center_card").assertIsDisplayed()

    composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
    composeTestRule.waitForIdle()
    composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("drawer_command_center_card").assertIsNotDisplayed()
  }

  @Test
  fun `cuj topbar version check pill displays red green led and opens version sheet`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("topbar_version_check_button").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("topbar_version_led", useUnmergedTree = true)
      .assertIsDisplayed()

    composeTestRule.onNodeWithTag("topbar_version_check_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("live_version_check_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("version_sheet_recheck_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("version_sheet_open_patch_button").assertIsDisplayed()
  }

  @Test
  fun `cuj home server selector switches server and triggers refresh cleanly`() {
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("top_played_meta_widget"))
    composeTestRule.onNodeWithTag("meta_server_selector_chip").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("meta_server_option_GLOBAL_SEA").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("meta_refresh_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("meta_refresh_status").assertIsDisplayed()
  }

  @Test
  fun `cuj decluttered champions filter sheet and analyzer matchup detail sheet`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("champions_filter_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("champions_filter_sheet").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_analyzer").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("analyzer_lazy_column").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("preset_heal_burst").performScrollTo().performClick()
    composeTestRule.waitForIdle()

