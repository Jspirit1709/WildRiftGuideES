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
                    if (language == AppLanguage.TH) "คู่มือ Mini-Window Mode"
                    else "Mini-Window Mode Guide",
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
                contentDescription = if (language == AppLanguage.TH) "ปิดคู่มือ" else "Close tutorial",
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
              text = if (language == AppLanguage.TH) step.titleTh else step.titleEn,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = if (language == AppLanguage.TH) step.subtitleTh else step.subtitleEn,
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
                          if (language == AppLanguage.TH) "Minimap & ปุ่มสกิลโล่ง"
                          else "Minimap & controls clear",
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
                          if (language == AppLanguage.TH) "ลอยมุมจอ / Split"
                          else "Floating / Split",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary,
                      )
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val bullets = if (language == AppLanguage.TH) step.bulletsTh else step.bulletsEn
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
                text = if (language == AppLanguage.TH) step.tipTh else step.tipEn,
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
                text = if (language == AppLanguage.TH) "ข้าม" else "Skip",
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
                    text = if (language == AppLanguage.TH) "ย้อนกลับ" else "Back",
                    color = palette.textPrimary,
                  )
                }
              }

