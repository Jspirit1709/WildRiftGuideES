package com.riftwise.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.CustomBuildData
import com.riftwise.app.data.model.IconSizePreset
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.tier3BootUpgradeId
import com.riftwise.app.data.remote.DDragonIconResolver
import com.riftwise.app.ui.components.AbilityIconBadge
import com.riftwise.app.ui.components.ChampionCrestAvatar
import com.riftwise.app.ui.components.CustomBuildEditorSheet
import com.riftwise.app.ui.components.DamageTypeBadge
import com.riftwise.app.ui.components.HextechCard
import com.riftwise.app.ui.components.ItemIconSlot
import com.riftwise.app.ui.components.MiniInspectHost
import com.riftwise.app.ui.components.MiniInspectTarget
import com.riftwise.app.ui.components.PatchBadgePill
import com.riftwise.app.ui.components.SpellIconSlot
import com.riftwise.app.ui.components.TierBadge
import com.riftwise.app.ui.components.WildRiftRuneLoadoutStrip
import com.riftwise.app.ui.components.WinRatePillsRow
import com.riftwise.app.ui.components.buildDefaultCustomDraft
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.LocalIconSizePreset
import com.riftwise.app.ui.theme.LocalInGameMiniMode
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUserPrefs
import com.riftwise.app.ui.theme.SkillViolet
import com.riftwise.app.ui.theme.ThreatCrimson
import com.riftwise.app.ui.theme.minimalSurfaceBorder
import com.riftwise.app.ui.viewmodel.ChampionsUiState



  editingCustomBuild?.let { draft ->
    CustomBuildEditorSheet(
      initialBuild = draft,
      allChampions = state.allChampions,
      itemsById = state.itemsById,
      runesById = state.runesById,
      spellsById = state.spellsById,
      language = lang,
      onSave = { saved ->
        onSaveCustomBuild(saved)
        editingCustomBuild = null
      },
      onDismiss = { editingCustomBuild = null },
    )
  }

  MiniInspectHost(
    target = miniInspectTarget,
    language = lang,
    onDismiss = { miniInspectTarget = null },
    itemsById = state.itemsById,
  )
}
