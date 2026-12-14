package com.riftwise.app.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.ai.AiModelCatalog
import com.riftwise.app.ai.AiModelSpec
import com.riftwise.app.ai.AiProviderId
import com.riftwise.app.ai.ExternalApiKeyStatus
import com.riftwise.app.data.local.CoachCacheStats
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.ProviderKeyTestState


@Composable
fun AiEngineControlStrip(
  selectedModelId: String,
  keyStatus: ExternalApiKeyStatus,
  cacheStats: CoachCacheStats,
  cooldownModelIds: Set<String>,
  forVision: Boolean,
  language: AppLanguage,
  onOpenModelPicker: () -> Unit,
  onOpenApiKeys: () -> Unit,
  onOpenCacheInfo: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val prefs = LocalUserPrefs.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val arrowIconSize = if (compactIcons) 15.dp else 20.dp
  val pillIconSize = if (compactIcons) 13.dp else 17.dp
  val activeSpec = AiModelCatalog.findById(selectedModelId)
  val isInCooldown = activeSpec.id in cooldownModelIds
  val isMissingKey = activeSpec.provider.requiresApiKey && !keyStatus.hasKeyFor(activeSpec.provider)
  val dotColor =
    when {
      isMissingKey -> ThreatCrimson
      isInCooldown -> WarningAmber
      activeSpec.provider.requiresApiKey -> palette.primaryBright
      else -> AdvantageEmerald
    }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = palette.surface,
    border = minimalSurfaceBorder(palette.outline.copy(alpha = 0.75f)),
    modifier = Modifier.fillMaxWidth().testTag("coach_model_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      // Active Model Switcher Chip
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = palette.surfaceHigh,
        border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.5f)),
        modifier =
          Modifier.weight(1f)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenModelPicker)
            .testTag("coach_model_selector_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
          Text(
            text =
              if (forVision) {
                "Vision: ${activeSpec.shortBadge}"
              } else {
                activeSpec.displayName
              },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (isInCooldown) {
            Text(
              text = if (language == AppLanguage.TH) "พักลิมิต" else "Cooldown",
              style = MaterialTheme.typography.labelSmall,
              color = WarningAmber,
              maxLines = 1,
            )
          }
          Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription =
              if (language == AppLanguage.TH) "เปลี่ยนโมเดล AI" else "Switch AI Model",
            tint = palette.secondary,
            modifier = Modifier.size(arrowIconSize),
          )
        }
      }

      // Cache Savings Pill
      if (!forVision) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            if (cacheStats.entryCount > 0) AdvantageEmerald.copy(alpha = 0.14f)
            else palette.surfaceHigh,
          border =
            minimalSurfaceBorder(
              if (cacheStats.entryCount > 0) AdvantageEmerald.copy(alpha = 0.5f)
              else palette.outline.copy(alpha = 0.6f)
            ),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onOpenCacheInfo)
              .testTag("coach_cache_stats_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Bolt,
              contentDescription = if (language == AppLanguage.TH) "แคชประหยัดโทเคน" else "Cached responses",
              tint = if (cacheStats.entryCount > 0) AdvantageEmerald else palette.textSecondary,
              modifier = Modifier.size(pillIconSize),
            )
            Text(
              text =
                if (cacheStats.totalHitsSaved > 0) {
                  "${cacheStats.entryCount} (${cacheStats.totalHitsSaved}x)"
                } else {
                  "${cacheStats.entryCount}"
                },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (cacheStats.entryCount > 0) AdvantageEmerald else palette.textSecondary,
              maxLines = 1,
            )
          }
        }
      }

      // External Free Keys Button
      val extCount = keyStatus.configuredExternalCount
      Surface(
        shape = RoundedCornerShape(8.dp),
        color =
          if (extCount > 0) palette.primary.copy(alpha = 0.16f)
          else palette.surfaceHigh,
        border =
          minimalSurfaceBorder(
            if (extCount > 0) palette.primary.copy(alpha = 0.7f) else palette.secondary.copy(alpha = 0.5f)
          ),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenApiKeys)
            .testTag("coach_api_keys_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Key,
            contentDescription = if (language == AppLanguage.TH) "ตั้งค่า Free API Key" else "Manage Free API Keys",
            tint = if (extCount > 0) palette.primaryBright else palette.secondary,
            modifier = Modifier.size(pillIconSize),
          )
          Text(
            text =
              if (extCount > 0) "Key ($extCount)"
              else if (language == AppLanguage.TH) "+ Key ฟรี"
              else "+ Key",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (extCount > 0) palette.primaryBright else palette.secondary,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
