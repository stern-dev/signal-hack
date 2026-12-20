package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.Direction
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.SignalHackUiState
import com.example.game.SignalHackViewModel
import com.example.ui.theme.CyberGridBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun SignalHackScreen(
    viewModel: SignalHackViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val shareChooserTitle = stringResource(R.string.share_chooser_title)
    val onShareDaily: () -> Unit = {
        shareText(context, viewModel.buildDailyShareText(), shareChooserTitle)
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(state.damageFlashTick) {
        if (state.damageFlashTick > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase == GamePhase.VICTORY) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberVoid)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (state.showTutorial) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (state.showHighScores) {
                    return@onPreviewKeyEvent if (event.key == Key.Escape) {
                        viewModel.closeHighScores()
                        true
                    } else {
                        true
                    }
                }
                when (event.key) {
                    Key.W, Key.DirectionUp -> {
                        viewModel.onDirectionInput(Direction.UP)
                        true
                    }
                    Key.S, Key.DirectionDown -> {
                        viewModel.onDirectionInput(Direction.DOWN)
                        true
                    }
                    Key.A, Key.DirectionLeft -> {
                        viewModel.onDirectionInput(Direction.LEFT)
                        true
                    }
                    Key.D, Key.DirectionRight -> {
                        viewModel.onDirectionInput(Direction.RIGHT)
                        true
                    }
                    Key.R -> {
                        viewModel.restartCurrentSeed()
                        true
                    }
                    else -> false
                }
            },
    ) {
        // Subtle generated cyberpunk circuit backdrop
        Image(
            painter = painterResource(id = R.drawable.img_cyber_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f),
        )

        // Subtle always-on Canvas Matrix code rain drifting behind the full app
        MatrixRainBackground()

        // Atmospheric radial vignette tint
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB8090D16),
                            Color(0x88090D16),
                            Color(0xE0090D16),
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            val isWide = maxWidth >= 680.dp

            if (isWide) {
                WideCommandDeckLayout(
                    state = state,
                    viewModel = viewModel,
                    onShareDaily = onShareDaily,
                    onTapFeedback = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                )
            } else {
                CompactHandheldLayout(
                    state = state,
                    viewModel = viewModel,
                    onShareDaily = onShareDaily,
                    onTapFeedback = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                )
            }
        }

        AnimatedVisibility(
            visible = state.showTutorial,
            enter = fadeIn() + scaleIn(initialScale = 0.96f),
            exit = fadeOut() + scaleOut(targetScale = 0.98f),
        ) {
            TutorialScreen(
                isReplay = state.isTutorialReplay,
                onSkip = viewModel::skipTutorial,
                onComplete = viewModel::completeTutorial,
            )
        }

        AnimatedVisibility(
            visible = state.showHighScores,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.96f),
        ) {
            HighScoresModal(
                summary = state.highScores,
                dailyStats = state.dailyStats,
                onDismiss = viewModel::closeHighScores,
                onClearScores = viewModel::clearHighScores,
            )
        }

        AnimatedVisibility(
            visible = state.phase == GamePhase.VICTORY,
            enter = fadeIn() + scaleIn(initialScale = 0.93f),
            exit = fadeOut(),
        ) {
            VictoryOverlay(
                state = state,
                onNextSector = viewModel::advanceNextSector,
                onReplaySeed = viewModel::restartCurrentSeed,
                onShareDaily = onShareDaily,
                onPlayClassic = { viewModel.switchGameMode(GameMode.CLASSIC) },
            )
        }

        AnimatedVisibility(
            visible = state.phase == GamePhase.DEFEAT,
            enter = fadeIn() + scaleIn(initialScale = 0.93f),
            exit = fadeOut(),
        ) {
            DefeatOverlay(
                state = state,
                onRetrySeed = viewModel::restartCurrentSeed,
                onNewSeed = viewModel::startNewSeed,
                onPlayClassic = { viewModel.switchGameMode(GameMode.CLASSIC) },
            )
        }
    }
}

