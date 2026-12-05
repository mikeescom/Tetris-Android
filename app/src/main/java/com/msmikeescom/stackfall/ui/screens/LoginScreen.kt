package com.msmikeescom.stackfall.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.msmikeescom.stackfall.R
import com.msmikeescom.stackfall.ui.components.LcdButton
import com.msmikeescom.stackfall.ui.components.findActivity
import com.msmikeescom.stackfall.ui.components.LcdPanel
import com.msmikeescom.stackfall.ui.components.PixelText
import com.msmikeescom.stackfall.ui.theme.Lcd
import com.msmikeescom.stackfall.viewmodel.AccountViewModel

/**
 * Sign in with Google or email, create an email account, reset a password, or play as a guest.
 * Once someone is signed in, the app moves on to the menu by itself.
 */
@Composable
fun LoginScreen(viewModel: AccountViewModel, onPlayAsGuest: () -> Unit) {
    var creatingAccount by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val busy = viewModel.busy

    BackHandler(enabled = creatingAccount) {
        creatingAccount = false
        viewModel.dismissMessage()
    }

    ShellScreen {
        LcdPanel {
            Logo()
            Spacer(Modifier.height(18.dp))

            if (!viewModel.accountsAvailable) {
                Text(stringResource(R.string.accounts_unavailable), color = Lcd.Darkest, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                LcdButton("PLAY AS GUEST", onPlayAsGuest, Modifier.fillMaxWidth(), pixel = 2.5.dp)
                return@LcdPanel
            }

            PixelText(if (creatingAccount) "NEW ACCOUNT" else "SIGN IN", pixel = 3.dp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(stringResource(R.string.email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                colors = lcdFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                colors = lcdFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))

            if (creatingAccount) {
                LcdButton("CREATE ACCOUNT", { viewModel.createAccount(email, password) {} }, Modifier.fillMaxWidth(), enabled = !busy, pixel = 2.5.dp)
                Spacer(Modifier.height(10.dp))
                LcdButton("BACK", { creatingAccount = false; viewModel.dismissMessage() }, Modifier.fillMaxWidth(), enabled = !busy, pixel = 2.5.dp)
            } else {
                LcdButton("SIGN IN", { viewModel.signInWithEmail(email, password) }, Modifier.fillMaxWidth(), enabled = !busy)
                Spacer(Modifier.height(10.dp))
                LcdButton("GOOGLE SIGN-IN", { viewModel.signInWithGoogle(context.findActivity()) }, Modifier.fillMaxWidth(), enabled = !busy, pixel = 2.5.dp)
                Spacer(Modifier.height(10.dp))
                LcdButton("CREATE ACCOUNT", { creatingAccount = true; viewModel.dismissMessage() }, Modifier.fillMaxWidth(), enabled = !busy, pixel = 2.5.dp)
                Spacer(Modifier.height(10.dp))
                LcdButton("FORGOT PASSWORD", { viewModel.sendPasswordReset(email) }, Modifier.fillMaxWidth(), enabled = !busy, pixel = 2.dp)
                Spacer(Modifier.height(10.dp))
                LcdButton("PLAY AS GUEST", onPlayAsGuest, Modifier.fillMaxWidth(), enabled = !busy, pixel = 2.dp)
            }

            if (busy) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(color = Lcd.Darkest)
            }
            viewModel.message?.let {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(it), color = Lcd.Darkest, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun lcdFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Lcd.Darkest,
    unfocusedTextColor = Lcd.Darkest,
    focusedBorderColor = Lcd.Darkest,
    unfocusedBorderColor = Lcd.Dark,
    focusedLabelColor = Lcd.Darkest,
    unfocusedLabelColor = Lcd.Dark,
    cursorColor = Lcd.Darkest,
)
