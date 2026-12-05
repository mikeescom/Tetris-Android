package com.msmikeescom.stackfall.viewmodel

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.msmikeescom.stackfall.R
import com.msmikeescom.stackfall.StackfallApp
import com.msmikeescom.stackfall.data.AuthRepository
import com.msmikeescom.stackfall.data.RecordsRepository
import com.msmikeescom.stackfall.game.Record
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Sign-in, account creation, password reset, sign-out and account deletion. */
class AccountViewModel(
    private val auth: AuthRepository,
    private val recordsRepository: RecordsRepository,
) : ViewModel() {

    val user: StateFlow<FirebaseUser?> = auth.user
    val records: StateFlow<List<Record>> = recordsRepository.records
    val accountsAvailable: Boolean get() = auth.isAvailable
    val usesEmailSignIn: Boolean get() = auth.usesEmailSignIn

    var busy by mutableStateOf(false)
        private set

    /** A message for the player: an error, or a confirmation such as "reset link sent". */
    @get:StringRes
    var message by mutableStateOf<Int?>(null)
        private set

    fun dismissMessage() {
        message = null
    }

    fun signInWithGoogle(activity: Context) = launchAction { auth.signInWithGoogle(activity) }

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isEmpty()) {
            message = R.string.error_fields_empty
            return
        }
        launchAction { auth.signInWithEmail(email.trim(), password) }
    }

    fun createAccount(email: String, password: String, onCreated: () -> Unit) {
        if (email.isBlank() || password.isEmpty()) {
            message = R.string.error_fields_empty
            return
        }
        launchAction {
            auth.createAccount(email.trim(), password)
            onCreated()
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            message = R.string.error_email_empty
            return
        }
        launchAction {
            auth.sendPasswordReset(email.trim())
            message = R.string.reset_link_sent
        }
    }

    fun signOut(onDone: () -> Unit) = launchAction {
        auth.signOut()
        onDone()
    }

    fun deleteAccount(activity: Context, password: String?, onDone: () -> Unit) = launchAction {
        auth.deleteAccount(activity, password) { uid -> recordsRepository.deleteAll(uid) }
        auth.signOut()
        onDone()
    }

    private fun launchAction(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                Log.d(TAG, "Google sign-in cancelled")
            } catch (e: Exception) {
                Log.w(TAG, "Account action failed", e)
                message = messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    @StringRes
    private fun messageFor(e: Exception): Int = when (e) {
        is FirebaseAuthWeakPasswordException -> R.string.error_weak_password
        is FirebaseAuthUserCollisionException -> R.string.error_email_in_use
        is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException -> R.string.error_wrong_credentials
        is FirebaseNetworkException -> R.string.error_network
        is NoCredentialException -> R.string.error_no_google_account
        is IllegalArgumentException -> R.string.error_password_required
        else -> R.string.error_generic
    }

    companion object {
        private const val TAG = "AccountViewModel"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as StackfallApp).container
                AccountViewModel(container.auth, container.records)
            }
        }
    }
}
