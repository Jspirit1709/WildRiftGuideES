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



  @Test
  fun `coach quick prompts adapt to champion lane and enemy context`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val prefs = PreferencesRepository(context)
      val repo = GameDataRepository(context, db.gameDao(), prefs)
      repo.ensureSeeded()
      val champs = repo.champions.first()
      val ahri = champs.first { it.id == "ahri" }
      val zed = champs.first { it.id == "zed" }

      val thPrompts = CoachViewModel.buildQuickPrompts(ahri, Lane.MID, listOf(zed), AppLanguage.TH)
      assertEquals(7, thPrompts.size)
      assertTrue(thPrompts.any { it.shortLabel.contains("Zed", ignoreCase = true) })
      assertTrue(thPrompts.all { it.fullQuestion.contains("Ahri", ignoreCase = true) })

      val enPrompts = CoachViewModel.buildQuickPrompts(ahri, Lane.MID, listOf(zed), AppLanguage.EN)
      assertEquals(7, enPrompts.size)
      assertTrue(enPrompts.any { it.shortLabel.contains("Zed", ignoreCase = true) })
    } finally {
      db.close()
    }
  }

  @Test
  fun `live coach vision service parses champ select and loading JSON cleanly`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    try {
      val prefs = PreferencesRepository(context)
      val repo = GameDataRepository(context, db.gameDao(), prefs)
      repo.ensureSeeded()
      val catalog = repo.champions.first()
      val service = LiveCoachVisionService(context)

      val draftJson =
        """
        {
          "screenPhase": "CHAMP_SELECT",
          "myChampionName": "",
          "detectedLane": "MID",
          "allies": ["Lee Sin", "Picking..."],
          "enemies": ["Zed", "Dr. Mundo", "empty"],
          "skippedEmptySlots": 2,
          "headline": "ควรหยิบเมจมีกันเบิร์สและแก้ทางฮีล",
          "recommendedPicks": [
            {"championName": "Lissandra", "reason": "ล็อก Zed ในไฟต์และคุมโซนง่าย"},
            {"championName": "Ahri", "reason": "หนีคอมโบ Zed ด้วยอัลติ"}
          ],
          "recommendedItems": ["Plated Steelcaps + Stasis", "Oblivion Orb"],
          "earlyLanePlan": "คุมเวฟใกล้ป้อมก่อน Lv 5 แล้วเก็บ Stasis",
          "threatAlert": "ระวัง Zed Lv 5 all-in",
          "spokenBriefing": "แนะนำ Lissandra หรือ Ahri เพื่อคุม Zed และออก Stasis กับตัดฮีล"
        }
        """.trimIndent()

      val draftParsed = service.parseAndResolve(draftJson, catalog, null, Lane.MID)
      assertEquals(LiveScreenPhase.CHAMP_SELECT, draftParsed.phase)
      assertEquals(Lane.MID, draftParsed.detectedLane)
      assertEquals(listOf("lee_sin"), draftParsed.allies.map { it.id })
      assertEquals(listOf("zed", "dr_mundo"), draftParsed.enemies.map { it.id })
      assertEquals(2, draftParsed.recommendedPicks.size)
      assertEquals("ahri", draftParsed.recommendedPicks[1].resolvedChampion?.id)
      assertEquals(2, draftParsed.recommendedItems.size)
      assertTrue(draftParsed.skippedUnpickedCount >= 2)
    } finally {
      db.close()
    }
  }

  @Test
  fun `cuj tapping champion portrait in 1v5 analyzer opens profile while swap opens picker`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_launch_analyzer_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Swap button still opens picker
    composeTestRule.onNodeWithTag("select_my_champion_card").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("close_picker_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Apply preset enemies, then tap enemy slot portrait to open Champion Profile
    composeTestRule.onNodeWithTag("analyzer_lazy_column").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("preset_heal_burst").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("analyzer_lazy_column").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("enemy_slot_profile_0").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("champion_detail_lazy_column").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detail_back_button").performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `cuj search chogath verify pqwer skills and switch jungle vs mid lane builds`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_champions").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("champions_search_input").performTextInput("Cho")
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("champions_lazy_column")
      .performScrollToNode(hasTestTag("champ_card_chogath"))
    composeTestRule.onNodeWithTag("champ_card_chogath").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Verify P/Q/W/E/R Skill Strip
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_skill_title"))
    composeTestRule.onNodeWithTag("detail_skill_P").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detail_skill_Q").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("detail_skill_row")
      .performScrollToNode(hasTestTag("detail_skill_R"))
    composeTestRule.onNodeWithTag("detail_skill_R").assertIsDisplayed()

    // Switch lane to JUNGLE and verify Jungle Smite + condition callout appear
    composeTestRule
      .onNodeWithTag("champion_detail_lazy_column")
      .performScrollToNode(hasTestTag("detail_lane_JUNGLE"))
    composeTestRule.onNodeWithTag("detail_lane_JUNGLE").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("detail_lane_condition").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detail_spell_smite").performScrollTo().assertIsDisplayed()

    // Switch lane to MID and verify AP Rod of Ages core appears
    composeTestRule.onNodeWithTag("detail_lane_row").performScrollTo()
    composeTestRule
      .onNodeWithTag("detail_lane_row")
      .performScrollToNode(hasTestTag("detail_lane_MID"))
    composeTestRule.onNodeWithTag("detail_lane_MID").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("detail_lane_condition").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("detail_build_items_row").performScrollTo()
    composeTestRule
      .onNodeWithTag("detail_build_items_row")
      .performScrollToNode(hasTestTag("detail_item_rod_of_ages"))
    composeTestRule.onNodeWithTag("detail_item_rod_of_ages").assertIsDisplayed()
  }

  @Test
  fun `migration 4 to 5 and seed refresh preserve user custom builds favorites and saved matchups`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_4_5_preservation_test.db"
    context.deleteDatabase(dbName)

    val v4OpenHelper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbName)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(4) {
              override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS champions (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameEn TEXT NOT NULL,
                    nameTh TEXT NOT NULL,
                    titleEn TEXT NOT NULL,
                    titleTh TEXT NOT NULL,
                    roles TEXT NOT NULL,
                    lanes TEXT NOT NULL,
                    damageType TEXT NOT NULL,
                    difficulty INTEGER NOT NULL,
                    tierRank TEXT NOT NULL,
                    winRatePct REAL NOT NULL,
                    pickRatePct REAL NOT NULL,
                    banRatePct REAL NOT NULL,
                    portraitUrl TEXT NOT NULL,
                    earlyPower INTEGER NOT NULL,
                    midPower INTEGER NOT NULL,
                    latePower INTEGER NOT NULL,
                    burstRating INTEGER NOT NULL,
                    dpsRating INTEGER NOT NULL,
                    tankinessRating INTEGER NOT NULL,
                    ccRating INTEGER NOT NULL,
                    mobilityRating INTEGER NOT NULL,
                    sustainRating INTEGER NOT NULL,
                    abilities TEXT NOT NULL,
                    strengthsEn TEXT NOT NULL,
                    strengthsTh TEXT NOT NULL,
                    weaknessesEn TEXT NOT NULL,
                    weaknessesTh TEXT NOT NULL,
                    threatTags TEXT NOT NULL,
                    starterItemId TEXT NOT NULL,
                    coreItemIds TEXT NOT NULL,
                    defaultBootsId TEXT NOT NULL,
                    defaultEnchantId TEXT NOT NULL,
                    defaultKeystoneId TEXT NOT NULL,
                    defaultMinorRuneIds TEXT NOT NULL,
                    defaultSpellIds TEXT NOT NULL,
                    skillOrder TEXT NOT NULL,
                    counterChampionIds TEXT NOT NULL,
                    favorableAgainstIds TEXT NOT NULL,
                    earlyPlanEn TEXT NOT NULL,
                    earlyPlanTh TEXT NOT NULL,
                    midPlanEn TEXT NOT NULL,
                    midPlanTh TEXT NOT NULL,
                    latePlanEn TEXT NOT NULL,
                    latePlanTh TEXT NOT NULL,
                    patchVersion TEXT NOT NULL,
                    lastUpdated TEXT NOT NULL,
                    sourceType TEXT NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS items (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameEn TEXT NOT NULL,
                    nameTh TEXT NOT NULL,
                    category TEXT NOT NULL,
                    cost INTEGER NOT NULL,
                    statsSummaryEn TEXT NOT NULL,
                    statsSummaryTh TEXT NOT NULL,
                    passiveNameEn TEXT NOT NULL,
                    passiveNameTh TEXT NOT NULL,
                    passiveDescEn TEXT NOT NULL,
                    passiveDescTh TEXT NOT NULL,
                    counterTags TEXT NOT NULL,
                    damageAffinity TEXT NOT NULL,
                    patchVersion TEXT NOT NULL,
                    sourceType TEXT NOT NULL,
                    iconUrl TEXT NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS runes (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameEn TEXT NOT NULL,
                    nameTh TEXT NOT NULL,
                    slotType TEXT NOT NULL,
                    descEn TEXT NOT NULL,
                    descTh TEXT NOT NULL,
                    patchVersion TEXT NOT NULL,
                    sourceType TEXT NOT NULL,
                    iconUrl TEXT NOT NULL,
                    tree TEXT NOT NULL
                  )
                  """.trimIndent()
