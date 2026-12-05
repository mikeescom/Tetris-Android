package com.msmikeescom.stackfall.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.msmikeescom.stackfall.game.GameEvent
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.exp

/**
 * Chiptune-style sound effects: square-wave notes built in code, written to the cache as WAV
 * files, and played through a [SoundPool].
 */
class SoundEffects(private val context: Context) {

    private enum class Effect(val notes: List<Note>) {
        SHIFT(listOf(Note(1568.0, 0.018))),
        ROTATE(listOf(Note(1046.5, 0.025), Note(1318.5, 0.025))),
        LAND(listOf(Note(196.0, 0.05, duty = 0.25))),
        LINE(listOf(Note(659.3, 0.05), Note(784.0, 0.05), Note(1046.5, 0.09))),
        FOUR_LINES(listOf(Note(523.3, 0.06), Note(659.3, 0.06), Note(784.0, 0.06), Note(1046.5, 0.06), Note(1318.5, 0.06), Note(1568.0, 0.16))),
        LEVEL_UP(listOf(Note(784.0, 0.07), Note(988.0, 0.07), Note(1174.7, 0.07), Note(1568.0, 0.14))),
        GAME_OVER(listOf(Note(523.3, 0.14), Note(415.3, 0.14), Note(349.2, 0.14), Note(261.6, 0.35, duty = 0.25))),
        CLEARED(listOf(Note(523.3, 0.1), Note(659.3, 0.1), Note(784.0, 0.1), Note(1046.5, 0.1), Note(784.0, 0.1), Note(1046.5, 0.3))),
        MENU(listOf(Note(1318.5, 0.03))),
    }

    private data class Note(val frequency: Double, val seconds: Double, val duty: Double = 0.5)

    var enabled = true

    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    @Volatile private var soundIds: Map<Effect, Int> = emptyMap()

    init {
        // Writing the files is quick, but keep it off the main thread at startup.
        thread(name = "sound-effects") {
            try {
                val dir = File(context.cacheDir, "sfx").apply { mkdirs() }
                soundIds = Effect.entries.associateWith { effect ->
                    val file = File(dir, "${effect.name.lowercase()}.wav")
                    file.writeBytes(wav(effect.notes))
                    pool.load(file.path, 1)
                }
            } catch (e: Exception) {
                Log.w("SoundEffects", "Could not prepare sounds", e)
            }
        }
    }

    fun play(event: GameEvent) = when (event) {
        GameEvent.Shift -> play(Effect.SHIFT)
        GameEvent.Rotate -> play(Effect.ROTATE)
        GameEvent.Land -> play(Effect.LAND)
        is GameEvent.LinesCleared -> play(if (event.count == 4) Effect.FOUR_LINES else Effect.LINE)
        GameEvent.LevelUp -> play(Effect.LEVEL_UP)
        GameEvent.GameOver -> play(Effect.GAME_OVER)
        GameEvent.Cleared -> play(Effect.CLEARED)
    }

    fun playMenu() = play(Effect.MENU)

    private fun play(effect: Effect) {
        if (!enabled) return
        val id = soundIds[effect] ?: return
        pool.play(id, VOLUME, VOLUME, 1, 0, 1f)
    }

    private companion object {
        const val SAMPLE_RATE = 22_050
        const val VOLUME = 0.6f
        const val AMPLITUDE = 0.28

        /** 16-bit mono PCM WAV of [notes] played one after another, each fading out a little. */
        fun wav(notes: List<Note>): ByteArray {
            val pcm = ByteArrayOutputStream()
            for (note in notes) {
                val samples = (note.seconds * SAMPLE_RATE).toInt()
                val period = SAMPLE_RATE / note.frequency
                for (i in 0 until samples) {
                    val phase = (i % period) / period
                    val square = if (phase < note.duty) 1.0 else -1.0
                    val envelope = exp(-3.0 * i / samples) * minOf(1.0, (samples - i) / 40.0)
                    val value = (square * envelope * AMPLITUDE * Short.MAX_VALUE).toInt()
                    pcm.write(value and 0xFF)
                    pcm.write((value shr 8) and 0xFF)
                }
            }
            val data = pcm.toByteArray()
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray()); putInt(36 + data.size); put("WAVE".toByteArray())
                put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1)
                putInt(SAMPLE_RATE); putInt(SAMPLE_RATE * 2); putShort(2); putShort(16)
                put("data".toByteArray()); putInt(data.size)
            }
            return header.array() + data
        }
    }
}
