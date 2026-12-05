package com.msmikeescom.stackfall.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.msmikeescom.stackfall.game.Board
import com.msmikeescom.stackfall.game.Game
import com.msmikeescom.stackfall.game.GameMode
import com.msmikeescom.stackfall.game.PieceType
import com.msmikeescom.stackfall.game.Phase
import com.msmikeescom.stackfall.ui.components.PixelFont
import com.msmikeescom.stackfall.ui.components.PixelFont.drawPixelText
import com.msmikeescom.stackfall.ui.theme.Lcd
import kotlin.math.min

/** The LCD is laid out on a grid of square cells: the well on the left, the stats on the right. */
const val LCD_COLUMNS = 20f
const val LCD_ROWS = 19f

/** Frames the game-over curtain takes per row. */
private const val CURTAIN_FRAMES_PER_ROW = 3

/** Frames after the game ends before the result buttons appear. */
const val RESULT_DELAY_FRAMES = Board.HEIGHT * CURTAIN_FRAMES_PER_ROW + 20

/** Draws one block of the given board [value] with its top-left at [topLeft]. */
fun DrawScope.drawBlock(value: Int, topLeft: Offset, cell: Float) {
    val gap = cell * 0.06f
    fun box(inset: Float, color: Color) {
        val i = gap + cell * inset
        drawRect(color, Offset(topLeft.x + i, topLeft.y + i), Size(cell - 2 * i, cell - 2 * i))
    }
    when (value) {
        PieceType.I.cellValue -> { box(0f, Lcd.Darkest); box(0.2f, Lcd.Light) }
        PieceType.O.cellValue -> { box(0f, Lcd.Dark); box(0.33f, Lcd.Lightest) }
        PieceType.T.cellValue -> { box(0f, Lcd.Darkest); box(0.12f, Lcd.Lightest); box(0.28f, Lcd.Dark) }
        PieceType.S.cellValue -> { box(0f, Lcd.Darkest); box(0.12f, Lcd.Light) }
        PieceType.Z.cellValue -> { box(0f, Lcd.Darkest); box(0.12f, Lcd.Dark) }
        PieceType.J.cellValue -> { box(0f, Lcd.Darkest); box(0.12f, Lcd.Lightest); box(0.3f, Lcd.Darkest) }
        PieceType.L.cellValue -> { box(0f, Lcd.Darkest); box(0.12f, Lcd.Light); box(0.36f, Lcd.Darkest) }
        else -> {
            box(0f, Lcd.Dark)
            val dot = (cell - 2 * gap) / 4
            for (row in 0 until 4) for (column in 0 until 4) {
                if ((row + column) % 2 == 0) {
                    drawRect(Lcd.Darkest, Offset(topLeft.x + gap + column * dot, topLeft.y + gap + row * dot), Size(dot, dot))
                }
            }
        }
    }
}

/** Draws [type] in its spawn rotation, centered in the rectangle at [center]. */
fun DrawScope.drawPiecePreview(type: PieceType, center: Offset, cell: Float) {
    val cells = type.rotations[0]
    val minX = cells.minOf { it.x }
    val maxX = cells.maxOf { it.x }
    val minY = cells.minOf { it.y }
    val maxY = cells.maxOf { it.y }
    val left = center.x - (maxX - minX + 1) * cell / 2
    val top = center.y - (maxY - minY + 1) * cell / 2
    cells.forEach { drawBlock(type.cellValue, Offset(left + (it.x - minX) * cell, top + (it.y - minY) * cell), cell) }
}

private fun DrawScope.centeredText(text: String, centerX: Float, top: Float, pixel: Float, color: Color = Lcd.Darkest) {
    drawPixelText(text, Offset(centerX - PixelFont.width(text) * pixel / 2, top), pixel, color)
}

