package com.msmikeescom.stackfall

import android.app.Application
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.database.database
import com.msmikeescom.stackfall.audio.SoundEffects
import com.msmikeescom.stackfall.data.AuthRepository
import com.msmikeescom.stackfall.data.RecordsRepository
import com.msmikeescom.stackfall.data.SettingsStore
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** App-wide objects, built once by [StackfallApp]. */
class AppContainer(app: Application) {

    /** False when the build has no google-services.json: guest mode only. */
    val firebaseReady: Boolean = FirebaseApp.getApps(app).isNotEmpty()

    init {
        if (firebaseReady) {
            // Must happen before any other Realtime Database call.
            try {
                Firebase.database.setPersistenceEnabled(true)
            } catch (e: Exception) {
                Log.w("AppContainer", "Could not enable offline persistence", e)
            }
        }
    }

    val settings = SettingsStore(app)
    val auth = AuthRepository(app, firebaseReady)
    val records = RecordsRepository(firebaseReady)
    val sounds = SoundEffects(app)

    private val scope = MainScope()

    init {
        scope.launch {
            auth.user.collect { user ->
                if (user != null) records.startSync(user.uid) else records.stopSync()
            }
        }
    }
}
