package com.riftwise.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.PatchChangeType
import com.riftwise.app.data.model.PatchSnapshotSummary
import com.riftwise.app.data.remote.LiveVersionCheckState
import com.riftwise.app.data.remote.OtaCheckStatus
import com.riftwise.app.data.validation.ValidationResult
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.ProvideSafeTextToolbar
import com.riftwise.app.ui.components.TopBarVersionCheckPill
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.HomeUiState
import com.riftwise.app.ui.viewmodel.PatchActionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale



              if (patchSnapshots.isNotEmpty()) {
                val latest = patchSnapshots.first()
                val timeStr =
                  SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(latest.createdAt))
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.fillMaxWidth().testTag("ota_rollback_card"),
                ) {
                  Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                        Text(
                          text = "Rollback: Patch ${latest.patchVersion}",
                          style = MaterialTheme.typography.labelLarge,
                          color = WarningAmber,
                        )
                      }
                      Text(
                        text = "$timeStr • ${latest.sourceLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    OutlinedButton(
                      onClick = onRollbackToPreviousPatch,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("ota_rollback_button"),
                    ) {
                      Text(if (lang == AppLanguage.TH) "ย้อนกลับ" else "Rollback")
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

    PatchDetailSheetType.TOOLS -> {
      com.riftwise.app.ui.components.AdaptiveModalSheet(
        onDismissRequest = { activeSheet = null },
        containerColor = palette.surface,
      ) {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("patch_tools_sheet"),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            HextechCard(accentColor = ArcaneCyan) {
              Text(text = strings.patchImportTitle, style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.height(8.dp))
              Button(
                onClick = { launchOpenJson(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("import_patch_json_button"),
              ) {
                Icon(Icons.Default.FileOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.importJsonButton)
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onVerifyIntegrity,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("verify_db_integrity_button"),
                ) {
                  Icon(Icons.Default.Verified, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.validateDbButton)
                }
                OutlinedButton(
                  onClick = onResetSeed,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("reset_seed_button"),
                ) {
                  Icon(Icons.Default.Restore, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.resetSeedButton)
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedButton(
                onClick = { showSampleSchema = !showSampleSchema },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
              ) {
                Text(strings.sampleJsonButton)
              }
              if (showSampleSchema) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(color = MaterialTheme.colorScheme.background, shape = MaterialTheme.shapes.small) {
                  Text(
                    text = sampleSchemaJson,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
              when (actionStatus) {
                PatchActionStatus.Idle -> Unit
                PatchActionStatus.Working -> {
                  Spacer(modifier = Modifier.height(10.dp))
                  CircularProgressIndicator()
                }
                is PatchActionStatus.Message -> {
                  Spacer(modifier = Modifier.height(10.dp))
                  Surface(
                    color = if (actionStatus.isError) ThreatCrimson.copy(alpha = 0.16f) else AdvantageEmerald.copy(alpha = 0.16f),
                    shape = MaterialTheme.shapes.small,
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (actionStatus.isError) ThreatCrimson else AdvantageEmerald,
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(text = actionStatus.text, style = MaterialTheme.typography.bodySmall)
                    }
                  }
                }
              }
              validationResult?.warnings?.takeIf { it.isNotEmpty() }?.let { warnings ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Warnings: ${warnings.joinToString("; ")}",
                  style = MaterialTheme.typography.bodySmall,
                  color = WarningAmber,
                )
              }
            }
          }
        }
      }
    }

    null -> Unit
  }
}
