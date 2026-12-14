package com.riftwise.app

import com.riftwise.app.data.Lane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameDataParserTest {
  private val data = TestData.bundled

  @Test
  fun `bundled pack loads every champion with five abilities`() {
    assertEquals(144, data.champions.size)
    assertTrue(data.champions.all { it.abilities.size == 5 })
    assertTrue(data.champions.all { it.lanes.isNotEmpty() && it.roles.isNotEmpty() })
  }

  @Test
  fun `champion ids are unique and counter links resolve`() {
    assertEquals(data.champions.size, data.champions.map { it.id }.toSet().size)
    val ids = data.champions.map { it.id }.toSet()
    val dangling = data.champions.flatMap { it.counterIds + it.favorableAgainstIds }.filterNot { it in ids }
    assertTrue("Unknown ids: $dangling", dangling.isEmpty())
  }

  @Test
  fun `profile ratings stay on the 1 to 10 scale`() {
    data.champions.forEach { c ->
      val p = c.profile
      listOf(p.early, p.mid, p.late, p.burst, p.dps, p.tankiness, p.cc, p.mobility, p.sustain).forEach {
        assertTrue("${c.id} rating $it", it in 1..10)
      }
    }
  }

  @Test
  fun `current patch is the official 7_3g notes`() {
    val patch = data.currentPatch!!
    assertEquals("7.3g", patch.version)
    assertEquals("2026-11-25", patch.releaseDate)
    assertEquals(10, patch.changes.size)
    assertTrue(patch.sourceUrl.startsWith("https://wildrift.leagueoflegends.com/"))
  }

  @Test
  fun `items and bilingual text load`() {
    assertTrue(data.items.size >= 150)
    assertEquals(data.items.size, data.items.map { it.id }.toSet().size)
    val ie = data.items.first { it.id == "infinity_edge" }
    assertEquals(3500, ie.cost)
    assertEquals("OFFICIAL", ie.confidence)
    assertTrue(ie.buildsFrom.isNotEmpty() && ie.stats.isNotEmpty())
    assertTrue(data.items.first { it.id == "long_sword" }.isComponent)
    // every buildsFrom id must exist
    val ids = data.items.map { it.id }.toSet()
    assertTrue(data.items.flatMap { it.buildsFrom }.all { it in ids })
    val darius = data.champion("darius")!!
    assertTrue(darius.earlyPlan.th.isNotBlank() && darius.earlyPlan.en.isNotBlank())
    assertTrue(data.currentPatch!!.changes.all { it.detail.en.isNotBlank() })
  }

  @Test
  fun `matchup lookup works from both sides`() {
    val direct = data.matchup("darius", "garen")!!
    val flipped = data.matchup("garen", "darius")!!
    assertEquals(-direct.advantageScore, flipped.advantageScore)
    assertTrue(data.champions.any { Lane.DRAGON in it.lanes })
  }
}
