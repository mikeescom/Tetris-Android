package com.msmikeescom.stackfall.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.msmikeescom.stackfall.BuildConfig
import com.msmikeescom.stackfall.R
import com.msmikeescom.stackfall.ui.components.LcdButton
import com.msmikeescom.stackfall.ui.components.findActivity
import com.msmikeescom.stackfall.ui.components.LcdPanel
import com.msmikeescom.stackfall.ui.components.PixelText
import com.msmikeescom.stackfall.ui.theme.Lcd
import com.msmikeescom.stackfall.viewmodel.AccountViewModel

/** Who is signed in, sign-out and account deletion. Guests get a way to sign in. */
@Composable
fun AccountScreen(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onSignedOut: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val user by viewModel.user.collectAsState()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    ShellScreen {
        LcdPanel {
            PixelText("ACCOUNT", pixel = 4.dp)
            Spacer(Modifier.height(16.dp))
            val signedIn = user
            if (signedIn == null) {
                PixelText("PLAYING AS GUEST", pixel = 2.5.dp)
                Spacer(Modifier.height(16.dp))
                if (viewModel.accountsAvailable) {
                    LcdButton("SIGN IN", onSignIn, Modifier.fillMaxWidth())
                }
            } else {
                Text(
                    stringResource(R.string.signed_in_as, signedIn.email ?: signedIn.displayName ?: ""),
                    color = Lcd.Darkest,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                LcdButton("LOG OUT", { viewModel.signOut(onSignedOut) }, Modifier.fillMaxWidth(), enabled = !viewModel.busy)
                Spacer(Modifier.height(10.dp))
                LcdButton("DELETE ACCOUNT", { confirmDelete = true }, Modifier.fillMaxWidth(), enabled = !viewModel.busy, pixel = 2.5.dp)
            }
            if (viewModel.busy) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(color = Lcd.Darkest)
            }
            viewModel.message?.let {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(it), color = Lcd.Darkest, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            LcdButton("BACK", onBack, Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            PixelText("VERSION ${BuildConfig.VERSION_NAME}", pixel = 2.dp, color = Lcd.Dark)
        }
    }

    if (confirmDelete) {
        DeleteAccountDialog(
            needsPassword = viewModel.usesEmailSignIn,
            onDismiss = { confirmDelete = false },
            onConfirm = { password ->
                confirmDelete = false
                viewModel.deleteAccount(context.findActivity(), password, onSignedOut)
            },
        )
    }
}

@Composable
private fun DeleteAccountDialog(needsPassword: Boolean, onDismiss: () -> Unit, onConfirm: (String?) -> Unit) {
    var password by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_account_title)) },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(
                    stringResource(
                        if (needsPassword) R.string.delete_account_message_password else R.string.delete_account_message
                    )
                )
                if (needsPassword) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password.takeIf { needsPassword }) }) {
                Text(stringResource(R.string.delete_account_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
