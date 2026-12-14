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

