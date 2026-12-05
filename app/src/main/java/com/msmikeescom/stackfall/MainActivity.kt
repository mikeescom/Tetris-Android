package com.msmikeescom.stackfall

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.msmikeescom.stackfall.ui.StackfallRoot
import com.msmikeescom.stackfall.ui.theme.StackfallTheme
import com.msmikeescom.stackfall.viewmodel.AccountViewModel
import com.msmikeescom.stackfall.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels { GameViewModel.Factory }
    private val accountViewModel: AccountViewModel by viewModels { AccountViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StackfallTheme {
                StackfallRoot(gameViewModel, accountViewModel)
            }
        }
    }

    /** Keyboards and game controllers drive the game while it's on screen. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        gameViewModel.onKey(event) || super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        gameViewModel.onKey(event) || super.onKeyUp(keyCode, event)
}
