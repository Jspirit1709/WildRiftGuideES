package com.riftwise.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.model.Lane
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MatchContextSyncRobolectricTest {

  @Test
  fun matchupContextUpdatesSyncToDraftContext() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)

    val seq =
      container.updateSharedMatchupContext(
        myChampionId = "ahri",
        lane = Lane.MID,
        enemyIds = listOf("yasuo", "zed"),
      )

    assertTrue(seq > 0L)
    val matchup = container.sharedMatchupContext.value
    val draft = container.sharedDraftContext.value

    assertEquals("ahri", matchup.myChampionId)
    assertEquals(Lane.MID, matchup.lane)
    assertEquals(listOf("yasuo", "zed"), matchup.enemyIds)

    assertEquals("ahri", draft.myChampionId)
    assertEquals(Lane.MID, draft.intendedLane)
    assertEquals(listOf("yasuo", "zed"), draft.enemyIds)
    assertTrue("ahri" in draft.allyIds)
  }

  @Test
  fun draftContextUpdatesSyncToMatchupContext() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)

    val seq =
      container.updateSharedDraftContext(
        allyIds = listOf("garen", "lux"),
        enemyIds = listOf("darius"),
        intendedLane = Lane.BARON,
        myChampionId = "garen",
      )

    assertTrue(seq > 0L)
    val matchup = container.sharedMatchupContext.value
    val draft = container.sharedDraftContext.value

    assertEquals("garen", draft.myChampionId)
    assertEquals("garen", matchup.myChampionId)
    assertEquals(Lane.BARON, matchup.lane)
    assertEquals(listOf("darius"), matchup.enemyIds)
  }

  @Test
  fun restoreLastSelectionIfIdleOnlyAppliesBeforeFirstUpdate() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val container = AppContainer(context)

    val restoredSeq = container.restoreLastSelectionIfIdle("jinx", Lane.DRAGON)
    assertEquals(1L, restoredSeq)
    assertEquals("jinx", container.sharedMatchupContext.value.myChampionId)
    assertEquals(Lane.DRAGON, container.sharedMatchupContext.value.lane)
    assertEquals("jinx", container.sharedDraftContext.value.myChampionId)

    // Subsequent restore call must not overwrite active selection
    container.restoreLastSelectionIfIdle("ahri", Lane.MID)
    assertEquals("jinx", container.sharedMatchupContext.value.myChampionId)
    assertEquals(Lane.DRAGON, container.sharedMatchupContext.value.lane)
  }

  @Test
  fun preferencesRepositoryPersistsLastMyChampAndRecentList() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = PreferencesRepository(context)

    val champs = listOf("garen", "ahri", "jinx", "lee_sin", "thresh", "yasuo")
    champs.forEach { id -> prefsRepo.setLastMyChampAndLane(id, Lane.MID) }

    val prefs = prefsRepo.preferencesFlow.first()
    assertEquals("yasuo", prefs.lastMyChampionId)
    assertEquals(Lane.MID.name, prefs.lastSelectedLaneId)
    assertEquals(listOf("yasuo", "thresh", "lee_sin", "jinx", "ahri"), prefs.recentChampionIds)
  }

  @Test
  fun saveRecentSessionSnapshotAndRestoreIfIdle() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = PreferencesRepository(context)
    val container = AppContainer(context)

    prefsRepo.saveRecentSessionSnapshot(
      myChampionId = "ahri",
      lane = Lane.MID,
      enemyChampionId = "zed",
      allyIds = listOf("ahri", "lee_sin"),
      enemyIds = listOf("zed", "lux"),
    )

    val prefs = prefsRepo.preferencesFlow.first()
    assertEquals("ahri", prefs.lastMyChampionId)
    assertEquals("zed", prefs.lastEnemyChampionId)
    assertEquals(listOf("ahri", "lee_sin"), prefs.lastAllyIds)
    assertEquals(listOf("zed", "lux"), prefs.lastEnemyIds)
    assertTrue(prefs.lastSessionSavedAtMs > 0L)

    val seq = container.restoreRecentSessionIfIdle(prefs)
    assertEquals(1L, seq)
    assertEquals("ahri", container.sharedMatchupContext.value.myChampionId)
    assertEquals(Lane.MID, container.sharedMatchupContext.value.lane)
    assertEquals(listOf("zed", "lux"), container.sharedMatchupContext.value.enemyIds)
    assertEquals(listOf("ahri", "lee_sin"), container.sharedDraftContext.value.allyIds)
  }

  @Test
  fun autoEndProcessMinutesPersistsAndClamps() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = PreferencesRepository(context)

    prefsRepo.setAutoEndProcessMinutes(10)
    assertEquals(10, prefsRepo.preferencesFlow.first().autoEndProcessMinutes)

    prefsRepo.setAutoEndProcessMinutes(0)
    assertEquals(0, prefsRepo.preferencesFlow.first().autoEndProcessMinutes)

    prefsRepo.setAutoEndProcessMinutes(30)
    assertEquals(30, prefsRepo.preferencesFlow.first().autoEndProcessMinutes)
  }
}
