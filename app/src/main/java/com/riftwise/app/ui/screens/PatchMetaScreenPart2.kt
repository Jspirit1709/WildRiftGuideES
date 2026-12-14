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



@Composable
fun PatchMetaScreen(
  homeState: HomeUiState,
  actionStatus: PatchActionStatus,
  validationResult: ValidationResult?,
  sampleSchemaJson: String,
  otaStatus: OtaCheckStatus = OtaCheckStatus.Idle,
  liveVersionState: LiveVersionCheckState = LiveVersionCheckState.Idle("7.3f"),
  patchSnapshots: List<PatchSnapshotSummary> = emptyList(),
  onCheckLiveVersion: () -> Unit = {},
  onApplyLiveVersionUpdate: () -> Unit = {},
  onSaveOtaConfig: (repoSlug: String, publicKeyBase64: String, autoCheck: Boolean) -> Unit = { _, _, _ -> },
  onCheckOtaUpdates: (repoSlug: String?, publicKeyBase64: String?) -> Unit = { _, _ -> },
  onApplyVerifiedOta: () -> Unit = {},
  onRollbackToPreviousPatch: () -> Unit = {},
  onImportJsonUri: (android.net.Uri) -> Unit,
  onVerifyIntegrity: () -> Unit,
  onResetSeed: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val strings = LocalUiStrings.current
  val isMiniMode = LocalInGameMiniMode.current
  val lang = homeState.preferences.language
  var activeSheet by remember { mutableStateOf<PatchDetailSheetType?>(null) }
  var showSampleSchema by remember { mutableStateOf(false) }

  val context = androidx.compose.ui.platform.LocalContext.current
  val inOverlay = com.riftwise.app.ui.components.LocalOverlayContainerMode.current
  val launchOpenJson =
    com.riftwise.app.ui.components.rememberSafeOpenDocumentLauncher(context) { uri ->
      onImportJsonUri(uri)
    }

  val activePatchVersion =
    homeState.preferences.activePatchLabel.ifBlank { homeState.activePatch?.version ?: "7.3f" }

  val palette = LocalRiftPalette.current
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets =
      if (isMiniMode) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
      else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
    topBar = {
      TopAppBar(
        colors =
          androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = palette.textPrimary,
            navigationIconContentColor = palette.textSecondary,
          ),
        windowInsets =
          if (isMiniMode) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
          else androidx.compose.material3.TopAppBarDefaults.windowInsets,
        title = { Text(strings.patchCenterTitle) },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("patch_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("patch_lazy_column"),
        contentPadding = PaddingValues(if (isMiniMode) 10.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (isMiniMode) 9.dp else 14.dp),
      ) {
        // 1. Clean Overview Card: ONLY Current Active Patch + Live Version Check Mode
        item {
          HextechCard(accentColor = HextechGold, modifier = Modifier.testTag("patch_overview_card")) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${strings.activePatchLabel}: $activePatchVersion",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = HextechGoldBright,
                )
                Text(
                  text =
                    homeState.activePatch?.let {
                      "${it.releaseDate} • ${homeState.totalChampions} Champs • ${homeState.totalItems} Items"
                    } ?: "${homeState.totalChampions} Champs • ${homeState.totalItems} Items",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              TopBarVersionCheckPill(
                state = liveVersionState,
                language = lang,
                onClick = onCheckLiveVersion,
              )
            }

            if (liveVersionState is LiveVersionCheckState.Outdated) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text =
                  if (lang == AppLanguage.TH) {
                    "แพทช์เกมล่าสุดคือ ${liveVersionState.officialPatch} (แอปปัจจุบัน $activePatchVersion)"
                  } else {
                    "Live Wild Rift is on Patch ${liveVersionState.officialPatch} (App: $activePatchVersion)"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = ThreatCrimson,
              )
              if (liveVersionState.otaReady != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                  onClick = onApplyLiveVersionUpdate,
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = AdvantageEmerald,
                      contentColor = Color(0xFF041A11),
                    ),
                ) {
                  Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text =
                      if (lang == AppLanguage.TH) {
                        "อัปเดตเป็น Patch ${liveVersionState.otaReady.diff.incomingPatchVersion}"
                      } else {
                        "Apply Patch ${liveVersionState.otaReady.diff.incomingPatchVersion}"
                      },
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // 2. Detail Launcher: Patch Notes & Changelogs
        item {
          HextechCard(
            accentColor = ArcaneCyan,
            onClick = { activeSheet = PatchDetailSheetType.NOTES },
            modifier = Modifier.fillMaxWidth().testTag("patch_open_notes_sheet_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, tint = ArcaneCyan)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (lang == AppLanguage.TH) "รายละเอียดแพทช์และประวัติการปรับสมดุล" else "Patch Notes & Balance History",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      if (lang == AppLanguage.TH) "${homeState.allPatchNotes.size} เวอร์ชั่น • แตะเพื่อดูรายการบัฟ/เนิร์ฟ"
                      else "${homeState.allPatchNotes.size} versions • Tap for buff/nerf details",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ArcaneCyan)
            }
          }
        }

        // 3. Detail Launcher: Signed OTA Patch Pack & Rollback
        item {
          HextechCard(
            accentColor = AdvantageEmerald,
            onClick = { activeSheet = PatchDetailSheetType.OTA },
            modifier = Modifier.fillMaxWidth().testTag("patch_open_ota_sheet_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = AdvantageEmerald)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (lang == AppLanguage.TH) "ตั้งค่า OTA อัตโนมัติ & Rollback" else "Signed OTA Sync & Rollback",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  val repoSummary =
                    homeState.preferences.otaRepoSlug.ifBlank {
                      if (lang == AppLanguage.TH) "ยังไม่ได้ระบุ GitHub Repo" else "No GitHub Repo configured"
                    }
                  Text(
                    text = repoSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = AdvantageEmerald)
            }
          }
        }

        // 4. Detail Launcher: Manual JSON Import & Integrity Tools
        item {
          HextechCard(
            accentColor = HextechGold,
            onClick = { activeSheet = PatchDetailSheetType.TOOLS },
            modifier = Modifier.fillMaxWidth().testTag("patch_open_tools_sheet_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Default.Build, contentDescription = null, tint = HextechGold)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.patchImportTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      if (lang == AppLanguage.TH) "นำเข้าไฟล์ JSON • ตรวจ Integrity • รีเซ็ตข้อมูลตั้งต้น"
                      else "Import .json • Verify Integrity • Restore Seed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = HextechGold)
            }
          }
        }
      }
    }
  }

