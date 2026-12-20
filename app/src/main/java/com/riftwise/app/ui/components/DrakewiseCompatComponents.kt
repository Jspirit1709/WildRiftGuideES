package com.riftwise.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette

/** Backward-compatible static fallback color constants mapped to Drakewise Graphite. */
object DW {
  val Obsidian = Color(0xFF0B0B0C)
  val Scale = Color(0xFF1C1C1E)
  val ScaleHigh = Color(0xFF2C2C2E)
  val Ocean = Color(0xFF4C9BFF)
  val Ember = Color(0xFF2FBF71)
  val Hextech = Color(0xFF8E7CFF)
  val Infernal = Color(0xFFFF5A4F)
  val Text = Color(0xFFF5F5F7)
  val TextDim = Color(0xFF9A9AA0)
}

/** Clean flat Drakewise card that dynamically follows the active theme palette (Graphite / Midnight / Pearl). */
@Composable
fun DwCard(
  modifier: Modifier = Modifier,
  accent: Color? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val palette = LocalRiftPalette.current
  val isMiniMode = LocalInGameMiniMode.current
  val resolvedAccent = accent ?: palette.primary
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .then(
          if (onClick != null) Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
          else Modifier
        ),
    shape = RoundedCornerShape(14.dp),
    color = palette.surface,
    tonalElevation = 0.dp,
    border = BorderStroke(1.dp, resolvedAccent.copy(alpha = 0.22f)),
  ) {
    Column(
      modifier =
        Modifier.padding(
          horizontal = if (isMiniMode) 11.dp else 14.dp,
          vertical = if (isMiniMode) 9.dp else 12.dp,
        ),
      content = content,
    )
  }
}

/** Compact uppercase section heading matching Drakewise's clean layout rhythm. */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
  val palette = LocalRiftPalette.current
  Text(
    text = title.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    color = palette.primary,
    modifier = modifier.padding(top = 6.dp, bottom = 2.dp),
  )
}

/** Clean Drakewise pill badge with subtle translucent fill. */
@Composable
fun DwPill(
  text: String,
  color: Color? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  val tint = color ?: palette.primary
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(8.dp))
        .background(tint.copy(alpha = if (palette.isLight) 0.14f else 0.18f))
        .padding(horizontal = 8.dp, vertical = 3.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = tint,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/** Big KPI readout used inside Drakewise-style summary cards. */
@Composable
fun DwBigNumber(
  value: String,
  label: String,
  color: Color? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      fontSize = 22.sp,
      fontWeight = FontWeight.Bold,
      color = color ?: palette.textPrimary,
      maxLines = 1,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = palette.textMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/** Clean flat screen header modeled after Drakewise's ScreenHeader. */
@Composable
fun DwScreenHeader(
  title: String,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val palette = LocalRiftPalette.current
  Row(
    modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = palette.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
  }
}

/** Compact icon + label quick action tile modeled after Drakewise's Home quick tiles. */
@Composable
fun DwQuickTile(
  label: String,
  icon: ImageVector,
  accent: Color? = null,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val tint = accent ?: palette.primary
  Surface(
    modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = palette.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}
