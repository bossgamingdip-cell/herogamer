package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.auth.signOutUser
import com.example.ui.components.WinJackpotCelebrationOverlay
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepEmeraldContainer
import com.example.ui.theme.DeepJadeSurface
import com.example.ui.theme.LuminousEmerald
import com.example.ui.theme.MutedJade
import com.example.ui.theme.ObsidianEmerald
import com.example.ui.viewmodel.DragonViewModel

enum class DragonTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PREDICTOR("Predictor", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    PATTERNS("Patterns", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    HISTORY("History", Icons.Filled.History, Icons.Outlined.History),
    VIP_HUB("VIP Hub", Icons.Filled.Hub, Icons.Outlined.Hub)
}

@Composable
fun DragonDashboard(
    viewModel: DragonViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedSignalsState by viewModel.savedSignalsState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(DragonTab.PREDICTOR) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (activeTab != DragonTab.PREDICTOR) {
        BackHandler {
            activeTab = DragonTab.PREDICTOR
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ObsidianEmerald, Color(0xFF091B13), ObsidianEmerald)
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = DeepJadeSurface
                    ) {
                        DragonTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = LuminousEmerald,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = DeepEmeraldContainer,
                                    unselectedIconColor = MutedJade,
                                    unselectedTextColor = MutedJade
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DeepJadeSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        DragonTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LuminousEmerald,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = DeepEmeraldContainer,
                                    unselectedIconColor = MutedJade,
                                    unselectedTextColor = MutedJade
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.widthIn(max = 760.dp)) {
                        when (activeTab) {
                            DragonTab.PREDICTOR -> PredictorScreen(
                                state = uiState,
                                onSelectMode = viewModel::selectGameMode,
                                onSyncServer = { viewModel.syncLiveServer(silent = false) },
                                onRunAiSignal = viewModel::runDragonAiSignal,
                                onSaveEngineSignal = viewModel::saveEngineSignalToCloud,
                                onRecordManualDigit = { digit -> viewModel.recordManualDraw(digit) }
                            )
                            DragonTab.PATTERNS -> PatternsScreen(state = uiState)
                            DragonTab.HISTORY -> HistoryScreen(
                                signalsState = savedSignalsState,
                                onResolveSignal = viewModel::resolveSignalManually,
                                onDeleteSignal = viewModel::deleteSignal
                            )
                            DragonTab.VIP_HUB -> VipHubScreen(
                                state = uiState,
                                onSyncServer = { viewModel.syncLiveServer(silent = false) },
                                onSelectMode = viewModel::selectGameMode,
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        WinJackpotCelebrationOverlay(
            banner = uiState.celebration,
            onDismiss = viewModel::dismissCelebration
        )
    }
}
