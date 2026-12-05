package com.msmikeescom.stackfall.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.msmikeescom.stackfall.game.Game
import com.msmikeescom.stackfall.game.GameMode
import com.msmikeescom.stackfall.game.Phase
import com.msmikeescom.stackfall.ui.components.LcdButton
import com.msmikeescom.stackfall.ui.components.LcdPanel
import com.msmikeescom.stackfall.ui.components.PixelText
import com.msmikeescom.stackfall.ui.theme.Shell
import com.msmikeescom.stackfall.viewmodel.GameViewModel

private const val FRAME_NANOS = (1_000_000_000 / Game.FRAMES_PER_SECOND).toLong()

@Composable
fun GameScreen(viewModel: GameViewModel, onExit: () -> Unit) {
    val game = viewModel.game
    if (game == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }

    DisposableEffect(viewModel) {
        viewModel.gameScreenVisible = true
        onDispose {
            viewModel.gameScreenVisible = false
            viewModel.controls.releaseAll()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.pause() }

    val finished = viewModel.phase == Phase.GAME_OVER || viewModel.phase == Phase.CLEARED
    BackHandler {
        if (finished || viewModel.paused) {
            viewModel.quitGame()
            onExit()
        } else {
            viewModel.togglePause()
        }
    }

    // Fixed-rate game loop driven by the display's frames.
    LaunchedEffect(game) {
        var last = 0L
        var pending = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) pending += (now - last).coerceAtMost(FRAME_NANOS * 6)
                last = now
                while (pending >= FRAME_NANOS) {
                    viewModel.stepFrame()
                    pending -= FRAME_NANOS
                }
            }
        }
    }

    val showResult by remember(game) {
        derivedStateOf { viewModel.frame.longValue >= 0 && game.isFinished && game.phaseFrames > RESULT_DELAY_FRAMES }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Shell.Body)
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            val bezel = 12.dp
            val lcdWidth = min(maxWidth - bezel * 2, (maxHeight - bezel * 2) * (LCD_COLUMNS / LCD_ROWS))
            val lcdHeight = lcdWidth * (LCD_ROWS / LCD_COLUMNS)
            Box(
                Modifier
                    .background(Shell.Bezel, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 36.dp))
                    .padding(bezel),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(lcdWidth, lcdHeight)) {
                    // Reading the frame counter makes this redraw every game frame.
                    viewModel.frame.longValue
                    drawLcd(game, viewModel.best, viewModel.paused)
                }
                if (viewModel.paused) {
                    PauseMenu(
                        onResume = viewModel::togglePause,
                        onQuit = {
                            viewModel.quitGame()
                            onExit()
                        },
                    )
                } else if (showResult) {
                    ResultPanel(
                        game = game,
                        newBest = viewModel.newBest,
                        onRetry = viewModel::startGame,
                        onMenu = {
                            viewModel.quitGame()
                            onExit()
                        },
                    )
                }
            }
        }
        Controller(
            controls = viewModel.controls,
            soundOn = viewModel.soundOn,
            onPause = viewModel::togglePause,
            onToggleSound = viewModel::toggleSound,
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun PauseMenu(onResume: () -> Unit, onQuit: () -> Unit) {
    LcdPanel(Modifier.widthIn(max = 240.dp)) {
        PixelText("PAUSED", pixel = 4.dp)
        Spacer(Modifier.height(16.dp))
        LcdButton("RESUME", onResume, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        LcdButton("QUIT", onQuit, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ResultPanel(game: Game, newBest: Boolean, onRetry: () -> Unit, onMenu: () -> Unit) {
    LcdPanel(Modifier.widthIn(max = 260.dp)) {
        val title = when {
            game.phase == Phase.CLEARED -> "CLEARED!"
            else -> "GAME OVER"
        }
        PixelText(title, pixel = 4.dp)
        Spacer(Modifier.height(14.dp))
        PixelText("SCORE ${game.score}", pixel = 3.dp)
        Spacer(Modifier.height(8.dp))
        val detail = if (game.config.mode == GameMode.LINES_25) "LINES ${game.lines}/25" else "LINES ${game.lines}"
        PixelText(detail, pixel = 2.dp)
        if (newBest) {
            Spacer(Modifier.height(10.dp))
            PixelText("NEW BEST!", pixel = 3.dp)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LcdButton("RETRY", onRetry, Modifier.width(100.dp), pixel = 2.5.dp)
            LcdButton("MENU", onMenu, Modifier.width(100.dp), pixel = 2.5.dp)
        }
    }
}
