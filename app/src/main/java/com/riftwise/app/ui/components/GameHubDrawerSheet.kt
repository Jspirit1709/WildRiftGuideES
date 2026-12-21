package com.riftwise.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppDarkThemePreset
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.ui.navigation.NavRoutes
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.minimalSurfaceBorder

@Composable
fun GameHubDrawerSheet(
  currentRoute: String,
  language: AppLanguage,
  activePatchVersion: String,
  currentThemePreset: AppDarkThemePreset,
  isOverlayHubRunning: Boolean,
  onNavigateRoute: (String) -> Unit,
  onOpenQuickScan: () -> Unit,
  onToggleOverlayHub: () -> Unit,
  onOpenPatchCenter: () -> Unit,
  onOpenSettings: () -> Unit,
  onCycleDarkTheme: () -> Unit,
  onCloseDrawer: () -> Unit,
) {
  val palette = LocalRiftPalette.current

  Surface(
    shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
    color = palette.surfaceNavy,
    contentColor = palette.textPrimary,
    tonalElevation = 2.dp,
    modifier =
      Modifier
        .fillMaxHeight()
        .fillMaxWidth(0.48f)
        .widthIn(max = 280.dp)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("game_hub_drawer_sheet"),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      LazyColumn(
        modifier = Modifier.fillMaxWidth().testTag("game_hub_drawer_list"),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Command Center Header Card
        item(key = "drawer_header") {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = palette.surface,
            border = minimalSurfaceBorder(palette.primary),
            modifier = Modifier.fillMaxWidth().testTag("drawer_command_center_card"),
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(palette.heroTopTint, palette.surface),
                    )
                  )
                  .padding(12.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "All Assist by WR-AI",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = palette.textPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text =
                        if (language == AppLanguage.ES) "ศูนย์รวมเครื่องมือและผู้ช่วย AI"
                        else "All Tactical AI & Hub Modules",
                      style = MaterialTheme.typography.bodySmall,
                      color = palette.textMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                IconButton(
                  onClick = onCloseDrawer,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("drawer_close_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (language == AppLanguage.ES) "ปิดเมนู" else "Close menu",
                    tint = palette.textMuted,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = palette.primaryContainer,
                  onClick = onOpenPatchCenter,
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = "Patch $activePatchVersion",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  )
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = palette.surfaceHigh,
                  onClick = onCycleDarkTheme,
                  modifier = Modifier.testTag("drawer_theme_cycle_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Palette,
                      contentDescription = null,
                      tint = palette.primaryBright,
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = currentThemePreset.shortLabel(language),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.textPrimary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item(key = "drawer_section_tools") {
        Text(
          text = if (language == AppLanguage.ES) "ศูนย์รวมเครื่องมือ" else "Game Hub Tools",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = palette.textMuted,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
      }

      item(key = "drawer_home") {
        DrawerHubItemRow(
          icon = Icons.Default.Home,
          title = if (language == AppLanguage.ES) "หน้าหลัก & ตารางเมต้า" else "Home & Meta Board",
          subtitle =
            if (language == AppLanguage.ES) "Top 5 เมต้าแรงก์และ Tier List รายเลน"
            else "Top 5 ranked meta and lane tier list",
          accent = palette.primaryBright,
          selected = currentRoute == NavRoutes.HOME,
          onClick = { onNavigateRoute(NavRoutes.HOME) },
          modifier = Modifier.testTag("drawer_home_item"),
        )
      }

      item(key = "drawer_analyzer") {
        DrawerHubItemRow(
          icon = Icons.Default.Security,
          title = if (language == AppLanguage.ES) "วิเคราะห์บิลด์ 1v5" else "1v5 Build Analyzer",
          subtitle =
            if (language == AppLanguage.ES) "จัดไอเทม รูน และตัวแก้ทางครบทีมศัตรู"
            else "Counter items, runes, and threats vs enemy team",
          accent = palette.primaryBright,
          selected = currentRoute == NavRoutes.ANALYZER,
          badgeText = "1v5",
          onClick = { onNavigateRoute(NavRoutes.ANALYZER) },
          modifier = Modifier.testTag("drawer_analyzer_item"),
        )
      }

      item(key = "drawer_coach") {
        DrawerHubItemRow(
          icon = Icons.Default.AutoAwesome,
          title = if (language == AppLanguage.ES) "AI โค้ช & กลยุทธ์สด" else "AI Coach & Live Tactics",
          subtitle =
            if (language == AppLanguage.ES) "ถามคอมโบ การเดินเกม และวิเคราะห์สด"
            else "Combos, macro calls, and live match Q&A",
          accent = palette.primaryBright,
          selected = currentRoute == NavRoutes.COACH,
          badgeText = "AI",
          onClick = { onNavigateRoute(NavRoutes.COACH) },
          modifier = Modifier.testTag("drawer_coach_item"),
        )
      }

      item(key = "drawer_draft") {
        DrawerHubItemRow(
          icon = Icons.Default.Groups,
          title = if (language == AppLanguage.ES) "ช่วยดราฟต์ทีม & เคาน์เตอร์" else "Draft & Counter Picker",
          subtitle =
            if (language == AppLanguage.ES) "คำนวณสมดุลทีม 5v5 และตัวแก้ทางตามเลน"
            else "5v5 team balance and lane counter picks",
          accent = palette.secondary,
          selected = currentRoute == NavRoutes.DRAFT,
          onClick = { onNavigateRoute(NavRoutes.DRAFT) },
          modifier = Modifier.testTag("drawer_draft_item"),
        )
      }

      item(key = "drawer_champions") {
        DrawerHubItemRow(
          icon = Icons.Default.Shield,
          title = if (language == AppLanguage.ES) "คลังแชมเปี้ยน ไอเทม & รูน" else "Champions, Items & Runes",
          subtitle =
            if (language == AppLanguage.ES) "ดูคูลดาวน์ คอมโบ บิลด์ และบันทึกแมตช์"
            else "Abilities, combos, builds, and match journal",
          accent = palette.secondary,
          selected = currentRoute == NavRoutes.CHAMPIONS,
          onClick = { onNavigateRoute(NavRoutes.CHAMPIONS) },
          modifier = Modifier.testTag("drawer_champions_item"),
        )
      }

      item(key = "drawer_scan") {
        DrawerHubItemRow(
          icon = Icons.Default.CameraAlt,
          title = if (language == AppLanguage.ES) "สแกนหน้าจอ & หลังจบเกม" else "Screen Scan & Post-Game",
          subtitle =
            if (language == AppLanguage.ES) "จับภาพ scoreboard เพื่อแนะนำแก้ทางทันที"
            else "Capture scoreboard for instant item adjustments",
          accent = AdvantageEmerald,
          selected = false,
          onClick = onOpenQuickScan,
          modifier = Modifier.testTag("drawer_quick_scan_item"),
        )
      }

      item(key = "drawer_divider") {
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 4.dp),
          color = palette.outlineVariant,
        )
      }

      item(key = "drawer_section_system") {
        Text(
          text = if (language == AppLanguage.ES) "หน้าต่างลอย & ระบบ" else "Overlay & System",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = palette.textMuted,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
      }

      item(key = "drawer_overlay_toggle") {
        Surface(
          onClick = onToggleOverlayHub,
          shape = MaterialTheme.shapes.medium,
          color =
            if (isOverlayHubRunning) AdvantageEmerald.copy(alpha = 0.14f)
            else palette.surface,
          border = minimalSurfaceBorder(if (isOverlayHubRunning) AdvantageEmerald else null),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("drawer_overlay_hub_toggle"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(
                    (if (isOverlayHubRunning) AdvantageEmerald else palette.primaryBright)
                      .copy(alpha = 0.14f)
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = null,
                tint = if (isOverlayHubRunning) AdvantageEmerald else palette.primaryBright,
                modifier = Modifier.size(18.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (language == AppLanguage.ES) "โหมด Bubble ลอย" else "Floating Bubble Hub",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  if (isOverlayHubRunning) {
                    if (language == AppLanguage.ES) "กำลังเปิดใช้งานหน้าต่างลอย" else "Floating overlay active"
                  } else {
                    if (language == AppLanguage.ES) "แตะเพื่อเปิดใช้งานขณะเล่นเกม" else "Tap to launch in-game bubble"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Switch(
              checked = isOverlayHubRunning,
              onCheckedChange = { onToggleOverlayHub() },
            )
          }
        }
      }

      item(key = "drawer_patch") {
        DrawerHubItemRow(
          icon = Icons.Default.Update,
          title = if (language == AppLanguage.ES) "ศูนย์อัปเดตแพตช์ & OTA" else "Patch & OTA Center",
          subtitle =
            if (language == AppLanguage.ES) "ซิงค์แพตช์ นำเข้า JSON และสำรองย้อนแพตช์"
            else "Sync patch metadata and signed OTA packs",
          accent = palette.primaryBright,
          selected = currentRoute == NavRoutes.PATCH_CENTER,
          badgeText = activePatchVersion,
          onClick = onOpenPatchCenter,
          modifier = Modifier.testTag("drawer_patch_item"),
        )
      }

      item(key = "drawer_settings") {
        DrawerHubItemRow(
          icon = Icons.Default.Settings,
          title = if (language == AppLanguage.ES) "ตั้งค่ารูปแบบ & ระบบ" else "Appearance & Settings",
          subtitle =
            if (language == AppLanguage.ES) "ธีม ฟอนต์ ขนาดไอคอน โมเดล AI และ Bubble"
            else "Themes, fonts, icon density, AI models, bubble",
          accent = palette.textSecondary,
          selected = currentRoute == NavRoutes.SETTINGS,
          onClick = onOpenSettings,
          modifier = Modifier.testTag("drawer_settings_item"),
        )
      }

      item(key = "drawer_bottom_spacer") { Spacer(modifier = Modifier.height(8.dp)) }
    }
    }
  }
}

@Composable
private fun DrawerHubItemRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  selected: Boolean,
  badgeText: String? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRiftPalette.current
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.medium,
    color = if (selected) palette.primaryContainer else palette.surface,
    border = minimalSurfaceBorder(if (selected) palette.primary else null),
    modifier = modifier.fillMaxWidth().minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = if (selected) 0.22f else 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
          color = if (selected) palette.primaryBright else palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = palette.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (!badgeText.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = if (selected) palette.surfaceHigh else palette.primaryContainer,
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = palette.primaryBright,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            maxLines = 1,
          )
        }
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = title,
        tint = if (selected) palette.primaryBright else palette.textMuted,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
