package com.riftwise.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.OverlayHubTab
import com.riftwise.app.data.remote.LiveVersionCheckState
import com.riftwise.app.overlay.LiveCaptureConsumer
import com.riftwise.app.overlay.OverlayActionBridge
import com.riftwise.app.overlay.OverlayHubService
import com.riftwise.app.ui.components.GameHubDrawerSheet
import com.riftwise.app.ui.components.LiveVersionCheckSheet
import com.riftwise.app.ui.components.MiniWindowTutorialOverlay
import com.riftwise.app.ui.components.PostGameReviewSheet
import com.riftwise.app.ui.components.ProvideSafeTextToolbar
import com.riftwise.app.ui.components.QuickScanBottomSheet
import com.riftwise.app.ui.components.TopBarVersionCheckPill
import com.riftwise.app.ui.screens.AnalyzerScreen
import com.riftwise.app.ui.screens.ChampionDetailScreen
import com.riftwise.app.ui.screens.ChampionsScreen
import com.riftwise.app.ui.screens.CoachScreen
import com.riftwise.app.ui.screens.DraftScreen
import com.riftwise.app.ui.screens.HomeDashboardScreen
import com.riftwise.app.ui.screens.PatchMetaScreen
import com.riftwise.app.ui.screens.SettingsScreen
import com.riftwise.app.ui.theme.AdvantageEmerald
import com.riftwise.app.ui.theme.ArcaneCyan
import com.riftwise.app.ui.theme.HextechGold
import com.riftwise.app.ui.theme.LocalRiftPalette
import com.riftwise.app.ui.theme.LocalUiStrings
import com.riftwise.app.ui.theme.RiftCompanionTheme
import com.riftwise.app.ui.viewmodel.AnalyzerViewModel
import com.riftwise.app.ui.viewmodel.ChampionsViewModel
import com.riftwise.app.ui.viewmodel.CoachViewModel
import com.riftwise.app.ui.viewmodel.DraftViewModel
import com.riftwise.app.ui.viewmodel.HomeAndPatchViewModel
import kotlinx.coroutines.launch




      LaunchedEffect(autoCompactWindow) {
        if (drawerState.isOpen || drawerState.isAnimationRunning) {
          drawerState.snapTo(DrawerValue.Closed)
        }
      }

      Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
      ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        scrimColor = Color.Black.copy(alpha = 0.52f),
        drawerContent = {
          if (
            drawerState.isOpen ||
              drawerState.targetValue == DrawerValue.Open ||
              drawerState.isAnimationRunning
          ) {
            GameHubDrawerSheet(
              currentRoute = currentRoute,
              language = prefs.language,
              activePatchVersion = activePatchLabel,
              currentThemePreset = prefs.darkThemePreset,
              isOverlayHubRunning = overlayHubState.isServiceRunning,
              onNavigateRoute = { route ->
                closeDrawerSafely()
                navigateTopLevel(route)
              },
              onOpenQuickScan = {
                drawerScope.launch { drawerState.snapTo(DrawerValue.Closed) }
                appContainer.quickScanCoordinator.openSheet()
              },
              onToggleOverlayHub = {
                drawerScope.launch { drawerState.snapTo(DrawerValue.Closed) }
                toggleOverlayHub(!overlayHubState.isServiceRunning)
              },
              onOpenPatchCenter = {
                closeDrawerSafely()
                navController.navigate(NavRoutes.PATCH_CENTER)
              },
              onOpenSettings = {
                closeDrawerSafely()
                navController.navigate(NavRoutes.SETTINGS)
              },
              onCycleDarkTheme = homePatchVm::cycleDarkThemePreset,
              onCloseDrawer = { closeDrawerSafely() },
            )
          }
        },
      ) {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets =
          if (showChrome) WindowInsets.safeDrawing
          else WindowInsets(0, 0, 0, 0),
        topBar = {
          if (showChrome) {
            TopAppBar(
              navigationIcon = {
                IconButton(
                  onClick = { drawerScope.launch { drawerState.open() } },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_drawer_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription =
                      if (prefs.language == AppLanguage.TH) "เปิดเมนูศูนย์รวมเครื่องมือ"
                      else "Open Game Hub Menu",
                    tint = palette.textPrimary,
                  )
                }
              },
              title = {
                Text(
                  text =
                    when (currentRoute) {
                      NavRoutes.HOME -> strings.appTitle
                      NavRoutes.ANALYZER -> strings.navAnalyzer
                      NavRoutes.CHAMPIONS -> strings.navChampions
                      NavRoutes.DRAFT -> strings.navDraft
                      NavRoutes.COACH -> strings.navCoach
                      else -> strings.appTitle
                    },
                  style =
                    (if (effectiveMiniMode) MaterialTheme.typography.titleMedium
                     else MaterialTheme.typography.titleLarge)
                      .copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = palette.background,
                  titleContentColor = palette.textPrimary,
                ),
              actions = {
                TopBarVersionCheckPill(
                  state = liveVersionState,
                  language = prefs.language,
                  onClick = {
                    if (liveVersionState !is LiveVersionCheckState.Outdated) {
                      homePatchVm.checkLiveGameVersion()
                    }
                    showVersionCheckSheet = true
                  },
                )
                IconButton(
                  onClick = { toggleOverlayHub(!overlayHubState.isServiceRunning) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_overlay_hub_button"),
                ) {
                  Icon(
                    Icons.Default.Layers,
                    contentDescription =
                      if (prefs.language == AppLanguage.TH) "โหมด Overlay-Hub (Bubble)"
                      else "Overlay-Hub Bubble Mode",
                    tint =
                      if (overlayHubState.isServiceRunning) palette.primaryBright
                      else palette.textMuted,
                  )
                }
                IconButton(
                  onClick = { appContainer.quickScanCoordinator.openSheet() },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_quick_scan_button"),
                ) {
                  Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = strings.quickScanTitle,
                    tint =
                      if (quickScanState.isQuickCaptureActive) AdvantageEmerald
                      else palette.textMuted,
                  )
                }
                IconButton(
                  onClick = {
                    val target = !prefs.inGameMiniMode
                    homePatchVm.setInGameMiniMode(target)
                    if (target && !prefs.hasSeenMiniWindowTutorial) {
                      showMiniTutorial = true
                    }
                  },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_mini_mode_button"),
                ) {
                  Icon(
                    if (prefs.inGameMiniMode) Icons.Default.CloseFullscreen
                    else Icons.Default.PictureInPictureAlt,
                    contentDescription = strings.miniModeTitle,
                    tint =
                      if (effectiveMiniMode) palette.primaryBright
                      else palette.textMuted,
                  )
                }
                if (effectiveMiniMode) {
                  IconButton(
                    onClick = { showMiniTutorial = true },
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("topbar_mini_tutorial_button"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.HelpOutline,
                      contentDescription =
                        if (prefs.language == AppLanguage.TH) "คู่มือ Mini-Window"
                        else "Mini-Window Tutorial",
                      tint = palette.textMuted,
                    )
                  }
                }
                IconButton(
                  onClick = { navController.navigate(NavRoutes.SETTINGS) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("topbar_settings_button"),
                ) {
                  Icon(
                    Icons.Default.Settings,
                    contentDescription = strings.settingsTitle,
                    tint = palette.textMuted,
                  )
                }
              },
            )
          }
        },
        bottomBar = {
          if (showChrome && !useNavRail) {
            NavigationBar(
              containerColor = palette.surfaceNavy,
              tonalElevation = 0.dp,
              modifier = if (effectiveMiniMode) Modifier.height(60.dp) else Modifier,
            ) {
              navItems.forEach { item ->
                val selected = currentRoute == item.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(item.route) },
                  alwaysShowLabel = !effectiveMiniMode,
                  modifier = Modifier.testTag(item.testTag),
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = palette.primaryBright,
                      selectedTextColor = palette.primaryBright,
                      indicatorColor = palette.primaryContainer,
                      unselectedIconColor = palette.textMuted,
                      unselectedTextColor = palette.textMuted,
                    ),
                  icon = { Icon(item.icon, contentDescription = item.labelProvider()) },
                  label = {
                    Text(
                      text = item.labelProvider(),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (showChrome && useNavRail) {
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = palette.surfaceNavy,
            ) {
              navItems.forEach { item ->
                NavigationRailItem(
                  selected = currentRoute == item.route,
                  onClick = { navigateTopLevel(item.route) },
                  modifier = Modifier.testTag(item.testTag),
                  colors =
                    NavigationRailItemDefaults.colors(
                      selectedIconColor = palette.primaryBright,
                      selectedTextColor = palette.primaryBright,
                      indicatorColor = palette.primaryContainer,
                      unselectedIconColor = palette.textMuted,
                      unselectedTextColor = palette.textMuted,
                    ),
                  icon = { Icon(item.icon, contentDescription = item.labelProvider()) },
                  label = { Text(item.labelProvider(), maxLines = 1) },
                )
              }
            }
          }

