package com.riftwise.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.ai.CoachSpeechState
import com.riftwise.app.ai.LiveScreenPhase
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.LiveCoachUiState



      // Early Game Plan & Threat Alert
      if (analysis.earlyLanePlan.isNotBlank() || analysis.threatAlert.isNotBlank()) {
        item(key = "live_early_plan_card") {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.surface,
            border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("coach_live_early_card"),
          ) {
            Column(
              modifier = Modifier.padding(if (isCompactHeight) 12.dp else 16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (analysis.earlyLanePlan.isNotBlank()) {
                Text(
                  text =
                    if (language == AppLanguage.TH) "แผนยืนเลนต้นเกมกับคู่ต่อสู้"
                    else "Early Laning Plan",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = AdvantageEmerald,
                )
                val planBodyStyle = MaterialTheme.typography.bodyMedium
                Text(
                  text = analysis.earlyLanePlan,
                  style = planBodyStyle.copy(lineHeight = planBodyStyle.fontSize * 1.46f),
                  color = palette.textPrimary,
                )
              }

              if (analysis.threatAlert.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = palette.surfaceHigh,
                  border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.55f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      Icons.Default.Warning,
                      contentDescription = null,
                      tint = ThreatCrimson,
                      modifier = Modifier.size(btnIconSize),
                    )
                    Text(
                      text = analysis.threatAlert,
                      style = MaterialTheme.typography.bodySmall,
                      color = palette.textPrimary,
                    )
                  }
                }
              }

              // Quick jump to synced 1v5 or Draft
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onOpenAnalyzer,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(btnIconSize))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (language == AppLanguage.TH) "เปิด 1v5" else "Open 1v5",
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
                OutlinedButton(
                  onClick = onOpenDraft,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(btnIconSize))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (language == AppLanguage.TH) "เปิด Draft" else "Open Draft",
                    style = MaterialTheme.typography.labelMedium,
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

