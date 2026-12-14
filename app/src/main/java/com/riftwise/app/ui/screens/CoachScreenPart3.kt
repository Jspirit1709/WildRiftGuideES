package com.riftwise.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.ai.AiModelCatalog
import com.riftwise.app.ai.AiProviderId
import com.riftwise.app.ai.CoachErrorKind
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppFontPreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.Lane
import com.riftwise.app.ui.components.AiEngineControlStrip
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.ChampionPickerBottomSheet
import com.riftwise.app.ui.components.CoachAppearanceQuickSheet
import com.riftwise.app.ui.components.CoachFormattedAdviceBody
import com.riftwise.app.ui.components.FreeApiKeysBottomSheet
import com.riftwise.app.ui.components.ModelPickerBottomSheet
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.RiftThemePalette
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.CoachChatMessage
import com.riftwise.app.ui.viewmodel.CoachPromptCategory
import com.riftwise.app.ui.viewmodel.CoachUiState
import com.riftwise.app.ui.viewmodel.GeminiUiState
import com.riftwise.app.ui.viewmodel.LiveCoachUiState
import com.riftwise.app.ui.viewmodel.ProviderKeyTestState
import kotlinx.coroutines.launch


@Composable
internal fun CompactModeSegment(
  selected: Boolean,
  label: String,
  showIcon: Boolean,
  icon: ImageVector,
  iconSize: androidx.compose.ui.unit.Dp,
  accentColor: Color,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = if (selected) palette.surfaceHigh else Color.Transparent,
    border = minimalSurfaceBorder(if (selected) accentColor else null),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (showIcon) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (selected) accentColor else palette.textMuted,
          modifier = Modifier.size(iconSize),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) accentColor else palette.textMuted,
        maxLines = 1,
      )
    }
  }
}

@Composable
internal fun AdviceSpotlightCard(
  cardId: String,
  accentColor: Color,
  badgeText: String,
  cachedBadgeText: String? = null,
  title: String?,
  body: String,
  compact: Boolean,
  language: AppLanguage,
  isSpeaking: Boolean,
  onToggleSpeak: (() -> Unit)? = null,
  onCopy: (() -> Unit)? = null,
  onRefresh: (() -> Unit)? = null,
) {
  val palette = LocalRiftPalette.current
  val prefs = LocalUserPrefs.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val actionIconSize = if (compactIcons) 16.dp else 21.dp
  val speakIconSize = if (compactIcons) 18.dp else 22.dp
  val borderStroke =
    when {
      isSpeaking -> BorderStroke(1.25.dp, palette.primaryBright.copy(alpha = 0.85f))
      prefs.highContrastCards -> BorderStroke(1.4.dp, palette.outlineHighContrast)
      else -> null
    }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = palette.surface,
    tonalElevation = 0.dp,
    border = borderStroke,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
      Box(
        modifier =
          Modifier.width(3.dp)
            .fillMaxHeight()
            .background(if (isSpeaking) palette.primaryBright else accentColor.copy(alpha = 0.85f))
      )
      Column(
        modifier = Modifier.weight(1f).padding(if (compact) 11.dp else 15.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(accentColor),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accentColor))
                Text(
                  text = badgeText,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = accentColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (!cachedBadgeText.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = palette.surfaceHigh,
                border = minimalSurfaceBorder(AdvantageEmerald),
                modifier = Modifier.testTag("coach_cached_badge_$cardId"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = AdvantageEmerald,
                    modifier = Modifier.size(if (compactIcons) 11.dp else 14.dp),
                  )
                  Text(
                    text = cachedBadgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AdvantageEmerald,
                    maxLines = 1,
                  )
                }
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (onRefresh != null) {
              IconButton(
                onClick = onRefresh,
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("coach_refresh_button_$cardId"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription =
                    if (language == AppLanguage.TH) "ถาม AI สดใหม่ (ข้ามแคช)"
                    else "Ask fresh (bypass cache)",
                  tint = palette.textSecondary,
                  modifier = Modifier.size(actionIconSize),
                )
              }
            }
            if (onToggleSpeak != null) {
              IconButton(
                onClick = onToggleSpeak,
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("coach_speak_button_$cardId"),
              ) {
                Icon(
                  imageVector =
                    if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription =
                    if (isSpeaking) {
                      if (language == AppLanguage.TH) "หยุดอ่านเสียง" else "Stop speaking"
                    } else {
                      if (language == AppLanguage.TH) "ฟังเสียงอ่านคำตอบ" else "Listen to advice"
                    },
                  tint = if (isSpeaking) palette.primaryBright else accentColor,
                  modifier = Modifier.size(speakIconSize),
                )
              }
            }
            if (onCopy != null) {
              IconButton(
                onClick = onCopy,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = "Copy advice",
                  tint = palette.textSecondary,
                  modifier = Modifier.size(actionIconSize),
                )
              }
            }
          }
        }

        if (!title.isNullOrBlank()) {
          Text(
            text = title,
            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor,
          )
        }

        CoachFormattedAdviceBody(
          rawText = body,
          accentColor = accentColor,
          compact = compact,
        )
      }
    }
  }
}

internal fun phaseAccentColor(index: Int, palette: RiftThemePalette): Color =
  when (index) {
    0 -> palette.primary
    1 -> palette.secondary
    else -> AdvantageEmerald
  }
