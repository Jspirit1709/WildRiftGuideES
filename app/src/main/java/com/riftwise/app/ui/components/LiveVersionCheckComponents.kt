package com.riftwise.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.remote.LiveVersionCheckState
import com.riftwise.app.data.remote.OfficialPatchParser
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.HextechOutline
import com.riftwise.app.ui.theme.HextechSurface
import com.riftwise.app.ui.theme.HextechSurfaceHigh
import com.riftwise.app.ui.theme.TextMutedLight
import com.riftwise.app.ui.theme.ThreatCrimson


/**
 * Minimal Version Check control requested by user: ONLY a Check button ("ตรวจสอบ") + Red/Green status LED.
 */
@Composable
fun TopBarVersionCheckPill(
  state: LiveVersionCheckState,
  language: AppLanguage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isOutdated =
    when (state) {
      is LiveVersionCheckState.Outdated,
      is LiveVersionCheckState.Error -> true
      is LiveVersionCheckState.Idle -> {
        val known = state.lastKnownOfficialPatch
        !known.isNullOrBlank() &&
          OfficialPatchParser.comparePatchVersions(known, state.appPatch) > 0
      }
      else -> false
    }
  val isMatched =
    when (state) {
      is LiveVersionCheckState.Matched -> true
      is LiveVersionCheckState.Idle -> {
        val known = state.lastKnownOfficialPatch
        !known.isNullOrBlank() &&
          OfficialPatchParser.comparePatchVersions(known, state.appPatch) <= 0
      }
      else -> false
    }

  val targetLedColor =
    when {
      state is LiveVersionCheckState.Checking -> ArcaneCyan
      isOutdated -> ThreatCrimson
      isMatched -> AdvantageEmerald
      else -> TextMutedLight
    }
  val ledColor by animateColorAsState(targetValue = targetLedColor, label = "version_led")
  val borderStroke =
    com.riftwise.app.ui.theme.minimalSurfaceBorder(
      accentColor =
        when {
          isOutdated -> ThreatCrimson
          isMatched -> AdvantageEmerald
          else -> null
        }
    )

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(999.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = borderStroke,
    modifier = modifier.minimumInteractiveComponentSize().testTag("topbar_version_check_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (state is LiveVersionCheckState.Checking) {
        CircularProgressIndicator(
          modifier = Modifier.size(10.dp).testTag("topbar_version_led"),
          strokeWidth = 1.6.dp,
          color = ArcaneCyan,
        )
      } else {
        Box(
          modifier =
            Modifier.size(8.dp)
              .clip(CircleShape)
              .background(ledColor)
              .testTag("topbar_version_led")
        )
      }
      Text(
        text = if (language == AppLanguage.TH) "ตรวจสอบ" else "Check",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color =
          when {
            isOutdated -> ThreatCrimson
            isMatched -> AdvantageEmerald
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
