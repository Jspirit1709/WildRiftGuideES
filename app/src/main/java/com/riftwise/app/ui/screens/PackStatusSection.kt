package com.riftwise.app.ui.screens

import com.riftwise.app.core.tr
import com.riftwise.app.core.t
import com.riftwise.app.ui.components.DW

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.riftwise.app.BuildConfig
import com.riftwise.app.data.AppSettings
import com.riftwise.app.data.InstalledPackInfo
import com.riftwise.app.domain.PackStatus
import com.riftwise.app.ui.components.DwCard
import com.riftwise.app.ui.components.SectionTitle
import com.riftwise.app.ui.theme.DW
import com.riftwise.app.ui.tr

/**
 * Settings "Pack status": the installed pack, its data version and icon count, when it was last
 * checked, the last result, and a Check now button. A newer pack that needs a newer app shows a
 * clear "update the app" notice instead of being installed.
 */
@Composable
fun PackStatusSection(
  info: InstalledPackInfo?,
  settings: AppSettings,
  liveStatus: String?,
  onCheckNow: () -> Unit,
) {
  val code = liveStatus ?: settings.lastPackResult.takeIf { it.isNotEmpty() }
  val status = code?.let { PackStatus.parse(it) }
  SectionTitle(tr("สถานะแพ็ก", "Pack status"))
  DwCard {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      if (status is PackStatus.NeedsAppUpdate) NeedsAppUpdateNotice(status)
      StatusRow(tr("แพ็ก", "Pack"), info?.let { "#${it.packVersion}" } ?: tr("ชุดที่มากับแอป", "Bundled with the app"))
      StatusRow(tr("เวอร์ชันข้อมูล", "Data version"), info?.dataVersion?.ifEmpty { "-" } ?: "-")
      StatusRow(tr("ไอคอนในแพ็ก", "Pack icons"), (info?.iconCount ?: 0).toString())
      StatusRow(
        tr("ตรวจล่าสุด", "Last check"),
        if (settings.lastPackCheck > 0)
          java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT)
            .format(java.util.Date(settings.lastPackCheck))
        else tr("ยังไม่เคย", "Never"),
      )
      StatusRow(tr("ผลล่าสุด", "Last result"), status?.let { packStatusText(it) } ?: "-")
      StatusRow(tr("แอป", "App"), "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onCheckNow,
          enabled = status != PackStatus.Checking && settings.packUrl.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = DW.Ember),
          modifier = Modifier.testTag("pack_check_now"),
        ) {
          Text(tr("ตรวจตอนนี้", "Check now"))
        }
      }
      Text(
        tr("แอปตรวจเองวันละครั้งตอนเปิดแอป", "The app also checks once a day on launch"),
        style = MaterialTheme.typography.labelSmall,
        color = DW.TextDim,
      )
    }
  }
}

@Composable
private fun NeedsAppUpdateNotice(s: PackStatus.NeedsAppUpdate) {
  Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(DW.Infernal.copy(alpha = 0.16f)).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      tr("มีแพ็กข้อมูลใหม่ ต้องอัปเดตแอป", "New data pack needs an app update"),
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      color = DW.Text,
    )
    Text(
      tr(
        "แพ็ก #${s.packVersion} ต้องใช้แอป build ${s.minAppVersion} ขึ้นไป (เครื่องนี้ build ${s.appVersion}) จึงยังไม่ติดตั้ง ข้อมูลเดิมยังใช้ได้ตามปกติ",
        "Pack #${s.packVersion} needs app build ${s.minAppVersion} or newer (this one is build ${s.appVersion}), so it was not installed. Your current data keeps working.",
      ),
      style = MaterialTheme.typography.labelSmall,
      color = DW.TextDim,
    )
  }
}

@Composable
private fun StatusRow(label: String, value: String) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = DW.TextDim)
    Text(value, style = MaterialTheme.typography.bodyMedium, color = DW.Text)
  }
}

@Composable
internal fun packStatusText(status: PackStatus): String =
  when (status) {
    PackStatus.Checking -> tr("กำลังตรวจ…", "Checking…")
    PackStatus.NoUrl -> tr("ใส่ URL ก่อน", "Enter a URL first")
    PackStatus.Reset -> tr("กลับมาใช้ข้อมูลในแอปแล้ว", "Back on bundled data")
    is PackStatus.Installed -> tr("ติดตั้งแพ็ก #${status.packVersion} แล้ว", "Installed pack #${status.packVersion}")
    is PackStatus.UpToDate -> tr("ข้อมูลล่าสุดแล้ว (#${status.packVersion})", "Already up to date (#${status.packVersion})")
    is PackStatus.NeedsAppUpdate -> tr("แพ็ก #${status.packVersion} ต้องอัปเดตแอป", "Pack #${status.packVersion} needs an app update")
    is PackStatus.Failed -> tr("อัปเดตไม่สำเร็จ: ${status.reason}", "Update failed: ${status.reason}")
  }