/** The whole screen for [game]: well, piece, animations and stats. */
fun DrawScope.drawLcd(game: Game, best: Int, paused: Boolean) {
    drawRect(Lcd.Lightest)
    val cell = min(size.width / LCD_COLUMNS, size.height / LCD_ROWS)
    val origin = Offset((size.width - LCD_COLUMNS * cell) / 2, (size.height - LCD_ROWS * cell) / 2)
    val board = game.board
    val well = Offset(origin.x + cell, origin.y + 0.5f * cell)
    val wellSize = Size(board.width * cell, board.height * cell)

    // Double frame around the well.
    val outer = cell * 0.42f
    drawRect(Lcd.Darkest, Offset(well.x - outer, well.y - outer), Size(wellSize.width + 2 * outer, wellSize.height + 2 * outer), style = Stroke(cell * 0.16f))
    val inner = cell * 0.16f
    drawRect(Lcd.Dark, Offset(well.x - inner, well.y - inner), Size(wellSize.width + 2 * inner, wellSize.height + 2 * inner), style = Stroke(cell * 0.06f))

    val wellCenterX = well.x + wellSize.width / 2
    val textPixel = cell * 0.15f

    if (paused) {
        centeredText("PAUSE", wellCenterX, well.y + wellSize.height / 2 - 3.5f * textPixel * 1.5f, textPixel * 1.5f)
    } else {
        val flashOff = game.phase == Phase.CLEARING && (game.phaseFrames / 6) % 2 == 0
        for (y in 0 until board.height) {
            if (flashOff && y in game.clearingRows) continue
            for (x in 0 until board.width) {
                val value = board[x, y]
                if (value != Board.EMPTY) drawBlock(value, Offset(well.x + x * cell, well.y + y * cell), cell)
            }
        }
        game.piece?.cells?.forEach {
            if (it.y >= 0) drawBlock(game.piece!!.type.cellValue, Offset(well.x + it.x * cell, well.y + it.y * cell), cell)
        }

        if (game.phase == Phase.GAME_OVER) {
            val rows = min(board.height, game.phaseFrames / CURTAIN_FRAMES_PER_ROW)
            for (y in board.height - rows until board.height) for (x in 0 until board.width) {
                drawBlock(Board.GARBAGE, Offset(well.x + x * cell, well.y + y * cell), cell)
            }
            if (rows == board.height) messageBox(listOf("GAME", "OVER"), wellCenterX, well.y + cell * 3, cell)
        } else if (game.phase == Phase.CLEARED && game.phaseFrames > 10) {
            messageBox(listOf("CLEAR!"), wellCenterX, well.y + cell * 3, cell)
        }
    }

    // Stats.
    val panelLeft = origin.x + 12f * cell
    val panelWidth = 7.5f * cell
    val panelCenter = panelLeft + panelWidth / 2
    fun statBox(top: Float, label: String, value: String) {
        drawRect(Lcd.Darkest, Offset(panelLeft, origin.y + top * cell), Size(panelWidth, 2.8f * cell), style = Stroke(cell * 0.12f))
        centeredText(label, panelCenter, origin.y + (top + 0.4f) * cell, textPixel)
        val valuePixel = min(cell * 0.17f, panelWidth * 0.85f / PixelFont.width(value))
        drawPixelText(
            value,
            Offset(panelLeft + panelWidth - 0.35f * cell - PixelFont.width(value) * valuePixel, origin.y + (top + 1.45f) * cell),
            valuePixel,
            Lcd.Darkest,
        )
    }
    statBox(0.5f, "SCORE", game.score.toString())
    statBox(3.9f, "LEVEL", game.level.toString())
    if (game.config.mode == GameMode.LINES_25) {
        statBox(7.3f, "LEFT", game.linesRemaining.toString())
    } else {
        statBox(7.3f, "LINES", game.lines.toString())
    }
    statBox(10.7f, "TOP", maxOf(best, game.score).toString())

    val nextTop = origin.y + 14.1f * cell
    drawRect(Lcd.Darkest, Offset(panelLeft, nextTop), Size(panelWidth, 4.4f * cell), style = Stroke(cell * 0.12f))
    centeredText("NEXT", panelCenter, nextTop + 0.4f * cell, textPixel)
    if (!paused) drawPiecePreview(game.nextType, Offset(panelCenter, nextTop + 2.75f * cell), cell * 0.85f)
}

private fun DrawScope.messageBox(lines: List<String>, centerX: Float, top: Float, cell: Float) {
    val pixel = cell * 0.3f
    val width = 8 * cell
    val height = lines.size * 9 * pixel + 4 * pixel
    val topLeft = Offset(centerX - width / 2, top)
    drawRect(Lcd.Lightest, topLeft, Size(width, height))
    drawRect(Lcd.Darkest, topLeft, Size(width, height), style = Stroke(cell * 0.16f))
    lines.forEachIndexed { index, line ->
        centeredText(line, centerX, top + 2.5f * pixel + index * 9 * pixel, pixel)
    }
}
