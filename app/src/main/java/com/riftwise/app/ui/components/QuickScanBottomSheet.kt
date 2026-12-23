package com.riftwise.app.ui.components

import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.core.content.ContextCompat
import com.riftwise.app.capture.QuickCaptureService
import com.riftwise.app.capture.QuickScanCoordinator
import com.riftwise.app.capture.QuickScanUiState
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.TextPrimaryLight
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickScanBottomSheet(
  state: QuickScanUiState,
  language: AppLanguage,
  coordinator: QuickScanCoordinator,
  onNavigateToAnalyzer: () -> Unit,
  onNavigateToDraft: () -> Unit,
  onNavigateToCoach: () -> Unit,
  onAnalyzePostGame: (android.net.Uri?, android.graphics.Bitmap?) -> Unit = { _, _ -> },
  isOverlayHubRunning: Boolean = false,
  onLaunchOverlayBubble: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalRiftPalette.current

  val launchPhotoPicker =
    rememberSafePickVisualMediaLauncher(context) { uri ->
      coordinator.scanUriAsync(uri, openSheet = true)
    }

  val requestQuickCaptureStart =
    rememberSafeScreenCaptureStarter(
      context = context,
      onDeclined = {
        coordinator.reportCaptureError(
          if (language == AppLanguage.ES) {
            "No se concedió permiso para capturar pantalla. Aún puedes elegir o compartir una captura."
          } else {
            "Screen capture permission declined. You can still pick or share a screenshot."
          }
        )
      },
    )

  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("quick_scan_sheet"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (language == AppLanguage.ES) "Captura rápida y escaneo automático de campeones"
              else "Captura rápida y escaneo automático de campeones",
            style = MaterialTheme.typography.titleLarge,
            color = HextechGoldBright,
          )
          Text(
            text =
              if (language == AppLanguage.ES) {
                "Detecta aliados y enemigos, omite los espacios no elegidos y sincroniza con 1v5, Draft y AI Coach."
              } else {
                "Detects allies & enemies, skips unpicked slots, and syncs to 1v5, Draft & AI Coach."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_scan_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      // Quick Capture Mode Card (MediaProjection + Notification/Quick Settings Tile)
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surfaceHigh,
        border =
          minimalSurfaceBorder(
            if (state.isQuickCaptureActive) AdvantageEmerald.copy(alpha = 0.7f)
            else ArcaneCyan.copy(alpha = 0.55f)
          ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CameraAlt,
              contentDescription = null,
              tint = if (state.isQuickCaptureActive) AdvantageEmerald else ArcaneCyan,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (state.isQuickCaptureActive) {
                    if (language == AppLanguage.ES) "El modo de captura rápida está activo"
                    else "Servicio de captura rápida activo"
                  } else {
                    if (language == AppLanguage.ES) "Captura de pantalla rápida (notificación y Tile QS)"
                    else "Captura de pantalla rápida (notificación y mosaico QS)"
                  },
                style = MaterialTheme.typography.titleSmall,
                color = if (state.isQuickCaptureActive) AdvantageEmerald else ArcaneCyan,
              )
              Text(
                text =
                  if (state.isQuickCaptureActive) {
                    if (language == AppLanguage.ES) {
                      "Cambia a Wild Rift, despliega la barra de notificaciones y toca 'Capturar y Escanear', o usa el temporizador de 3 s."
                    } else {
                      "Switch to Wild Rift, pull notification shade & tap 'Capture & Scan', or use 3s timer."
                    }
                  } else {
                    if (language == AppLanguage.ES) {
                      "Manténlo activo mientras juegas Wild Rift para capturar desde la notificación/Quick Settings automáticamente."
                    } else {
                      "Keep active while in Wild Rift to capture from Notification/Quick Settings automatically."
                    }
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (!state.isQuickCaptureActive) {
            Button(
              onClick = { requestQuickCaptureStart() },
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("quick_scan_start_capture_button"),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ArcaneCyan,
                  contentColor = Color(0xFF031520),
                ),
            ) {
              Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (language == AppLanguage.ES) "Activar captura rápida en la barra de notificaciones"
                  else "Habilitar captura de pantalla rápida",
                fontWeight = FontWeight.Bold,
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  if (state.countdownSeconds != null) {
                    coordinator.cancelCountdown()
                  } else {
                    coordinator.startCountdownAndCapture(seconds = 3) {
                      QuickCaptureService.triggerCapture(context, delayMs = 0L)
                    }
                  }
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_countdown_button"),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = HextechGold,
                    contentColor = Color(0xFF140F02),
                  ),
              ) {
                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    state.countdownSeconds?.let { sec ->
                      if (language == AppLanguage.ES) "Capturando en ${sec}s... (Cancelar)"
                      else "Capturando en ${sec}s... (Cancelar)"
                    }
                      ?: if (language == AppLanguage.ES) "Capturar y escanear en 3 s"
                      else "Captura en 3s",
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              OutlinedButton(
                onClick = { QuickCaptureService.stopProjection(context) },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("quick_scan_stop_capture_button"),
                border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.7f)),
              ) {
                Icon(
                  Icons.Default.StopCircle,
                  contentDescription = "Stop capture",
                  tint = ThreatCrimson,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
          OutlinedButton(
            onClick = {
              onDismiss()
              onLaunchOverlayBubble()
            },
            border =
              minimalSurfaceBorder(
                if (isOverlayHubRunning) AdvantageEmerald.copy(alpha = 0.75f)
                else HextechGold.copy(alpha = 0.75f)
              ),
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("quick_scan_launch_bubble_button"),
          ) {
            Icon(
              Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = if (isOverlayHubRunning) AdvantageEmerald else HextechGoldBright,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (isOverlayHubRunning) {
                  if (language == AppLanguage.ES) "Abrir Bubble Overlay-Hub (ocultarse antes del escaneo automático)"
                  else "Centro de superposición de burbuja abierta (oclusión cero)"
                } else {
                  if (language == AppLanguage.ES) "Lanzar Bubble Overlay-Hub flotante sobre el juego"
                  else "Lanzamiento del centro de superposición de burbujas flotantes"
                },
              color = if (isOverlayHubRunning) AdvantageEmerald else HextechGoldBright,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      // Zero-permission Photo Picker + Share tip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = { launchPhotoPicker() },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("quick_scan_pick_image_button"),
          border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.65f)),
        ) {
          Icon(
            Icons.Default.PhotoLibrary,
            contentDescription = null,
            tint = HextechGoldBright,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (language == AppLanguage.ES) "Elegir imagen para escanear"
              else "Seleccionar imagen",
            color = HextechGoldBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        OutlinedButton(
          onClick = {
            onDismiss()
            onAnalyzePostGame(state.sourceUri, coordinator.lastPostGameBitmap ?: state.previewBitmap)
          },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("quick_scan_post_game_button"),
          border = minimalSurfaceBorder(AdvantageEmerald.copy(alpha = 0.7f)),
        ) {
          Icon(
            Icons.Default.Analytics,
            contentDescription = null,
            tint = AdvantageEmerald,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (language == AppLanguage.ES) "Analizar post-partida"
              else "Después del juego",
            color = AdvantageEmerald,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Text(
        text =
          if (language == AppLanguage.ES) {
            "Consejo: toma una captura de pantalla del sistema y toca Compartir -> WR-AI; el sistema escaneará automáticamente en 1v5, Draft y AI Coach."
          } else {
            "Tip: Take a system screenshot and tap Share -> WR-AI to auto-scan directly into 1v5, Draft, and AI Coach."
          },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Thumbnail preview + Scanning indicator
      state.previewBitmap?.let { bmp ->
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 140.dp)
              .clip(MaterialTheme.shapes.small)
              .background(palette.surfaceHigh),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Captured screenshot preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(130.dp),
          )
          if (state.isScanning) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(130.dp)
                  .background(Color.Black.copy(alpha = 0.62f)),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(
                  color = ArcaneCyan,
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                )
                Text(
                  text =
                    if (language == AppLanguage.ES) "Detectando campeones en la imagen..."
                    else "Detectando campeones a partir de captura de pantalla...",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextPrimaryLight,
                )
              }
            }
          }
        }
      }

      if (state.isScanning && state.previewBitmap == null) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(
            color = ArcaneCyan,
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
          )
          Text(
            text =
              if (language == AppLanguage.ES) "Escaneando campeones aliados y enemigos..."
              else "Escaneando campeones aliados y enemigos...",
            style = MaterialTheme.typography.bodyMedium,
            color = ArcaneCyan,
          )
        }
      }

      // Error message if any with dismiss action
      state.errorMessage?.let { err ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = ThreatCrimson.copy(alpha = 0.14f),
          border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth().testTag("quick_scan_error_card"),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = err,
              style = MaterialTheme.typography.bodySmall,
              color = ThreatCrimson,
            )
            Surface(
              onClick = { coordinator.clearError() },
              shape = RoundedCornerShape(6.dp),
              color = palette.surfaceHigh,
              border = minimalSurfaceBorder(palette.secondary),
              modifier = Modifier.align(Alignment.End),
            ) {
              Text(
                text = if (language == AppLanguage.ES) "Cerrar mensaje" else "Descartar",
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      // Detected Roster + Auto-Apply + Routing to 1v5 / Draft / AI Coach
      state.scanResult?.takeIf { it.allies.isNotEmpty() || it.enemies.isNotEmpty() }?.let { res ->
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surfaceHigh,
          border = minimalSurfaceBorder(HextechGold.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("quick_scan_result_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                  Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = AdvantageEmerald,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text =
                    if (language == AppLanguage.ES) {
                      "Sincronizado con 1v5 • Draft • AI Coach"
                    } else {
                      "Synced to 1v5 • Draft • AI Coach"
                    },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = AdvantageEmerald,
                )
              }
              if (res.skippedUnpickedCount > 0) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = WarningAmber.copy(alpha = 0.16f),
                  border = minimalSurfaceBorder(WarningAmber.copy(alpha = 0.55f)),
                ) {
                  Text(
                    text =
                      if (language == AppLanguage.ES) "Omitidos sin elegir: ${res.skippedUnpickedCount}"
                      else "Omitido ${res.skippedUnpickedCount} vacío",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }

            if (res.confidenceNote.isNotBlank()) {
              Text(
                text = res.confidenceNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            // Lane selector
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Lane.entries.forEach { lane ->
                FilterChip(
                  selected = res.detectedLane == lane,
                  onClick = { coordinator.setDetectedLane(lane) },
                  label = { Text(if (language == AppLanguage.ES) lane.labelES else lane.labelEn) },
                )
              }
            }

            // Allies (tap to set as My Champion, tap X to remove)
            Text(
              text =
                if (language == AppLanguage.ES) {
                  "Equipo aliado (${res.allies.size}/5) — Toca para elegirte"
                } else {
                  "Allied Team (${res.allies.size}/5) — Tap to set as You"
                },
              style = MaterialTheme.typography.labelMedium,
              color = ArcaneCyan,
            )
            if (res.allies.isEmpty()) {
              Text(
                text =
                  if (language == AppLanguage.ES) "Aún no se detectaron aliados elegidos (se omiten espacios vacíos)"
                  else "Aún no se han detectado aliados seleccionados (se omitieron espacios vacíos)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                res.allies.forEach { ally ->
                  val isMe = res.myChampion?.id == ally.id
                  DetectedChampionChip(
                    champion = ally,
                    language = language,
                    isHighlightedMe = isMe,
                    accentColor = if (isMe) HextechGold else ArcaneCyan,
                    onClick = { coordinator.setDetectedMyChampion(ally) },
                    onRemove = { coordinator.removeDetectedAlly(ally.id) },
                  )
                }
              }
            }

            // Enemies
            Text(
              text =
                if (language == AppLanguage.ES) "Equipo enemigo (${res.enemies.size}/5)"
                else "Equipo enemigo (${res.enemies.size}/5)",
              style = MaterialTheme.typography.labelMedium,
              color = ThreatCrimson,
            )
            if (res.enemies.isEmpty()) {
              Text(
                text =
                  if (language == AppLanguage.ES) "Aún no se detectaron enemigos elegidos (se omiten espacios vacíos)"
                  else "Aún no se han detectado enemigos elegidos (se omitieron los espacios vacíos)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                res.enemies.forEach { enemy ->
                  DetectedChampionChip(
                    champion = enemy,
                    language = language,
                    isHighlightedMe = false,
                    accentColor = ThreatCrimson,
                    onClick = {},
                    onRemove = { coordinator.removeDetectedEnemy(enemy.id) },
                  )
                }
              }
            }

            // Direct mode action buttons
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  onDismiss()
                  onNavigateToAnalyzer()
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_go_analyzer_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = HextechGold,
                    contentColor = Color(0xFF140F02),
                  ),
              ) {
                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (language == AppLanguage.ES) "1v5" else "1v5",
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
              }
              OutlinedButton(
                onClick = {
                  onDismiss()
                  onNavigateToDraft()
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_go_draft_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (language == AppLanguage.ES) "Draft" else "Borrador",
                  maxLines = 1,
                )
              }
              OutlinedButton(
                onClick = {
                  onDismiss()
                  onNavigateToCoach()
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_scan_go_coach_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
              ) {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = ArcaneCyan,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (language == AppLanguage.ES) "AI Coach" else "Entrenador de IA",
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

@Composable
private fun DetectedChampionChip(
  champion: ChampionData,
  language: AppLanguage,
  isHighlightedMe: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  onRemove: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (isHighlightedMe) accentColor.copy(alpha = 0.18f) else palette.surfaceHighest,
    border = minimalSurfaceBorder(accentColor.copy(alpha = 0.75f), width = if (isHighlightedMe) 1.5.dp else 1.dp),
    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ChampionCrestAvatar(champion = champion, size = 26.dp)
      Column {
        Text(
          text = champion.displayName(language),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (isHighlightedMe) FontWeight.Bold else FontWeight.Medium,
          color = if (isHighlightedMe) HextechGoldBright else MaterialTheme.colorScheme.onSurface,
        )
        if (isHighlightedMe) {
          Text(
            text = if (language == AppLanguage.ES) "Tú" else "usted",
            style = MaterialTheme.typography.labelSmall,
            color = HextechGold,
          )
        }
      }
      IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Remove ${champion.nameEn}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}
