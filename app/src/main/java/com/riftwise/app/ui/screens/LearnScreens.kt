package com.riftwise.app.ui.screens

import com.riftwise.app.core.tr
import com.riftwise.app.core.t
import com.riftwise.app.ui.components.DW

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.Champion
import com.riftwise.app.data.GameData
import com.riftwise.app.data.Item
import com.riftwise.app.domain.StatCalculator
import com.riftwise.app.ui.components.AssetIcon
import com.riftwise.app.ui.components.ChampionCrest
import com.riftwise.app.ui.components.DwCard
import com.riftwise.app.ui.components.Pill
import com.riftwise.app.ui.components.SectionTitle
import com.riftwise.app.ui.components.itemIcon
import com.riftwise.app.ui.t
import com.riftwise.app.ui.theme.DW
import com.riftwise.app.ui.tr

@Composable
private fun guideCategory(c: String): String =
  when (c) {
    "MACRO" -> tr("มาโคร", "Macro")
    "ROLE" -> tr("รายเลน", "Roles")
    "MINDSET" -> tr("ความคิด", "Mindset")
    else -> c
  }

@Composable
fun GuidesScreen(data: GameData, onBack: () -> Unit, onOpen: (String) -> Unit) {
  Column(Modifier.fillMaxSize()) {
    ScreenHeader(tr("ไกด์", "Guides"), tr("${data.guides.size} บทความ", "${data.guides.size} guides"), onBack)
    LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      data.guides.groupBy { it.category }.forEach { (cat, list) ->
        item { SectionTitle(guideCategory(cat)) }
        items(list, key = { it.id }) { g ->
          DwCard(Modifier.clickable { onOpen(g.id) }, accent = DW.Ocean) {
            Column {
              Text(g.title.t(), style = MaterialTheme.typography.titleMedium)
              Text(g.summary.t(), style = MaterialTheme.typography.bodyMedium, color = DW.TextDim)
            }
          }
        }
      }
    }
  }
}

