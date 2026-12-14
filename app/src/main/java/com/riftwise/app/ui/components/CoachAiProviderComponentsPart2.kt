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
fun ModelPickerBottomSheet(
  selectedModelId: String,
  keyStatus: ExternalApiKeyStatus,
  cooldownModelIds: Set<String>,
  forVision: Boolean,
  language: AppLanguage,
  onSelectModel: (String) -> Unit,
  onOpenApiKeys: () -> Unit,
  onDismiss: () -> Unit,
  availableModels: List<AiModelSpec> = AiModelCatalog.allKnownModels(),
  customModelIds: Set<String> = emptySet(),
  isRefreshingModels: Boolean = false,
  modelRefreshMessage: String? = null,
  onRefreshModels: () -> Unit = {},
  onAddCustomModel: (AiProviderId, String) -> Unit = { _, _ -> },
  onRemoveCustomModel: (String) -> Unit = {},
) {
  val palette = LocalRiftPalette.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val sheetIconSize = if (compactIcons) 15.dp else 19.dp
  var customProvider by remember { mutableStateOf(AiProviderId.GROQ) }
  var customModelInput by remember { mutableStateOf("") }

  AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    contentColor = palette.textPrimary,
    modifier = Modifier.testTag("model_picker_sheet"),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().testTag("model_picker_lazy_column"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
                if (forVision) {
                  if (language == AppLanguage.TH) "เลือกโมเดลสำหรับ Live Coach (สแกนภาพ)"
                  else "Select Live Coach Vision Model"
                } else {
                  if (language == AppLanguage.TH) "เลือกโมเดล AI Coach (สลับได้ทันที)"
                  else "Select AI Coach Model"
                },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = palette.primaryBright,
            )
            Text(
              text =
                if (language == AppLanguage.TH) {
                  "เลือก Auto เพื่อสลับโมเดลฟรีอัตโนมัติ หรือดึง/เพิ่มโมเดลจาก API Key ได้อิสระ"
                } else {
                  "Use Auto for smart fallback, or refresh/add any model ID from your API keys."
                },
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_model_picker_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                onDismiss()
                onOpenApiKeys()
              },
              border = minimalSurfaceBorder(palette.primary.copy(alpha = 0.75f)),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("model_picker_manage_keys_button"),
            ) {
              Icon(Icons.Default.Key, contentDescription = null, tint = palette.primaryBright, modifier = Modifier.size(sheetIconSize))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (language == AppLanguage.TH) "Keys (${keyStatus.configuredExternalCount}/3)"
                  else "Keys (${keyStatus.configuredExternalCount}/3)",
                color = palette.primaryBright,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = onRefreshModels,
              enabled = !isRefreshingModels,
              border = minimalSurfaceBorder(palette.secondary.copy(alpha = 0.75f)),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("model_picker_refresh_button"),
            ) {
              if (isRefreshingModels) {
                CircularProgressIndicator(
                  modifier = Modifier.size(sheetIconSize),
                  strokeWidth = 2.dp,
                  color = palette.secondary,
                )
              } else {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(sheetIconSize))
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (language == AppLanguage.TH) "รีเฟรชโมเดล"
                  else "Refresh Models",
                color = palette.secondary,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
              )
            }
          }

          if (!modelRefreshMessage.isNullOrBlank()) {
            Text(
              text = modelRefreshMessage,
              style = MaterialTheme.typography.labelSmall,
              color = palette.secondary,
            )
          }

          // Inline Custom Model ID entry
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.surfaceHigh,
            border = minimalSurfaceBorder(palette.outline.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text =
                  if (language == AppLanguage.TH) "เพิ่มชื่อโมเดลเอง (Custom Model ID)"
                  else "Add Custom Model ID",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                AiModelCatalog.externalProviders.forEach { prov ->
                  val selectedProv = customProvider == prov
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selectedProv) palette.primary.copy(alpha = 0.2f) else palette.surface,
                    border = minimalSurfaceBorder(if (selectedProv) palette.primary else palette.outline),
                    modifier =
                      Modifier.clip(RoundedCornerShape(8.dp)).clickable { customProvider = prov },
                  ) {
                    Text(
                      text = prov.shortLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = if (selectedProv) FontWeight.Bold else FontWeight.Medium,
                      color = if (selectedProv) palette.primaryBright else palette.textSecondary,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = customModelInput,
                  onValueChange = { customModelInput = it },
                  singleLine = true,
                  placeholder = {
                    Text(
                      text =
                        when (customProvider) {
                          AiProviderId.GROQ -> "e.g. qwen/qwen3-32b"
                          AiProviderId.OPENROUTER -> "e.g. deepseek/deepseek-r1:free"
                          else -> "e.g. gemini-2.5-pro"
                        },
                      style = MaterialTheme.typography.bodySmall,
                    )
                  },
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = palette.primaryBright,
                      unfocusedBorderColor = palette.outline,
                      focusedTextColor = palette.textPrimary,
                      unfocusedTextColor = palette.textPrimary,
                    ),
                  modifier = Modifier.weight(1f).testTag("custom_model_input"),
                )
                Button(
                  onClick = {
                    val trimmed = customModelInput.trim()
                    if (trimmed.isNotEmpty()) {
                      onAddCustomModel(customProvider, trimmed)
                      customModelInput = ""
                    }
                  },
                  enabled = customModelInput.isNotBlank(),
                  colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("add_custom_model_button"),
                ) {
                  Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (language == AppLanguage.TH) "เพิ่ม" else "Add")
                }
              }
            }
          }
        }
      }

      val groupedProviders =
        listOf(
          AiProviderId.AUTO_POOL,
          AiProviderId.FIREBASE_AI,
          AiProviderId.GROQ,
          AiProviderId.OPENROUTER,
          AiProviderId.GOOGLE_AI_STUDIO,
        )

      groupedProviders.forEach { provider ->
        val models =
          availableModels.filter {
            it.provider == provider && (!forVision || it.supportsVision)
          }
        if (models.isNotEmpty()) {
          item(key = "header_${provider.name}") {
            Text(
              text = if (language == AppLanguage.TH) provider.labelTh else provider.labelEn,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (provider.requiresApiKey) palette.primaryBright else palette.secondary,
              modifier = Modifier.padding(top = 4.dp),
            )
          }
          models.forEach { spec ->
            item(key = "model_${spec.id}") {
              val isSelected = selectedModelId == spec.id
              val hasKey = !spec.provider.requiresApiKey || keyStatus.hasKeyFor(spec.provider)
              val isCooldown = spec.id in cooldownModelIds
              val isCustom = spec.id in customModelIds
              ModelOptionRow(
                spec = spec,
                isSelected = isSelected,
                hasKey = hasKey,
                isCooldown = isCooldown,
                isCustom = isCustom,
                language = language,
                onRemoveCustom = { onRemoveCustomModel(spec.id) },
                onClick = {
                  if (hasKey) {
                    onSelectModel(spec.id)
                    onDismiss()
                  } else {
                    onDismiss()
                    onOpenApiKeys()
                  }
                },
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
