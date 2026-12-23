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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachLivePanel(
  liveState: LiveCoachUiState,
  speechState: CoachSpeechState,
  isQuickCaptureActive: Boolean,
  language: AppLanguage,
  isCompactHeight: Boolean,
  onStartCountdownCapture: (() -> Unit) -> Unit,
  onCancelCountdown: () -> Unit,
  onPickLiveUri: (Uri) -> Unit,
  onToggleAutoSpeak: () -> Unit,
  onSpeakBriefing: () -> Unit,
  onCapturePermissionDeclined: (String) -> Unit,
  onOpenAnalyzer: () -> Unit,
  onOpenDraft: () -> Unit,
  onOpenChampionDetail: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val palette = LocalRiftPalette.current
  val prefs = LocalUserPrefs.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val btnIconSize = if (compactIcons) 15.dp else 20.dp
  val chipAvatarSize = if (compactIcons) 18.dp else 24.dp
  val pickAvatarSize = if (compactIcons) 28.dp else 36.dp

  val launchLivePhotoPicker =
    com.riftwise.app.ui.components.rememberSafePickVisualMediaLauncher(context) { uri ->
      onPickLiveUri(uri)
    }

  val startProjectionConsent =
    com.riftwise.app.ui.components.rememberSafeScreenCaptureStarter(
      context = context,
      onDeclined = {
        onCapturePermissionDeclined(
          if (language == AppLanguage.ES) {
            "No se concedió permiso para capturar la pantalla. Puedes elegir una imagen en su lugar"
          } else {
            "Screen capture permission declined. You can pick a screenshot instead."
          }
        )
      },
    )

  fun onLiveCaptureClick() {
    if (!isQuickCaptureActive) {
      startProjectionConsent()
    } else if (liveState.countdownSeconds != null) {
      onCancelCountdown()
    } else {
      onStartCountdownCapture { QuickCaptureService.triggerCapture(context, delayMs = 0L) }
    }
  }

  val isSpeakingLive = speechState.isSpeaking && speechState.activeMessageId == "live_briefing"

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("coach_live_list"),
    contentPadding = PaddingValues(if (isCompactHeight) 10.dp else 16.dp),
    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 9.dp else 14.dp),
  ) {
    // Manual Live Trigger Controls (quota-friendly)
    item(key = "live_controls") {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = { onLiveCaptureClick() },
            enabled = !liveState.isAnalyzing,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("coach_live_capture_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isQuickCaptureActive) AdvantageEmerald else palette.secondary,
                contentColor = palette.onSecondary,
              ),
          ) {
            Icon(
              imageVector =
                if (liveState.countdownSeconds != null) Icons.Default.Timer
                else if (isQuickCaptureActive) Icons.Default.Visibility
                else Icons.Default.CameraAlt,
              contentDescription = null,
              modifier = Modifier.size(btnIconSize),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                liveState.countdownSeconds?.let { sec ->
                  if (language == AppLanguage.ES) "Capturar en ${sec} s (toca para cancelar)"
                  else "Capturando ${sec} (Cancelar)"
                }
                  ?: if (isQuickCaptureActive) {
                    if (language == AppLanguage.ES) "Analizar en vivo (3 s)" else "Escaneo en vivo (3s)"
                  } else {
                    if (language == AppLanguage.ES) "Activar análisis en vivo" else "Habilitar pantalla en vivo"
                  },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          OutlinedButton(
            onClick = { launchLivePhotoPicker() },
            enabled = !liveState.isAnalyzing,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("coach_live_pick_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.75f)),
          ) {
            Icon(
              Icons.Default.PhotoLibrary,
              contentDescription = if (language == AppLanguage.ES) "Elegir imagen" else "Seleccionar imagen",
              tint = palette.primaryBright,
              modifier = Modifier.size(btnIconSize),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (language == AppLanguage.ES) "Imagen" else "Imagen",
              style = MaterialTheme.typography.labelMedium,
              color = palette.primaryBright,
              maxLines = 1,
            )
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color =
              if (liveState.autoSpeakLive) AdvantageEmerald.copy(alpha = 0.18f)
              else palette.surfaceHigh,
            border =
              minimalSurfaceBorder(
                if (liveState.autoSpeakLive) AdvantageEmerald else palette.outline
              ),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleAutoSpeak)
                .testTag("coach_live_autospeak_toggle"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription =
                  if (language == AppLanguage.ES) "Leer automáticamente los consejos en vivo" else "Consejos en vivo de habla automática",
                tint =
                  if (liveState.autoSpeakLive) AdvantageEmerald
                  else palette.textSecondary,
                modifier = Modifier.size(btnIconSize),
              )
              Text(
                text = if (language == AppLanguage.ES) "Voz en vivo" else "Voz",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (liveState.autoSpeakLive) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (liveState.autoSpeakLive) AdvantageEmerald
                  else palette.textSecondary,
              )
            }
          }
        }
      }
    }

    // Thumbnail + Loading overlay
    if (liveState.isAnalyzing) {
      item(key = "live_analyzing") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            liveState.previewBitmap?.let { bmp ->
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Live screen frame",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(110.dp),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(
                color = palette.secondary,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
              )
              Text(
                text =
                  if (language == AppLanguage.ES) {
                    "El entrenador en vivo está analizando la pantalla y preparando consejos…"
                  } else {
                    "Live Coach is analyzing your game screen..."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondary,
              )
            }
          }
        }
      }
    }

    // Error card
    liveState.errorMessage?.let { err ->
      item(key = "live_error") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = ThreatCrimson.copy(alpha = 0.14f),
          border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("coach_live_error_card"),
        ) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodyMedium,
            color = ThreatCrimson,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    }

    // Empty instructions before first capture
    val analysis = liveState.analysis
    if (analysis == null && !liveState.isAnalyzing) {
      item(key = "live_empty_guide") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth().testTag("coach_live_empty_card"),
        ) {
          Column(
            modifier = Modifier.padding(if (isCompactHeight) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text =
                if (language == AppLanguage.ES) "Modo de entrenador en vivo (ahorra cuota)"
                else "Entrenador en vivo (bajo demanda)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = palette.secondary,
            )
            val emptyStyle = MaterialTheme.typography.bodySmall
            Text(
              text =
                if (language == AppLanguage.ES) {
                  "Pulsa «Activar análisis en vivo» o «Imagen» para analizar la selección de campeones o la pantalla de carga y recibir consejos"
                } else {
                  "Tap 'Enable Live Screen' or 'Image' to scan Draft or Loading Screen on demand."
                },
              style = emptyStyle.copy(lineHeight = emptyStyle.fontSize * 1.45f),
              color = palette.textPrimary,
            )
          }
        }
      }
    }

    // Live Coach Analysis Cards
    if (analysis != null) {
      item(key = "live_header_card") {
        val phaseColor =
          when (analysis.phase) {
            LiveScreenPhase.CHAMP_SELECT -> palette.primary
            LiveScreenPhase.LOADING_SCREEN -> palette.secondary
            LiveScreenPhase.IN_GAME -> AdvantageEmerald
            LiveScreenPhase.UNKNOWN -> palette.secondary
          }
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = minimalSurfaceBorder(phaseColor.copy(alpha = 0.75f), width = 1.5.dp),
          modifier = Modifier.fillMaxWidth().testTag("coach_live_result_card"),
        ) {
          Column(
            modifier = Modifier.padding(if (isCompactHeight) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = phaseColor.copy(alpha = 0.15f),
                border = minimalSurfaceBorder(phaseColor.copy(alpha = 0.55f)),
              ) {
                Text(
                  text = if (language == AppLanguage.ES) analysis.phase.labelES else analysis.phase.labelEn,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = phaseColor,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (analysis.usedModelLabel.isNotBlank()) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surfaceHigh,
                    border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text = analysis.usedModelLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.secondary,
                      maxLines = 1,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
                if (analysis.skippedUnpickedCount > 0) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = minimalSurfaceBorder(WarningAmber.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text =
                        if (language == AppLanguage.ES) "Posiciones vacías omitidas: ${analysis.skippedUnpickedCount}"
                        else "Omitir ${analysis.skippedUnpickedCount}",
                      style = MaterialTheme.typography.labelSmall,
                      color = WarningAmber,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
                IconButton(
                  onClick = onSpeakBriefing,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("coach_live_speak_button"),
                ) {
                  Icon(
                    imageVector =
                      if (isSpeakingLive) Icons.Default.Stop
                      else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription =
                      if (isSpeakingLive) {
                        if (language == AppLanguage.ES) "Detener lectura" else "Deja de hablar"
                      } else {
                        if (language == AppLanguage.ES) "Escuchar consejos en vivo" else "Habla en vivo"
                      },
                    tint = if (isSpeakingLive) palette.primaryBright else palette.secondary,
                    modifier = Modifier.size(btnIconSize),
                  )
                }
              }
            }

            if (analysis.headline.isNotBlank()) {
              Text(
                text = analysis.headline,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = phaseColor,
              )
            }

            // Detected Allies & Enemies mini-roster
            if (analysis.allies.isNotEmpty() || analysis.enemies.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                analysis.allies.forEach { ally ->
                  val isMe = analysis.myChampion?.id == ally.id
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color =
                      if (isMe) palette.primary.copy(alpha = 0.18f)
                      else palette.surfaceHigh,
                    border =
                      minimalSurfaceBorder(
                        if (isMe) palette.primary else palette.secondary.copy(alpha = 0.5f)
                      ),
                    modifier =
                      Modifier.clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenChampionDetail(ally.id) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      ChampionCrestAvatar(champion = ally, size = chipAvatarSize)
                      Text(
                        text = ally.displayName(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMe) palette.primaryBright else palette.textPrimary,
                      )
                    }
                  }
                }
                analysis.enemies.forEach { enemy ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ThreatCrimson.copy(alpha = 0.14f),
                    border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.5f)),
                    modifier =
                      Modifier.clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenChampionDetail(enemy.id) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      ChampionCrestAvatar(champion = enemy, size = chipAvatarSize)
                      Text(
                        text = enemy.displayName(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = ThreatCrimson,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Recommended Picks during Champ Select
      if (analysis.recommendedPicks.isNotEmpty()) {
        item(key = "live_picks_card") {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.surface,
            border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("coach_live_picks_card"),
          ) {
            Column(
              modifier = Modifier.padding(if (isCompactHeight) 12.dp else 16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text =
                  if (language == AppLanguage.ES) "Campeones recomendados para elegir"
                  else "Selecciones de borrador recomendadas",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.primaryBright,
              )
              analysis.recommendedPicks.forEach { pick ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  pick.resolvedChampion?.let { champ ->
                    ChampionCrestAvatar(
                      champion = champ,
                      size = pickAvatarSize,
                      onClick = { onOpenChampionDetail(champ.id) },
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = pick.resolvedChampion?.displayName(language) ?: pick.championName,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = palette.primaryBright,
                    )
                    if (pick.reason.isNotBlank()) {
                      Text(
                        text = pick.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Recommended Items & Boot Enchants
      if (analysis.recommendedItems.isNotEmpty()) {
        item(key = "live_items_card") {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.surface,
            border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("coach_live_items_card"),
          ) {
            Column(
              modifier = Modifier.padding(if (isCompactHeight) 12.dp else 16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text =
                  if (language == AppLanguage.ES) "Objetos y encantamiento recomendados"
                  else "Artículos recomendados y encantamientos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.secondary,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                analysis.recommendedItems.forEach { itemText ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceHigh,
                    border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text = itemText,
                      style = MaterialTheme.typography.labelMedium,
                      color = palette.textPrimary,
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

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
                    if (language == AppLanguage.ES) "Plan de carril al principio contra el rival"
                    else "Plan de carriles tempranos",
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
                    text = if (language == AppLanguage.ES) "Abrir analizador 1v5" else "Abierto 1v5",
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
                    text = if (language == AppLanguage.ES) "Abrir selección de campeones" else "Borrador abierto",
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

private fun launchLiveProjectionConsent(
  context: Context,
  onLaunch: (android.content.Intent) -> Unit,
) {
  val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
  val intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      mgr.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
    } else {
      mgr.createScreenCaptureIntent()
    }
  onLaunch(intent)
}
