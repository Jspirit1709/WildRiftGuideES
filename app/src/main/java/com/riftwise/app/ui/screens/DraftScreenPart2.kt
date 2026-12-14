package com.riftwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.Lane
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.ChampionPickerBottomSheet
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.TacticalMeterBar
import com.riftwise.app.ui.components.TierBadge
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.WarningAmber
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.DraftUiState


@Composable
internal fun DraftFiveSlotRow(
  champions: List<ChampionData>,
  accent: Color,
  tagPrefix: String,
  myChampionId: String? = null,
  onSetMyChampion: ((String) -> Unit)? = null,
  onOpenPicker: () -> Unit,
  onOpenProfile: (String) -> Unit,
  onRemove: (String) -> Unit,
) {
  val isMiniMode = LocalInGameMiniMode.current
  val palette = LocalRiftPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(if (isMiniMode) 4.dp else 8.dp),
  ) {
    for (i in 0 until 5) {
      val champ = champions.getOrNull(i)
      val isMe = champ != null && onSetMyChampion != null && champ.id == myChampionId
      val slotAccent = if (isMe) HextechGold else accent
      Surface(
        modifier =
          Modifier.weight(1f)
            .height(if (isMiniMode) 58.dp else 68.dp)
            .clip(MaterialTheme.shapes.small)
            .then(if (champ == null) Modifier.clickable(onClick = onOpenPicker) else Modifier)
            .testTag("${tagPrefix}_slot_$i"),
        color =
          if (champ != null) slotAccent.copy(alpha = if (isMe) 0.22f else 0.14f)
          else palette.surfaceHigh,
        border =
          minimalSurfaceBorder(
            if (champ != null) slotAccent.copy(alpha = if (isMe) 0.85f else 0.55f) else palette.outline
          ),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(3.dp)) {
          if (champ != null) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier =
                Modifier.fillMaxSize()
                  .clip(MaterialTheme.shapes.small)
                  .clickable { onOpenProfile(champ.id) }
                  .padding(top = 4.dp)
                  .testTag("${tagPrefix}_profile_$i"),
            ) {
              ChampionCrestAvatar(champion = champ, size = 32.dp)
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = champ.nameEn,
                style = MaterialTheme.typography.labelSmall,
                color = if (isMe) HextechGold else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (onSetMyChampion != null) {
              Box(
                modifier =
                  Modifier.align(Alignment.TopStart)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(
                      if (isMe) HextechGold.copy(alpha = 0.9f)
                      else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    )
                    .clickable { onSetMyChampion(champ.id) }
                    .testTag("${tagPrefix}_set_me_$i"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Default.Star,
                  contentDescription = "Set My Champion",
                  tint = if (isMe) MaterialTheme.colorScheme.surface else HextechGold,
                  modifier = Modifier.size(12.dp),
                )
              }
            }
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .size(20.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                  .clickable { onRemove(champ.id) }
                  .testTag("${tagPrefix}_remove_$i"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Default.Close,
                contentDescription = "Remove",
                tint = accent,
                modifier = Modifier.size(12.dp),
              )
            }
          } else {
            Icon(
              Icons.Default.Add,
              contentDescription = "Add",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
