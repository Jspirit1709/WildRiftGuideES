package com.riftwise.app

import com.riftwise.app.data.GameDataParser
import com.riftwise.app.data.Item
import com.riftwise.app.data.ItemStat
import com.riftwise.app.domain.ItemValue
import com.riftwise.app.domain.StatCalculator
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ItemValueTest {
  private fun asset(name: String) =
    listOf(File("src/main/assets/data/$name"), File("app/src/main/assets/data/$name")).first { it.exists() }.readText()

  private val data by lazy {
    GameDataParser.withExtras(
      TestData.bundled,
      detailsJson = asset("champion_details.json"),
      goldJson = asset("gold_values.json"),
    )
  }

  private fun item(id: String): Item = data.items.first { it.id == id }

  @Test
  fun `berserkers greaves counts only percent attack speed and skips flat move speed`() {
    val greaves = item("berserkers_greaves")
    val eff = ItemValue.efficiency(greaves, data.goldPerUnit)!!
    val asPrice = data.goldPerUnit.getValue("ATTACK_SPEED")
    assertEquals(30.0 * asPrice, eff.statValue, 0.01)
    assertEquals(1200, eff.cost)
    assertEquals(0.5, eff.coverage, 0.0001)
    assertEquals(83, eff.percent)

    val base = StatCalculator.totals(data, "aatrox", 1, emptyList())!!
    val withGreaves = StatCalculator.totals(data, "aatrox", 1, listOf(greaves))!!
    assertEquals(base.attackSpeed * 1.30, withGreaves.attackSpeed, 0.0001)
    assertEquals(base.moveSpeed + 45.0, withGreaves.moveSpeed, 0.0001)
  }

  @Test
  fun `last whisper 15 percent armor pen never uses flat armor pen price`() {
    val lw = item("last_whisper")
    val flatOnlyPrices = mapOf("ATTACK_DAMAGE" to 40.0, "ARMOR_PEN_FLAT" to 30.0)
    val effFlatOnly = ItemValue.efficiency(lw, flatOnlyPrices)!!
    assertEquals(15.0 * 40.0, effFlatOnly.statValue, 0.01)
    assertEquals(0.5, effFlatOnly.coverage, 0.0001)

    val withPctPrice = flatOnlyPrices + ("ARMOR_PEN_PCT" to 50.0)
    val effWithPct = ItemValue.efficiency(lw, withPctPrice)!!
    assertEquals(15.0 * 40.0 + 15.0 * 50.0, effWithPct.statValue, 0.01)
    assertEquals(1.0, effWithPct.coverage, 0.0001)

    val base = StatCalculator.totals(data, "aatrox", 1, emptyList())!!
    val totals = StatCalculator.totals(data, "aatrox", 1, listOf(lw))!!
    assertEquals(0.0, totals.armorPenFlat, 0.0001)
    assertEquals(15.0, totals.armorPenPercent, 0.0001)
    assertEquals(base.effectiveHpPhysical, totals.effectiveHpPhysical, 0.0001)
    assertEquals(base.effectiveHpMagic, totals.effectiveHpMagic, 0.0001)
  }

  @Test
  fun `boots of dynamism 10 flat armor pen never uses percent armor pen price`() {
    val dynamism = item("boots_of_dynamism")
    val pctOnlyPrices = mapOf("ATTACK_DAMAGE" to 40.0, "ARMOR_PEN_PCT" to 50.0)
    val effPctOnly = ItemValue.efficiency(dynamism, pctOnlyPrices)!!
    assertEquals(15.0 * 40.0, effPctOnly.statValue, 0.01)
    assertEquals(1.0 / 3.0, effPctOnly.coverage, 0.0001)

    val withFlatPrice = pctOnlyPrices + ("ARMOR_PEN_FLAT" to 30.0)
    val effWithFlat = ItemValue.efficiency(dynamism, withFlatPrice)!!
    assertEquals(15.0 * 40.0 + 10.0 * 30.0, effWithFlat.statValue, 0.01)
    assertEquals(2.0 / 3.0, effWithFlat.coverage, 0.0001)

    val totals = StatCalculator.totals(data, "aatrox", 1, listOf(dynamism))!!
    assertEquals(10.0, totals.armorPenFlat, 0.0001)
    assertEquals(0.0, totals.armorPenPercent, 0.0001)
  }

  @Test
  fun `mixed build keeps flat and percent stats separate and ignores wrong units`() {
    val greaves = item("berserkers_greaves")
    val lw = item("last_whisper")
    val dynamism = item("boots_of_dynamism")
    val syntheticMixed =
      Item(
        id = "synthetic_mixed",
        nameEn = "Synthetic",
        nameTh = "Synthetic",
        category = "OFFENSIVE",
        affinity = "HYBRID",
        counterTags = emptyList(),
        cost = 2000,
        stats =
          listOf(
            ItemStat("MAGIC_PEN", 12.0, percent = false),
            ItemStat("MAGIC_PEN", 35.0, percent = true),
            ItemStat("MOVE_SPEED", 8.0, percent = true),
            ItemStat("ABILITY_HASTE", 20.0, percent = false),
            ItemStat("ABILITY_HASTE", 99.0, percent = true), // wrong unit for haste -> ignored
            ItemStat("CRIT_CHANCE", 120.0, percent = true), // capped at 100
            ItemStat("CRIT_CHANCE", 25.0, percent = false), // wrong unit for crit -> ignored
            ItemStat("ATTACK_SPEED", 50.0, percent = false), // wrong unit for AS -> ignored
          ),
      )

    val base = StatCalculator.totals(data, "aatrox", 10, emptyList())!!
    val totals = StatCalculator.totals(data, "aatrox", 10, listOf(greaves, lw, dynamism, syntheticMixed))!!

    assertEquals(10.0, totals.armorPenFlat, 0.0001)
    assertEquals(15.0, totals.armorPenPercent, 0.0001)
    assertEquals(12.0, totals.magicPenFlat, 0.0001)
    assertEquals(35.0, totals.magicPenPercent, 0.0001)
    assertEquals(20.0, totals.abilityHaste, 0.0001)
    assertEquals(100.0, totals.crit, 0.0001)
    assertEquals(base.attackSpeed * 1.30, totals.attackSpeed, 0.0001)
    assertEquals((base.moveSpeed + 90.0) * 1.08, totals.moveSpeed, 0.0001)
    assertEquals(base.effectiveHpPhysical, totals.effectiveHpPhysical, 0.0001)
    assertEquals(base.effectiveHpMagic, totals.effectiveHpMagic, 0.0001)

    // Price table with flat MS and percent AS must never match percent MS or flat AS.
    val prices =
      mapOf(
        "ATTACK_SPEED" to 30.0, // unsuffixed ATTACK_SPEED = percent
        "MOVE_SPEED_FLAT" to 12.0,
        "ABILITY_HASTE_FLAT" to 50.0,
        "ABILITY_HASTE" to 999.0, // overridden by ABILITY_HASTE_FLAT
      )
    val normalized = ItemValue.normalizeGoldPerUnit(prices)
    assertEquals(30.0, normalized.getValue("ATTACK_SPEED_PCT"), 0.0001)
    assertEquals(50.0, normalized.getValue("ABILITY_HASTE_FLAT"), 0.0001)

    val eff = ItemValue.efficiency(syntheticMixed, prices)!!
    assertEquals(20.0 * 50.0, eff.statValue, 0.01)
    assertEquals(1.0 / 8.0, eff.coverage, 0.0001)

    val wrongUnitOnly =
      Item(
        id = "wrong_unit",
        nameEn = "Wrong",
        nameTh = "Wrong",
        category = "OFFENSIVE",
        affinity = "AD",
        counterTags = emptyList(),
        cost = 1000,
        stats = listOf(ItemStat("ATTACK_SPEED", 20.0, percent = false), ItemStat("MOVE_SPEED", 5.0, percent = true)),
      )
    assertNull(ItemValue.efficiency(wrongUnitOnly, prices))
  }
}
