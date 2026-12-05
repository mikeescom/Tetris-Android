package com.msmikeescom.stackfall.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameTest {

    private val idle = Controls()

    private fun newGame(config: GameConfig = GameConfig(), seed: Int = 1) = Game(config, Random(seed))

    /** Fills [rows] completely except column [gapX]. */
    private fun Game.fillRows(rows: IntRange, gapX: Int) {
        for (y in rows) for (x in 0 until board.width) if (x != gapX) board[x, y] = Board.GARBAGE
    }

    /** Steps until a piece locks (the current piece goes away) or [limit] frames pass. */
    private fun Game.stepUntilLocked(controls: Controls = idle, limit: Int = 10_000): List<GameEvent> {
        val events = mutableListOf<GameEvent>()
        repeat(limit) {
            events += step(controls)
            if (events.any { it == GameEvent.Land || it == GameEvent.GameOver }) return events
        }
        error("piece never locked")
    }

    private fun Game.stepFrames(frames: Int, controls: Controls = idle) = repeat(frames) { step(controls) }

    @Test
    fun `every piece has the right number of rotations and four squares`() {
        val expected = mapOf(
            PieceType.I to 2, PieceType.O to 1, PieceType.S to 2, PieceType.Z to 2,
            PieceType.T to 4, PieceType.J to 4, PieceType.L to 4,
        )
        PieceType.entries.forEach { type ->
            assertEquals(type.name, expected[type], type.rotations.size)
            type.rotations.forEach { assertEquals(4, it.toSet().size) }
        }
    }

    @Test
    fun `rotating clockwise and back returns to the same shape`() {
        PieceType.entries.forEach { type ->
            val piece = ActivePiece(type, 0, 3, 5)
            assertEquals(piece, piece.rotated(1).rotated(-1))
            var turned = piece
            repeat(4) { turned = turned.rotated(1) }
            assertEquals(piece.cells.toSet(), turned.cells.toSet())
        }
    }

    @Test
    fun `new piece spawns centered at the top`() {
        val game = newGame()
        val piece = game.piece!!
        assertTrue(piece.cells.all { it.x in 3..6 })
        assertEquals(0, piece.cells.minOf { it.y })
    }

    @Test
    fun `gravity moves the piece down one row after the level's frame count`() {
        val game = newGame()
        val startY = game.piece!!.y
        game.stepFrames(Game.gravityFrames(0) - 1)
        assertEquals(startY, game.piece!!.y)
        game.step(idle)
        assertEquals(startY + 1, game.piece!!.y)
    }

    @Test
    fun `held direction moves once, then repeats after the delay`() {
        val game = newGame()
        val startX = game.piece!!.x
        val left = Controls().apply { this.left = true }
        game.step(left)
        assertEquals(startX - 1, game.piece!!.x)
        game.stepFrames(Game.SHIFT_DELAY - 1, left)
        assertEquals(startX - 1, game.piece!!.x)
        game.step(left)
        assertEquals(startX - 2, game.piece!!.x)
        game.stepFrames(Game.SHIFT_REPEAT, left)
        assertEquals(startX - 3, game.piece!!.x)
    }

    @Test
    fun `pieces stop at the wall`() {
        val game = newGame()
        val left = Controls().apply { this.left = true }
        game.stepFrames(200, left)
        val piece = game.piece ?: return
        assertEquals(0, piece.cells.minOf { it.x })
    }

    @Test
    fun `soft drop scores a point per row`() {
        val game = newGame()
        val down = Controls()
        game.step(down) // spawn frame without down, so the press counts as new
        down.down = true
        val events = game.stepUntilLocked(down)
        assertTrue(GameEvent.Land in events)
        assertTrue("score ${game.score}", game.score in 15..18)
    }

    @Test
    fun `holding down does not carry over to the next piece`() {
        val game = newGame()
        val down = Controls()
        game.step(down)
        down.down = true
        game.stepUntilLocked(down)
        val y = game.piece!!.y
        game.stepFrames(Game.SOFT_DROP_FRAMES * 2, down)
        assertEquals(y, game.piece!!.y)
    }

    @Test
    fun `clearing four lines scores 1200 times level plus one`() {
        val game = newGame(GameConfig(startLevel = 3))
        game.fillRows(14..17, gapX = 9)
        game.piece = ActivePiece(PieceType.I, 1, 7, 10) // vertical I in column 9, rows 10..13
        val events = game.stepUntilLocked()
        assertTrue(GameEvent.LinesCleared(4) in events)
        assertEquals(Phase.CLEARING, game.phase)
        game.stepFrames(Game.CLEAR_FRAMES)
        assertEquals(Phase.PLAYING, game.phase)
        assertEquals(1200 * 4, game.score)
        assertEquals(4, game.lines)
        assertTrue((0 until game.board.width).all { game.board[it, 17] == Board.EMPTY })
    }

    @Test
    fun `line points for one to four lines`() {
        listOf(1 to 40, 2 to 100, 3 to 300, 4 to 1200).forEach { (count, points) ->
            val game = newGame()
            game.fillRows(18 - count until 18, gapX = 0)
            // A vertical I fills column 0, rows 14..17: only the bottom [count] rows become full.
            game.piece = ActivePiece(PieceType.I, 1, -2, 14)
            game.stepUntilLocked()
            game.stepFrames(Game.CLEAR_FRAMES)
            assertEquals("$count lines", points, game.score)
        }
    }

    @Test
    fun `level goes up every ten lines in marathon`() {
        val game = newGame()
        repeat(3) {
            game.fillRows(14..17, gapX = 9)
            game.piece = ActivePiece(PieceType.I, 1, 7, 10)
            game.stepUntilLocked()
            game.stepFrames(Game.CLEAR_FRAMES)
        }
        assertEquals(12, game.lines)
        assertEquals(1, game.level)
    }

    @Test
    fun `game ends when a new piece can't appear`() {
        val game = newGame()
        // A tower in the middle: the current piece lands on it in the top rows, and every piece
        // spawns over square (4, 0), so the next one has no room.
        for (y in 2..17) for (x in 3..6) game.board[x, y] = Board.GARBAGE
        val events = game.stepUntilLocked()
        assertTrue(GameEvent.GameOver in events)
        assertEquals(Phase.GAME_OVER, game.phase)
        assertNull(game.piece)
        assertTrue(game.isFinished)
    }

    @Test
    fun `25 lines mode starts with garbage with a gap in every row and ends at 25`() {
        val game = newGame(GameConfig(mode = GameMode.LINES_25, startLevel = 5, garbageHeight = 3))
        for (y in 12 until 18) {
            assertFalse("row $y full", game.board.isRowFull(y))
            assertTrue("row $y empty", (0 until 10).any { game.board[it, y] != Board.EMPTY })
        }
        assertTrue((0 until 12).all { y -> (0 until 10).all { game.board[it, y] == Board.EMPTY } })
        assertEquals(25, game.linesRemaining)

        game.board.clear()
        repeat(7) {
            if (game.isFinished) return@repeat
            game.fillRows(14..17, gapX = 9)
            game.piece = ActivePiece(PieceType.I, 1, 7, 10)
            game.stepUntilLocked()
            game.stepFrames(Game.CLEAR_FRAMES)
        }
        assertEquals(Phase.CLEARED, game.phase)
        assertEquals(28, game.lines)
        assertEquals(0, game.linesRemaining)
        assertEquals(5, game.level)
    }

    @Test
    fun `rotation is blocked by walls instead of kicking`() {
        val game = newGame()
        // Vertical I against the left wall can't turn flat.
        val piece = ActivePiece(PieceType.I, 1, -2, 5)
        assertTrue(game.board.fits(piece))
        game.piece = piece
        game.step(Controls().apply { rotateClockwise() })
        assertEquals(1, game.piece!!.rotation)
    }

    @Test
    fun `gravity speeds up with level and tops out`() {
        assertEquals(53, Game.gravityFrames(0))
        assertTrue(Game.gravityFrames(9) < Game.gravityFrames(8))
        assertEquals(3, Game.gravityFrames(20))
        assertEquals(3, Game.gravityFrames(50))
    }
}
