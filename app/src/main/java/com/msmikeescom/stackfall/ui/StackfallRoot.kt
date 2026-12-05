package com.msmikeescom.stackfall.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.msmikeescom.stackfall.ui.game.GameScreen
import com.msmikeescom.stackfall.ui.screens.AccountScreen
import com.msmikeescom.stackfall.ui.screens.LoginScreen
import com.msmikeescom.stackfall.ui.screens.MenuScreen
import com.msmikeescom.stackfall.ui.screens.RecordsScreen
import com.msmikeescom.stackfall.viewmodel.AccountViewModel
import com.msmikeescom.stackfall.viewmodel.GameViewModel

private enum class Screen { MENU, GAME, RECORDS, ACCOUNT }

/** Shows the sign-in screen until someone signs in or chooses to play as a guest, then the menus. */
@Composable
fun StackfallRoot(gameViewModel: GameViewModel, accountViewModel: AccountViewModel) {
    val user by accountViewModel.user.collectAsState()
    val records by accountViewModel.records.collectAsState()
    var guest by rememberSaveable { mutableStateOf(false) }
    var screen by rememberSaveable { mutableStateOf(Screen.MENU) }

    // A fresh sign-in starts at the menu.
    LaunchedEffect(user?.uid) {
        if (user != null) {
            guest = false
            accountViewModel.dismissMessage()
        }
    }

    if (user == null && !guest) {
        LoginScreen(accountViewModel, onPlayAsGuest = { guest = true; screen = Screen.MENU })
        return
    }

    when (screen) {
        Screen.MENU -> MenuScreen(
            gameViewModel,
            onStart = { screen = Screen.GAME },
            onRecords = { screen = Screen.RECORDS },
            onAccount = { screen = Screen.ACCOUNT },
        )
        Screen.GAME -> GameScreen(gameViewModel, onExit = { screen = Screen.MENU })
        Screen.RECORDS -> RecordsScreen(
            records = records,
            signedIn = user != null,
            initialMode = gameViewModel.config.mode,
            onBack = { screen = Screen.MENU },
        )
        Screen.ACCOUNT -> AccountScreen(
            accountViewModel,
            onBack = { screen = Screen.MENU },
            onSignIn = { guest = false; screen = Screen.MENU },
            onSignedOut = {
                gameViewModel.forgetPlayer()
                guest = false
                screen = Screen.MENU
            },
        )
    }
}
