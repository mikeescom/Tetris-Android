package com.msmikeescom.stackfall.game

/**
 * The well: [width] x [height] squares. 0 is empty; anything else is a settled block
 * ([PieceType.cellValue], or [GARBAGE]). Rows above the top (y < 0) are open space.
 */
class Board(val width: Int = WIDTH, val height: Int = HEIGHT) {

    companion object {
        const val WIDTH = 10
        const val HEIGHT = 18
        const val EMPTY = 0
        const val GARBAGE = 8
    }

    private val cells = IntArray(width * height)

    operator fun get(x: Int, y: Int): Int = cells[y * width + x]

    operator fun set(x: Int, y: Int, value: Int) {
        cells[y * width + x] = value
    }

    /** True if a piece square can't be at ([x], [y]): outside the walls or floor, or on a block. */
    fun isBlocked(x: Int, y: Int): Boolean =
        x !in 0 until width || y >= height || (y >= 0 && get(x, y) != EMPTY)

    fun fits(piece: ActivePiece): Boolean = piece.cells.none { isBlocked(it.x, it.y) }

    fun isRowFull(y: Int): Boolean = (0 until width).all { get(it, y) != EMPTY }

    fun fullRows(): List<Int> = (0 until height).filter(::isRowFull)

    /** Removes [rows] and drops everything above them down. */
    fun removeRows(rows: Collection<Int>) {
        if (rows.isEmpty()) return
        val kept = (0 until height).filterNot { it in rows }
        val newCells = IntArray(width * height)
        val offset = height - kept.size
        kept.forEachIndexed { index, oldY ->
            System.arraycopy(cells, oldY * width, newCells, (index + offset) * width, width)
        }
        newCells.copyInto(cells)
    }

    fun clear() = cells.fill(EMPTY)
}
