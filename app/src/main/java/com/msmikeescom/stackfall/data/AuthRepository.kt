package com.msmikeescom.stackfall.data

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.msmikeescom.stackfall.auth.GoogleSignInHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Accounts through Firebase Auth: Sign in with Google or email and password. Every player is a
 * Firebase user, and their uid keys their records. When Firebase isn't configured in this build
 * ([isAvailable] false), no one can sign in and the app runs in guest mode only.
 */
class AuthRepository(private val appContext: Context, val isAvailable: Boolean) {

    private companion object {
        const val TAG = "AuthRepository"
    }

    private val auth: FirebaseAuth? = if (isAvailable) Firebase.auth else null

    private val _user = MutableStateFlow(auth?.currentUser)
    val user: StateFlow<FirebaseUser?> = _user.asStateFlow()

    init {
        auth?.addAuthStateListener { _user.value = it.currentUser }
    }

    private fun requireAuth(): FirebaseAuth = checkNotNull(auth) { "Firebase isn't configured" }

    /** Shows the "Sign in with Google" sheet. [activity] must be an Activity context. */
    suspend fun signInWithGoogle(activity: Context) {
        requireAuth().signInWithCredential(GoogleSignInHelper.firebaseCredential(activity)).await()
    }

    suspend fun signInWithEmail(email: String, password: String) {
        requireAuth().signInWithEmailAndPassword(email, password).await()
    }

    /** Creates the account and leaves the player signed in to it. */
    suspend fun createAccount(email: String, password: String) {
        requireAuth().createUserWithEmailAndPassword(email, password).await()
    }

    suspend fun sendPasswordReset(email: String) {
        requireAuth().sendPasswordResetEmail(email).await()
    }

    /** True when the player signed in with email and password, so deletion needs their password. */
    val usesEmailSignIn: Boolean
        get() {
            val providers = auth?.currentUser?.providerData.orEmpty().map { it.providerId }
            return EmailAuthProvider.PROVIDER_ID in providers && GoogleAuthProvider.PROVIDER_ID !in providers
        }

    /** Signs out of Firebase and forgets the Google account chosen in Credential Manager. */
    suspend fun signOut() {
        auth?.signOut()
        try {
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Could not clear credential state", e)
        }
    }

    /**
     * Deletes the account, as Google Play requires. Firebase needs a recent sign-in first, so
     * this asks the player to confirm with Google again (from [activity]) or uses [password] for
     * email accounts. [deleteData] runs after that check and before the account goes, with the
     * uid, so the player's records can be removed while they're still allowed to.
     */
    suspend fun deleteAccount(activity: Context, password: String?, deleteData: suspend (uid: String) -> Unit) {
        val user = checkNotNull(requireAuth().currentUser) { "No one is signed in" }
        val credential = if (usesEmailSignIn) {
            val confirmed = password?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("Password is required")
            EmailAuthProvider.getCredential(checkNotNull(user.email), confirmed)
        } else {
            GoogleSignInHelper.firebaseCredential(activity)
        }
        user.reauthenticate(credential).await()
        deleteData(user.uid)
        user.delete().await()
    }
}
