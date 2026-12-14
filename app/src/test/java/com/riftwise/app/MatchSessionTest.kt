package com.riftwise.app

import com.riftwise.app.data.Lane
import com.riftwise.app.data.MatchSessionCodec
import com.riftwise.app.domain.MatchSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchSessionTest {

  @Test
  fun slotAssignmentEnforcesUniquenessAndTracksStartedAt() {
    val s1 = MatchSession().withSlot(ally = true, index = 0, championId = "ahri", nowMs = 1000L)
    assertEquals("ahri", s1.allies[0])
    assertEquals(1000L, s1.startedAt)
    assertTrue(s1.hasDraft)

    // Moving the same champion to enemy slot clears it from allies.
    val s2 = s1.withSlot(ally = false, index = 2, championId = "ahri", nowMs = 2000L)
    assertNull(s2.allies[0])
    assertEquals("ahri", s2.enemies[2])
    assertEquals(1000L, s2.startedAt)

    // Clearing the last champion resets startedAt.
    val s3 = s2.withSlot(ally = false, index = 2, championId = null, nowMs = 3000L)
    assertFalse(s3.hasDraft)
    assertEquals(0L, s3.startedAt)
  }

  @Test
  fun myChampionIdReflectsMySlot() {
    val s =
      MatchSession()
        .withSlot(ally = true, index = 1, championId = "jinx", nowMs = 500L)
        .withMySlot(1)
        .withLane(Lane.DRAGON)
    assertEquals("jinx", s.myChampionId)
    assertEquals(Lane.DRAGON, s.myLane)
    assertEquals(MatchSession(), s.cleared())
  }

  @Test
  fun codecRoundTripAndMalformedFallback() {
    val original =
      MatchSession(
        mySlot = 2,
        myLane = Lane.MID,
        allies = listOf("darius", null, "ahri", "jinx", "lux"),
        enemies = listOf("garen", "lee_sin", null, null, "thresh"),
        bans = listOf("zed", "yone"),
        startedAt = 123456789L,
      )
    val encoded = MatchSessionCodec.encode(original)
    val decoded = MatchSessionCodec.decode(encoded)
    assertEquals(original, decoded)
    assertEquals(MatchSession(), MatchSessionCodec.decode(null))
    assertEquals(MatchSession(), MatchSessionCodec.decode("{bad json"))
  }
}
