package com.riftwise.app.overlay

import com.riftwise.app.data.model.OverlayCornerAnchor
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.model.OverlaySizePreset
import com.riftwise.app.data.model.OverlayWindowRatioPreset
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class OverlayWindowDimensions(
  val widthDp: Int,
  val heightDp: Int,
  val ratioLabel: String,
  val isLandscape: Boolean,
)

data class OverlayPositionPx(
  val x: Int,
  val y: Int,
)

/**
 * Computes compact, minimap-safe Corner-Docked Card dimensions and anchor coordinates so the
 * Wild Rift top-left minimap and bottom skill controls remain unobscured across orientations.
 */
object OverlayRatioCalculator {

  fun computeWindowDimensions(
    screenWidthDp: Int,
    screenHeightDp: Int,
    activeTab: OverlayHubTab,
    ratioPreset: OverlayWindowRatioPreset,
    sizePreset: OverlaySizePreset,
    hasChampionDetailOpen: Boolean = false,
  ): OverlayWindowDimensions {
    val safeScreenW = screenWidthDp.coerceAtLeast(320)
    val safeScreenH = screenHeightDp.coerceAtLeast(320)
    val isLandscape = safeScreenW > safeScreenH

    // Corner-docked bounds: keep landscape cards strictly <= 44% width so center gameplay + minimap stay open
    val maxW =
      if (isLandscape) {
        (safeScreenW * 0.44f).roundToInt().coerceIn(272, (safeScreenW - 24).coerceAtMost(396))
      } else {
        (safeScreenW - 24).coerceIn(272, 360)
      }

    val maxH =
      if (isLandscape) {
        (safeScreenH - 24).coerceIn(220, 356)
      } else {
        (safeScreenH * 0.54f).roundToInt().coerceIn(240, (safeScreenH - 56).coerceAtMost(420))
      }

    val minW = 256.coerceAtMost(maxW)
    val minH = 196.coerceAtMost(maxH)

    val scale = sizePreset.scaleFactor

    val (rawW, rawH) =
      if (ratioPreset == OverlayWindowRatioPreset.AUTO) {
        val (baseW, baseH) = cornerAutoBaseDp(activeTab, isLandscape, hasChampionDetailOpen)
        (baseW * scale).roundToInt() to (baseH * scale).roundToInt()
      } else {
        val aspect = (ratioPreset.aspectWidth / ratioPreset.aspectHeight).coerceIn(0.65f, 1.75f)
        val baseArea =
          if (isLandscape) {
            when (activeTab) {
              OverlayHubTab.SCAN -> 64_000f
              OverlayHubTab.COACH -> 82_000f
              OverlayHubTab.COUNTER_BUILD -> 88_000f
            }
          } else {
            when (activeTab) {
              OverlayHubTab.SCAN -> 74_000f
              OverlayHubTab.COACH -> 98_000f
              OverlayHubTab.COUNTER_BUILD -> 104_000f
            }
          } * (scale * scale)
        val targetW = sqrt(baseArea * aspect).roundToInt()
        val targetH = (targetW / aspect).roundToInt()
        targetW to targetH
      }

    var finalW = rawW
    var finalH = rawH
    if (finalW > maxW) {
      val factor = maxW.toFloat() / finalW.toFloat().coerceAtLeast(1f)
      finalW = maxW
      finalH = (finalH * factor).roundToInt()
    }
    if (finalH > maxH) {
      val factor = maxH.toFloat() / finalH.toFloat().coerceAtLeast(1f)
      finalH = maxH
      finalW = (finalW * factor).roundToInt()
    }

    finalW = finalW.coerceIn(minW, maxW)
    finalH = finalH.coerceIn(minH, maxH)

    val label =
      if (ratioPreset == OverlayWindowRatioPreset.AUTO) {
        formatApproxRatio(finalW, finalH)
      } else {
        ratioPreset.shortLabel
      }

    return OverlayWindowDimensions(
      widthDp = finalW,
      heightDp = finalH,
      ratioLabel = label,
      isLandscape = isLandscape,
    )
  }

