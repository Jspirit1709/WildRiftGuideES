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
      titleEn = "1. Curated 3-Tab Corner Bubble Card",
      titleTh = "1. การ์ดลอยมุมจอ Bubble 3 แท็บหลัก",
      subtitleEn = "Compact floating card docked cleanly to a corner — Scan, AI Coach & Counter/Build.",
      subtitleTh = "การ์ดลอยกะทัดรัดชิดมุมจอ อ่านไวไม่บังแมพ คัดเฉพาะ 3 แท็บสำคัญ: สแกน • AI โค้ช • แก้ทาง/ของ",
      bulletsEn =
        listOf(
          "Tap the Bubble icon in TopBar, Home Shortcuts, or Settings to launch the corner-docked card.",
          "Inside each tab, read 3-line tactical summaries paired with horizontal item, rune, and spell icon strips.",
          "Tap the Sliders button in the card header to pick any corner (Top-Right / Top-Left / Bottom), S/M/L size, or opacity.",
        ),
      bulletsTh =
        listOf(
          "แตะปุ่ม Bubble บนแถบด้านบน หน้าหลัก หรือ Settings เพื่อเปิดการ์ดลอยมุมขวาบนเหนือเกม",
          "แต่ละแท็บแสดงการ์ดสรุปสั้น 3 บรรทัดคู่แถวไอคอนบิลด์/รูน/สเปล อ่านรู้เรื่องใน 2 วินาทีโดยไม่ต้องไถจอยาว",
          "กดไอคอนปรับตั้งบนหัวการ์ด เพื่อย้ายมุมยึดจอ (ขวาบน/ซ้ายบน/ขวาล่าง/ซ้ายล่าง), ปรับขนาด S/M/L และความทึบได้ทันที",
        ),
      tipEn = "Tip: Need Draft, Match Journal, or Patch Center? Tap 'Full App' inside the quick tuning drawer.",
      tipTh = "ทริค: ต้องการใช้ Draft หรือ Patch Center กดปุ่ม 'แอพเต็ม' ในเมนูปรับมุมหัวการ์ดได้ตลอด",
    ),
    MiniTutorialStep(
      icon = Icons.Default.CameraAlt,
      titleEn = "2. Countdown Zero-Occlusion Scan",
      titleTh = "2. นับถอยหลังซ่อนแอพ สแกนไร้การบัง",
      subtitleEn = "Short 2s countdown minimizes Hub, hides both Bubble & Card, then captures Wild Rift cleanly.",
      subtitleTh = "กดสแกนแล้วจะนับถอยหลังสั้นๆ 2 -> 1 ซ่อนทั้ง Bubble และแผงการ์ด เพื่อให้เก็บภาพเกมได้เต็มจอ 100%",
      bulletsEn =
        listOf(
          "Tap '2s Countdown Scan' inside the Scan card (or long-press the Bubble -> Camera) during Draft or Scoreboard.",
          "The Bubble shows 2 -> 1, then both Bubble & Card vanish briefly so zero app UI enters your screenshot.",
          "Once captured, the card pops back with 1-tap buttons to jump straight to Counter/Build or AI Coach.",
        ),
      bulletsTh =
        listOf(
          "กดปุ่ม 'สแกนนับถอยหลัง 2 วิ' ในแท็บสแกน หรือกดค้างที่ Bubble -> กล้อง ช่วง Draft หรือหน้าสรุปคะแนน",
          "Bubble จะนับ 2 -> 1 แล้วซ่อนทั้ง Bubble และการ์ดชั่วคราว ภาพสกรีนช็อตที่ได้จะไม่มีตัวแอพติดบังจอ",
          "สแกนเสร็จการ์ดจะเด้งกลับมาพร้อมปุ่มส่งผลไป 'แก้ทาง/ของ' และ 'AI โค้ช' ในคลิกเดียว",
        ),
      tipEn = "Tip: Prefer instant capture? Switch Countdown to 0s inside the header tuning drawer or Settings.",
      tipTh = "ทริค: ปรับสลับระหว่าง 'นับถอยหลัง 2 วิ' กับ 'ซ่อนทันที 0 วิ' ได้ในหัวการ์ดหรือหน้า Settings",
    ),
    MiniTutorialStep(
      icon = Icons.AutoMirrored.Filled.HelpOutline,
      titleEn = "3. Collapse, Drag, or Exit Anytime",
      titleTh = "3. ย่อเป็น Bubble, ย้ายมุม หรือปิดได้ทุกเมื่อ",
      subtitleEn = "Keep teamfights clear — collapse to a tiny edge Bubble between waves.",
      subtitleTh = "ช่วงเข้าไฟต์กดย่อเหลือแค่ Bubble เล็กๆ แล้วค่อยกางอ่าน 3 บรรทัดตอนเดินเลนหรือวาร์ปกลับบ้าน",
      bulletsEn =
        listOf(
          "Tap Minimize in the header (or press Back) to shrink back into the edge Bubble.",
          "Drag the grip on the left side of the header to reposition the card anywhere cleanly.",
          "Tap 'X' in the header, Bubble quick menu, or ongoing notification to close Overlay Mode.",
        ),
      bulletsTh =
        listOf(
          "กดปุ่มย่อมุมขวาบนของหัวการ์ด (หรือปุ่ม Back) เพื่อหดกลับเป็น Bubble เล็กริมขอบจอได้ทันที",
          "ลากแถบจับด้านซ้ายของหัวการ์ดเพื่อขยับตำแหน่งอิสระ หรือกดปุ่มมุมจอเพื่อสลับมุมอัตโนมัติ",
          "กดปุ่ม 'X' ที่หัวการ์ด, เมนูด่วนบน Bubble หรือจาก Notification เพื่อปิดโหมดลอยเมื่อเลิกเล่น",
        ),
      tipEn = "Ready! Toggle anytime via the '?' icon in TopBar, Settings, or the header tuning drawer.",
      tipTh = "พร้อมลุย! เปิดดูคู่มือนี้ซ้ำได้เสมอจากปุ่ม '?' ด้านบน, Settings หรือในแถบปรับตั้งของการ์ด",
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
                    text = if (language == AppLanguage.TH) "ถัดไป" else "Next",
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
                    text = if (language == AppLanguage.TH) "เริ่มใช้งานเลย" else "Got it",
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

