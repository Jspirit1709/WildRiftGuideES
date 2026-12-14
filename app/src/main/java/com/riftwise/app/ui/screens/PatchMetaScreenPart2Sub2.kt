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



  when (activeSheet) {
    PatchDetailSheetType.NOTES -> {
      com.riftwise.app.ui.components.AdaptiveModalSheet(
        onDismissRequest = { activeSheet = null },
        containerColor = palette.surface,
      ) {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("patch_notes_detail_sheet"),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Text(
              text = if (lang == AppLanguage.TH) "รายละเอียดแพทช์ทั้งหมด" else "Patch Notes History",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = HextechGoldBright,
            )
          }
          items(homeState.allPatchNotes, key = { it.version }) { patch ->
            HextechCard {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Patch ${patch.version}",
                  style = MaterialTheme.typography.titleMedium,
                  color = if (patch.isActive) HextechGold else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${patch.releaseDate} • ${patch.sourceLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (lang == AppLanguage.TH) patch.headlineTh else patch.headlineEn,
                style = MaterialTheme.typography.titleSmall,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (lang == AppLanguage.TH) patch.summaryTh else patch.summaryEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(8.dp))
              patch.changes.forEach { entry ->
                val color =
                  when (entry.changeType) {
                    PatchChangeType.NEW -> HextechGold
                    PatchChangeType.BUFF -> AdvantageEmerald
                    PatchChangeType.NERF -> ThreatCrimson
                    PatchChangeType.ADJUST -> WarningAmber
                  }
                Text(
                  text =
                    "• [${if (lang == AppLanguage.TH) entry.changeType.labelTh else entry.changeType.labelEn}] ${entry.targetName}: ${if (lang == AppLanguage.TH) entry.detailTh else entry.detailEn}",
                  style = MaterialTheme.typography.bodySmall,
                  color = color,
                  modifier = Modifier.padding(vertical = 2.dp),
                )
              }
            }
          }
        }
      }
    }

    PatchDetailSheetType.OTA -> {
      com.riftwise.app.ui.components.AdaptiveModalSheet(
        onDismissRequest = { activeSheet = null },
        containerColor = palette.surface,
      ) {
        ProvideSafeTextToolbar {
        val sheetFocusManager = LocalFocusManager.current
        val sheetToolbar = LocalTextToolbar.current
        var repoSlugInput by remember { mutableStateOf(homeState.preferences.otaRepoSlug) }
        var pubKeyInput by remember { mutableStateOf(homeState.preferences.otaPublicKeyBase64) }
        var autoCheckEnabled by remember(homeState.preferences.autoCheckOtaOnLaunch) {
          mutableStateOf(homeState.preferences.autoCheckOtaOnLaunch)
        }
        LaunchedEffect(homeState.preferences.otaRepoSlug, homeState.preferences.otaPublicKeyBase64) {
          if (repoSlugInput.isBlank() && homeState.preferences.otaRepoSlug.isNotBlank()) {
            repoSlugInput = homeState.preferences.otaRepoSlug
          }
          if (pubKeyInput.isBlank() && homeState.preferences.otaPublicKeyBase64.isNotBlank()) {
            pubKeyInput = homeState.preferences.otaPublicKeyBase64
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("patch_ota_config_sheet"),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            HextechCard(accentColor = AdvantageEmerald, modifier = Modifier.testTag("ota_config_card")) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = AdvantageEmerald)
                Text(
                  text =
                    if (lang == AppLanguage.TH) "OTA Patch Pack (GitHub Releases + ECDSA)"
                    else "Signed OTA Patch Pack (GitHub Releases)",
                  style = MaterialTheme.typography.titleMedium,
                  color = AdvantageEmerald,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedTextField(
                value = repoSlugInput,
                onValueChange = { repoSlugInput = it },
                label = { Text("GitHub Repo (owner/repo)") },
                placeholder = { Text("your-org/wild-rift-patches") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ota_repo_input"),
              )
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedTextField(
                value = pubKeyInput,
                onValueChange = { pubKeyInput = it },
                label = { Text("ECDSA P-256 Public Key (Base64 / PEM)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("ota_pubkey_input"),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    if (lang == AppLanguage.TH) "เช็คอัปเดตอัตโนมัติตอนเปิดแอป"
                    else "Auto-check OTA on app launch",
                  style = MaterialTheme.typography.bodySmall,
                )
                Switch(
                  checked = autoCheckEnabled,
                  onCheckedChange = { checked ->
                    autoCheckEnabled = checked
                    onSaveOtaConfig(repoSlugInput, pubKeyInput, checked)
                  },
                  modifier = Modifier.testTag("ota_auto_check_switch"),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    sheetToolbar.hide()
                    sheetFocusManager.clearFocus(force = true)
                    onSaveOtaConfig(repoSlugInput, pubKeyInput, autoCheckEnabled)
                  },
                  modifier = Modifier.weight(0.9f).minimumInteractiveComponentSize().testTag("ota_save_config_button"),
                ) {
                  Text(if (lang == AppLanguage.TH) "บันทึกค่า" else "Save")
                }
                Button(
                  onClick = {
                    sheetToolbar.hide()
                    sheetFocusManager.clearFocus(force = true)
                    onSaveOtaConfig(repoSlugInput, pubKeyInput, autoCheckEnabled)
                    onCheckOtaUpdates(repoSlugInput, pubKeyInput)
                  },
                  modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize().testTag("ota_check_button"),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = AdvantageEmerald,
                      contentColor = Color(0xFF031810),
                    ),
                ) {
                  Text(
                    text = if (lang == AppLanguage.TH) "เช็คอัปเดต OTA" else "Check OTA",
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              when (otaStatus) {
                OtaCheckStatus.Idle -> Unit
                OtaCheckStatus.Checking -> {
                  Spacer(modifier = Modifier.height(10.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                      text =
                        if (lang == AppLanguage.TH) "กำลังโหลดและตรวจลายเซ็น SHA256withECDSA..."
                        else "Downloading & verifying ECDSA signature...",
                      style = MaterialTheme.typography.bodySmall,
                      color = ArcaneCyan,
                    )
                  }
                }
                is OtaCheckStatus.UpToDate -> {
                  Spacer(modifier = Modifier.height(10.dp))
                  Surface(color = AdvantageEmerald.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                    Text(
                      text = "Patch ${otaStatus.currentPatch} (${otaStatus.remoteTag}) ✓",
                      style = MaterialTheme.typography.bodySmall,
                      color = AdvantageEmerald,
                      modifier = Modifier.fillMaxWidth().padding(10.dp),
                    )
                  }
                }
                is OtaCheckStatus.UpdateReady -> {
                  val dl = otaStatus.download
                  val diff = dl.diff
                  Spacer(modifier = Modifier.height(10.dp))
                  Surface(
                    color = palette.surfaceHigh,
                    border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.65f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().testTag("ota_diff_card"),
                  ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = AdvantageEmerald, modifier = Modifier.size(16.dp))
                        Text(
                          text = "Signature Verified ✓ • Patch ${diff.incomingPatchVersion} (${dl.releaseTag})",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = HextechGoldBright,
                        )
                      }
                      Text(
                        text =
                          "+${diff.addedChampions.size} / ~${diff.updatedChampions.size} Champs • " +
                            "+${diff.addedItems.size} / ~${diff.updatedItems.size} Items • +${diff.addedMatchupsCount} Matchups",
                        style = MaterialTheme.typography.bodySmall,
                      )
                      Button(
                        onClick = onApplyVerifiedOta,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("ota_apply_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = HextechGold, contentColor = Color(0xFF140F02)),
                      ) {
                        Text(
                          text = if (lang == AppLanguage.TH) "ติดตั้งแพ็กที่ยืนยันแล้ว" else "Apply Verified Patch Pack",
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                }
                is OtaCheckStatus.Applied -> {
                  Spacer(modifier = Modifier.height(10.dp))
                  Surface(color = AdvantageEmerald.copy(alpha = 0.16f), shape = MaterialTheme.shapes.small) {
                    Text(
                      text = "Applied Patch ${otaStatus.patchVersion} ✓",
                      style = MaterialTheme.typography.bodySmall,
                      color = AdvantageEmerald,
                      modifier = Modifier.fillMaxWidth().padding(10.dp),
                    )
                  }
                }
                is OtaCheckStatus.Error -> {
                  Spacer(modifier = Modifier.height(10.dp))
                  Surface(color = ThreatCrimson.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                    Text(
                      text = otaStatus.message,
                      style = MaterialTheme.typography.bodySmall,
                      color = ThreatCrimson,
                      modifier = Modifier.fillMaxWidth().padding(10.dp),
                    )
                  }
                }
              }