  fun cornerWindowPosition(
    anchor: OverlayCornerAnchor,
    windowWidthPx: Int,
    windowHeightPx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    marginPx: Int = 14,
  ): OverlayPositionPx {
    val isLandscape = screenWidthPx > screenHeightPx
    val topMargin = if (isLandscape) marginPx else (marginPx * 3)
    val leftX = marginPx
    val rightX = (screenWidthPx - windowWidthPx - marginPx).coerceAtLeast(marginPx)
    val topY = topMargin
    val bottomY = (screenHeightPx - windowHeightPx - marginPx).coerceAtLeast(topMargin)

    val (rawX, rawY) =
      when (anchor) {
        OverlayCornerAnchor.TOP_RIGHT -> rightX to topY
        OverlayCornerAnchor.TOP_LEFT -> leftX to topY
        OverlayCornerAnchor.BOTTOM_RIGHT -> rightX to bottomY
        OverlayCornerAnchor.BOTTOM_LEFT -> leftX to bottomY
      }
    return clampWindowPosition(
      xPx = rawX,
      yPx = rawY,
      windowWidthPx = windowWidthPx,
      windowHeightPx = windowHeightPx,
      screenWidthPx = screenWidthPx,
      screenHeightPx = screenHeightPx,
      marginPx = marginPx,
    )
  }

  fun defaultWindowPosition(
    windowWidthPx: Int,
    windowHeightPx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    bubbleX: Int,
    bubbleY: Int,
    bubbleSizePx: Int,
    anchor: OverlayCornerAnchor = OverlayCornerAnchor.TOP_RIGHT,
  ): OverlayPositionPx {
    val isLandscape = screenWidthPx > screenHeightPx
    if (isLandscape) {
      return cornerWindowPosition(
        anchor = anchor,
        windowWidthPx = windowWidthPx,
        windowHeightPx = windowHeightPx,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
      )
    }
    // Portrait: dock to chosen horizontal corner near bubble Y without blocking bottom nav
    val dockLeft =
      anchor == OverlayCornerAnchor.TOP_LEFT ||
        anchor == OverlayCornerAnchor.BOTTOM_LEFT ||
        (bubbleX + bubbleSizePx / 2) < screenWidthPx / 2
    val marginPx = 14
    val desiredX =
      if (dockLeft) marginPx
      else (screenWidthPx - windowWidthPx - marginPx).coerceAtLeast(marginPx)
    val desiredY =
      when (anchor) {
        OverlayCornerAnchor.BOTTOM_LEFT,
        OverlayCornerAnchor.BOTTOM_RIGHT ->
          (screenHeightPx - windowHeightPx - marginPx * 3).coerceAtLeast(marginPx * 3)
        else -> (bubbleY - windowHeightPx / 4).coerceAtLeast(marginPx * 4)
      }
    return clampWindowPosition(
      xPx = desiredX,
      yPx = desiredY,
      windowWidthPx = windowWidthPx,
      windowHeightPx = windowHeightPx,
      screenWidthPx = screenWidthPx,
      screenHeightPx = screenHeightPx,
      marginPx = marginPx,
    )
  }

  fun clampWindowPosition(
    xPx: Int,
    yPx: Int,
    windowWidthPx: Int,
    windowHeightPx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    marginPx: Int = 8,
  ): OverlayPositionPx {
    val maxX = (screenWidthPx - windowWidthPx - marginPx).coerceAtLeast(marginPx)
    val maxY = (screenHeightPx - windowHeightPx - marginPx).coerceAtLeast(marginPx)
    return OverlayPositionPx(
      x = xPx.coerceIn(marginPx, maxX),
      y = yPx.coerceIn(marginPx, maxY),
    )
  }

  fun attachedHubPositionForBubble(
    bubbleX: Int,
    bubbleY: Int,
    bubbleSizePx: Int,
    windowWidthPx: Int,
    windowHeightPx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    gapPx: Int = 8,
    marginPx: Int = 10,
  ): OverlayPositionPx {
    val isLandscape = screenWidthPx > screenHeightPx
    val bubbleCenterX = bubbleX + bubbleSizePx / 2
    val onLeftHalf = bubbleCenterX < screenWidthPx / 2

    val rawX: Int
    val rawY: Int
    if (isLandscape && screenWidthPx >= windowWidthPx + bubbleSizePx + gapPx + marginPx * 2) {
      rawX = if (onLeftHalf) bubbleX + bubbleSizePx + gapPx else bubbleX - windowWidthPx - gapPx
      rawY = bubbleY
    } else {
      rawX = if (onLeftHalf) bubbleX else (bubbleX + bubbleSizePx - windowWidthPx)
      val fitsBelow = bubbleY + bubbleSizePx + gapPx + windowHeightPx + marginPx <= screenHeightPx
      rawY =
        if (fitsBelow) bubbleY + bubbleSizePx + gapPx
        else bubbleY - windowHeightPx - gapPx
    }
    return clampWindowPosition(
      xPx = rawX,
      yPx = rawY,
      windowWidthPx = windowWidthPx,
      windowHeightPx = windowHeightPx,
      screenWidthPx = screenWidthPx,
      screenHeightPx = screenHeightPx,
      marginPx = marginPx,
    )
  }