@Composable
fun GuideDetailScreen(data: GameData, id: String, onBack: () -> Unit) {
  val g = data.guides.firstOrNull { it.id == id }
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ScreenHeader(g?.title?.t() ?: id, g?.let { guideCategory(it.category) }, onBack)
    if (g == null) return@Column
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(g.summary.t(), style = MaterialTheme.typography.bodyLarge)
      g.sections.forEach { sec ->
        DwCard(accent = DW.Ember) {
          Column {
            Text(sec.heading.t(), style = MaterialTheme.typography.titleMedium, color = DW.Ember)
            Spacer(Modifier.height(4.dp))
            Text(sec.body.t(), style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
fun CalculatorScreen(data: GameData, onBack: () -> Unit) {
  var championId by rememberSaveable { mutableStateOf<String?>(null) }
  var level by remember { mutableFloatStateOf(1f) }
  val chosen = remember { mutableStateListOf<String>() }
  var pickChamp by remember { mutableStateOf(false) }
  var pickItem by remember { mutableStateOf(false) }
  val champ = championId?.let { data.champion(it) }
  val items = chosen.mapNotNull { id -> data.items.firstOrNull { it.id == id } }
  val totals = championId?.let { StatCalculator.totals(data, it, level.toInt(), items) }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ScreenHeader(tr("คำนวณค่าสเตตัส", "Stat calculator"), tr("ค่าโดยประมาณ ไม่รวมพาสซีฟ", "Approximate, passives not included"), onBack)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      DwCard(Modifier.clickable { pickChamp = true }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          ChampionCrest(champ, size = 48)
          Spacer(Modifier.width(12.dp))
          Text(champ?.nameEn ?: tr("แตะเพื่อเลือกแชมเปี้ยน", "Tap to choose a champion"), style = MaterialTheme.typography.titleMedium)
        }
      }
      Text(tr("เลเวล ", "Level ") + level.toInt(), style = MaterialTheme.typography.titleMedium)
      Slider(
        value = level,
        onValueChange = { level = it },
        valueRange = 1f..15f,
        steps = 13,
        colors = SliderDefaults.colors(thumbColor = DW.Ember, activeTrackColor = DW.Ember),
      )
      SectionTitle(tr("ไอเทม (${items.size}/6)", "Items (${items.size}/6)"))
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { it ->
          AssetIcon(it.icon?.let { ic -> itemIcon(ic) }, it.nameEn, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).clickable { chosen.remove(it.id) })
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { pickItem = true }, enabled = items.size < 6) { Text(tr("เพิ่มไอเทม", "Add item")) }
        if (items.isNotEmpty()) OutlinedButton(onClick = { chosen.clear() }) { Text(tr("ล้าง", "Clear")) }
      }
      if (items.isNotEmpty()) Text(tr("แตะไอคอนเพื่อเอาออก", "Tap an icon to remove it"), style = MaterialTheme.typography.labelSmall, color = DW.TextDim)
      totals?.let { t ->
        DwCard(accent = DW.Ocean) {
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            StatLine(tr("พลังชีวิต", "Health"), "%.0f".format(t.hp))
            StatLine(tr("พลังโจมตี", "Attack damage"), "%.0f".format(t.ad))
            StatLine(tr("พลังเวท", "Ability power"), "%.0f".format(t.ap))
            StatLine(tr("เกราะ", "Armor"), "%.0f".format(t.armor))
            StatLine(tr("ต้านเวท", "Magic resist"), "%.0f".format(t.mr))
            StatLine(tr("ความเร็วโจมตี", "Attack speed"), "%.2f".format(t.attackSpeed))
            StatLine(tr("ความเร็วเคลื่อนที่", "Move speed"), "%.0f".format(t.moveSpeed))
            StatLine(tr("ลดคูลดาวน์ (AH)", "Ability haste"), "%.0f".format(t.abilityHaste))
            StatLine(tr("โอกาสคริ", "Crit chance"), "%.0f%%".format(t.crit))
            if (t.armorPenFlat > 0 || t.armorPenPercent > 0) {
              StatLine(tr("เจาะเกราะ", "Armor pen"), formatPen(t.armorPenFlat, t.armorPenPercent))
            }
            if (t.magicPenFlat > 0 || t.magicPenPercent > 0) {
              StatLine(tr("เจาะเกราะเวท", "Magic pen"), formatPen(t.magicPenFlat, t.magicPenPercent))
            }
            Spacer(Modifier.height(6.dp))
            StatLine(tr("เลือดจริงเมื่อโดนกายภาพ", "Effective HP vs physical"), "%.0f".format(t.effectiveHpPhysical))
            StatLine(tr("เลือดจริงเมื่อโดนเวท", "Effective HP vs magic"), "%.0f".format(t.effectiveHpMagic))
          }
        }
        Text(
          tr("ใช้ค่าพื้นฐานจาก WrTrueMeta และค่าสเตตัสไอเทม ยังไม่รวมพาสซีฟและรูน", "Uses WrTrueMeta base stats and item stats; passives and runes are not included."),
          style = MaterialTheme.typography.labelSmall,
          color = DW.TextDim,
        )
      }
      Spacer(Modifier.height(24.dp))
    }
  }

  if (pickChamp) {
    PickerDialog(
      title = tr("เลือกแชมเปี้ยน", "Choose a champion"),
      entries = data.champions.filter { it.id in data.details }.map { it.id to it.nameEn },
      onPick = {
        championId = it
        pickChamp = false
      },
      onDismiss = { pickChamp = false },
    )
  }
  if (pickItem) {
    PickerDialog(
      title = tr("เลือกไอเทม", "Choose an item"),
      entries = data.items.filter { it.stats.isNotEmpty() && !it.isComponent }.sortedBy { it.nameEn }.map { it.id to it.nameEn },
      onPick = {
        if (chosen.size < 6) chosen += it
        pickItem = false
      },
      onDismiss = { pickItem = false },
    )
  }
}

@Composable
private fun StatLine(label: String, value: String) {
  Row(Modifier.fillMaxWidth()) {
    Text(label, Modifier.weight(1f), color = DW.TextDim, style = MaterialTheme.typography.bodyMedium)
    Text(value, style = MaterialTheme.typography.bodyMedium)
  }
}

private fun formatPen(flat: Double, percent: Double): String =
  listOfNotNull(
    flat.takeIf { it > 0 }?.let { "%.0f".format(it) },
    percent.takeIf { it > 0 }?.let { "%.0f%%".format(it) },
  ).joinToString(" + ")

@Composable
private fun PickerDialog(title: String, entries: List<Pair<String, String>>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
  var q by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column {
        OutlinedTextField(value = q, onValueChange = { q = it }, singleLine = true, placeholder = { Text(tr("ค้นหา", "Search")) })
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
          items(entries.filter { q.isBlank() || it.second.contains(q.trim(), ignoreCase = true) }, key = { it.first }) { (id, name) ->
            Text(name, Modifier.fillMaxWidth().clickable { onPick(id) }.padding(vertical = 10.dp))
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(tr("ปิด", "Close")) } },
  )
}
