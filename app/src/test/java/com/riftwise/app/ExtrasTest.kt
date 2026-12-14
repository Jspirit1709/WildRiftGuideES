package com.riftwise.app

import com.riftwise.app.data.GameDataParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtrasTest {
  private fun asset(name: String) =
    listOf(File("src/main/assets/data/$name"), File("app/src/main/assets/data/$name")).first { it.exists() }.readText()

  private fun icons(kind: String) =
    listOf(File("src/main/assets/icons/$kind"), File("app/src/main/assets/icons/$kind")).first { it.exists() }

  private val data by lazy {
    GameDataParser.withExtras(
      TestData.bundled,
      asset("champion_details.json"),
      asset("counters.json"),
      asset("spells.json"),
      asset("runes.json"),
      asset("meta.json"),
      asset("builds.json"),
      asset("movers.json"),
      asset("draft.json"),
      asset("guides.json"),
      asset("gold_values.json"),
    )
  }

  @Test
  fun `tier list builds and movers load and reference real data`() {
    val meta = data.meta!!
    assertTrue(meta.tiers.size >= 140)
    assertTrue(meta.tiers.all { it.tier in setOf("S+", "S", "A", "B", "C", "D") })
    assertTrue(meta.tiers.all { data.champion(it.id) != null && it.wr in 20.0..95.0 })
    val itemIds = data.items.map { it.id }.toSet()
    assertTrue(data.builds.size >= 140)
    data.builds.values.forEach { b -> (b.order + b.items.map { it.id }).forEach { assertTrue(it, it in itemIds) } }
    assertTrue(data.builds.getValue("aatrox").keystones.first().id != null)
    assertTrue(data.movers!!.champions.size >= 100)
  }

  @Test
  fun `details counters spells and runes load`() {
    assertTrue(data.details.size >= 140)
    assertTrue(data.counters.size >= 130)
    assertEquals(10, data.spells.size)
    assertTrue(data.runes.size >= 50)
    val aatrox = data.details.getValue("aatrox")
    assertEquals(5, aatrox.abilities.size)
    assertTrue(aatrox.baseStats.any { it.key == "hp" && it.base > 0 })
  }

  @Test
  fun `counters only reference known champions and feed draft lists`() {
    val ids = data.champions.map { it.id }.toSet()
    data.counters.forEach { (id, set) ->
      assertTrue(id in ids)
      (set.strong + set.weak).forEach { assertTrue("$id -> ${it.id}", it.id in ids) }
    }
    val (id, set) = data.counters.entries.first { it.value.weak.isNotEmpty() }
    assertEquals(set.weak.map { it.id }, data.champion(id)!!.counterIds)
  }

  @Test
  fun `every referenced icon file exists`() {
    data.champions.filter { it.id in data.details }.forEach { assertTrue(it.id, File(icons("champions"), "${it.id}.webp").exists()) }
    data.details.values.flatMap { it.abilities }.mapNotNull { it.icon }.forEach { assertTrue(it, File(icons("abilities"), "$it.webp").exists()) }
    data.spells.mapNotNull { it.icon }.forEach { assertTrue(it, File(icons("spells"), "$it.webp").exists()) }
    data.runes.mapNotNull { it.icon }.forEach { assertTrue(it, File(icons("runes"), "$it.webp").exists()) }
    TestData.bundled.items.mapNotNull { it.icon }.forEach { assertTrue(it, File(icons("items"), "$it.webp").exists()) }
  }

  @Test
  fun `draft advisor suggests bans styles and synergy`() {
    val d = data.draft!!
    assertTrue(d.stats.size >= 130 && d.synergy.size >= 500 && d.kits.size >= 140)
    val allies = listOf("malphite", "amumu", "orianna", "miss_fortune", "leona").mapNotNull { data.champion(it) }
    val enemies = listOf("jinx", "lulu").mapNotNull { data.champion(it) }
    val adv = com.riftwise.app.domain.DraftAdvisor.advise(data, allies, enemies, null)
    assertEquals(5, adv.bans.size)
    val taken = (allies + enemies).map { it.id }.toSet()
    assertTrue(adv.bans.none { it.champion.id in taken })
    assertTrue(adv.allyStyle != null)
    val report = com.riftwise.app.domain.DraftAnalyzer.analyze(allies.take(2), enemies, data.champions, items = data.items, data = data)
    assertTrue(report.advice != null && report.suggestions.isNotEmpty())
    val empty = com.riftwise.app.domain.DraftAdvisor.advise(data, emptyList(), emptyList(), null)
    assertEquals(5, empty.bans.size)
  }

  @Test
  fun `learn data, gold efficiency and stat calculator`() {
    assertTrue(data.guides.size >= 5)
    assertTrue(data.guides.all { it.title.th.isNotBlank() && it.title.en.isNotBlank() && it.sections.isNotEmpty() })
    assertEquals(500.0 / 12.0, data.goldPerUnit.getValue("ATTACK_DAMAGE"), 0.01)
    val tome = data.items.first { it.id == "amplifying_tome" }
    assertEquals(100, com.riftwise.app.domain.ItemValue.efficiency(tome, data.goldPerUnit)!!.percent)
    val lvl15 = com.riftwise.app.domain.StatCalculator.totals(data, "aatrox", 15, emptyList())!!
    val hp15 = data.details.getValue("aatrox").baseStats.first { it.key == "hp" }.lvl15
    assertEquals(hp15, lvl15.hp, 1.0)
    val ruby = data.items.first { it.stats.any { s -> s.stat == "HEALTH" } && !it.isComponent }
    val withItem = com.riftwise.app.domain.StatCalculator.totals(data, "aatrox", 15, listOf(ruby))!!
    assertTrue(withItem.hp > lvl15.hp)
    assertTrue(withItem.effectiveHpPhysical > withItem.hp)
  }
}
