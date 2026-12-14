package com.riftwise.app.overlay

import androidx.compose.ui.graphics.toArgb
import com.riftwise.app.ui.theme.DW

/** ARGB colors for the View-based overlay, read from the active app theme. */
object OverlayColors {
  val bg: Int get() = DW.palette.obsidian.toArgb()
  val card: Int get() = DW.palette.scale.toArgb()
  val cardTranslucent: Int get() = DW.palette.scale.copy(alpha = 0.9f).toArgb()
  val accent: Int get() = DW.palette.ember.toArgb()
  val ally: Int get() = DW.palette.ocean.toArgb()
  val enemy: Int get() = DW.palette.infernal.toArgb()
  val text: Int get() = DW.palette.text.toArgb()
  val textDim: Int get() = DW.palette.textDim.toArgb()
}
