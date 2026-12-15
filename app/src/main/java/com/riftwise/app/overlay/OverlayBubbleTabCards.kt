package com.riftwise.app.overlay

import androidx.compose.animation.AnimatedVisibility
import com.riftwise.app.data.ai.AiModelCatalog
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

/**
 * Tab 1 (Bubble-Tailored): Countdown-First Zero-Occlusion Scan Card + 3-line summary & crest row.
 */
@Composable
fun OverlayScanCard(
  state: QuickScanUiState,
  preferences: UserPreferences,
  coordinator: QuickScanCoordinator,
  onStartCountdownScan: () -> Unit,
  onInstantCleanScan: () -> Unit,
  onStartLiveCountdownScan: () -> Unit,
  onNavigateTab: (OverlayHubTab) -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalRiftPalette.current
  val lang = preferences.language
  val countdownSec = preferences.overlayCountdownSeconds.coerceAtLeast(1)

  val launchPhotoPicker =
    rememberSafePickVisualMediaLauncher(context) { uri ->
      coordinator.scanUriAsync(uri, openSheet = false)
    }

  val requestCaptureStart =
    rememberSafeScreenCaptureStarter(
      context = context,
      onDeclined = {
        coordinator.reportCaptureError(
          if (lang == AppLanguage.TH) "ไม่ได้รับอนุญาตจับภาพหน้าจอ ลองใช้ปุ่มเลือกรูปแทนได้"
          else "Capture permission denied. Pick an image instead."
        )
      },
    )

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp).testTag("overlay_scan_card"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Primary Action Row (Countdown Zero-Occlusion Scan vs Permission Request)
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = palette.surface,
      border =
        minimalSurfaceBorder(
          when {
            state.countdownSeconds != null -> WarningAmber
            state.isQuickCaptureActive -> AdvantageEmerald
            else -> palette.primary
          },
        ),
      modifier = Modifier.fillMaxWidth().testTag("overlay_zero_occlusion_banner"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.VisibilityOff,
              contentDescription = null,
              tint = if (preferences.overlayZeroOcclusionScan) AdvantageEmerald else WarningAmber,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text =
                when {
                  state.countdownSeconds != null && lang == AppLanguage.TH ->
                    "กำลังนับถอยหลัง ${state.countdownSeconds} วิ • ซ่อนหน้าต่างอัตโนมัติ"
                  state.countdownSeconds != null ->
                    "Countdown ${state.countdownSeconds}s • Hiding overlays"
                  lang == AppLanguage.TH ->
                    "ซ่อน Bubble+แผงก่อนแคป (${preferences.overlayCountdownSeconds} วิ)"
                  else ->
                    "Zero-Occlusion Countdown (${preferences.overlayCountdownSeconds}s)"
                },
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (state.countdownSeconds != null) WarningAmber else palette.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color =
              if (state.isQuickCaptureActive) AdvantageEmerald.copy(alpha = 0.14f)
              else palette.surfaceHigh,
            border =
              minimalSurfaceBorder(
                if (state.isQuickCaptureActive) AdvantageEmerald else null,
              ),
          ) {
            Text(
              text =
                if (state.isQuickCaptureActive) {
                  if (lang == AppLanguage.TH) "พร้อมแคป" else "Ready"
                } else {
                  if (lang == AppLanguage.TH) "รอสิทธิ์" else "Idle"
                },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (state.isQuickCaptureActive) AdvantageEmerald else palette.textMuted,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
        }

        if (!state.isQuickCaptureActive) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { requestCaptureStart() },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = palette.primary,
                  contentColor = palette.onPrimary,
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("overlay_scan_enable_projection"),
            ) {
              Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (lang == AppLanguage.TH) "เปิดจับภาพหน้าจอ" else "Enable Capture",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = { launchPhotoPicker() },
              border = minimalSurfaceBorder(HextechGold),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = palette.surfaceHigh,
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("overlay_scan_pick_image"),
            ) {
              Icon(
                Icons.Default.PhotoLibrary,
                contentDescription = if (lang == AppLanguage.TH) "เลือกรูป" else "Pick image",
                tint = HextechGoldBright,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (lang == AppLanguage.TH) "รูป" else "Image",
                style = MaterialTheme.typography.labelMedium,
                color = HextechGoldBright,
              )
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = {
                if (state.countdownSeconds != null) {
                  coordinator.cancelCountdown()
                } else {
                  onStartCountdownScan()
                }
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor =
                    if (state.countdownSeconds != null) WarningAmber else AdvantageEmerald,
                  contentColor = Color(0xFF03170D),
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("overlay_scan_countdown_button"),
            ) {
              Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text =
                  if (state.countdownSeconds != null) {
                    if (lang == AppLanguage.TH) "ยกเลิก (${state.countdownSeconds})" else "Cancel (${state.countdownSeconds})"
                  } else {
                    if (lang == AppLanguage.TH) "สแกน $countdownSec วิ (ซ่อน)" else "Scan ${countdownSec}s"
                  },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              onClick = onInstantCleanScan,
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(AdvantageEmerald),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_now_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.CameraAlt,
                  contentDescription = if (lang == AppLanguage.TH) "แคปทันที" else "Instant capture",
                  tint = AdvantageEmerald,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
            Surface(
              onClick = onStartLiveCountdownScan,
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(palette.secondary),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_live_coach_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = if (lang == AppLanguage.TH) "สแกนสดเข้า Live Coach" else "Live Coach Scan",
                  tint = palette.secondary,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
            Surface(
              onClick = { launchPhotoPicker() },
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(HextechGold),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_pick_image"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.PhotoLibrary,
                  contentDescription = if (lang == AppLanguage.TH) "เลือกรูป" else "Pick image",
                  tint = HextechGoldBright,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
            Surface(
              onClick = { QuickCaptureService.stopProjection(context) },
              shape = RoundedCornerShape(10.dp),
              color = ThreatCrimson.copy(alpha = 0.14f),
              border = minimalSurfaceBorder(ThreatCrimson),
              modifier = Modifier.size(40.dp).testTag("overlay_scan_stop_projection"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.StopCircle,
                  contentDescription = if (lang == AppLanguage.TH) "ปิดจับภาพ" else "Stop capture",
                  tint = ThreatCrimson,
                  modifier = Modifier.size(17.dp),
                )
              }
            }
          }
        }
      }
    }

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
@Composable
fun OverlayCoachCard(
  state: CoachUiState,
  geminiState: GeminiUiState,
  latestAssistantReply: String?,
  speechState: CoachSpeechState,
  liveState: LiveCoachUiState,
  isQuickCaptureActive: Boolean,
  preferences: UserPreferences,
  onSelectChampion: (ChampionData) -> Unit,
  onSelectLane: (Lane) -> Unit,
  onAskGemini: (String) -> Unit,
  onToggleSpeak: (String, String) -> Unit,
  onStartLiveCountdownScan: () -> Unit,
  onInputFocusChanged: (Boolean) -> Unit = {},
  selectedCoachModelId: String = AiModelCatalog.AUTO_MODEL_ID,
  selectedLiveModelId: String = AiModelCatalog.AUTO_MODEL_ID,
  onSelectCoachModel: (String) -> Unit = {},
  onSelectLiveModel: (String) -> Unit = {},
  onClearLiveError: () -> Unit = {},
) {
  val palette = LocalRiftPalette.current
  val lang = preferences.language
  var subMode by remember { mutableIntStateOf(0) } // 0 = Guide, 1 = AI, 2 = Live
  var showInlinePicker by remember { mutableStateOf(false) }
  var champQuery by remember { mutableStateOf("") }
  var askDraft by remember { mutableStateOf("") }
  var expandFullText by remember { mutableStateOf(false) }

  val activeChamp = state.selectedChampion
  val primarySection = state.offlinePlaybook.firstOrNull()
  val secondSection = state.offlinePlaybook.getOrNull(1)

  val spotlightTitle: String
  val spotlightBody: String
  val accentColor: Color

  when (subMode) {
    1 -> {
      accentColor = palette.secondary
      spotlightTitle =
        when (geminiState) {
          is GeminiUiState.Loading ->
            if (lang == AppLanguage.TH) "กำลังวิเคราะห์คำถาม (${geminiState.modelLabel})..."
            else "Analyzing (${geminiState.modelLabel})..."
          is GeminiUiState.Streaming ->
            if (lang == AppLanguage.TH) "AI โค้ชกำลังตอบ..." else "Streaming Coach..."
          is GeminiUiState.Error ->
            if (lang == AppLanguage.TH) "เชื่อมต่อ AI ไม่สำเร็จ" else "AI Error"
          else ->
            if (lang == AppLanguage.TH) "สรุปแผน AI โค้ช (3 บรรทัด)" else "AI Coach 3-Line Call"
        }
      spotlightBody =
        when (geminiState) {
          is GeminiUiState.Streaming -> geminiState.text
          is GeminiUiState.Error -> geminiState.message
          else ->
            latestAssistantReply?.takeIf { it.isNotBlank() }
              ?: primarySection?.body(lang)
              ?: (if (lang == AppLanguage.TH) "แตะชิปด้านล่างเพื่อถามเทรดเลน ออกของ หรือทีมไฟต์"
              else "Tap a quick prompt below for laning, build, or fight plan.")
        }
    }
    2 -> {
      accentColor = AdvantageEmerald
      spotlightTitle =
        if (liveState.isAnalyzing) {
          if (lang == AppLanguage.TH) "กำลังอ่านภาพเกมสด..." else "Analyzing live screen..."
        } else {
          liveState.analysis?.headline?.takeIf { it.isNotBlank() }
            ?: if (lang == AppLanguage.TH) "Live Vision Coach (ไร้การบัง)" else "Live Vision Coach"
        }
      spotlightBody =
        liveState.errorMessage
          ?: liveState.analysis?.let { a ->
            listOfNotNull(
              a.earlyLanePlan.takeIf { it.isNotBlank() },
              a.recommendedItems.firstOrNull()?.takeIf { it.isNotBlank() }?.let {
                if (lang == AppLanguage.TH) "ไอเทมแนะนำ: $it" else "Next item: $it"
              },
              a.threatAlert.takeIf { it.isNotBlank() }?.let {
                if (lang == AppLanguage.TH) "ระวัง: $it" else "Watch: $it"
              },
            ).joinToString("\n")
          }
          ?: if (lang == AppLanguage.TH) {
            "กดสแกนสดเพื่อนับถอยหลังและซ่อน Bubble/แผง แล้วอ่านสถานการณ์หน้าจอให้อัตโนมัติ"
          } else {
            "Tap Live Scan to countdown & hide overlays cleanly, then receive a 3-line callout."
          }
    }
    else -> {
      accentColor = palette.primaryBright
      spotlightTitle =
        primarySection?.title(lang)
          ?: (activeChamp?.let { "${it.displayName(lang)} • ${if (lang == AppLanguage.TH) state.selectedLane.labelTh else state.selectedLane.labelEn}" }
          ?: if (lang == AppLanguage.TH) "แผนเล่น 3 บรรทัด" else "3-Line Playbook")
      val line1 = primarySection?.body(lang).orEmpty()
      val line2 = secondSection?.body(lang).orEmpty()
      val line3 =
        state.enemyContext.firstOrNull()?.let { enemy ->
          if (lang == AppLanguage.TH) "โฟกัสศัตรู: ระวัง ${enemy.displayName(lang)} ต้นเกมและเก็บสกิลหนี"
          else "Target focus: respect ${enemy.displayName(lang)} spike and hold disengage"
        }.orEmpty()
      spotlightBody =
        listOf(line1, line2, line3)
          .filter { it.isNotBlank() }
          .joinToString("\n")
          .ifBlank {
            if (lang == AppLanguage.TH) "เลือกแชมเปี้ยนด้านบนเพื่อดูแผนเล่น 3 บรรทัด"
            else "Select a champion above for a 3-line tactical summary."
          }
    }
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp).testTag("overlay_coach_card"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Compact Header Strip: Champ•Lane Selector + Mode Pill + TTS Button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        onClick = { showInlinePicker = !showInlinePicker },
        shape = RoundedCornerShape(10.dp),
        color = palette.surface,
        border = minimalSurfaceBorder(),
        modifier = Modifier.weight(1f).testTag("overlay_coach_champ_chip"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          if (activeChamp != null) {
            ChampionCrestAvatar(champion = activeChamp, size = 20.dp)
          }
          Text(
            text =
              "${activeChamp?.displayName(lang) ?: "Champ"} • ${if (lang == AppLanguage.TH) state.selectedLane.labelTh else state.selectedLane.labelEn}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Switch champion",
            tint = palette.textSecondary,
            modifier = Modifier.size(15.dp),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CoachMiniModeChip(
            label = if (lang == AppLanguage.TH) "แผน" else "Tip",
            selected = subMode == 0,
            accent = palette.primaryBright,
            onClick = { subMode = 0 },
            tag = "overlay_coach_mode_guide",
          )
          CoachMiniModeChip(
            label = "AI",
            selected = subMode == 1,
            accent = palette.secondary,
            onClick = { subMode = 1 },
            tag = "overlay_coach_mode_ai",
          )
          CoachMiniModeChip(
            label = if (lang == AppLanguage.TH) "สด" else "Live",
            selected = subMode == 2,
            accent = AdvantageEmerald,
            onClick = { subMode = 2 },
            tag = "overlay_coach_mode_live",
          )
        }
      }

      val isSpeakingThis =
        speechState.isSpeaking && speechState.activeMessageId == "overlay_spotlight"
      Surface(
        onClick = { onToggleSpeak("overlay_spotlight", spotlightBody) },
        shape = CircleShape,
        color = if (isSpeakingThis) palette.primary.copy(alpha = 0.2f) else palette.surfaceHigh,
        border = minimalSurfaceBorder(if (isSpeakingThis) palette.primaryBright else null),
        modifier = Modifier.size(32.dp).testTag("overlay_coach_speak_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              if (isSpeakingThis) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (lang == AppLanguage.TH) "อ่านออกเสียง" else "Speak advice",
            tint = if (isSpeakingThis) palette.primaryBright else palette.secondary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    // 1.5 Quick 1-Tap Lane Selector Strip
    LazyRow(
      modifier = Modifier.fillMaxWidth().testTag("overlay_coach_quick_lane_strip"),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      items(Lane.entries, key = { it.name }) { lane ->
        val sel = lane == state.selectedLane
        val shortLabel =
          when (lane) {
            Lane.BARON -> if (lang == AppLanguage.TH) "บารอน" else "Baron"
            Lane.JUNGLE -> if (lang == AppLanguage.TH) "ป่า" else "JG"
            Lane.MID -> if (lang == AppLanguage.TH) "กลาง" else "Mid"
            Lane.DRAGON -> if (lang == AppLanguage.TH) "มังกร" else "Duo"
            Lane.SUPPORT -> if (lang == AppLanguage.TH) "ซัพ" else "Sup"
          }
        Surface(
          onClick = { onSelectLane(lane) },
          shape = RoundedCornerShape(8.dp),
          color = if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface,
          border = minimalSurfaceBorder(if (sel) palette.primaryBright else null),
          modifier = Modifier.testTag("overlay_coach_quick_lane_${lane.name}"),
        ) {
          Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
            color = if (sel) palette.primaryBright else palette.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Dynamic AI Model Indicator & Quick Switcher
    if (subMode == 1 || subMode == 2) {
      val isLive = subMode == 2
      val activeModelId = if (isLive) selectedLiveModelId else selectedCoachModelId
      val activeSpec = remember(activeModelId) { AiModelCatalog.findById(activeModelId) }
      Surface(
        onClick = {
          val candidates =
            if (isLive) {
              listOf(AiModelCatalog.AUTO_MODEL_ID) +
                state.availableModels.filter { it.supportsVision }.map { it.id }
            } else {
              listOf(AiModelCatalog.AUTO_MODEL_ID) + state.availableModels.map { it.id }
            }.distinct()
          val currentIdx = candidates.indexOf(activeModelId)
          val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % candidates.size else 0
          val nextModelId = candidates[nextIdx]
          if (isLive) onSelectLiveModel(nextModelId) else onSelectCoachModel(nextModelId)
        },
        shape = RoundedCornerShape(8.dp),
        color = palette.surface,
        border = minimalSurfaceBorder(if (isLive) AdvantageEmerald else palette.secondary),
        modifier = Modifier.fillMaxWidth().testTag("overlay_model_switcher_chip"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f, fill = false),
          ) {
            Icon(
              imageVector = if (isLive) Icons.Default.CameraAlt else Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = if (isLive) AdvantageEmerald else palette.secondary,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = if (isLive) "Vision: ${activeSpec.displayName}" else "AI: ${activeSpec.displayName}",
              style = MaterialTheme.typography.labelSmall,
              color = palette.textPrimary,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = if (lang == AppLanguage.TH) "แตะเปลี่ยน" else "Tap switch",
            style = MaterialTheme.typography.labelSmall,
            color = if (isLive) AdvantageEmerald else palette.secondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    // Optional Inline Champion & Lane Selector Drawer (Zero Modal Windows)
    AnimatedVisibility(visible = showInlinePicker) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.primary),
        modifier = Modifier.fillMaxWidth().testTag("overlay_coach_inline_picker"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(Lane.entries, key = { it.name }) { lane ->
              val sel = lane == state.selectedLane
              FilterChip(
                selected = sel,
                onClick = { onSelectLane(lane) },
                label = {
                  Text(
                    text = if (lang == AppLanguage.TH) lane.labelTh else lane.labelEn,
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
                modifier = Modifier.testTag("overlay_coach_lane_${lane.name}"),
              )
            }
          }
          OutlinedTextField(
            value = champQuery,
            onValueChange = { champQuery = it },
            placeholder = {
              Text(
                text = if (lang == AppLanguage.TH) "ค้นหาแชมเปี้ยน..." else "Find champion...",
                style = MaterialTheme.typography.labelSmall,
              )
            },
            leadingIcon = {
              Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { onInputFocusChanged(it.isFocused) },
          )
          val filtered =
            remember(state.allChampions, champQuery, state.selectedLane, state.recentChampionIds) {
              val q = champQuery.trim().lowercase()
              val recentIdx = state.recentChampionIds.withIndex().associate { (idx, id) -> id to idx }
              state.allChampions
                .filter { c ->
                  q.isBlank() || c.nameEn.lowercase().contains(q) || c.nameTh.lowercase().contains(q)
                }
                .sortedWith(
                  compareBy<ChampionData>(
                    { recentIdx[it.id] ?: Int.MAX_VALUE },
                    { if (state.selectedLane in it.lanes) 0 else 1 },
                    { it.nameEn },
                  )
                )
                .take(16)
            }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { champ ->
              Surface(
                onClick = {
                  onSelectChampion(champ)
                  showInlinePicker = false
                },
                shape = RoundedCornerShape(8.dp),
                color =
                  if (champ.id == activeChamp?.id) palette.surfaceHighest
                  else palette.surface,
                border =
                  minimalSurfaceBorder(
                    if (champ.id == activeChamp?.id) palette.primaryBright else null,
                  ),
                modifier = Modifier.testTag("overlay_coach_pick_champ_${champ.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  ChampionCrestAvatar(champion = champ, size = 20.dp)
                  Text(
                    text = champ.displayName(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 2. 3-Line Tactical Spotlight Card (Respects Theme, Font & High-Contrast Settings)
    Surface(
      onClick = { expandFullText = !expandFullText },
      shape = RoundedCornerShape(14.dp),
      color = palette.surface,
      border = minimalSurfaceBorder(accentColor, width = 1.4.dp),
      modifier = Modifier.fillMaxWidth().testTag("overlay_coach_spotlight_card"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = spotlightTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (state.enemyContext.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              state.enemyContext.take(3).forEach { enemy ->
                Box(modifier = Modifier.border(1.dp, ThreatCrimson, CircleShape)) {
                  ChampionCrestAvatar(champion = enemy, size = 18.dp)
                }
              }
            }
          }
        }

        val bodyStyle = MaterialTheme.typography.bodySmall
        Text(
          text = spotlightBody,
          style = bodyStyle.copy(lineHeight = bodyStyle.fontSize * 1.42f),
          color = palette.textPrimary,
          maxLines = if (expandFullText) 12 else 3,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("overlay_coach_spotlight_text"),
        )
      }
    }

    // Live Vision Scan Error Recovery Card
    if (subMode == 2 && liveState.errorMessage != null) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = ThreatCrimson.copy(alpha = 0.14f),
        border = minimalSurfaceBorder(ThreatCrimson),
        modifier = Modifier.fillMaxWidth().testTag("overlay_live_error_card"),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = liveState.errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = ThreatCrimson,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              onClick = {
                onClearLiveError()
                onStartLiveCountdownScan()
              },
              shape = RoundedCornerShape(8.dp),
              color = AdvantageEmerald,
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = if (lang == AppLanguage.TH) "ลองสแกนใหม่" else "Retry Scan",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF03170D),
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(vertical = 6.dp),
              )
            }
            Surface(
              onClick = {
                onSelectLiveModel(AiModelCatalog.AUTO_MODEL_ID)
                onClearLiveError()
              },
              shape = RoundedCornerShape(8.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(palette.secondary),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = if (lang == AppLanguage.TH) "สลับเป็น Auto" else "Use Auto",
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(vertical = 6.dp),
              )
            }
          }
        }
      }
    }

    // 3. Mode-Specific Quick Controls (1-Tap Prompts / Compact Input / Live Countdown Scan)
    if (subMode == 2) {
      Button(
        onClick = onStartLiveCountdownScan,
        enabled = isQuickCaptureActive && !liveState.isAnalyzing,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = AdvantageEmerald,
            contentColor = Color(0xFF03170D),
          ),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("overlay_coach_live_scan_button"),
      ) {
        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text =
            if (!isQuickCaptureActive) {
              if (lang == AppLanguage.TH) "เปิดสิทธิ์จับภาพในแท็บ 'สแกน' ก่อน" else "Enable Capture in Scan Tab"
            } else if (lang == AppLanguage.TH) {
              "สแกนสด ${preferences.overlayCountdownSeconds.coerceAtLeast(1)} วิ (ซ่อนอัตโนมัติ)"
            } else {
              "Live Clean Scan (${preferences.overlayCountdownSeconds.coerceAtLeast(1)}s)"
            },
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    } else {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(state.quickPrompts.take(5), key = { _, p -> p.id }) { idx, prompt ->
          Surface(
            onClick = {
              subMode = 1
              onAskGemini(prompt.fullQuestion)
            },
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceHigh,
            border = minimalSurfaceBorder(palette.secondary),
            modifier = Modifier.testTag("overlay_coach_prompt_$idx"),
          ) {
            Text(
              text = prompt.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = palette.secondary,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      if (subMode == 1) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          OutlinedTextField(
            value = askDraft,
            onValueChange = { askDraft = it },
            placeholder = {
              Text(
                text = if (lang == AppLanguage.TH) "ถามโค้ชสั้นๆ..." else "Quick ask...",
                style = MaterialTheme.typography.labelSmall,
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions =
              KeyboardActions(
                onSend = {
                  val q = askDraft.trim()
                  if (q.isNotEmpty()) {
                    onAskGemini(q)
                    askDraft = ""
                  }
                }
              ),
            modifier =
              Modifier.weight(1f)
                .testTag("overlay_coach_quick_input")
                .onFocusChanged { onInputFocusChanged(it.isFocused) },
          )
          IconButton(
            onClick = {
              val q = askDraft.trim()
              if (q.isNotEmpty()) {
                onAskGemini(q)
                askDraft = ""
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("overlay_coach_send_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send",
              tint = palette.secondary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CoachMiniModeChip(
  label: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  tag: String,
) {
  val palette = LocalRiftPalette.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(7.dp),
    color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
    modifier = Modifier.padding(2.dp).testTag(tag),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) accent else palette.textSecondary,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
    )
  }
}

private enum class OverlayQuickEnemyPreset(
  val labelTh: String,
  val labelEn: String,
  val enemyIds: List<String>,
) {
  HEAL_BURST("ฮีลหนัก + เบิร์ส", "Heal + Burst", listOf("aatrox", "sylas", "zed", "jinx", "soraka")),
  TANK_CC("แทงค์ + CC", "Tank + CC", listOf("dr_mundo", "rammus", "yasuo", "kalista", "leona")),
  AP_BURST("เบิร์สเวทหนัก", "Heavy AP", listOf("malphite", "evelynn", "syndra", "kaisa", "lux")),
}

/**
 * Tab 3 (Bubble-Tailored): Enemy Threat Crest Strip + 3-Line Counter Callout + 6-Slot Build Icon Row
 * with inline 2-line tooltip (zero nested modal dialogs).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverlayCounterBuildCard(
  state: AnalyzerUiState,
  preferences: UserPreferences,
  onToggleEnemy: (String) -> Unit,
  onApplyPresetEnemies: (List<String>) -> Unit,
  onClearEnemies: () -> Unit,
  onAskCoach: () -> Unit,
  onInputFocusChanged: (Boolean) -> Unit = {},
  draftReport: com.riftwise.app.domain.DraftAnalysisReport? = null,
) {
  val palette = LocalRiftPalette.current
  val lang = preferences.language

  var focusedEnemyId by remember(state.enemyMatchups) {
    mutableStateOf(state.enemyMatchups.firstOrNull()?.enemy?.id)
  }
  var showEnemyPicker by remember { mutableStateOf(false) }
  var enemySearch by remember { mutableStateOf("") }
  var inspectedItem by remember { mutableStateOf<ItemData?>(null) }
  var inspectedNote by remember { mutableStateOf("") }
  var inspectedRune by remember { mutableStateOf<RuneData?>(null) }
  var inspectedSpell by remember { mutableStateOf<SpellData?>(null) }

  val focusedMatchup =
    state.enemyMatchups.firstOrNull { it.enemy.id == focusedEnemyId }
      ?: state.highestThreat
      ?: state.enemyMatchups.firstOrNull()

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(12.dp)
        .testTag("overlay_counter_card"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Enemy Threat Strip + "+ศัตรู" Toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        onClick = { showEnemyPicker = !showEnemyPicker },
        shape = RoundedCornerShape(10.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.primary),
        modifier = Modifier.testTag("overlay_counter_pick_enemy_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = palette.primaryBright,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text =
              if (state.selectedEnemies.isEmpty()) {
                if (lang == AppLanguage.TH) "ใส่ศัตรู" else "Enemies"
              } else {
                "${state.selectedEnemies.size}/5"
              },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = palette.primaryBright,
          )
        }
      }

      if (state.enemyMatchups.isEmpty()) {
        Text(
          text =
            if (lang == AppLanguage.TH) "แตะ '+ใส่ศัตรู' หรือสแกนทีมตรงข้ามเพื่อปรับไอเทม"
            else "Tap '+Enemies' or scan opponents to adapt build",
          style = MaterialTheme.typography.labelSmall,
          color = palette.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      } else {
        LazyRow(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          items(state.enemyMatchups, key = { it.enemy.id }) { m ->
            val selected = m.enemy.id == focusedMatchup?.enemy?.id
            val borderTint =
              when (m.verdict) {
                LaneDifficulty.HARD -> ThreatCrimson
                LaneDifficulty.SKILL,
                LaneDifficulty.EVEN -> WarningAmber
                LaneDifficulty.EASY -> AdvantageEmerald
              }
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .border(
                    width = if (selected) 2.2.dp else 1.2.dp,
                    color = if (selected) palette.primaryBright else borderTint,
                    shape = CircleShape,
                  )
                  .clickable { focusedEnemyId = m.enemy.id }
                  .padding(1.5.dp)
                  .testTag("overlay_counter_enemy_${m.enemy.id}"),
            ) {
              ChampionCrestAvatar(champion = m.enemy, size = 28.dp)
            }
          }
        }
      }
    }

    // Inline Compact Enemy Picker & Team Presets (Zero Bottom Sheets)
    AnimatedVisibility(visible = showEnemyPicker) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(),
        modifier = Modifier.fillMaxWidth().testTag("overlay_counter_inline_drawer"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            OverlayQuickEnemyPreset.entries.forEach { preset ->
              Surface(
                onClick = {
                  onApplyPresetEnemies(preset.enemyIds)
                  showEnemyPicker = false
                },
                shape = RoundedCornerShape(8.dp),
                color = palette.surfaceHighest,
                border = minimalSurfaceBorder(palette.secondary),
                modifier = Modifier.testTag("overlay_counter_preset_${preset.name}"),
              ) {
                Text(
                  text = if (lang == AppLanguage.TH) preset.labelTh else preset.labelEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.secondary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
              }
            }
            if (state.selectedEnemies.isNotEmpty()) {
              Surface(
                onClick = {
                  onClearEnemies()
                  showEnemyPicker = false
                },
                shape = RoundedCornerShape(8.dp),
                color = ThreatCrimson.copy(alpha = 0.14f),
                border = minimalSurfaceBorder(ThreatCrimson),
              ) {
                Text(
                  text = if (lang == AppLanguage.TH) "ล้าง" else "Clear",
                  style = MaterialTheme.typography.labelSmall,
                  color = ThreatCrimson,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
              }
            }
          }

          OutlinedTextField(
            value = enemySearch,
            onValueChange = { enemySearch = it },
            placeholder = {
              Text(
                text = if (lang == AppLanguage.TH) "เพิ่มศัตรูรายตัว..." else "Toggle enemy...",
                style = MaterialTheme.typography.labelSmall,
              )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { onInputFocusChanged(it.isFocused) },
          )
          val filteredEnemies =
            remember(state.allChampions, state.selectedChampion, enemySearch) {
              val q = enemySearch.trim().lowercase()
              state.allChampions
                .filter { it.id != state.selectedChampion?.id }
                .filter { q.isBlank() || it.nameEn.lowercase().contains(q) || it.nameTh.lowercase().contains(q) }
                .take(10)
            }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(filteredEnemies, key = { "pick_${it.id}" }) { champ ->
              val picked = state.selectedEnemies.any { it.id == champ.id }
              Surface(
                onClick = { onToggleEnemy(champ.id) },
                shape = RoundedCornerShape(8.dp),
                color = if (picked) ThreatCrimson.copy(alpha = 0.2f) else palette.surface,
                border = minimalSurfaceBorder(if (picked) ThreatCrimson else null),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  ChampionCrestAvatar(champion = champ, size = 18.dp)
                  Text(
                    text = champ.displayName(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 2. 3-Line Counter Callout Card
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = palette.surface,
      border = minimalSurfaceBorder(if (focusedMatchup != null) ThreatCrimson else null, width = 1.4.dp),
      modifier = Modifier.fillMaxWidth().testTag("overlay_counter_summary_card"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (focusedMatchup != null) {
          val line1 =
            "${focusedMatchup.enemy.displayName(lang)} • ${if (lang == AppLanguage.TH) focusedMatchup.verdict.labelTh else focusedMatchup.verdict.labelEn} (${focusedMatchup.dangerAbilities(lang)})"
          val line2 = focusedMatchup.tacticalTip(lang)
          val line3 =
            if (lang == AppLanguage.TH) "จังหวะระวัง: ${focusedMatchup.keySpike(lang)}"
            else "Spike: ${focusedMatchup.keySpike(lang)}"
          Text(
            text = line1,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = WarningAmber,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "$line2\n$line3",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        } else {
          val myChampName =
            state.selectedChampion?.displayName(lang) ?: (if (lang == AppLanguage.TH) "ตัวหลัก" else "Champion")
          val adaptLine =
            state.smartBuild?.buildDiff?.let {
              if (lang == AppLanguage.TH) it.adaptationHeadlineTh else it.adaptationHeadlineEn
            } ?: ""
          Text(
            text =
              if (lang == AppLanguage.TH) "บิลด์มาตรฐาน: $myChampName"
              else "Core Loadout: $myChampName",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = palette.primaryBright,
            maxLines = 1,
          )
          Text(
            text =
              adaptLine.ifBlank {
                if (lang == AppLanguage.TH) {
                  "ใส่รายชื่อศัตรูด้านบน หรือสแกนหน้าจอเพื่อให้ระบบสลับไอเทมแก้ทางให้อัตโนมัติ"
                } else {
                  "Pick enemies above or run Clean Scan to adapt counter items automatically."
                }
              },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // 3. 6-Slot Build Icon Row + Rune & Spell Badges + Inline 2-Line Tooltip
    val build = state.smartBuild
    if (build != null) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(HextechGold),
        modifier = Modifier.fillMaxWidth().testTag("overlay_counter_build_strip"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(11.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text =
                if (lang == AppLanguage.TH) "ไอเทมแนะนำ (แตะไอคอนดูเหตุผล)"
                else "Counter Build (Tap icon)",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = HextechGoldBright,
            )
            Surface(
              onClick = onAskCoach,
              shape = RoundedCornerShape(8.dp),
              color = palette.surfaceHighest,
              border = minimalSurfaceBorder(palette.secondary),
              modifier = Modifier.testTag("overlay_counter_ask_coach_button"),
            ) {
              Text(
                text = if (lang == AppLanguage.TH) "ถามโค้ช" else "Ask AI",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.secondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          val entries =
            remember(build) {
              buildList {
                add(build.recommendedBoots)
                add(build.recommendedEnchant)
                addAll(build.prioritizedItems.take(4))
              }.distinctBy { it.item.id }
            }

          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("overlay_counter_build_row"),
          ) {
            items(entries, key = { it.item.id }) { entry ->
              ItemIconSlot(
                item = entry.item,
                size = 38.dp,
                accentColor =
                  when {
                    inspectedItem?.id == entry.item.id -> palette.primaryBright
                    entry.isAdapted -> HextechGold
                    else -> palette.outline
                  },
                showCost = false,
                showName = false,
                language = lang,
                modifier = Modifier.testTag("overlay_build_item_${entry.item.id}"),
                onClick = {
                  inspectedRune = null
                  inspectedSpell = null
                  inspectedItem = entry.item
                  inspectedNote = entry.reason(lang)
                },
              )
            }
            build.keystone?.let { rune ->
              item(key = "rune_${rune.id}") {
                RuneIconSlot(
                  rune = rune,
                  size = 36.dp,
                  showLabel = false,
                  language = lang,
                  modifier = Modifier.testTag("overlay_build_rune_${rune.id}"),
                  onClick = {
                    inspectedItem = null
                    inspectedSpell = null
                    inspectedRune = rune
                    inspectedNote = rune.desc(lang)
                  },
                )
              }
            }
            items(build.spells.take(2), key = { "spell_${it.id}" }) { spell ->
              SpellIconSlot(
                spell = spell,
                size = 34.dp,
                showLabel = false,
                language = lang,
                modifier = Modifier.testTag("overlay_build_spell_${spell.id}"),
                onClick = {
                  inspectedItem = null
                  inspectedRune = null
                  inspectedSpell = spell
                  inspectedNote = spell.desc(lang)
                },
              )
            }
          }

          // Inline 2-Line Tooltip Banner (No modal window needed)
          val activeTitle =
            when {
              inspectedItem != null ->
                "${inspectedItem!!.displayName(lang)} • ${inspectedItem!!.cost}g"
              inspectedRune != null -> inspectedRune!!.displayName(lang)
              inspectedSpell != null ->
                listOfNotNull(
                  inspectedSpell!!.displayName(lang),
                  inspectedSpell!!.cooldownNote.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
              else -> null
            }
          if (activeTitle != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHighest,
              border = minimalSurfaceBorder(palette.primary),
              modifier = Modifier.fillMaxWidth().testTag("overlay_counter_item_tooltip"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = activeTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = inspectedNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(
                  onClick = {
                    inspectedItem = null
                    inspectedRune = null
                    inspectedSpell = null
                  },
                  modifier = Modifier.size(24.dp),
                ) {
                  Icon(
                    Icons.Default.Close,
                    contentDescription = "Close tooltip",
                    tint = palette.textMuted,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    // 4. Compact Counter Picks by Lane & Teamfight/Missing-Role Picks
    if (
      draftReport != null &&
        (draftReport.laneCounterPicks.isNotEmpty() || draftReport.teamNeedPicks.isNotEmpty())
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(SkillViolet),
        modifier = Modifier.fillMaxWidth().testTag("overlay_counter_picks_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(11.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (draftReport.laneCounterPicks.isNotEmpty()) {
            Text(
              text =
                if (lang == AppLanguage.TH) "ตัวแก้ทางศัตรู (แยกตามเลน)"
                else "Lane Counters",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = ThreatCrimson,
            )
            draftReport.laneCounterPicks.forEach { group ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text =
                    when (group.lane) {
                      Lane.BARON -> if (lang == AppLanguage.TH) "บารอน" else "Baron"
                      Lane.JUNGLE -> if (lang == AppLanguage.TH) "ป่า" else "JG"
                      Lane.MID -> if (lang == AppLanguage.TH) "กลาง" else "Mid"
                      Lane.DRAGON -> if (lang == AppLanguage.TH) "มังกร" else "Duo"
                      Lane.SUPPORT -> if (lang == AppLanguage.TH) "ซัพ" else "Sup"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = HextechGold,
                  modifier = Modifier.width(38.dp),
                )
                ChampionCrestAvatar(champion = group.targetEnemy, size = 18.dp)
                Text(
                  text = "➔",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textMuted,
                )
                LazyRow(
                  modifier = Modifier.weight(1f),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  items(group.counters, key = { "ov_cnt_${group.lane.name}_${it.champion.id}" }) { c ->
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = AdvantageEmerald.copy(alpha = 0.14f),
                      border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.5f)),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        ChampionCrestAvatar(champion = c.champion, size = 16.dp)
                        Text(
                          text = c.champion.displayName(lang),
                          style = MaterialTheme.typography.labelSmall,
                          color = palette.textPrimary,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          if (draftReport.teamNeedPicks.isNotEmpty()) {
            Text(
              text =
                if (lang == AppLanguage.TH) "ตัวทีมไฟต์ / เติมจุดที่ทีมขาด"
                else "Teamfight & Missing-Role Picks",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = SkillViolet,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(draftReport.teamNeedPicks, key = { "ov_need_${it.champion.id}" }) { pick ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = palette.surface,
                  border = minimalSurfaceBorder(SkillViolet.copy(alpha = 0.55f)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    ChampionCrestAvatar(champion = pick.champion, size = 20.dp)
                    Column {
                      Text(
                        text = pick.champion.displayName(lang),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                      )
                      Text(
                        text = pick.reason(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = SkillViolet,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
