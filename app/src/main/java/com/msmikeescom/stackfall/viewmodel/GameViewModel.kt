package com.msmikeescom.stackfall.viewmodel

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.msmikeescom.stackfall.StackfallApp
import com.msmikeescom.stackfall.audio.SoundEffects
import com.msmikeescom.stackfall.data.AuthRepository
import com.msmikeescom.stackfall.data.RecordsRepository
import com.msmikeescom.stackfall.data.SettingsStore
import com.msmikeescom.stackfall.game.Controls
import com.msmikeescom.stackfall.game.Game
import com.msmikeescom.stackfall.game.GameConfig
import com.msmikeescom.stackfall.game.GameEvent
import com.msmikeescom.stackfall.game.GameMode
import com.msmikeescom.stackfall.game.Phase
import com.msmikeescom.stackfall.game.Record
import com.msmikeescom.stackfall.game.RecordRanking

/**
 * The current game, the menu choices and the sound switch. The game lives here so it survives
 * configuration changes; the screen calls [stepFrame] at the game's frame rate.
 */
class GameViewModel(
    private val settings: SettingsStore,
    private val auth: AuthRepository,
    private val recordsRepository: RecordsRepository,
    private val sounds: SoundEffects,
) : ViewModel() {

    var game: Game? by mutableStateOf(null)
        private set

    /** Bumped every frame so the screen redraws. */
    val frame = mutableLongStateOf(0L)

    var phase by mutableStateOf(Phase.PLAYING)
        private set

    var paused by mutableStateOf(false)
        private set

    /** The best score for the current game's mode, shown as TOP. */
    var best by mutableStateOf(0)
        private set

    /** The finished game beat the previous best. */
    var newBest by mutableStateOf(false)
        private set

    var config by mutableStateOf(settings.lastConfig)
        private set

    var soundOn by mutableStateOf(settings.soundOn)
        private set

    /** Set while the game screen is showing, so hardware keys reach the game. */
    var gameScreenVisible = false

    val controls = Controls()

    /** The signed-in player's records, for the TOP score on the menu. */
    val records = recordsRepository.records

    init {
        sounds.enabled = soundOn
    }

    fun updateConfig(newConfig: GameConfig) {
        config = newConfig
        settings.lastConfig = newConfig
        sounds.playMenu()
    }

    fun toggleSound() {
        soundOn = !soundOn
        settings.soundOn = soundOn
        sounds.enabled = soundOn
        sounds.playMenu()
    }

    fun playMenuSound() = sounds.playMenu()

    fun bestScore(mode: GameMode, playerRecords: List<Record> = records.value): Int =
        maxOf(settings.localBest(mode), RecordRanking.bestScore(playerRecords, mode))

    fun startGame() {
        controls.releaseAll()
        val newGame = Game(config)
        best = bestScore(config.mode)
        newBest = false
        paused = false
        phase = newGame.phase
        game = newGame
    }

    fun quitGame() {
        controls.releaseAll()
        game = null
        paused = false
    }

    fun togglePause() {
        val current = game ?: return
        if (current.isFinished) return
        paused = !paused
        controls.releaseAll()
        sounds.playMenu()
    }

    fun pause() {
        val current = game ?: return
        if (!current.isFinished && !paused) {
            paused = true
            controls.releaseAll()
        }
    }

    fun stepFrame() {
        val current = game ?: return
        if (paused) return
        val events = current.step(controls)
        events.forEach { event ->
            sounds.play(event)
            if (event == GameEvent.GameOver || event == GameEvent.Cleared) finish(current)
        }
        phase = current.phase
        frame.longValue++
    }

    private fun finish(finished: Game) {
        val mode = finished.config.mode
        newBest = finished.score > 0 && finished.score > best
        if (newBest) best = finished.score
        settings.saveLocalBest(mode, finished.score)
        val uid = auth.user.value?.uid ?: return
        if (finished.score == 0 && finished.lines == 0) return
        recordsRepository.add(
            uid,
            Record(
                id = "",
                mode = mode,
                score = finished.score,
                lines = finished.lines,
                level = finished.level,
                startLevel = finished.config.startLevel,
                garbageHeight = if (mode == GameMode.LINES_25) finished.config.garbageHeight else 0,
                completed = finished.phase == Phase.CLEARED,
                timeStamp = System.currentTimeMillis(),
            )
        )
    }

    /** Keyboards and game controllers. Returns true if the key was used. */
    fun onKey(event: KeyEvent): Boolean {
        if (!gameScreenVisible || game == null) return false
        val down = event.action == KeyEvent.ACTION_DOWN
        if (event.action != KeyEvent.ACTION_DOWN && event.action != KeyEvent.ACTION_UP) return false
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> controls.left = down
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> controls.right = down
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> controls.down = down
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_W ->
                if (down && event.repeatCount == 0) controls.rotateClockwise()
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_Z ->
                if (down && event.repeatCount == 0) controls.rotateCounterClockwise()
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_SPACE ->
                if (down && event.repeatCount == 0) togglePause()
            else -> return false
        }
        return true
    }

    /** Called after sign-out or account deletion: bests on this device belonged to that player. */
    fun forgetPlayer() {
        quitGame()
        settings.clearLocalBests()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as StackfallApp).container
                GameViewModel(container.settings, container.auth, container.records, container.sounds)
            }
        }
    }
}
