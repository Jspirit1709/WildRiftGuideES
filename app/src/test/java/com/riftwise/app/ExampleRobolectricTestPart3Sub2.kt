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



                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS spells (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameEn TEXT NOT NULL,
                    nameTh TEXT NOT NULL,
                    descEn TEXT NOT NULL,
                    descTh TEXT NOT NULL,
                    patchVersion TEXT NOT NULL,
                    sourceType TEXT NOT NULL,
                    iconUrl TEXT NOT NULL,
                    cooldownNote TEXT NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS matchup_rules (
                    id TEXT NOT NULL PRIMARY KEY,
                    champAId TEXT NOT NULL,
                    champBId TEXT NOT NULL,
                    advantageScore INTEGER NOT NULL,
                    laneDifficulty TEXT NOT NULL,
                    dangerAbilitiesEn TEXT NOT NULL,
                    dangerAbilitiesTh TEXT NOT NULL,
                    tipEn TEXT NOT NULL,
                    tipTh TEXT NOT NULL,
                    keySpikeEn TEXT NOT NULL,
                    keySpikeTh TEXT NOT NULL,
                    patchVersion TEXT NOT NULL,
                    sourceType TEXT NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS patch_notes (
                    version TEXT NOT NULL PRIMARY KEY,
                    releaseDate TEXT NOT NULL,
                    headlineEn TEXT NOT NULL,
                    headlineTh TEXT NOT NULL,
                    summaryEn TEXT NOT NULL,
                    summaryTh TEXT NOT NULL,
                    sourceLabel TEXT NOT NULL,
                    isActive INTEGER NOT NULL,
                    changes TEXT NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS favorite_champions (
                    championId TEXT NOT NULL PRIMARY KEY,
                    addedAt INTEGER NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS saved_matchups (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    myChampionId TEXT NOT NULL,
                    lane TEXT NOT NULL,
                    enemyIds TEXT NOT NULL,
                    label TEXT NOT NULL,
                    savedAt INTEGER NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS custom_builds (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    championId TEXT NOT NULL,
                    lane TEXT NOT NULL,
                    starterItemId TEXT NOT NULL,
                    coreItemIds TEXT NOT NULL,
                    bootsId TEXT NOT NULL,
                    enchantId TEXT NOT NULL,
                    keystoneId TEXT NOT NULL,
                    minorRuneIds TEXT NOT NULL,
                    spellIds TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    updatedAt INTEGER NOT NULL
                  )
                  """.trimIndent()
                )
              }

