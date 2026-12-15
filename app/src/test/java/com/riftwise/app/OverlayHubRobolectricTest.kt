package com.riftwise.app

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.OverlayCornerAnchor
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.model.OverlaySizePreset
import com.riftwise.app.data.model.OverlayWindowRatioPreset
import com.riftwise.app.overlay.OverlayHubRootContent
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayHubRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  @Before
  fun setupOfflineCoil() {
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
  }

  @Test
  fun `curated 3-tab corner bubble card switches tabs tunes corner and opens inline pickers without modals`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer.getInstance(context)
    runBlocking {
      container.gameDataRepository.ensureSeeded()
      container.preferencesRepository.setOverlayRatioPreset(OverlayWindowRatioPreset.AUTO)
      container.preferencesRepository.setOverlaySizePreset(OverlaySizePreset.MEDIUM)
      container.preferencesRepository.setOverlayCornerAnchor(OverlayCornerAnchor.TOP_RIGHT)
      container.preferencesRepository.setOverlayCountdownSeconds(2)
      container.overlayHubCoordinator.setExpanded(true, OverlayHubTab.SCAN)
      container.overlayHubCoordinator.setTuningDrawerOpen(false)
    }

    composeRule.setContent {
      OverlayHubRootContent(
        appContainer = container,
        ratioLabel = "Auto 4:3",
      )
    }
    composeRule.waitForIdle()

    // 1. Starts on Scan tab with 3 curated tabs and Countdown Zero-Occlusion hero card
    composeRule.onNodeWithTag("overlay_hub_root").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_hub_header").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_zero_occlusion_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_tab_SCAN").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_tab_COACH").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_tab_COUNTER_BUILD").assertIsDisplayed()

    // 2. Open inline Header Tuning Drawer, select bottom-left corner & small size, and persist
    composeRule.onNodeWithTag("overlay_header_tuning_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_tuning_drawer").assertIsDisplayed()

    composeRule.onNodeWithTag("overlay_tune_corner_bottom_left").performScrollTo().assertIsDisplayed().performClick()
    val expectedCornerLabel = OverlayCornerAnchor.BOTTOM_LEFT.shortLabel(AppLanguage.TH)
    composeRule.waitUntil(timeoutMillis = 5000) {
      composeRule
        .onAllNodes(hasTestTag("overlay_tune_corner_bottom_left") and isSelected())
        .fetchSemanticsNodes()
        .isNotEmpty() &&
        composeRule
          .onAllNodes(hasTestTag("overlay_header_corner_button") and hasText(expectedCornerLabel, substring = true))
          .fetchSemanticsNodes()
          .isNotEmpty()
    }

    composeRule.onNodeWithTag("overlay_tune_size_small").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitUntil(timeoutMillis = 5000) {
      composeRule
        .onAllNodes(hasTestTag("overlay_tune_size_small") and isSelected())
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    runBlocking {
      withTimeout(5000) {
        container.preferencesRepository.preferencesFlow.first { prefs ->
          prefs.overlayCornerAnchor == OverlayCornerAnchor.BOTTOM_LEFT &&
            prefs.overlaySizePreset == OverlaySizePreset.SMALL
        }
      }
    }
    composeRule
      .onNodeWithTag("overlay_header_corner_button")
      .assertTextContains(expectedCornerLabel)

    // Close tuning drawer cleanly
    composeRule.onNodeWithTag("overlay_header_tuning_button").performClick()
    composeRule.waitForIdle()

    // 3. Switch to AI Coach tab -> verify 3-line spotlight, inline picker & quick prompt chips
    composeRule.onNodeWithTag("overlay_tab_COACH").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_coach_card").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_coach_spotlight_card").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_coach_champ_chip").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_coach_inline_picker").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_coach_lane_MID").performClick()
    composeRule.onNodeWithTag("overlay_coach_champ_chip").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_coach_mode_ai").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_coach_quick_input").performScrollTo().assertIsDisplayed()

    // 4. Switch to Counter & Build tab -> apply Heal+Burst preset -> tap build item -> verify inline tooltip
    composeRule.onNodeWithTag("overlay_tab_COUNTER_BUILD").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_counter_card").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_counter_pick_enemy_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_counter_inline_drawer").assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_counter_preset_HEAL_BURST").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("overlay_counter_summary_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("overlay_counter_build_strip").performScrollTo().assertIsDisplayed()

    // Tap first rendered item icon in build strip and verify inline 2-line tooltip appears
    composeRule
      .onAllNodes(
        SemanticsMatcher("tag starts with overlay_build_item_") { node ->
          val tag = node.config.getOrNull(SemanticsProperties.TestTag)
          tag?.startsWith("overlay_build_item_") == true
        }
      )
      .onFirst()
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_counter_item_tooltip").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("overlay_counter_ask_coach_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("overlay_coach_card").assertIsDisplayed()
  }

  @Test
  fun `hideToNotification keeps service running and wakes on notification tap or new result`() {
    val coordinator = com.riftwise.app.overlay.OverlayHubCoordinator()
    coordinator.setServiceRunning(true)
    coordinator.setExpanded(true, OverlayHubTab.SCAN)

    // Hide via X button -> windows hidden, service still running
    coordinator.hideToNotification()
    var state = coordinator.state.value
    org.junit.Assert.assertTrue(state.isServiceRunning)
    org.junit.Assert.assertTrue(state.isHiddenToNotification)
    org.junit.Assert.assertFalse(state.isExpanded)

    // Wake automatically on new coach result
    coordinator.wakeBubbleForNewResult(tab = OverlayHubTab.COACH, expandCard = false)
    state = coordinator.state.value
    org.junit.Assert.assertTrue(state.isServiceRunning)
    org.junit.Assert.assertFalse(state.isHiddenToNotification)
    org.junit.Assert.assertEquals(OverlayHubTab.COACH, state.activeTab)
    org.junit.Assert.assertFalse(state.isExpanded)

    // Hide again and restore via Notification tap
    coordinator.hideToNotification()
    org.junit.Assert.assertTrue(coordinator.state.value.isHiddenToNotification)
    coordinator.restoreBubbleFromNotification(expand = false)
    state = coordinator.state.value
    org.junit.Assert.assertFalse(state.isHiddenToNotification)
    org.junit.Assert.assertFalse(state.isExpanded)

    // Stopping service resets hidden state and wake does not revive a stopped service
    coordinator.hideToNotification()
    coordinator.setServiceRunning(false)
    coordinator.wakeBubbleForNewResult(tab = OverlayHubTab.SCAN, expandCard = true)
    state = coordinator.state.value
    org.junit.Assert.assertFalse(state.isServiceRunning)
    org.junit.Assert.assertFalse(state.isHiddenToNotification)
    org.junit.Assert.assertFalse(state.isExpanded)
  }
}
