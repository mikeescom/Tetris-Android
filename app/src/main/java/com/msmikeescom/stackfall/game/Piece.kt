package com.msmikeescom.stackfall.game

/** A square on the board, or an offset inside a piece's 4x4 box. x grows right, y grows down. */
data class Cell(val x: Int, val y: Int)

/** The seven four-square pieces. */
enum class PieceType {
    I, O, T, S, Z, J, L;

    /** Rotation states in clockwise order, as offsets inside a 4x4 box. */
    val rotations: List<List<Cell>> get() = PieceShapes.rotations.getValue(this)

    /** The value a square of this piece is stored as on the [Board]. */
    val cellValue: Int get() = ordinal + 1
}

/**
 * Classic rotation: each piece turns around a fixed point in its box, with no wall kicks. A
 * rotation that would overlap a wall or a block simply doesn't happen.
 */
internal object PieceShapes {

    private fun cells(vararg xy: Int): List<Cell> = xy.toList().chunked(2).map { Cell(it[0], it[1]) }

    /** Turns [cells] a quarter clockwise around the box point (1, 1). */
    private fun clockwise(cells: List<Cell>): List<Cell> = cells.map { Cell(2 - it.y, it.x) }

    private fun fourWay(spawn: List<Cell>): List<List<Cell>> =
        generateSequence(spawn, ::clockwise).take(4).toList()

    val rotations: Map<PieceType, List<List<Cell>>> = mapOf(
        PieceType.I to listOf(cells(0, 1, 1, 1, 2, 1, 3, 1), cells(2, 0, 2, 1, 2, 2, 2, 3)),
        PieceType.O to listOf(cells(1, 1, 2, 1, 1, 2, 2, 2)),
        PieceType.S to listOf(cells(1, 1, 2, 1, 0, 2, 1, 2), cells(1, 0, 1, 1, 2, 1, 2, 2)),
        PieceType.Z to listOf(cells(0, 1, 1, 1, 1, 2, 2, 2), cells(2, 0, 1, 1, 2, 1, 1, 2)),
        PieceType.T to fourWay(cells(0, 1, 1, 1, 2, 1, 1, 2)),
        PieceType.J to fourWay(cells(0, 1, 1, 1, 2, 1, 2, 2)),
        PieceType.L to fourWay(cells(0, 1, 1, 1, 2, 1, 0, 2)),
    )
}

/** The falling piece: its type, rotation state, and the board position of its box's top-left. */
data class ActivePiece(val type: PieceType, val rotation: Int, val x: Int, val y: Int) {

    val cells: List<Cell> get() = type.rotations[rotation].map { Cell(x + it.x, y + it.y) }

    fun moved(dx: Int, dy: Int) = copy(x = x + dx, y = y + dy)

    /** [direction] is 1 for clockwise, -1 for counter-clockwise. */
    fun rotated(direction: Int): ActivePiece {
        val count = type.rotations.size
        return copy(rotation = ((rotation + direction) % count + count) % count)
    }
}
