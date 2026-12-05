package com.msmikeescom.stackfall.data

import android.content.Context
import androidx.core.content.edit
import com.msmikeescom.stackfall.game.GameConfig
import com.msmikeescom.stackfall.game.GameMode

/** Menu choices, the sound switch, and the best scores reached on this device. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("stackfall_settings", Context.MODE_PRIVATE)

    var soundOn: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) = prefs.edit { putBoolean(KEY_SOUND, value) }

    var lastConfig: GameConfig
        get() = GameConfig(
            mode = GameMode.entries.firstOrNull { it.name == prefs.getString(KEY_MODE, null) } ?: GameMode.MARATHON,
            startLevel = prefs.getInt(KEY_LEVEL, 0).coerceIn(0, 9),
            garbageHeight = prefs.getInt(KEY_HEIGHT, 0).coerceIn(0, 5),
        )
        set(value) = prefs.edit {
            putString(KEY_MODE, value.mode.name)
            putInt(KEY_LEVEL, value.startLevel)
            putInt(KEY_HEIGHT, value.garbageHeight)
        }

    fun localBest(mode: GameMode): Int = prefs.getInt(KEY_BEST_PREFIX + mode.name, 0)

    fun saveLocalBest(mode: GameMode, score: Int) {
        if (score > localBest(mode)) prefs.edit { putInt(KEY_BEST_PREFIX + mode.name, score) }
    }

    fun clearLocalBests() = prefs.edit {
        GameMode.entries.forEach { remove(KEY_BEST_PREFIX + it.name) }
    }

    private companion object {
        const val KEY_SOUND = "sound_on"
        const val KEY_MODE = "last_mode"
        const val KEY_LEVEL = "last_level"
        const val KEY_HEIGHT = "last_height"
        const val KEY_BEST_PREFIX = "best_"
    }
}