@Composable
private fun CompactHandheldLayout(
    state: SignalHackUiState,
    viewModel: SignalHackViewModel,
    onShareDaily: () -> Unit,
    onTapFeedback: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        TopBrandBar(
            seedCode = state.seedCode,
            isMuted = state.isMuted,
            onToggleMute = viewModel::toggleMute,
            onOpenGuide = viewModel::openTutorialReplay,
        )

        TelemetryStrip(
            level = state.level,
            integrity = state.integrity,
            maxIntegrity = state.maxIntegrity,
            turns = state.turn,
            gameMode = state.gameMode,
            dailyDateLabel = state.dailyChallenge?.shortDateLabel,
        )

        AnimatedVisibility(
            visible = state.gameMode == GameMode.DAILY && state.dailyChallenge != null,
        ) {
            state.dailyChallenge?.let { info ->
                DailyModifierBanner(
                    info = info,
                    streak = state.dailyStats.currentStreak,
                    todayCleared = state.dailyStats.todayCleared,
                )
            }
        }

        StatusBanner(
            message = state.statusMessage,
            tone = state.statusTone,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .weight(1f, fill = false),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            GridHeaderRow(
                gameMode = state.gameMode,
                onSelectMode = { mode ->
                    onTapFeedback()
                    viewModel.switchGameMode(mode)
                },
                firewallsTotal = state.firewallsTotal,
                sentinelCount = state.sentinelCount,
                crtEnabled = state.crtEnabled,
                onToggleCrt = {
                    onTapFeedback()
                    viewModel.toggleCrtOverlay()
                },
            )
            TacticalGrid(
                state = state,
                onTileTap = { pos ->
                    onTapFeedback()
                    viewModel.onTileTapped(pos)
                },
            )
        }

        OverclockActionBar(
            state = state,
            onEmpClick = {
                onTapFeedback()
                viewModel.toggleEmpFreeze()
            },
            onPhaseClick = {
                onTapFeedback()
                viewModel.togglePhaseShift()
            },
            modifier = Modifier.widthIn(max = 460.dp),
        )

        UtilityActionRow(
            isDailyMode = state.gameMode == GameMode.DAILY,
            onRestart = viewModel::restartCurrentSeed,
            onNewSeed = viewModel::startNewSeed,
            onShareDaily = onShareDaily,
            onScores = viewModel::openHighScores,
            modifier = Modifier.widthIn(max = 460.dp),
        )

        CompactLegendRow(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .padding(top = 2.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun WideCommandDeckLayout(
    state: SignalHackUiState,
    viewModel: SignalHackViewModel,
    onShareDaily: () -> Unit,
    onTapFeedback: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Large centered 6x6 tactical grid with mode toggle + CRT pill header
        Box(
            modifier = Modifier
                .weight(1.15f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GridHeaderRow(
                    gameMode = state.gameMode,
                    onSelectMode = { mode ->
                        onTapFeedback()
                        viewModel.switchGameMode(mode)
                    },
                    firewallsTotal = state.firewallsTotal,
                    sentinelCount = state.sentinelCount,
                    crtEnabled = state.crtEnabled,
                    onToggleCrt = {
                        onTapFeedback()
                        viewModel.toggleCrtOverlay()
                    },
                )
                TacticalGrid(
                    state = state,
                    onTileTap = { pos ->
                        onTapFeedback()
                        viewModel.onTileTapped(pos)
                    },
                )
            }
        }

        // Right: Command deck HUD, abilities, seed controls & signal log
        Column(
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TopBrandBar(
                seedCode = state.seedCode,
                isMuted = state.isMuted,
                onToggleMute = viewModel::toggleMute,
                onOpenGuide = viewModel::openTutorialReplay,
            )
            TelemetryStrip(
                level = state.level,
                integrity = state.integrity,
                maxIntegrity = state.maxIntegrity,
                turns = state.turn,
                gameMode = state.gameMode,
                dailyDateLabel = state.dailyChallenge?.shortDateLabel,
            )
            AnimatedVisibility(
                visible = state.gameMode == GameMode.DAILY && state.dailyChallenge != null,
            ) {
                state.dailyChallenge?.let { info ->
                    DailyModifierBanner(
                        info = info,
                        streak = state.dailyStats.currentStreak,
                        todayCleared = state.dailyStats.todayCleared,
                    )
                }
            }
            StatusBanner(
                message = state.statusMessage,
                tone = state.statusTone,
            )
            OverclockActionBar(
                state = state,
                onEmpClick = {
                    onTapFeedback()
                    viewModel.toggleEmpFreeze()
                },
                onPhaseClick = {
                    onTapFeedback()
                    viewModel.togglePhaseShift()
                },
            )
            UtilityActionRow(
                isDailyMode = state.gameMode == GameMode.DAILY,
                onRestart = viewModel::restartCurrentSeed,
                onNewSeed = viewModel::startNewSeed,
                onShareDaily = onShareDaily,
                onScores = viewModel::openHighScores,
            )
            CompactLegendRow()
            SignalLogCard(lines = state.recentLog)
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

private fun shareText(context: Context, text: String, chooserTitle: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

@Composable
private fun SignalLogCard(lines: List<String>) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CyberSurface.copy(alpha = 0.78f))
            .border(1.dp, CyberGridBorder, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "SIGNAL LOG",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan.copy(alpha = 0.85f),
        )
        lines.forEachIndexed { idx, line ->
            Text(
                text = "> $line",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (idx == 0) TextSecondary else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
