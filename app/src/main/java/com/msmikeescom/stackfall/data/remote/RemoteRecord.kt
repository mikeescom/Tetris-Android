package com.msmikeescom.stackfall.data.remote

import com.google.firebase.database.IgnoreExtraProperties
import com.msmikeescom.stackfall.game.GameMode
import com.msmikeescom.stackfall.game.Record

/** A record as stored in Realtime Database. Firebase maps it by reflection. */
@IgnoreExtraProperties
data class RemoteRecord(
    var mode: String = "",
    var score: Long = 0L,
    var lines: Long = 0L,
    var level: Long = 0L,
    var startLevel: Long = 0L,
    var garbageHeight: Long = 0L,
    var completed: Boolean = false,
    var timeStamp: Long = 0L,
) {
    /** Null if [mode] isn't one this version knows. */
    fun toRecord(id: String): Record? {
        val gameMode = GameMode.entries.firstOrNull { it.name == mode } ?: return null
        return Record(
            id = id,
            mode = gameMode,
            score = score.toInt(),
            lines = lines.toInt(),
            level = level.toInt(),
            startLevel = startLevel.toInt(),
            garbageHeight = garbageHeight.toInt(),
            completed = completed,
            timeStamp = timeStamp,
        )
    }

    companion object {
        fun from(record: Record) = RemoteRecord(
            mode = record.mode.name,
            score = record.score.toLong(),
            lines = record.lines.toLong(),
            level = record.level.toLong(),
            startLevel = record.startLevel.toLong(),
            garbageHeight = record.garbageHeight.toLong(),
            completed = record.completed,
            timeStamp = record.timeStamp,
        )
    }
}
