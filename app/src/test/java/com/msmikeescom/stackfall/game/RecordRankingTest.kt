package com.msmikeescom.stackfall.game

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordRankingTest {

    private fun record(id: String, mode: GameMode, score: Int, lines: Int = 0, completed: Boolean = false, time: Long = 0) =
        Record(id, mode, score, lines, 0, 0, 0, completed, time)

    @Test
    fun `marathon ranks by score, then lines, then earliest`() {
        val records = listOf(
            record("a", GameMode.MARATHON, 1000, lines = 10, time = 5),
            record("b", GameMode.MARATHON, 5000),
            record("c", GameMode.MARATHON, 1000, lines = 12),
            record("d", GameMode.MARATHON, 1000, lines = 10, time = 1),
            record("x", GameMode.LINES_25, 9000, completed = true),
        )
        assertEquals(listOf("b", "c", "d", "a"), RecordRanking.rank(records, GameMode.MARATHON).map { it.id })
    }

    @Test
    fun `25 lines puts completed runs first`() {
        val records = listOf(
            record("fail", GameMode.LINES_25, 9000, completed = false),
            record("ok", GameMode.LINES_25, 100, completed = true),
        )
        assertEquals(listOf("ok", "fail"), RecordRanking.rank(records, GameMode.LINES_25).map { it.id })
    }

    @Test
    fun `best score per mode`() {
        val records = listOf(record("a", GameMode.MARATHON, 300), record("b", GameMode.LINES_25, 900))
        assertEquals(300, RecordRanking.bestScore(records, GameMode.MARATHON))
        assertEquals(0, RecordRanking.bestScore(emptyList(), GameMode.MARATHON))
    }
}
