package com.riftwise.app.overlay

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.riftwise.app.ui.components.DW

/** ARGB colors for the View-based overlay, read from the active app theme. */
object OverlayColors {
  private val scaleColor = Color(0xFF221F1A)
  val bg: Int get() = DW.Obsidian.toArgb()
  val card: Int get() = scaleColor.toArgb()
  val cardTranslucent: Int get() = scaleColor.copy(alpha = 0.92f).toArgb()
  val accent: Int get() = DW.Ember.toArgb()
  val ally: Int get() = DW.Ocean.toArgb()
  val enemy: Int get() = DW.Infernal.toArgb()
  val text: Int get() = DW.Text.toArgb()
  val textDim: Int get() = DW.TextDim.toArgb()
}
