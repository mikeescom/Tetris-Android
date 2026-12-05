package com.msmikeescom.stackfall.game

/** A finished game, as saved to the player's account. */
data class Record(
    val id: String,
    val mode: GameMode,
    val score: Int,
    val lines: Int,
    val level: Int,
    val startLevel: Int,
    val garbageHeight: Int,
    /** LINES_25 only: the 25 lines were cleared. */
    val completed: Boolean,
    val timeStamp: Long,
)

object RecordRanking {

    /**
     * The records of [mode], best first: completed runs before failed ones (LINES_25), then by
     * score, then by lines, then the earlier game.
     */
    fun rank(records: List<Record>, mode: GameMode): List<Record> =
        records.filter { it.mode == mode }.sortedWith(
            compareByDescending<Record> { it.completed }
                .thenByDescending { it.score }
                .thenByDescending { it.lines }
                .thenBy { it.timeStamp }
        )

    fun bestScore(records: List<Record>, mode: GameMode): Int =
        records.filter { it.mode == mode }.maxOfOrNull { it.score } ?: 0
}
