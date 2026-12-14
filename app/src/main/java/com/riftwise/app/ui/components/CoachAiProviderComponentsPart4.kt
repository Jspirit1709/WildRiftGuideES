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
internal fun ProviderKeyCard(
  provider: AiProviderId,
  hasSavedKey: Boolean,
  maskedPreview: String,
  testState: ProviderKeyTestState,
  language: AppLanguage,
  onSaveAndTest: (String) -> Unit,
  onClear: () -> Unit,
) {
  val palette = LocalRiftPalette.current
  val compactIcons = LocalIconSizePreset.current == IconSizePreset.COMPACT
  val btnIconSize = if (compactIcons) 15.dp else 19.dp
  var keyInput by remember(provider) { mutableStateOf("") }
  var showKey by remember(provider) { mutableStateOf(false) }

  val guideHint =
    when (provider) {
      AiProviderId.GROQ ->
        if (language == AppLanguage.TH) {
          "สมัครฟรีที่ console.groq.com -> API Keys (ขึ้นต้นด้วย gsk_...) โควตาเร็วมาก"
        } else {
          "Free at console.groq.com -> API Keys (starts with gsk_...). Ultra-fast LPU inference."
        }
      AiProviderId.OPENROUTER ->
        if (language == AppLanguage.TH) {
          "สมัครฟรีที่ openrouter.ai/keys (ขึ้นต้นด้วย sk-or-...) ใช้กับโมเดล :free ได้ฟรี"
        } else {
          "Free at openrouter.ai/keys (starts with sk-or-...). Works with $0 :free models."
        }
      AiProviderId.GOOGLE_AI_STUDIO ->
        if (language == AppLanguage.TH) {
          "สร้าง Key ฟรีที่ aistudio.google.com/apikey (ขึ้นต้นด้วย AIza...) รองรับทั้งแชทและ Live Vision"
        } else {
          "Free at aistudio.google.com/apikey (starts with AIza...). Supports Chat + Live Vision."
        }
      else -> ""
    }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = palette.surfaceHigh,
    border =
      minimalSurfaceBorder(
        if (hasSavedKey) AdvantageEmerald.copy(alpha = 0.6f) else palette.outline
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (language == AppLanguage.TH) provider.labelTh else provider.labelEn,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = palette.primaryBright,
          modifier = Modifier.weight(1f),
        )
        StatusTagPill(
          text =
            if (hasSavedKey) {
              if (language == AppLanguage.TH) "บันทึกแล้ว ($maskedPreview)" else "Saved ($maskedPreview)"
            } else {
              if (language == AppLanguage.TH) "ยังไม่ใส่ Key" else "Not set"
            },
          color = if (hasSavedKey) AdvantageEmerald else palette.textSecondary,
        )
      }

      Text(
        text = guideHint,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textSecondary,
      )

      OutlinedTextField(
        value = keyInput,
        onValueChange = { keyInput = it },
        singleLine = true,
        visualTransformation =
          if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
        placeholder = {
          Text(
            text =
              if (hasSavedKey) {
                if (language == AppLanguage.TH) "วาง Key ใหม่เพื่อเปลี่ยน..." else "Paste new key to replace..."
              } else {
                if (language == AppLanguage.TH) "วาง API Key ที่นี่..." else "Paste API Key here..."
              },
            maxLines = 1,
          )
        },
        trailingIcon = {
          IconButton(onClick = { showKey = !showKey }) {
            Icon(
              imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = if (showKey) "Hide key" else "Show key",
            )
          }
        },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.secondary,
            unfocusedBorderColor = palette.outline,
          ),
        modifier = Modifier.fillMaxWidth().testTag("api_key_input_${provider.name}"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = { onSaveAndTest(keyInput) },
          enabled = keyInput.isNotBlank() && !testState.isTesting,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = palette.secondary,
              contentColor = palette.onSecondary,
            ),
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("api_key_save_button_${provider.name}"),
        ) {
          if (testState.isTesting) {
            CircularProgressIndicator(
              color = palette.onSecondary,
              modifier = Modifier.size(btnIconSize),
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (language == AppLanguage.TH) "กำลังทดสอบ..." else "Testing...")
          } else {
            Text(
              text = if (language == AppLanguage.TH) "ทดสอบ & บันทึก Key" else "Test & Save Key",
              fontWeight = FontWeight.Bold,
            )
          }
        }

        if (hasSavedKey) {
          OutlinedButton(
            onClick = {
              keyInput = ""
              onClear()
            },
            border = minimalSurfaceBorder(ThreatCrimson.copy(alpha = 0.7f)),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("api_key_clear_button_${provider.name}"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = if (language == AppLanguage.TH) "ลบ Key" else "Clear key",
              tint = ThreatCrimson,
              modifier = Modifier.size(btnIconSize),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (language == AppLanguage.TH) "ลบ" else "Clear", color = ThreatCrimson)
          }
        }
      }

      testState.lastResult?.let { res ->
        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            if (res.isValid) AdvantageEmerald.copy(alpha = 0.14f)
            else ThreatCrimson.copy(alpha = 0.14f),
          border =
            minimalSurfaceBorder(
              if (res.isValid) AdvantageEmerald.copy(alpha = 0.6f)
              else ThreatCrimson.copy(alpha = 0.6f)
            ),
          modifier = Modifier.fillMaxWidth().testTag("api_key_test_result_${provider.name}"),
        ) {
          Text(
            text = res.message,
            style = MaterialTheme.typography.labelSmall,
            color = if (res.isValid) AdvantageEmerald else ThreatCrimson,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}
