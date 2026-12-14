package com.riftwise.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.CustomBuildData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.resolveLegacyItemId
import com.riftwise.app.data.model.resolveLegacyRuneId
import com.riftwise.app.data.model.tier3BootUpgradeId
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.ItemIconSlot
import com.riftwise.app.ui.components.SpellIconSlot
import com.riftwise.app.ui.components.WildRiftRuneLoadoutStrip
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.minimalSurfaceBorder


@Composable
fun CustomBuildsTab(
  customBuilds: List<CustomBuildData>,
  championsById: Map<String, ChampionData>,
  itemsById: Map<String, ItemData>,
  runesById: Map<String, RuneData>,
  spellsById: Map<String, SpellData>,
  language: AppLanguage,
  onCreateNew: () -> Unit,
  onEditBuild: (CustomBuildData) -> Unit,
  onDuplicateBuild: (CustomBuildData) -> Unit,
  onDeleteBuild: (Long) -> Unit,
  onInspectItem: (ItemData) -> Unit,
  onInspectRune: (RuneData) -> Unit,
  onInspectSpell: (SpellData) -> Unit,
  onOpenChampionDetail: (String) -> Unit = {},
) {
  val isMiniMode = LocalInGameMiniMode.current
  var query by remember { mutableStateOf("") }

  val filtered =
    remember(customBuilds, query, championsById) {
      val q = query.trim().lowercase()
      if (q.isBlank()) customBuilds
      else {
        customBuilds.filter { build ->
          val champ = championsById[build.championId]
          build.name.lowercase().contains(q) ||
            (champ?.nameEn?.lowercase()?.contains(q) == true) ||
            (champ?.nameTh?.lowercase()?.contains(q) == true)
        }
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("custom_builds_lazy_column"),
    contentPadding = PaddingValues(if (isMiniMode) 10.dp else 16.dp),
    verticalArrangement = Arrangement.spacedBy(if (isMiniMode) 8.dp else 14.dp),
  ) {
    item {
      Button(
        onClick = onCreateNew,
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("create_custom_build_button"),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = HextechGold,
            contentColor = Color(0xFF0A0F1A),
          ),
      ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            if (language == AppLanguage.TH) "สร้างเซ็ตไอเทมเอง (+ New Custom Build)"
            else "Create Custom Build (+ New Set)",
          fontWeight = FontWeight.Bold,
        )
      }
    }

    if (customBuilds.isNotEmpty()) {
      item {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          modifier = Modifier.fillMaxWidth().testTag("custom_builds_search_input"),
          placeholder = {
            Text(
              if (language == AppLanguage.TH) "ค้นหาเซ็ตหรือแชมเปี้ยน..."
              else "Search custom builds..."
            )
          },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
        )
      }
    }

    if (filtered.isEmpty()) {
      item {
        HextechCard(accentColor = ArcaneCyan) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Default.Build,
              contentDescription = null,
              tint = ArcaneCyan,
              modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                if (language == AppLanguage.TH) "ยังไม่มีเซ็ตไอเทมที่คุณสร้างเอง"
                else "No Custom Builds Yet",
              style = MaterialTheme.typography.titleMedium,
              color = HextechGoldBright,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                if (language == AppLanguage.TH)
                  "กดปุ่มด้านบนเพื่อเลือกแชมเปี้ยน จัดไอเทม รองเท้า ไอเทมกดใช้ และรูนด้วยตัวเอง หรือบันทึกมาจากผลวิเคราะห์ 1v5"
                else
                  "Tap above to pick a champion and customize items, boots, active item, runes, and spells—or save directly from 1v5 Analyzer.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(filtered, key = { it.id }) { build ->
        CustomBuildCard(
          build = build,
          champion = championsById[build.championId],
          itemsById = itemsById,
          runesById = runesById,
          spellsById = spellsById,
          language = language,
          onEdit = { onEditBuild(build) },
          onDuplicate = { onDuplicateBuild(build) },
          onDelete = { onDeleteBuild(build.id) },
          onInspectItem = onInspectItem,
          onInspectRune = onInspectRune,
          onInspectSpell = onInspectSpell,
          onOpenChampionDetail = onOpenChampionDetail,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
