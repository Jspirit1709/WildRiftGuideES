package com.riftwise.app

import com.riftwise.app.TestData.champ
import com.riftwise.app.data.DamageType
import com.riftwise.app.data.Lane
import com.riftwise.app.domain.DraftAnalyzer
import com.riftwise.app.domain.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftAnalyzerTest {

  @Test
  fun `all physical team without frontline gets warnings`() {
    val allies = listOf(champ("a"), champ("b"), champ("c"))
    val report = DraftAnalyzer.analyze(allies, emptyList(), allies)
    val text = report.insights.filter { it.severity == Severity.WARN }.joinToString { it.text.th }
    assertTrue(text.contains("กายภาพ"))
    assertTrue(text.contains("แนวหน้า"))
  }

  @Test
  fun `suggestion fills the missing magic damage and frontline`() {
    val allies = listOf(champ("a", lanes = listOf(Lane.BARON)), champ("b", lanes = listOf(Lane.JUNGLE)), champ("c", lanes = listOf(Lane.DRAGON)))
    val apTank = champ("tankmage", DamageType.AP, lanes = listOf(Lane.MID), tank = 8)
    val adSquishy = champ("squishy", DamageType.AD, lanes = listOf(Lane.MID))
    val report = DraftAnalyzer.analyze(allies, emptyList(), allies + apTank + adSquishy, targetLane = Lane.MID)
    assertEquals("tankmage", report.suggestions.first().champion.id)
    assertTrue(report.suggestions.first().score >= 6)
  }

  @Test
  fun `counter data pushes picks up and down`() {
    val enemy = champ("enemy", lanes = listOf(Lane.BARON))
    val counter = champ("counter", lanes = listOf(Lane.BARON))
    val enemyWithCounter = enemy.copy(counterIds = listOf("counter"))
    val victim = champ("victim", lanes = listOf(Lane.BARON), counters = listOf("enemy"))
    val report = DraftAnalyzer.analyze(emptyList(), listOf(enemyWithCounter), listOf(counter, victim, enemyWithCounter))
    assertEquals("counter", report.suggestions.first().champion.id)
    assertTrue(report.suggestions.last().score < 0)
    assertFalse(report.suggestions.any { it.champion.id == "enemy" })
  }

  @Test
  fun `open lanes skip lanes allies already cover`() {
    val allies = listOf(champ("a", lanes = listOf(Lane.BARON, Lane.MID)), champ("b", lanes = listOf(Lane.MID)))
    assertEquals(listOf(Lane.JUNGLE, Lane.DRAGON, Lane.SUPPORT), DraftAnalyzer.openLanes(allies))
  }

  @Test
  fun `enemy healing stack is flagged`() {
    val enemies = listOf(champ("x", tags = listOf("HEAVY_HEALING")), champ("y", tags = listOf("HEAVY_HEALING")))
    val report = DraftAnalyzer.analyze(emptyList(), enemies, enemies)
    assertTrue(report.insights.any { it.text.th.contains("ฮีล") })
  }

  @Test
  fun `real data draft produces five suggestions`() {
    val d = TestData.bundled
    val allies = listOf("darius", "lee_sin").mapNotNull(d::champion)
    val enemies = listOf("garen", "ahri", "jinx").mapNotNull(d::champion)
    val report = DraftAnalyzer.analyze(allies, enemies, d.champions)
    assertEquals(5, report.suggestions.size)
    assertTrue(report.suggestions.none { it.champion.id in setOf("darius", "lee_sin", "garen", "ahri", "jinx") })
  }
}

class ItemAnswerTest {
  @Test
  fun `healing enemies get anti heal items from real data`() {
    val d = TestData.bundled
    val enemies = d.champions.filter { "HEAVY_HEALING" in it.threatTags }.take(2)
    val answers = DraftAnalyzer.itemAnswers(enemies, d.items)
    val heal = answers.first { it.threat.en == "Heavy healing" }
    assertEquals(2, heal.enemyCount)
    assertTrue(heal.items.all { "ANTI_HEAL" in it.counterTags && !it.isComponent })
    assertTrue(heal.items.isNotEmpty())
  }

  @Test
  fun `no enemies means no item answers`() {
    assertTrue(DraftAnalyzer.itemAnswers(emptyList(), TestData.bundled.items).isEmpty())
  }
}
