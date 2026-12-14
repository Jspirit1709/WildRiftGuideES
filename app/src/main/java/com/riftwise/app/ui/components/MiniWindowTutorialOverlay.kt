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

internal val MINI_TUTORIAL_STEPS =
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

