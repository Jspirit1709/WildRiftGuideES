package com.riftwise.app

import com.riftwise.app.data.JournalCodec
import com.riftwise.app.data.Lane
import com.riftwise.app.data.MatchEntry
import com.riftwise.app.data.MatchResult
import com.riftwise.app.domain.MatchSession
import com.riftwise.app.domain.MatchSessionJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchSessionJournalTest {

  @Test
  fun `prefillFrom returns empty when session has no draft`() {
    val data = TestData.bundled
    val prefill = MatchSessionJournal.prefillFrom(MatchSession(), data::champion)
    assertNull(prefill.championId)
    assertNull(prefill.lane)
    assertEquals(emptyList<String>(), prefill.allies)
    assertEquals(emptyList<String>(), prefill.enemies)
  }

  @Test
  fun `prefillFrom extracts my champion lane allies and enemies`() {
    val data = TestData.bundled
    val session =
      MatchSession()
        .withSlot(ally = true, index = 0, championId = "darius", nowMs = 100L)
        .withSlot(ally = true, index = 2, championId = "ahri", nowMs = 100L)
        .withSlot(ally = false, index = 0, championId = "garen", nowMs = 100L)
        .withSlot(ally = false, index = 2, championId = "zed", nowMs = 100L)
        .withMySlot(2)
        .withLane(Lane.MID)

    val prefill = MatchSessionJournal.prefillFrom(session, data::champion)
    assertEquals("ahri", prefill.championId)
    assertEquals(Lane.MID, prefill.lane)
    assertEquals(listOf("darius", "ahri"), prefill.allies)
    assertEquals(listOf("garen", "zed"), prefill.enemies)
  }

  @Test
  fun `prefillFrom falls back to first ally and champion lane when mySlot is unset`() {
    val data = TestData.bundled
    val session =
      MatchSession()
        .withSlot(ally = true, index = 1, championId = "ahri", nowMs = 100L)
        .withSlot(ally = false, index = 0, championId = "zed", nowMs = 100L)

    val prefill = MatchSessionJournal.prefillFrom(session, data::champion)
    assertEquals("ahri", prefill.championId)
    assertEquals(data.champion("ahri")?.lanes?.firstOrNull(), prefill.lane)
    assertEquals(listOf("ahri"), prefill.allies)
    assertEquals(listOf("zed"), prefill.enemies)
  }

  @Test
  fun `buildEntry creates MatchEntry and returns null without ally champion`() {
    val data = TestData.bundled
    val enemyOnly = MatchSession().withSlot(ally = false, index = 0, championId = "zed", nowMs = 100L)
    assertNull(MatchSessionJournal.buildEntry(enemyOnly, MatchResult.WIN, data::champion, nowMs = 500L))

    val full =
      MatchSession()
        .withSlot(ally = true, index = 0, championId = "ahri", nowMs = 100L)
        .withSlot(ally = false, index = 0, championId = "zed", nowMs = 100L)
        .withMySlot(0)
        .withLane(Lane.MID)
    val entry = MatchSessionJournal.buildEntry(full, MatchResult.LOSS, data::champion, note = " tough lane ", nowMs = 500L)
    assertEquals(
      MatchEntry(
        id = 500L,
        timestamp = 500L,
        championId = "ahri",
        lane = Lane.MID,
        result = MatchResult.LOSS,
        kills = 0,
        deaths = 0,
        assists = 0,
        mistakes = emptySet(),
        note = "tough lane",
        allies = listOf("ahri"),
        enemies = listOf("zed"),
      ),
      entry,
    )
  }

  @Test
  fun `JournalCodec round trips allies and enemies`() {
    val entry =
      MatchEntry(
        id = 42L,
        timestamp = 42L,
        championId = "ahri",
        lane = Lane.MID,
        result = MatchResult.WIN,
        kills = 6,
        deaths = 1,
        assists = 8,
        mistakes = emptySet(),
        note = "",
        allies = listOf("darius", "ahri", "jinx"),
        enemies = listOf("garen", "zed"),
      )
    assertEquals(listOf(entry), JournalCodec.decode(JournalCodec.encode(listOf(entry))))
  }
}
