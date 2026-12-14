package com.riftwise.app

import com.riftwise.app.scan.ChampionMatcher
import com.riftwise.app.scan.ScanLayout
import com.riftwise.app.scan.ScanLayoutConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChampionMatcherTest {

  private fun solidPattern(argb: Int, size: Int = ChampionMatcher.PORTRAIT_SIZE): IntArray =
    IntArray(size * size) { argb }

  private fun splitPattern(topArgb: Int, bottomArgb: Int, size: Int = ChampionMatcher.PORTRAIT_SIZE): IntArray =
    IntArray(size * size) { i -> if (i < (size * size) / 2) topArgb else bottomArgb }

  @Test
  fun `matchSlot returns top 3 ranked by confidence`() {
    val templates =
      listOf(
        ChampionMatcher.prepare("ahri", splitPattern(0xFFFF3366.toInt(), 0xFF221144.toInt())),
        ChampionMatcher.prepare("jinx", splitPattern(0xFF3399FF.toInt(), 0xFF112233.toInt())),
        ChampionMatcher.prepare("lux", solidPattern(0xFFFFFF66.toInt())),
        ChampionMatcher.prepare("zed", solidPattern(0xFF111111.toInt())),
      )

    // Exact match to ahri
    val ahriTop3 = ChampionMatcher.matchSlot(splitPattern(0xFFFF3366.toInt(), 0xFF221144.toInt()), templates, topK = 3)
    assertEquals(3, ahriTop3.size)
    assertEquals("ahri", ahriTop3[0].championId)
    assertTrue(ahriTop3[0].confidence > 0.99f)

    // Slightly shifted blue-ish pattern should rank jinx #1
    val nearJinx = ChampionMatcher.matchSlot(splitPattern(0xFF3090F0.toInt(), 0xFF152535.toInt()), templates, topK = 3)
    assertEquals("jinx", nearJinx[0].championId)
    assertTrue(nearJinx[0].confidence > nearJinx[1].confidence)
  }

  @Test
  fun `cropAndDownscale and matchAllSlots recognize planted regions`() {
    val w = 200
    val h = 100
    val frame = IntArray(w * h) { 0xFF000000.toInt() }

    val ally0Color = 0xFFE04040.toInt()
    val enemy0Color = 0xFF40E040.toInt()
    val otherColor = 0xFF4040E0.toInt()

    val regions = ScanLayoutConfig.regionsFor(ScanLayout.CHAMPION_SELECT)
    regions.forEach { slot ->
      val color =
        when {
          slot.ally && slot.index == 0 -> ally0Color
          !slot.ally && slot.index == 0 -> enemy0Color
          else -> otherColor
        }
      val r = slot.rect
      val left = (r.left * w).toInt()
      val top = (r.top * h).toInt()
      val right = (r.right * w).toInt()
      val bottom = (r.bottom * h).toInt()
      for (y in top until bottom) {
        for (x in left until right) {
          frame[y * w + x] = color
        }
      }
    }

    val templates =
      listOf(
        ChampionMatcher.prepare("darius", solidPattern(ally0Color)),
        ChampionMatcher.prepare("garen", solidPattern(enemy0Color)),
        ChampionMatcher.prepare("lux", solidPattern(otherColor)),
      )

    val crops = regions.map { it to ChampionMatcher.cropAndDownscale(frame, w, h, it.rect) }
    val results = ChampionMatcher.matchAllSlots(crops, templates, topK = 3)

    assertEquals(10, results.size)
    val ally0 = results.first { it.ally && it.index == 0 }
    val enemy0 = results.first { !it.ally && it.index == 0 }
    assertEquals("darius", ally0.top?.championId)
    assertEquals("garen", enemy0.top?.championId)
  }

  @Test
  fun `spatial 2x2 quadrants distinguish swapped top and bottom colors`() {
    val redTopBlueBot = splitPattern(0xFFE03030.toInt(), 0xFF3050E0.toInt())
    val blueTopRedBot = splitPattern(0xFF3050E0.toInt(), 0xFFE03030.toInt())
    val templates =
      listOf(
        ChampionMatcher.prepare("ahri", redTopBlueBot),
        ChampionMatcher.prepare("lux", blueTopRedBot),
      )

    val result = ChampionMatcher.matchSlot(redTopBlueBot, templates, topK = 2)
    assertEquals("ahri", result[0].championId)
    assertTrue(result[0].confidence > result[1].confidence + 0.2f)
  }

  @Test
  fun `center mask ignores outer border ring and user trained template wins`() {
    val size = ChampionMatcher.PORTRAIT_SIZE
    val centerColor = 0xFF30B060.toInt()
    val borderRing = 0xFFFFD000.toInt()
    val withRing =
      IntArray(size * size) { idx ->
        val y = idx / size
        val x = idx % size
        if (x < 3 || x >= size - 3 || y < 3 || y >= size - 3) borderRing else centerColor
      }
    val templates =
      listOf(
        ChampionMatcher.prepare("thresh", solidPattern(centerColor)),
        ChampionMatcher.prepare("leona", solidPattern(borderRing)),
      )

    val matched = ChampionMatcher.matchSlot(withRing, templates, topK = 2)
    assertEquals("thresh", matched[0].championId)

    // User-trained template from device screen gets priority boost over generic template
    val trainedTpl = ChampionMatcher.prepare("nami", withRing, isUserTrained = true)
    val withTrained = ChampionMatcher.matchSlot(withRing, templates + trainedTpl, topK = 2)
    assertEquals("nami", withTrained[0].championId)
  }

  @Test
  fun `scan calibration shifts normalized regions within bounds`() {
    val cal = com.riftwise.app.scan.ScanCalibration(champSelectDx = 0.02f, champSelectDy = -0.01f)
    val base = ScanLayoutConfig.regionsFor(ScanLayout.CHAMPION_SELECT)
    val shifted = ScanLayoutConfig.regionsFor(ScanLayout.CHAMPION_SELECT, cal)
    assertEquals(base[0].rect.left + 0.02f, shifted[0].rect.left, 0.0001f)
    assertEquals(base[0].rect.top - 0.01f, shifted[0].rect.top, 0.0001f)
  }
}
