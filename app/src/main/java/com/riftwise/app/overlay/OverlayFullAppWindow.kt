package com.riftwise.app.overlay

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.local.UserPreferences
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.ui.components.OverlayModalHostContainer
import com.riftwise.app.ui.components.OverlayModalHostController
import com.riftwise.app.ui.components.ProvideSafeTextToolbar
import com.riftwise.app.ui.navigation.RiftCompanionApp
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.RiftCompanionTheme
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.minimalSurfaceBorder

/**
 * Full-featured floating app window hosted directly inside [OverlayHubService] using
 * `SYSTEM_ALERT_WINDOW`. Never launches a fullscreen Activity so the active game stays in the
 * foreground without interruption.
 */
@Composable
fun OverlayFullAppWindowContent(
  appContainer: AppContainer,
  modalController: OverlayModalHostController,
  onDragBy: (dx: Float, dy: Float) -> Unit,
  onDragEnd: () -> Unit,
  onMinimizeToHub: () -> Unit,
  onCloseToBubble: () -> Unit,
) {
  val prefs by appContainer.preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
    initialValue = UserPreferences()
  )

  RiftCompanionTheme(preferences = prefs, inGameMiniMode = true) {
    ProvideSafeTextToolbar {
      val palette = LocalRiftPalette.current
      val lang = prefs.language
      val windowAlpha = prefs.overlayWindowOpacity.coerceIn(0.82f, 1.0f)

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.background.copy(alpha = windowAlpha),
        border = minimalSurfaceBorder(palette.primary),
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxSize().testTag("overlay_full_app_window"),
      ) {
        OverlayModalHostContainer(
          controller = modalController,
          modifier = Modifier.fillMaxSize(),
        ) {
          Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Floating Window Title Bar
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .pointerInput(Unit) {
                    detectDragGestures(
                      onDragEnd = onDragEnd,
                      onDragCancel = onDragEnd,
                    ) { change, dragAmount ->
                      change.consume()
                      onDragBy(dragAmount.x, dragAmount.y)
                    }
                  }
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Default.DragIndicator,
                  contentDescription = null,
                  tint = palette.primaryBright,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "RiftWise",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = palette.primaryBright,
                  maxLines = 1,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = palette.primaryContainer,
                  border = minimalSurfaceBorder(palette.primary),
                ) {
                  Text(
                    text = if (lang == AppLanguage.ES) "Ventana flotante" else "Ventana flotante",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primaryBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                IconButton(
                  onClick = onMinimizeToHub,
                  modifier = Modifier.size(32.dp).testTag("full_app_minimize_to_hub"),
                ) {
                  Icon(
                    imageVector = Icons.Default.CloseFullscreen,
                    contentDescription = if (lang == AppLanguage.ES) "Minimizar al panel" else "Minimizar al concentrador",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(17.dp),
                  )
                }
                IconButton(
                  onClick = onCloseToBubble,
                  modifier = Modifier.size(32.dp).testTag("full_app_close_to_bubble"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (lang == AppLanguage.ES) "Cerrar y volver a la burbuja" else "Cerca de la burbuja",
                    tint = ThreatCrimson,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }

            HorizontalDivider(color = palette.outline.copy(alpha = 0.65f))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              RiftCompanionApp(appContainer = appContainer)
            }
          }
        }
      }
    }
  }
}
