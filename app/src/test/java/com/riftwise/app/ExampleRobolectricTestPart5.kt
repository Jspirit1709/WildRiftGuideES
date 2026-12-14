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
      .onNodeWithTag("analyzer_lazy_column")
      .performScrollToNode(hasTestTag("matchup_card_soraka"))
    composeTestRule.onNodeWithTag("matchup_card_soraka").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("analyzer_matchup_detail_sheet").assertIsDisplayed()
  }

  @Test
  fun `cuj home top 5 ranked meta widget switches metric and filters by lane`() {
    fun hasTestTagPrefix(prefix: String): SemanticsMatcher =
      SemanticsMatcher("TestTag starts with '$prefix'") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
      }

    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("top_played_meta_widget"))
    composeTestRule.onNodeWithTag("top_played_meta_widget").assertIsDisplayed()
    composeTestRule.waitUntil(10_000L) {
      composeTestRule.onAllNodes(hasTestTagPrefix("top_meta_row_")).fetchSemanticsNodes().size == 5
    }
    composeTestRule.onAllNodes(hasTestTagPrefix("top_meta_row_")).assertCountEquals(5)

    // Switch metric mode to Win Rate and filter by Mid lane
    composeTestRule.onNodeWithTag("top_meta_sort_HIGHEST_WINRATE").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("top_meta_lane_MID").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onAllNodes(hasTestTagPrefix("top_meta_row_")).assertCountEquals(5)

    // Expand the #1 row to verify inline power curve breakdown & View Kit button
    composeTestRule.onAllNodes(hasTestTagPrefix("top_meta_row_"))[0].performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onAllNodes(hasTestTagPrefix("top_meta_expand_"), useUnmergedTree = true)
      .assertCountEquals(1)
    composeTestRule.onAllNodes(hasTestTagPrefix("top_meta_kit_"))[0].performScrollTo().assertIsDisplayed()

    // Launch 1v5 Analyzer directly from Top 5 widget row
    composeTestRule.onAllNodes(hasTestTagPrefix("top_meta_analyze_"))[0].performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("analyzer_lazy_column").assertIsDisplayed()
  }

  @Test
  fun `cuj champions screen shows active patch badge and delta import syncs stats items skills and all patch labels`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("champions_patch_badge").assertIsDisplayed()

    val appContext = ApplicationProvider.getApplicationContext<Context>()
    val container = MainActivity::class.java
    val prefsRepo = PreferencesRepository(appContext)
    val db = Room.inMemoryDatabaseBuilder(appContext, AppDatabase::class.java).allowMainThreadQueries().build()
    val repo = GameDataRepository(appContext, db.gameDao(), prefsRepo)

    runBlocking {
      repo.ensureSeeded()
      val deltaJson =
        """
        {
          "packVersion": 3,
          "patchVersion": "7.4a",
          "lastUpdated": "2026-11-26",
          "sourceLabel": "OTA Delta Test",
          "championUpdates": [
            {
              "id": "ahri",
              "winRatePct": 55.1,
              "abilityUpdates": [
                {
                  "slot": "Q",
                  "cooldownNote": "5s"
                }
              ]
            }
          ],
          "itemUpdates": [
            {
              "id": "statikk_shiv",
              "cost": 2800
            }
          ],
          "patchNotes": [
            {
              "version": "7.4a",
              "releaseDate": "2026-11-26",
              "headlineEn": "7.4a",
              "headlineTh": "7.4a",
              "summaryEn": "Delta",
              "summaryTh": "เดลตา",
              "sourceLabel": "OTA",
              "isActive": true,
              "changes": [
                {
                  "targetName": "Ahri",
                  "changeType": "CHANGE",
                  "detailEn": "Q cooldown reduced",
                  "detailTh": "ลดคูลดาวน์ Q"
                }
              ]
            }
          ]
        }
        """.trimIndent()
      val res = repo.importPatchJson(deltaJson, replaceExisting = false)
      assertTrue(res is ImportResult.Success)
      val champs = repo.champions.first()
      val ahri = champs.first { it.id == "ahri" }
      val garen = champs.first { it.id == "garen" }
      assertEquals(55.1, ahri.winRatePct, 0.01)
      assertEquals("5s", ahri.abilities.first { it.slot.equals("Q", true) }.cooldownNote)
      assertEquals("7.4a", ahri.patchVersion)
      assertEquals("7.4a", garen.patchVersion)
      val shiv = repo.items.first().first { it.id == "statikk_shiv" }
      assertEquals(2800, shiv.cost)
      assertEquals("7.4a", shiv.patchVersion)
    }
    db.close()
  }

  @Test
  fun `cuj home theme shortcut and settings theme font and icon size customization persist`() {
    composeTestRule.waitForIdle()

    // Home quick theme shortcut cycles through the 4 dark themes
    composeTestRule.onNodeWithTag("home_theme_shortcut").assertIsDisplayed().performClick()
    val expectedSlateLabel = AppDarkThemePreset.VOID_ABYSS.shortLabel(AppLanguage.TH)
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      composeTestRule
        .onAllNodes(hasTestTag("home_theme_shortcut") and hasText(expectedSlateLabel, substring = true))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeTestRule
      .onNodeWithTag("home_theme_shortcut")
      .assertTextContains(expectedSlateLabel, substring = true)
      .assertIsDisplayed()

    // Navigate to Settings and select Shadow Emerald theme, Kanit font, and Standard -> Compact icons
    composeTestRule.onNodeWithTag("topbar_settings_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_theme_shadow_emerald"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_theme_shadow_emerald").assertIsDisplayed().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      composeTestRule
        .onAllNodes(hasTestTag("settings_theme_shadow_emerald") and isSelected())
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_font_kanit"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_font_kanit").assertIsDisplayed().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      composeTestRule
        .onAllNodes(hasTestTag("settings_font_kanit") and isSelected())
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    val appContext = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = AppContainer.getInstance(appContext).preferencesRepository

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_icon_size_standard"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_icon_size_standard").assertIsDisplayed().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      composeTestRule
        .onAllNodes(hasTestTag("settings_icon_size_standard") and isSelected())
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    var iconStandardSaved = false
    val deadline1 = System.currentTimeMillis() + 15_000L
    while (!iconStandardSaved && System.currentTimeMillis() < deadline1) {
      composeTestRule.waitForIdle()
      iconStandardSaved =
        runBlocking(Dispatchers.IO) { prefsRepo.preferencesFlow.first() }.iconSizePreset ==
          IconSizePreset.STANDARD
      if (!iconStandardSaved) Thread.sleep(50)
    }
    assertTrue("Expected iconSizePreset STANDARD to persist", iconStandardSaved)

    composeTestRule
      .onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_icon_size_compact"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_icon_size_compact").assertIsDisplayed().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      composeTestRule
        .onAllNodes(hasTestTag("settings_icon_size_compact") and isSelected())
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    var saved = runBlocking(Dispatchers.IO) { prefsRepo.preferencesFlow.first() }
    val deadline2 = System.currentTimeMillis() + 15_000L
    while (
      !(saved.darkThemePreset == AppDarkThemePreset.SHADOW_EMERALD &&
        saved.fontPreset == AppFontPreset.KANIT &&
        saved.iconSizePreset == IconSizePreset.COMPACT) &&
        System.currentTimeMillis() < deadline2
    ) {
      composeTestRule.waitForIdle()
      saved = runBlocking(Dispatchers.IO) { prefsRepo.preferencesFlow.first() }
      Thread.sleep(50)
    }
    assertEquals(AppDarkThemePreset.SHADOW_EMERALD, saved.darkThemePreset)
    assertEquals(AppFontPreset.KANIT, saved.fontPreset)
    assertEquals(IconSizePreset.COMPACT, saved.iconSizePreset)
  }

  @Test
  fun `unit champion combo engine covers basic medium hard and all situations plus team synergies`() {
    val appContext = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = PreferencesRepository(appContext)
    val db = Room.inMemoryDatabaseBuilder(appContext, AppDatabase::class.java).allowMainThreadQueries().build()
    val repo = GameDataRepository(appContext, db.gameDao(), prefsRepo)

    runBlocking {
      repo.ensureSeeded()
      val champs = repo.champions.first()
      assertTrue(champs.size >= 100)

      // Test both curated (yasuo, ahri) and synthesized (smolder, garen) champions
      val targets = listOf("yasuo", "ahri", "smolder", "garen").map { id -> champs.first { it.id == id } }
      targets.forEach { champ ->
        val combos = ChampionComboSynergyEngine.getCombosForChampion(champ)
        val diffs = combos.map { it.difficulty }.toSet()
        val situations = combos.map { it.situation }.toSet()
        assertEquals(
          "All 3 difficulties expected for ${champ.id}",
          setOf(ComboDifficulty.BASIC, ComboDifficulty.MEDIUM, ComboDifficulty.HARD),
          diffs,
        )
        assertTrue(ComboSituation.WAVE_CLEAR in situations)
        assertTrue(ComboSituation.SOLO_KILL in situations)
        assertTrue(ComboSituation.TEAMFIGHT in situations)
        assertTrue(ComboSituation.ESCAPE_SURVIVAL in situations)
        assertTrue(combos.all { it.sequence.isNotEmpty() && it.timingTipTh.isNotBlank() })

        val synergies = ChampionComboSynergyEngine.getTeamSynergies(champ, champs, limit = 5)
        assertTrue("Expected at least 3 synergy partners for ${champ.id}", synergies.size >= 3)
        assertTrue(synergies.none { it.champion.id == champ.id })
      }

      val yasuoSynergies =
        ChampionComboSynergyEngine.getTeamSynergies(champs.first { it.id == "yasuo" }, champs)
      assertTrue(yasuoSynergies.any { it.champion.id == "malphite" })
    }
    db.close()
  }

  @Test
  fun `cuj mini window tutorial opens on first toggle steps through completes and replays from settings`() {
    composeTestRule.waitForIdle()

    // First toggle of Mini-Window Mode auto-triggers step-by-step tutorial
    composeTestRule.onNodeWithTag("topbar_mini_mode_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_tutorial_overlay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_tutorial_step_indicator").assertIsDisplayed()

    // Step 1 -> Step 2 -> Step 3 -> Done
    composeTestRule.onNodeWithTag("mini_tutorial_next").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_tutorial_prev").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_tutorial_next").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_tutorial_done").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

