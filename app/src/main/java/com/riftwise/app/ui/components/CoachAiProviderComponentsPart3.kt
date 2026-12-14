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
internal fun ModelOptionRow(
  spec: AiModelSpec,
  isSelected: Boolean,
  hasKey: Boolean,
  isCooldown: Boolean,
  isCustom: Boolean = false,
  language: AppLanguage,
  onRemoveCustom: () -> Unit = {},
  onClick: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val rowIconSize = if (compactIcons) 15.dp else 19.dp
  val borderColor =
    when {
      isSelected -> palette.secondary
      !hasKey -> palette.outline.copy(alpha = 0.5f)
      isCooldown -> WarningAmber.copy(alpha = 0.65f)
      else -> palette.outline
    }
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = if (isSelected) palette.surfaceHighest else palette.surfaceHigh,
    border = minimalSurfaceBorder(borderColor, width = if (isSelected) 1.5.dp else 1.dp),
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("model_option_${spec.id}"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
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
            imageVector =
              when {
                isSelected -> Icons.Default.CheckCircle
                !hasKey -> Icons.Default.Lock
                else -> Icons.Default.AutoAwesome
              },
            contentDescription = null,
            tint =
              when {
                isSelected -> palette.secondary
                !hasKey -> WarningAmber
                else -> palette.primaryBright
              },
            modifier = Modifier.size(rowIconSize),
          )
          Text(
            text = spec.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (hasKey) palette.textPrimary else palette.textSecondary,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (isCustom) {
              StatusTagPill(
                text = "Custom",
                color = palette.secondary,
              )
            }
            if (spec.supportsVision && spec.id != AiModelCatalog.AUTO_MODEL_ID) {
              StatusTagPill(
                text = "Vision",
                color = AdvantageEmerald,
              )
            }
            if (!hasKey) {
              StatusTagPill(
                text = if (language == AppLanguage.TH) "ใส่ Key ฟรี" else "Add Key",
                color = palette.primaryBright,
              )
            } else if (isCooldown) {
              StatusTagPill(
                text = if (language == AppLanguage.TH) "พักลิมิต" else "Cooldown",
                color = WarningAmber,
              )
            }
          }
          if (isCustom) {
            IconButton(
              onClick = onRemoveCustom,
              modifier = Modifier.size(28.dp),
            ) {
              Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Remove custom model",
                tint = ThreatCrimson,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
      Text(
        text = if (language == AppLanguage.TH) spec.descTh else spec.descEn,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textSecondary,
      )
    }
  }
}

@Composable
internal fun StatusTagPill(text: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = color.copy(alpha = 0.14f),
    border = minimalSurfaceBorder(color.copy(alpha = 0.55f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreeApiKeysBottomSheet(
  keyStatus: ExternalApiKeyStatus,
  keyTestStates: Map<AiProviderId, ProviderKeyTestState>,
  language: AppLanguage,
  onSaveAndTestKey: (AiProviderId, String) -> Unit,
  onClearKey: (AiProviderId) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    contentColor = palette.textPrimary,
    modifier = Modifier.testTag("free_api_keys_sheet"),
  ) {
    ProvideSafeTextToolbar {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().testTag("free_keys_lazy_column"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (language == AppLanguage.TH) "เพิ่ม Free API Key สำรองช่วงพีค"
                else "Add Optional Free API Keys",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = palette.primaryBright,
            )
            Text(
              text =
                if (language == AppLanguage.TH) {
                  "เข้ารหัสเก็บเฉพาะบนเครื่องของคุณด้วย Android Keystore • ใช้ร่วมกับ Firebase ฟรีได้ทันที"
                } else {
                  "Encrypted on-device via Android Keystore. Expands your free quota pool alongside Firebase AI."
                },
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_free_keys_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
          }
        }
      }

      AiModelCatalog.externalProviders.forEach { provider ->
        item(key = "ext_key_card_${provider.name}") {
          ProviderKeyCard(
            provider = provider,
            hasSavedKey = keyStatus.hasKeyFor(provider),
            maskedPreview = keyStatus.previewFor(provider),
            testState = keyTestStates[provider] ?: ProviderKeyTestState(),
            language = language,
            onSaveAndTest = { raw -> onSaveAndTestKey(provider, raw) },
            onClear = { onClearKey(provider) },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(14.dp)) }
    }
    }
  }
}

