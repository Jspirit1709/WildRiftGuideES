package com.riftwise.app.ui.screens

import com.riftwise.app.core.tr
import com.riftwise.app.core.t
import com.riftwise.app.ui.components.DW

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.riftwise.app.BuildConfig
import com.riftwise.app.data.DataSources
import com.riftwise.app.data.GameData
import com.riftwise.app.ui.components.DwCard
import com.riftwise.app.ui.components.SectionTitle
import com.riftwise.app.ui.theme.DW
import com.riftwise.app.ui.tr

@Composable
fun AboutScreen(data: GameData, onBack: () -> Unit) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("about_screen"),
  ) {
    ScreenHeader(
      title = tr("เกี่ยวกับแอป", "About"),
      subtitle = "Drakewise v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
      onBack = onBack,
    )

    Column(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SectionTitle(tr("ข้อมูลเวอร์ชัน", "Build & data"))
      DwCard(accent = DW.Ember) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            tr(
              "เวอร์ชันแอป: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
              "App version: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            ),
            style = MaterialTheme.typography.titleSmall,
            color = DW.Ember,
          )
          Text(
            tr(
              "ชุดข้อมูลเกม: ${data.dataVersion} • " +
                if (data.packVersion > 0) "OTA #${data.packVersion}" else "ชุดในแอป (Bundled)",
              "Game data: ${data.dataVersion} • " +
                if (data.packVersion > 0) "OTA #${data.packVersion}" else "Bundled",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = DW.Text,
          )
        }
      }

      SectionTitle(tr("แหล่งที่มาของข้อมูลและป้ายกำกับ", "Data sources & badges"))
      DataSources.ALL.forEach { src ->
        val badgeColor =
          when (src.badge) {
            DataSources.BADGE_OFFICIAL -> DW.Ocean
            DataSources.BADGE_COMMUNITY -> DW.Hextech
            DataSources.BADGE_WRTRUEMETA -> DW.Ember
            else -> DW.Infernal
          }
        DwCard(accent = badgeColor) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SourceBadgePill(label = src.badge, color = badgeColor)
              Text(
                tr(src.titleTh, src.titleEn),
                style = MaterialTheme.typography.titleSmall,
                color = DW.Text,
              )
            }
            Text(
              tr(src.detailTh, src.detailEn),
              style = MaterialTheme.typography.bodySmall,
              color = DW.TextDim,
            )
          }
        }
      }

      SectionTitle(tr("หมายเหตุค่าประมาณ", "Estimates note"))
      DwCard(accent = DW.Ocean) {
        Text(
          tr(DataSources.ESTIMATES_NOTE_TH, DataSources.ESTIMATES_NOTE_EN),
          style = MaterialTheme.typography.bodyMedium,
          color = DW.Text,
        )
      }

      SectionTitle(tr("คำชี้แจงทางกฎหมาย", "Riot Games non-endorsement"))
      DwCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            tr(DataSources.RIOT_DISCLAIMER_TH, DataSources.RIOT_DISCLAIMER_EN),
            style = MaterialTheme.typography.bodySmall,
            color = DW.Text,
          )
          if (tr("th", "en") == "th") {
            Text(
              DataSources.RIOT_DISCLAIMER_EN,
              style = MaterialTheme.typography.labelSmall,
              color = DW.TextDim,
            )
          }
        }
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
private fun SourceBadgePill(label: String, color: Color) {
  Text(
    text = label,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    color = DW.Obsidian,
    modifier =
      Modifier
        .clip(RoundedCornerShape(6.dp))
        .background(color)
        .padding(horizontal = 8.dp, vertical = 3.dp),
  )
}