  fun attachedBubblePositionForHub(
    hubX: Int,
    hubY: Int,
    windowWidthPx: Int,
    windowHeightPx: Int,
    bubbleSizePx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    gapPx: Int = 8,
    marginPx: Int = 10,
  ): OverlayPositionPx {
    val isLandscape = screenWidthPx > screenHeightPx
    val hubCenterX = hubX + windowWidthPx / 2
    val hubOnRightHalf = hubCenterX >= screenWidthPx / 2

    val rawX: Int
    val rawY: Int
    if (isLandscape) {
      val fitsLeft = hubX - bubbleSizePx - gapPx >= marginPx
      val fitsRight = hubX + windowWidthPx + gapPx + bubbleSizePx + marginPx <= screenWidthPx
      rawX =
        when {
          hubOnRightHalf && fitsLeft -> hubX - bubbleSizePx - gapPx
          !hubOnRightHalf && fitsRight -> hubX + windowWidthPx + gapPx
          fitsLeft -> hubX - bubbleSizePx - gapPx
          fitsRight -> hubX + windowWidthPx + gapPx
          else -> hubX
        }
      rawY = hubY
    } else {
      rawX = if (hubOnRightHalf) hubX + windowWidthPx - bubbleSizePx else hubX
      val fitsAbove = hubY - bubbleSizePx - gapPx >= marginPx * 2
      rawY =
        if (fitsAbove) hubY - bubbleSizePx - gapPx
        else hubY + windowHeightPx + gapPx
    }
    val maxX = (screenWidthPx - bubbleSizePx - marginPx).coerceAtLeast(marginPx)
    val maxY = (screenHeightPx - bubbleSizePx - marginPx).coerceAtLeast(marginPx)
    return OverlayPositionPx(
      x = rawX.coerceIn(marginPx, maxX),
      y = rawY.coerceIn(marginPx, maxY),
    )
  }

  fun snapBubblePosition(
    xPx: Int,
    yPx: Int,
    bubbleSizePx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    edgeMarginPx: Int = 12,
  ): OverlayPositionPx {
    val maxX = (screenWidthPx - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
    val maxY = (screenHeightPx - bubbleSizePx - edgeMarginPx * 2).coerceAtLeast(edgeMarginPx)
    val centerX = xPx + bubbleSizePx / 2
    val snappedX = if (centerX < screenWidthPx / 2) edgeMarginPx else maxX
    val clampedY = yPx.coerceIn(edgeMarginPx * 2, maxY)
    return OverlayPositionPx(x = snappedX, y = clampedY)
  }

  private fun cornerAutoBaseDp(
    tab: OverlayHubTab,
    isLandscape: Boolean,
    hasChampionDetailOpen: Boolean,
  ): Pair<Int, Int> =
    if (isLandscape) {
      when (tab) {
        OverlayHubTab.SCAN -> 294 to 236
        OverlayHubTab.COACH -> 322 to 272
        OverlayHubTab.COUNTER_BUILD -> 332 to 284
      }
    } else {
      when (tab) {
        OverlayHubTab.SCAN -> 300 to 276
        OverlayHubTab.COACH -> 320 to if (hasChampionDetailOpen) 348 else 328
        OverlayHubTab.COUNTER_BUILD -> 326 to 340
      }
    }

  private fun formatApproxRatio(w: Int, h: Int): String {
    if (h <= 0) return "1:1"
    val ratio = w.toFloat() / h.toFloat()
    return when {
      ratio >= 1.48f -> "16:10"
      ratio >= 1.18f -> "4:3"
      ratio >= 0.92f -> "1:1"
      ratio >= 0.72f -> "3:4"
      else -> "2:3"
    }
  }
}
