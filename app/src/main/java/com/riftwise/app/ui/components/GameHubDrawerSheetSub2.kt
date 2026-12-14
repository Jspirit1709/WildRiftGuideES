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



      item(key = "drawer_patch") {
        DrawerHubItemRow(
          icon = Icons.Default.Update,
          title = if (language == AppLanguage.TH) "ศูนย์อัปเดตแพตช์ & OTA" else "Patch & OTA Center",
          subtitle =
            if (language == AppLanguage.TH) "ซิงค์แพตช์ นำเข้า JSON และสำรองย้อนแพตช์"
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
          title = if (language == AppLanguage.TH) "ตั้งค่ารูปแบบ & ระบบ" else "Appearance & Settings",
          subtitle =
            if (language == AppLanguage.TH) "ธีม ฟอนต์ ขนาดไอคอน โมเดล AI และ Bubble"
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

