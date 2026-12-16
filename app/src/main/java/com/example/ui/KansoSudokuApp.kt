package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.UiState
import com.example.engine.Difficulty
import com.example.ui.screens.GameScreen
import com.example.ui.screens.PlayHubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalSudokuColors
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.SudokuViewModel
import com.example.ui.viewmodel.UiEvent

@Composable
fun KansoSudokuApp(
    viewModel: SudokuViewModel,
    displayName: String?,
    email: String?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val savedGame by viewModel.savedGame.collectAsStateWithLifecycle()
    val statsState by viewModel.statsState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val selectedStatsDifficulty by viewModel.selectedStatsDifficulty.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                UiEvent.NoCellSelected -> context.getString(R.string.game_no_cell_selected)
                UiEvent.NotesFilled -> context.getString(R.string.game_all_notes_filled)
                UiEvent.NotesCleared -> context.getString(R.string.game_all_notes_cleared)
                UiEvent.NoHintAvailable -> context.getString(R.string.hint_none_available)
                UiEvent.StatsReset -> context.getString(R.string.settings_stats_reset_done)
                is UiEvent.SyncError -> context.getString(R.string.common_sync_error, event.detail)
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = gameState.isInGame) {
        viewModel.exitGameToHub()
    }
    BackHandler(enabled = !gameState.isInGame && selectedTab != AppTab.PLAY) {
        viewModel.selectTab(AppTab.PLAY)
    }

    val statsList = (statsState as? UiState.Success)?.data.orEmpty()
    val historyList = (historyState as? UiState.Success)?.data.orEmpty()
    val statsByDifficulty = remember(statsList) {
        statsList.associateBy { Difficulty.fromRaw(it.difficulty) }
    }
    val overallSummary = remember(statsList, historyList) {
        viewModel.computeStatsSummary(statsList, historyList, filter = null)
    }
    val filteredSummary = remember(statsList, historyList, selectedStatsDifficulty) {
        viewModel.computeStatsSummary(statsList, historyList, filter = selectedStatsDifficulty)
    }
    val firstName = remember(displayName) {
        displayName?.trim()?.substringBefore(" ")?.takeIf { it.isNotEmpty() }
    }

    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(cs.background)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cs.primary.copy(alpha = if (boardColors.isDark) 0.14f else 0.06f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f,
                    ),
                )
            },
    ) {
        val useRail = maxWidth >= 840.dp

        val tabContent: @Composable (Modifier) -> Unit = { contentModifier ->
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "tabTransition",
                modifier = contentModifier,
            ) { tab ->
                when (tab) {
                    AppTab.PLAY -> PlayHubScreen(
                        firstName = firstName,
                        themeMode = preferences.themeMode,
                        savedGame = savedGame,
                        localGame = gameState,
                        statsByDifficulty = statsByDifficulty,
                        overallSummary = overallSummary,
                        onCycleTheme = viewModel::cycleThemeMode,
                        onResumeGame = viewModel::resumeSavedGame,
                        onStartNewGame = { diff, recordAbandoned ->
                            viewModel.startNewGame(diff, recordAbandoned)
                        },
                    )
                    AppTab.STATS -> StatsScreen(
                        statsState = statsState,
                        historyState = historyState,
                        selectedDifficulty = selectedStatsDifficulty,
                        summary = filteredSummary,
                        onSelectDifficulty = viewModel::selectStatsDifficulty,
                        onStartPuzzleClick = { viewModel.selectTab(AppTab.PLAY) },
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        displayName = displayName,
                        email = email,
                        preferences = preferences,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onUpdatePreference = viewModel::updatePreference,
                        onResetStats = viewModel::resetStatistics,
                        onSignOut = {
                            viewModel.onAppForegroundChanged(false)
                            onSignOut()
                        },
                    )
                }
            }
        }

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = cs.surfaceContainerLow,
                    windowInsets = WindowInsets.safeDrawing,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    for (tab in AppTab.entries) {
                        val selected = selectedTab == tab
                        val (labelRes, selectedIcon, unselectedIcon) = tabMeta(tab)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) selectedIcon else unselectedIcon,
                                    contentDescription = stringResource(labelRes),
                                )
                            },
                            label = { Text(stringResource(labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = cs.onPrimaryContainer,
                                selectedTextColor = cs.primary,
                                indicatorColor = cs.primaryContainer,
                                unselectedIconColor = cs.onSurfaceVariant,
                                unselectedTextColor = cs.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                        )
                    }
                }
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) { innerPadding ->
                    tabContent(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = cs.surface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 2.dp,
                    ) {
                        for (tab in AppTab.entries) {
                            val selected = selectedTab == tab
                            val (labelRes, selectedIcon, unselectedIcon) = tabMeta(tab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = stringResource(labelRes),
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.onPrimaryContainer,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                tabContent(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }

        // Distraction-free full-screen GameScreen overlay
        AnimatedVisibility(
            visible = gameState.isInGame,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 14 },
            exit = fadeOut(tween(170)) + slideOutVertically(tween(200)) { it / 14 },
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                GameScreen(
                    state = gameState,
                    preferences = preferences,
                    onBack = viewModel::exitGameToHub,
                    onCellClick = viewModel::selectCell,
                    onDigitClick = { viewModel.inputDigit(it) },
                    onDigitLongClick = viewModel::toggleLockedDigit,
                    onUndo = viewModel::undo,
                    onErase = viewModel::eraseSelected,
                    onToggleNotes = viewModel::toggleNotesMode,
                    onRequestHint = viewModel::requestHint,
                    onApplyHint = viewModel::applyActiveHint,
                    onDismissHint = viewModel::dismissHint,
                    onAutoFillNotes = viewModel::autoFillNotes,
                    onClearNotes = viewModel::clearAllNotes,
                    onPause = viewModel::pauseGame,
                    onResume = viewModel::resumeGame,
                    onRestart = viewModel::restartCurrentPuzzle,
                    onStartNewGame = { diff ->
                        viewModel.startNewGame(diff, recordPreviousAsAbandoned = !gameState.isWon)
                    },
                    onContinueWithoutLimit = viewModel::continueWithoutMistakeLimit,
                    onViewStatsFromVictory = viewModel::openStatsFromVictory,
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 12.dp),
                )
            }
        }
    }
}

private fun tabMeta(tab: AppTab) = when (tab) {
    AppTab.PLAY -> Triple(R.string.nav_play, Icons.Rounded.GridView, Icons.Outlined.GridView)
    AppTab.STATS -> Triple(R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart)
    AppTab.SETTINGS -> Triple(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}
