package com.riftwise.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.minimalSurfaceBorder

private data class MiniTutorialStep(
  val icon: ImageVector,
  val titleEn: String,
  val titleTh: String,
  val subtitleEn: String,
  val subtitleTh: String,
  val bulletsEn: List<String>,
  val bulletsTh: List<String>,
  val tipEn: String,
  val tipTh: String,
)

private val MINI_TUTORIAL_STEPS =
  listOf(
    MiniTutorialStep(
      icon = Icons.Default.PictureInPictureAlt,
      titleEn = "1. Tarjeta de burbujas de esquina seleccionada de 3 pestañas",
      titleTh = "1. Tarjeta flotante con tres pestañas principales",
      subtitleEn = "Tarjeta flotante compacta acoplada limpiamente a una esquina: escaneo, entrenamiento de IA y contador/construcción.",
      subtitleTh = "Una tarjeta compacta en la esquina, fácil de leer y sin tapar el mapa. Incluye tres pestañas: análisis, entrenador de IA y contraataques/objetos",
      bulletsEn =
        listOf(
          "Tap the Bubble icon in TopBar, Home Shortcuts, or Settings to launch the corner-docked card.",
          "Inside each tab, read 3-line tactical summaries paired with horizontal item, rune, and spell icon strips.",
          "Tap the Sliders button in the card header to pick any corner (Top-Right / Top-Left / Bottom), S/M/L size, or opacity.",
        ),
      bulletsTh =
        listOf(
          "Toca el botón Burbuja en la barra superior, la pantalla de inicio o Ajustes para abrir la tarjeta flotante sobre la esquina superior derecha del juego",
          "Cada pestaña muestra un resumen de tres líneas y los iconos de configuración, runas y hechizos; puedes consultarlo en dos segundos sin desplazarte",
          "Pulsa el icono de ajustes en la tarjeta para cambiar la esquina, el tamaño (S/M/L) y la opacidad",
        ),
      tipEn = "Consejo: ¿Necesita un borrador, un diario de partidos o un centro de parches? Toca 'Aplicación completa' dentro del cajón de ajuste rápido.",
      tipTh = "Consejo: para usar Selección de campeones o el Centro de parches, pulsa «Aplicación completa» en el menú de la tarjeta",
    ),
    MiniTutorialStep(
      icon = Icons.Default.CameraAlt,
      titleEn = "2. Exploración de oclusión cero con cuenta regresiva",
      titleTh = "2. Cuenta atrás y análisis sin obstrucciones",
      subtitleEn = "La cuenta regresiva corta de 2 minimiza Hub, oculta Bubble y Card y luego captura Wild Rift limpiamente.",
      subtitleTh = "Al iniciar el análisis, una cuenta atrás breve de 2 a 1 oculta la burbuja y la tarjeta para capturar toda la pantalla del juego",
      bulletsEn =
        listOf(
          "Tap '2s Countdown Scan' inside the Scan card (or long-press the Bubble -> Camera) during Draft or Scoreboard.",
          "The Bubble shows 2 -> 1, then both Bubble & Card vanish briefly so zero app UI enters your screenshot.",
          "Once captured, the card pops back with 1-tap buttons to jump straight to Counter/Build or AI Coach.",
        ),
      bulletsTh =
        listOf(
          "Pulsa «Analizar con cuenta atrás de 2 s» en la pestaña de análisis o mantén pulsada la burbuja y toca la cámara durante la selección o el marcador",
          "La burbuja cuenta de 2 a 1 y oculta temporalmente la tarjeta; la captura no tendrá elementos de la aplicación encima",
          "Al terminar el análisis, la tarjeta vuelve a aparecer con botones para enviar los resultados a contraataques/objetos y al entrenador de IA",
        ),
      tipEn = "Consejo: ¿Prefieres la captura instantánea? Cambie Cuenta regresiva a 0 dentro del cajón de ajuste del encabezado o Configuración.",
      tipTh = "Consejo: cambia entre «Cuenta atrás de 2 s» y «Ocultar ahora (0 s)» en la tarjeta o en Ajustes",
    ),
    MiniTutorialStep(
      icon = Icons.AutoMirrored.Filled.HelpOutline,
      titleEn = "3. Contraer, arrastrar o salir en cualquier momento",
      titleTh = "3. Minimiza, mueve o cierra la burbuja cuando quieras",
      subtitleEn = "Mantén claras las peleas en equipo: colapsa hasta un pequeño borde Burbuja entre olas.",
      subtitleTh = "Durante un combate, minimiza la tarjeta a una burbuja pequeña y vuelve a abrirla para leer el resumen al desplazarte o regresar a base",
      bulletsEn =
        listOf(
          "Tap Minimize in the header (or press Back) to shrink back into the edge Bubble.",
          "Drag the grip on the left side of the header to reposition the card anywhere cleanly.",
          "Tap 'X' in the header, Bubble quick menu, or ongoing notification to close Overlay Mode.",
        ),
      bulletsTh =
        listOf(
          "Pulsa minimizar en la esquina superior derecha de la tarjeta (o el botón Atrás) para reducirla a una burbuja en el borde",
          "Arrastra el asa izquierda de la tarjeta para moverla, o pulsa el botón de esquina para cambiar su posición",
          "Pulsa «X» en la tarjeta, usa el menú rápido de la burbuja o la notificación para cerrar el modo flotante al terminar",
        ),
      tipEn = "¡Listo! Alternar en cualquier momento mediante el botón '?' icono en la barra superior, Configuración o el cajón de ajuste del encabezado.",
      tipTh = "¡Listo para jugar! Vuelve a abrir esta guía con el botón «?», desde Ajustes o en la barra de herramientas de la tarjeta",
    ),
  )

