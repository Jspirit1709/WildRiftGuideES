package com.riftwise.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.local.SavedMatchupEntity
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.DamageTypeBadge
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.TierBadge
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.HextechGoldBright
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.AnalyzerUiState


@Composable
fun AnalyzerSavedMatchupsCard(
  savedMatchups: List<SavedMatchupEntity>,
  onLoadSavedMatchup: (SavedMatchupEntity) -> Unit,
  onDeleteSavedMatchup: (Long) -> Unit,
) {
  val strings = LocalUiStrings.current
  HextechCard {
    Text(text = strings.savedMatchupsTitle, style = MaterialTheme.typography.titleSmall)
    Spacer(modifier = Modifier.height(6.dp))
    savedMatchups.take(3).forEach { saved ->
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable { onLoadSavedMatchup(saved) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${saved.label} (${saved.lane.labelEn})",
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onDeleteSavedMatchup(saved.id) }) {
          Icon(
            Icons.Default.DeleteOutline,
            contentDescription = "Delete preset",
            tint = ThreatCrimson,
          )
        }
      }
    }
  }
}
