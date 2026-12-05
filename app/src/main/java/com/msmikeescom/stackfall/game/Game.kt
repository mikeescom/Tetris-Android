package com.msmikeescom.stackfall.game

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class GameMode {
    /** Endless: levels go up every 10 lines. */
    MARATHON,

    /** Clear 25 lines at a fixed level, starting from rows of garbage. */
    LINES_25,
}

data class GameConfig(
    val mode: GameMode = GameMode.MARATHON,
    /** 0..9 */
    val startLevel: Int = 0,
    /** 0..5, LINES_25 only: each step adds two rows of garbage at the bottom. */
    val garbageHeight: Int = 0,
)

enum class Phase { PLAYING, CLEARING, GAME_OVER, CLEARED }

sealed interface GameEvent {
    data object Shift : GameEvent
    data object Rotate : GameEvent
    data object Land : GameEvent
    data class LinesCleared(val count: Int) : GameEvent
    data object LevelUp : GameEvent
    data object GameOver : GameEvent
    data object Cleared : GameEvent
}

/** What the player is pressing. Held directions are read every frame; rotations are queued. */
class Controls {
    @Volatile var left = false
    @Volatile var right = false
    @Volatile var down = false
    private var pendingRotations = mutableListOf<Int>()

    @Synchronized fun rotateClockwise() { pendingRotations += 1 }

    @Synchronized fun rotateCounterClockwise() { pendingRotations += -1 }

    @Synchronized internal fun takeRotations(): List<Int> =
        pendingRotations.also { pendingRotations = mutableListOf() }

    fun releaseAll() {
        left = false
        right = false
        down = false
        takeRotations()
    }
}

/**
 * All the rules of one game, advanced one frame at a time by [step] (at [FRAMES_PER_SECOND]).
 * Holds no Android code so it can be unit tested.
 *
 * Classic handheld-era rules: one next piece shown, no hold, no hard drop, no wall kicks. A
 * piece locks as soon as gravity can't move it down. Moving sideways auto-repeats after a
 * delay; soft drop scores a point per row.
 */
class Game(val config: GameConfig = GameConfig(), private val random: Random = Random.Default) {

    companion object {
        const val FRAMES_PER_SECOND = 59.73

        /** Frames before a held direction starts repeating, and between repeats. */
        const val SHIFT_DELAY = 23
        const val SHIFT_REPEAT = 9

        /** Frames per row while soft dropping. */
        const val SOFT_DROP_FRAMES = 3

        /** Length of the full-row flashing before rows are removed. */
        const val CLEAR_FRAMES = 36

        const val LINES_PER_LEVEL = 10
        const val LINES_25_GOAL = 25
        const val MAX_SCORE = 999_999
        const val MAX_LEVEL_SHOWN = 99

        /** Points for 1-4 lines at once, multiplied by (level + 1). */
        val LINE_POINTS = intArrayOf(0, 40, 100, 300, 1200)

        private val GRAVITY = intArrayOf(53, 49, 45, 41, 37, 33, 28, 22, 17, 11, 10, 9, 8, 7, 6, 6, 5, 5, 4, 4, 3)

        /** Frames it takes gravity to move a piece one row at [level]. */
        fun gravityFrames(level: Int): Int = GRAVITY[level.coerceIn(0, GRAVITY.lastIndex)]

        /** Box column pieces spawn at, which centers them in a 10-wide well. */
        private const val SPAWN_X = 3

        /** Box row pieces spawn at, so their top row is the board's top row. */
        private const val SPAWN_Y = -1
    }

    val board = Board()

    var piece: ActivePiece? = null
        internal set
    var nextType: PieceType
        private set
    var score = 0
        private set
    var lines = 0
        private set
    var level = config.startLevel
        private set
    var phase = Phase.PLAYING
        private set

    /** Frames since [phase] began; drives the line-clear and game-over animations. */
    var phaseFrames = 0
        private set

    /** Rows being flashed while [phase] is CLEARING. */
    var clearingRows: List<Int> = emptyList()
        private set

    val linesRemaining: Int get() = max(0, LINES_25_GOAL - lines)

    val isFinished: Boolean get() = phase == Phase.GAME_OVER || phase == Phase.CLEARED

    private var previousType: PieceType? = null
    private var gravityCounter = 0
    private var shiftDirection = 0
    private var shiftCounter = 0
    private var downLocked = false
    private var softDropRows = 0
    private val events = mutableListOf<GameEvent>()

    init {
        if (config.mode == GameMode.LINES_25) addGarbage(config.garbageHeight.coerceIn(0, 5) * 2)
        nextType = roll()
        spawn()
    }

    /** Advances one frame and returns what happened, for sounds. */
    fun step(controls: Controls): List<GameEvent> {
        events.clear()
        val rotations = controls.takeRotations()
        phaseFrames++
        when (phase) {
            Phase.PLAYING -> playFrame(controls, rotations)
            Phase.CLEARING -> if (phaseFrames >= CLEAR_FRAMES) finishClear()
            Phase.GAME_OVER, Phase.CLEARED -> Unit
        }
        return events.toList()
    }

