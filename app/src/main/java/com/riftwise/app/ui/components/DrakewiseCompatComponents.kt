package com.riftwise.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

object DW {
  val Obsidian = Color(0xFF13110F)
  val Ocean = Color(0xFF84A98C)
  val Ember = Color(0xFFE09F3E)
  val Hextech = Color(0xFFF4A261)
  val Infernal = Color(0xFFC85A32)
  val Text = Color(0xFFF7F2E7)
  val TextDim = Color(0xFFC7BFAF)
}

@Composable
fun DwCard(
  modifier: Modifier = Modifier,
  accent: Color = DW.Hextech,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF221F1A)),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), content = content)
  }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
    color = DW.Ember,
    modifier = modifier.padding(vertical = 4.dp),
  )
}
