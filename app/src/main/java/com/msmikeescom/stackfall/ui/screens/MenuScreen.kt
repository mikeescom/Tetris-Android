package com.msmikeescom.stackfall.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.msmikeescom.stackfall.game.GameMode
import com.msmikeescom.stackfall.game.PieceType
import com.msmikeescom.stackfall.ui.components.LcdButton
import com.msmikeescom.stackfall.ui.components.LcdPanel
import com.msmikeescom.stackfall.ui.components.LcdSelector
import com.msmikeescom.stackfall.ui.components.PixelText
import com.msmikeescom.stackfall.ui.game.drawBlock
import com.msmikeescom.stackfall.ui.theme.Shell
import com.msmikeescom.stackfall.viewmodel.GameViewModel

/** Screen background shared by the menus: the console body with a centered LCD panel. */
@Composable
fun ShellScreen(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Shell.Body)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.widthIn(max = 420.dp)) { content() }
    }
}

/** The game's name over a small pile of blocks. */
@Composable
fun Logo(pixel: Dp = 4.dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PixelText("STACKFALL", pixel = pixel)
        Spacer(Modifier.height(10.dp))
        // A little stack: each row is (column, piece) pairs.
        val pile = listOf(
            listOf(4 to PieceType.T),
            listOf(3 to PieceType.T, 4 to PieceType.T, 5 to PieceType.T, 8 to PieceType.L),
            listOf(0 to PieceType.S, 1 to PieceType.S, 6 to PieceType.L, 7 to PieceType.L, 8 to PieceType.L),
            listOf(0 to PieceType.I, 1 to PieceType.I, 2 to PieceType.I, 3 to PieceType.I, 4 to PieceType.O, 5 to PieceType.O, 6 to PieceType.J, 7 to PieceType.J, 8 to PieceType.J),
        )
        Canvas(Modifier.size(width = pixel * 45, height = pixel * 20)) {
            val cell = size.width / 9
            pile.forEachIndexed { row, cells ->
                cells.forEach { (column, type) -> drawBlock(type.cellValue, Offset(column * cell, row * cell), cell) }
            }
        }
    }
}

@Composable
fun MenuScreen(
    viewModel: GameViewModel,
    onStart: () -> Unit,
    onRecords: () -> Unit,
    onAccount: () -> Unit,
) {
    val config = viewModel.config
    val records by viewModel.records.collectAsState()
    ShellScreen {
        LcdPanel {
            Logo()
            Spacer(Modifier.height(20.dp))
            LcdSelector(
                "MODE",
                if (config.mode == GameMode.MARATHON) "MARATHON" else "25 LINES",
                onPrevious = { viewModel.updateConfig(config.copy(mode = otherMode(config.mode))) },
                onNext = { viewModel.updateConfig(config.copy(mode = otherMode(config.mode))) },
            )
            LcdSelector(
                "LEVEL",
                config.startLevel.toString(),
                onPrevious = { viewModel.updateConfig(config.copy(startLevel = (config.startLevel + 9) % 10)) },
                onNext = { viewModel.updateConfig(config.copy(startLevel = (config.startLevel + 1) % 10)) },
            )
            if (config.mode == GameMode.LINES_25) {
                LcdSelector(
                    "HEIGHT",
                    config.garbageHeight.toString(),
                    onPrevious = { viewModel.updateConfig(config.copy(garbageHeight = (config.garbageHeight + 5) % 6)) },
                    onNext = { viewModel.updateConfig(config.copy(garbageHeight = (config.garbageHeight + 1) % 6)) },
                )
            }
            LcdSelector(
                "SOUND",
                if (viewModel.soundOn) "ON" else "OFF",
                onPrevious = viewModel::toggleSound,
                onNext = viewModel::toggleSound,
            )
            Spacer(Modifier.height(12.dp))
            PixelText("TOP ${viewModel.bestScore(config.mode, records)}", pixel = 2.5.dp)
            Spacer(Modifier.height(16.dp))
            LcdButton("START", { viewModel.startGame(); onStart() }, Modifier.fillMaxWidth(), pixel = 4.dp)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LcdButton("RECORDS", { viewModel.playMenuSound(); onRecords() }, Modifier.weight(1f), pixel = 2.5.dp)
                LcdButton("ACCOUNT", { viewModel.playMenuSound(); onAccount() }, Modifier.weight(1f), pixel = 2.5.dp)
            }
        }
    }
}

private fun otherMode(mode: GameMode) = if (mode == GameMode.MARATHON) GameMode.LINES_25 else GameMode.MARATHON