    private fun playFrame(controls: Controls, rotations: List<Int>) {
        rotations.forEach(::tryRotate)

        val direction = when {
            controls.left && !controls.right -> -1
            controls.right && !controls.left -> 1
            else -> 0
        }
        when {
            direction == 0 -> shiftDirection = 0
            direction != shiftDirection -> {
                shiftDirection = direction
                shiftCounter = 0
                tryShift(direction)
            }
            else -> if (++shiftCounter >= SHIFT_DELAY) {
                shiftCounter = SHIFT_DELAY - SHIFT_REPEAT
                tryShift(direction)
            }
        }

        // Down has to be pressed again for each piece, so holding it doesn't carry into the next.
        if (!controls.down) downLocked = false
        val softDrop = controls.down && !downLocked
        if (!softDrop) softDropRows = 0

        val interval = if (softDrop) min(SOFT_DROP_FRAMES, gravityFrames(level)) else gravityFrames(level)
        if (++gravityCounter >= interval) {
            gravityCounter = 0
            val current = piece ?: return
            val below = current.moved(0, 1)
            if (board.fits(below)) {
                piece = below
                if (softDrop) softDropRows++
            } else {
                lock(current)
            }
        }
    }

    private fun tryShift(direction: Int) {
        val moved = piece?.moved(direction, 0) ?: return
        if (board.fits(moved)) {
            piece = moved
            events += GameEvent.Shift
        }
    }

    private fun tryRotate(direction: Int) {
        val rotated = piece?.rotated(direction) ?: return
        if (rotated != piece && board.fits(rotated)) {
            piece = rotated
            events += GameEvent.Rotate
        }
    }

    private fun lock(current: ActivePiece) {
        piece = null
        current.cells.filter { it.y >= 0 }.forEach { board[it.x, it.y] = current.type.cellValue }
        if (current.cells.any { it.y < 0 }) {
            endGame(Phase.GAME_OVER)
            return
        }
        addScore(softDropRows)
        softDropRows = 0
        events += GameEvent.Land

        val full = board.fullRows()
        if (full.isEmpty()) {
            spawn()
        } else {
            clearingRows = full
            setPhase(Phase.CLEARING)
            events += GameEvent.LinesCleared(full.size)
        }
    }

    private fun finishClear() {
        val count = clearingRows.size
        board.removeRows(clearingRows)
        clearingRows = emptyList()
        addScore(LINE_POINTS[count] * (level + 1))
        lines += count

        if (config.mode == GameMode.LINES_25) {
            if (lines >= LINES_25_GOAL) {
                endGame(Phase.CLEARED)
                return
            }
        } else {
            val newLevel = min(MAX_LEVEL_SHOWN, max(config.startLevel, lines / LINES_PER_LEVEL))
            if (newLevel > level) {
                level = newLevel
                events += GameEvent.LevelUp
            }
        }
        setPhase(Phase.PLAYING)
        spawn()
    }

    private fun spawn() {
        val next = ActivePiece(nextType, 0, SPAWN_X, SPAWN_Y)
        nextType = roll()
        gravityCounter = 0
        downLocked = true
        softDropRows = 0
        piece = next
        if (!board.fits(next)) {
            piece = null
            next.cells.filter { it.y >= 0 && board[it.x, it.y] == Board.EMPTY }
                .forEach { board[it.x, it.y] = next.type.cellValue }
            endGame(Phase.GAME_OVER)
        }
    }

    private fun endGame(end: Phase) {
        setPhase(end)
        events += if (end == Phase.CLEARED) GameEvent.Cleared else GameEvent.GameOver
    }

    private fun setPhase(newPhase: Phase) {
        phase = newPhase
        phaseFrames = 0
    }

    private fun addScore(points: Int) {
        score = min(MAX_SCORE, score + points)
    }

    /** Random piece, rolled a second time if it repeats the last one, so repeats are rarer. */
    private fun roll(): PieceType {
        val types = PieceType.entries
        var type = types[random.nextInt(types.size)]
        if (type == previousType) type = types[random.nextInt(types.size)]
        previousType = type
        return type
    }

    /** Fills the bottom [rows] rows with random blocks, leaving at least one gap in each. */
    private fun addGarbage(rows: Int) {
        for (y in board.height - rows until board.height) {
            for (x in 0 until board.width) {
                if (random.nextBoolean()) board[x, y] = Board.GARBAGE
            }
            if (board.isRowFull(y)) board[random.nextInt(board.width), y] = Board.EMPTY
            if ((0 until board.width).none { board[it, y] != Board.EMPTY }) {
                board[random.nextInt(board.width), y] = Board.GARBAGE
            }
        }
    }
}
