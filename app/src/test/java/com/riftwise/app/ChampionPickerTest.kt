package com.riftwise.app

import com.riftwise.app.data.Lane
import com.riftwise.app.data.MatchEntry
import com.riftwise.app.data.MatchResult
import com.riftwise.app.data.MetaInfo
import com.riftwise.app.data.MetaTier
import com.riftwise.app.domain.ChampionPickerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChampionPickerTest {

  @Test
  fun `search matches english prefix thai prefix and aliases`() {
    val pool = TestData.bundled.champions
    val ahriMatches = ChampionPickerLogic.searchMatches(pool, "ah")
    assertTrue(ahriMatches.any { it.id == "ahri" })

    val mfAlias = ChampionPickerLogic.searchMatches(pool, "mf")
    assertEquals("miss_fortune", mfAlias.first().id)

    val leeAlias = ChampionPickerLogic.searchMatches(pool, "ลี")
    assertEquals("lee_sin", leeAlias.first().id)
  }

  @Test
  fun `recent and my pool rank champions correctly`() {
    val data = TestData.bundled
    val recent = ChampionPickerLogic.recentChampions(data, listOf("ahri", "lux", "ahri"))
    assertEquals(listOf("ahri", "lux"), recent.map { it.id })

    val journal =
      listOf(
        MatchEntry(1, 100L, "lux", Lane.MID, MatchResult.WIN, 4, 1, 8, emptySet(), ""),
        MatchEntry(2, 200L, "ahri", Lane.MID, MatchResult.WIN, 7, 2, 5, emptySet(), ""),
        MatchEntry(3, 300L, "ahri", Lane.MID, MatchResult.LOSS, 3, 4, 6, emptySet(), ""),
      )
    val myPool = ChampionPickerLogic.myPoolChampions(data, journal)
    assertEquals(listOf("ahri", "lux"), myPool.map { it.id })
  }

  @Test
  fun `meta champions rank by tier then win rate`() {
    val data = TestData.bundled
    val meta =
      MetaInfo(
        server = "test",
        collectedOn = "",
        movementSince = "",
        nPlayers = 0,
        tiers =
          listOf(
            MetaTier("ahri", "mid", "S", null, 51.0, null, 0, 0, null),
            MetaTier("lux", "mid", "S", null, 55.0, null, 0, 0, null),
            MetaTier("zed", "mid", "A", null, 70.0, null, 0, 0, null),
          ),
      )

    val ranked = ChampionPickerLogic.metaChampions(data.copy(meta = meta), limit = 3)

    assertEquals(listOf("lux", "ahri", "zed"), ranked.map { it.id })
  }

  @Test
  fun `multi-lane filter and groupByLane categorize champions properly`() {
    val pool = TestData.bundled.champions
    val filtered = ChampionPickerLogic.searchMatches(pool, "", lanes = setOf(Lane.JUNGLE, Lane.SUPPORT), limit = 200)
    assertTrue(filtered.isNotEmpty())
    assertTrue(filtered.all { c -> Lane.JUNGLE in c.lanes || Lane.SUPPORT in c.lanes })

    val grouped = ChampionPickerLogic.groupByLane(filtered, selectedLanes = setOf(Lane.JUNGLE, Lane.SUPPORT))
    assertEquals(listOf(Lane.JUNGLE, Lane.SUPPORT), grouped.map { it.first })
    assertTrue(grouped.all { (lane, list) -> list.all { lane in it.lanes } })
  }

  @Test
  fun `nextSlotAfter advances to next empty ally or enemy slot`() {
    val session =
      com.riftwise.app.domain.MatchSession(
        allies = listOf("ahri", null, "lee_sin", null, null),
        enemies = listOf(null, "lux", null, null, null),
      )
    assertEquals(true to 1, ChampionPickerLogic.nextSlotAfter(true, 0, session))
    assertEquals(true to 3, ChampionPickerLogic.nextSlotAfter(true, 1, session))
    assertEquals(false to 0, ChampionPickerLogic.nextSlotAfter(true, 4, session))
    assertEquals(false to 2, ChampionPickerLogic.nextSlotAfter(false, 0, session))
  }
}
