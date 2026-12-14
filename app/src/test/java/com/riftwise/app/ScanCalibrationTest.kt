package com.riftwise.app

import com.riftwise.app.scan.NormRect
import com.riftwise.app.scan.ScanCalibration
import com.riftwise.app.scan.ScanLayout
import com.riftwise.app.scan.ScanLayoutConfig
import com.riftwise.app.scan.ScanOffset
import com.riftwise.app.scan.ScanScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanCalibrationTest {

  @Test
  fun `applyCalibration identity returns exact original region`() {
    val region = NormRect(0.03f, 0.14f, 0.10f, 0.25f)
    val out = ScanLayoutConfig.applyCalibration(region, ScanOffset(0f, 0f), ScanScale(1f, 1f))
    assertEquals(region.left, out.left, 0.0001f)
    assertEquals(region.top, out.top, 0.0001f)
    assertEquals(region.right, out.right, 0.0001f)
    assertEquals(region.bottom, out.bottom, 0.0001f)
  }

  @Test
  fun `applyCalibration scales around center and applies offset`() {
    val region = NormRect(0.10f, 0.20f, 0.20f, 0.30f)
    val out = ScanLayoutConfig.applyCalibration(region, ScanOffset(0.05f, -0.05f), ScanScale(1.2f, 0.8f))
    // left = 0.5 + (0.10 - 0.5) * 1.2 + 0.05 = 0.07
    // right = 0.5 + (0.20 - 0.5) * 1.2 + 0.05 = 0.19
    // top = 0.5 + (0.20 - 0.5) * 0.8 - 0.05 = 0.21
    // bottom = 0.5 + (0.30 - 0.5) * 0.8 - 0.05 = 0.29
    assertEquals(0.07f, out.left, 0.0001f)
    assertEquals(0.19f, out.right, 0.0001f)
    assertEquals(0.21f, out.top, 0.0001f)
    assertEquals(0.29f, out.bottom, 0.0001f)
  }

  @Test
  fun `applyCalibration clamps scale and bounds inside 0 to 1`() {
    val edge = NormRect(0.92f, 0.85f, 0.99f, 0.99f)
    val outHigh = ScanLayoutConfig.applyCalibration(edge, ScanOffset(0.20f, 0.20f), ScanScale(2.0f, 2.0f))
    assertTrue(outHigh.left in 0f..0.99f)
    assertTrue(outHigh.top in 0f..0.99f)
    assertTrue(outHigh.right in (outHigh.left + 0.01f)..1f)
    assertTrue(outHigh.bottom in (outHigh.top + 0.01f)..1f)

    val nearZero = NormRect(0.01f, 0.02f, 0.08f, 0.10f)
    val outLow = ScanLayoutConfig.applyCalibration(nearZero, ScanOffset(-0.30f, -0.30f), ScanScale(0.5f, 0.5f))
    assertTrue(outLow.left >= 0f)
    assertTrue(outLow.top >= 0f)
    assertTrue(outLow.right > outLow.left)
    assertTrue(outLow.bottom > outLow.top)
    assertTrue(outLow.right <= 1f && outLow.bottom <= 1f)
  }

  @Test
  fun `regionsFor applies layout-specific scale and aspectRatioKey normalizes landscape`() {
    val cal = ScanCalibration(champSelectDx = 0.02f, champSelectScaleX = 1.1f, champSelectScaleY = 0.9f)
    val regions = ScanLayoutConfig.regionsFor(ScanLayout.CHAMPION_SELECT, cal)
    assertEquals(10, regions.size)
    assertTrue(regions.all { it.rect.left >= 0f && it.rect.right <= 1f && it.rect.top >= 0f && it.rect.bottom <= 1f })

    assertEquals("2.22", ScanLayoutConfig.aspectRatioKey(2400, 1080))
    assertEquals("2.22", ScanLayoutConfig.aspectRatioKey(1080, 2400))
    assertEquals("1.78", ScanLayoutConfig.aspectRatioKey(1920, 1080))
    assertEquals("default", ScanLayoutConfig.aspectRatioKey(0, 1080))
  }
}
