package com.riftwise.app.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.capture.QuickScanCoordinator
import com.riftwise.app.capture.QuickScanUiState
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.LaneDifficulty
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.ItemIconSlot
import com.riftwise.app.ui.components.RuneIconSlot
import com.riftwise.app.ui.components.SpellIconSlot
import com.riftwise.app.ui.components.rememberSafePickVisualMediaLauncher
import com.riftwise.app.ui.components.rememberSafeScreenCaptureStarter
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.AnalyzerUiState
import com.riftwise.app.ui.viewmodel.CoachUiState
import com.riftwise.app.ui.viewmodel.GeminiUiState
import com.riftwise.app.ui.viewmodel.LiveCoachUiState



    // 2. 3-Line Concise Status / Results Summary Card
    val res = state.scanResult?.takeIf { it.allies.isNotEmpty() || it.enemies.isNotEmpty() }
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = palette.surface,
      border =
        minimalSurfaceBorder(
          when {
            state.errorMessage != null -> ThreatCrimson
            res != null -> palette.primary
            else -> null
          },
        ),
      modifier = Modifier.fillMaxWidth().testTag("overlay_scan_summary_card"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        when {
          state.isScanning -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = ArcaneCyan,
              )
              Text(
                text =
                  if (lang == AppLanguage.TH) "กำลังสแกนแชมเปี้ยนจากภาพเกมแบบไร้การบัง..."
                  else "Scanning unobstructed screen capture...",
                style = MaterialTheme.typography.bodySmall,
                color = ArcaneCyan,
                maxLines = 2,
              )
            }
          }
          state.errorMessage != null -> {
            Text(
              text = state.errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = ThreatCrimson,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
          res != null -> {
            val myName = res.myChampion?.displayName(lang) ?: (if (lang == AppLanguage.TH) "ไม่ระบุตัว" else "Auto")
            val laneTxt = if (lang == AppLanguage.TH) res.detectedLane.labelTh else res.detectedLane.labelEn
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = AdvantageEmerald,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text =
                  if (lang == AppLanguage.TH) {
                    "ตรวจพบ: ฝั่งเรา ${res.allies.size} • ศัตรู ${res.enemies.size}"
                  } else {
                    "Detected: ${res.allies.size} Allies • ${res.enemies.size} Enemies"
                  },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.primaryBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text =
                if (lang == AppLanguage.TH) {
                  "ตัวหลัก: $myName ($laneTxt) — ซิงค์เข้าแก้ทาง/ไอเทม & AI โค้ชแล้ว"
                } else {
                  "Main: $myName ($laneTxt) — Synced to Counter & AI Coach"
                },
              style = MaterialTheme.typography.bodySmall,
              color = palette.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          else -> {
            Text(
              text =
                if (lang == AppLanguage.TH) {
                  "1. กด 'สแกน $countdownSec วิ' ระบบจะพับแผงแล้วซ่อน Bubble อัตโนมัติ\n" +
                    "2. แคปช่วง Champ Select, โหลดเกม หรือกด Tab ดูคะแนน\n" +
                    "3. ส่งรายชื่อศัตรูเข้าแท็บ แก้ทาง/ของ และ AI โค้ช ทันที"
                } else {
                  "1. Tap 'Scan ${countdownSec}s' to auto-hide Bubble & card cleanly\n" +
                    "2. Capture Champ Select, Loading, or Tab Scoreboard\n" +
                    "3. Syncs enemies directly into Counter Build & AI Coach"
                },
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Compact Crest Strip + 1-Tap Routing
        if (res != null) {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(res.allies, key = { "a_${it.id}" }) { ally ->
              Box(
                modifier =
                  Modifier.border(1.2.dp, AdvantageEmerald, CircleShape).padding(1.dp)
              ) {
                ChampionCrestAvatar(champion = ally, size = 26.dp)
              }
            }
            if (res.allies.isNotEmpty() && res.enemies.isNotEmpty()) {
              item {
                Text(
                  text = "VS",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = HextechGoldBright,
                  modifier = Modifier.padding(horizontal = 2.dp),
                )
              }
            }
            items(res.enemies, key = { "e_${it.id}" }) { enemy ->
              Box(
                modifier = Modifier.border(1.2.dp, ThreatCrimson, CircleShape).padding(1.dp)
              ) {
                ChampionCrestAvatar(champion = enemy, size = 26.dp)
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { onNavigateTab(OverlayHubTab.COUNTER_BUILD) },
              border = minimalSurfaceBorder(HextechGold),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = palette.surfaceHigh,
                ),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              modifier = Modifier.weight(1f).testTag("overlay_scan_to_counter"),
            ) {
              Text(
                text = if (lang == AppLanguage.TH) "ดูไอเทมแก้ทาง" else "Counter Build",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = HextechGoldBright,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = { onNavigateTab(OverlayHubTab.COACH) },
              border = minimalSurfaceBorder(palette.secondary),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = palette.surfaceHigh,
                ),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              modifier = Modifier.weight(1f).testTag("overlay_scan_to_coach"),
            ) {
              Text(
                text = if (lang == AppLanguage.TH) "ถาม AI โค้ช" else "Ask AI Coach",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.secondary,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    state.previewBitmap?.let { bmp ->
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceHigh)
      ) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = "Clean capture thumbnail",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

/**
 * Tab 2 (Bubble-Tailored): 3-Line Tactical Spotlight + Inline Champ/Lane Switcher + 1-Tap Prompt Chips.
 */
@OptIn(ExperimentalLayoutApi::class)