@Composable
fun MiniWindowTutorialOverlay(
  language: AppLanguage,
  onComplete: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val palette = LocalRiftPalette.current
  val inOverlay = LocalOverlayContainerMode.current
  var stepIndex by remember { mutableIntStateOf(0) }
  val steps = MINI_TUTORIAL_STEPS
  val step = steps[stepIndex]
  val isLastStep = stepIndex == steps.lastIndex

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black.copy(alpha = 0.76f))
        .then(if (inOverlay) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing))
        .padding(horizontal = 12.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
          )
    )
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = palette.surface,
      border = minimalSurfaceBorder(palette.primaryBright.copy(alpha = 0.85f), width = 1.5.dp),
      tonalElevation = 0.dp,
      shadowElevation = 14.dp,
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 520.dp)
          .pointerInput(Unit) { detectTapGestures {} }
          .testTag("mini_tutorial_overlay"),
    ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
        ) {
          // Pinned Header Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Surface(
                shape = CircleShape,
                color = palette.primary.copy(alpha = 0.16f),
                border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.7f)),
                modifier = Modifier.size(36.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = step.icon,
                    contentDescription = null,
                    tint = palette.primaryBright,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Column {
                Text(
                  text =
                    if (language == AppLanguage.ES) "Guía de la ventana pequeña"
                    else "Guía del modo miniventana",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = palette.secondary,
                )
                Text(
                  text = "${stepIndex + 1} / ${steps.size}",
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.primaryBright,
                  modifier = Modifier.testTag("mini_tutorial_step_indicator"),
                )
              }
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("mini_tutorial_close"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = if (language == AppLanguage.ES) "Cerrar guía" else "Cerrar tutorial",
                tint = palette.textSecondary,
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          LinearProgressIndicator(
            progress = { (stepIndex + 1) / steps.size.toFloat() },
            color = palette.primary,
            trackColor = palette.surfaceHigh,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Scrollable Step Content
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
          ) {
            Text(
              text = if (language == AppLanguage.ES) step.titleTh else step.titleEn,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = if (language == AppLanguage.ES) step.subtitleTh else step.subtitleEn,
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
            )

            if (stepIndex == 0) {
              Spacer(modifier = Modifier.height(8.dp))
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceHigh,
                border = minimalSurfaceBorder(palette.outlineHighContrast.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(8.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surface,
                    border = minimalSurfaceBorder(palette.outline),
                    modifier = Modifier.weight(1.35f).height(46.dp),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Text(
                        text = "Wild Rift (Live)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                      )
                      Text(
                        text =
                          if (language == AppLanguage.ES) "Minimapa y habilidades visibles"
                          else "Minimapa y controles claros",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdvantageEmerald,
                      )
                    }
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceHighest,
                    border = minimalSurfaceBorder(palette.primaryBright, width = 1.25.dp),
                    modifier = Modifier.weight(1f).height(46.dp),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Text(
                        text = "WR-AI Mini",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryBright,
                      )
                      Text(
                        text =
                          if (language == AppLanguage.ES) "Flotante en una esquina / dividido"
                          else "Flotante / Dividido",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary,
                      )
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val bullets = if (language == AppLanguage.ES) step.bulletsTh else step.bulletsEn
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              bullets.forEachIndexed { idx, line ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = palette.surfaceHigh,
                  border = minimalSurfaceBorder(palette.outline.copy(alpha = 0.85f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(18.dp)
                          .clip(CircleShape)
                          .background(palette.secondary.copy(alpha = 0.2f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.secondary,
                      )
                    }
                    Text(
                      text = line,
                      style = MaterialTheme.typography.bodySmall,
                      color = palette.textPrimary,
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surfaceHighest,
              border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.7f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = if (language == AppLanguage.ES) step.tipTh else step.tipEn,
                style = MaterialTheme.typography.labelMedium,
                color = palette.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Pinned Footer Navigation Controls
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            TextButton(
              onClick = onDismiss,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("mini_tutorial_skip"),
            ) {
              Text(
                text = if (language == AppLanguage.ES) "Omitir" else "Saltar",
                color = palette.textMuted,
              )
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (stepIndex > 0) {
                OutlinedButton(
                  onClick = { stepIndex -= 1 },
                  border = minimalSurfaceBorder(palette.outlineHighContrast),
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("mini_tutorial_prev"),
                ) {
                  Text(
                    text = if (language == AppLanguage.ES) "Atrás" else "Volver",
                    color = palette.textPrimary,
                  )
                }
              }

              if (!isLastStep) {
                Button(
                  onClick = { stepIndex += 1 },
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = palette.primary,
                      contentColor = palette.onPrimary,
                    ),
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("mini_tutorial_next"),
                ) {
                  Text(
                    text = if (language == AppLanguage.ES) "Siguiente" else "Siguiente",
                    fontWeight = FontWeight.Bold,
                  )
                }
              } else {
                Button(
                  onClick = onComplete,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = AdvantageEmerald,
                      contentColor = palette.onPrimary,
                    ),
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("mini_tutorial_done"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (language == AppLanguage.ES) "Empezar" else "Entendido",
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

