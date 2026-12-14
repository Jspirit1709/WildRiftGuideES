package com.riftwise.app

import com.riftwise.app.data.Lane
import com.riftwise.app.domain.InGameAdvisor
import com.riftwise.app.domain.MatchSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InGameAdvisorTest {

  @Test
  fun `empty session produces no in-game cards`() {
    val data = TestData.bundled
    val advice = InGameAdvisor.build(data, MatchSession())
    assertNull(advice.enemyCard)
    assertNull(advice.myBuildCard)
    assertNull(advice.gamePlanCard)
  }

  @Test
  fun `full draft builds enemy threats, my build with adjustments, and game plan`() {
    val data = TestData.bundled
    val session =
      MatchSession()
        .withSlot(ally = true, index = 0, championId = "darius", nowMs = 100L)
        .withSlot(ally = true, index = 1, championId = "lee_sin", nowMs = 100L)
        .withSlot(ally = true, index = 2, championId = "ahri", nowMs = 100L)
        .withSlot(ally = true, index = 3, championId = "jinx", nowMs = 100L)
        .withSlot(ally = true, index = 4, championId = "thresh", nowMs = 100L)
        .withSlot(ally = false, index = 0, championId = "dr_mundo", nowMs = 100L)
        .withSlot(ally = false, index = 1, championId = "vi", nowMs = 100L)
        .withSlot(ally = false, index = 2, championId = "zed", nowMs = 100L)
        .withSlot(ally = false, index = 3, championId = "miss_fortune", nowMs = 100L)
        .withSlot(ally = false, index = 4, championId = "soraka", nowMs = 100L)
        .withMySlot(2)
        .withLane(Lane.MID)

    val advice = InGameAdvisor.build(data, session)

    val enemyCard = advice.enemyCard
    assertNotNull(enemyCard)
    assertEquals(5, enemyCard!!.enemies.size)
    assertTrue(enemyCard.itemAnswers.isNotEmpty())

    val myBuild = advice.myBuildCard
    assertNotNull(myBuild)
    assertEquals("ahri", myBuild!!.champion.id)
    val coreIds = myBuild.coreOrder.map { it.id }.toSet()
    assertTrue(myBuild.adjustments.all { adj -> adj.items.none { it.id in coreIds } })

    val gamePlan = advice.gamePlanCard
    assertNotNull(gamePlan)
    assertTrue(gamePlan!!.allyPeak.en != "-")
    assertTrue(gamePlan.enemyPeak.en != "-")
  }
}
