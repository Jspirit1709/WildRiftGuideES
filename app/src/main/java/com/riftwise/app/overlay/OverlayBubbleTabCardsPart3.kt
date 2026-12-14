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

