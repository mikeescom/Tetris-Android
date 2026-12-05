package com.msmikeescom.stackfall.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.msmikeescom.stackfall.data.remote.RemoteRecord
import com.msmikeescom.stackfall.game.Record
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * The signed-in player's records, stored at `stackfallRecords/<uid>/<push id>` in Firebase
 * Realtime Database. The rules in `database.rules.json` only let a signed-in player read and
 * write their own node. Disk persistence is on, so records show and save while offline and
 * sync when the device reconnects.
 */
class RecordsRepository(private val firebaseReady: Boolean) {

    companion object {
        const val RECORDS_NODE = "stackfallRecords"
        private const val TAG = "RecordsRepository"
    }

    private val _records = MutableStateFlow<List<Record>>(emptyList())

    /** The current player's records, unranked. Empty when no one is signed in. */
    val records: StateFlow<List<Record>> = _records.asStateFlow()

    private var syncedReference: DatabaseReference? = null

    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            _records.value = snapshot.children.mapNotNull { child ->
                val key = child.key ?: return@mapNotNull null
                try {
                    child.getValue(RemoteRecord::class.java)?.toRecord(key)
                } catch (e: DatabaseException) {
                    Log.w(TAG, "Skipping malformed record $key", e)
                    null
                }
            }
        }

        override fun onCancelled(error: DatabaseError) {
            Log.w(TAG, "Records listener cancelled: $error")
        }
    }

    private fun userNode(uid: String) = Firebase.database.reference.child(RECORDS_NODE).child(uid)

    /** Starts following [uid]'s records. */
    fun startSync(uid: String) {
        if (!firebaseReady) return
        stopSync()
        syncedReference = userNode(uid).also {
            it.keepSynced(true)
            it.addValueEventListener(listener)
        }
    }

    fun stopSync() {
        syncedReference?.let {
            it.removeEventListener(listener)
            it.keepSynced(false)
        }
        syncedReference = null
        _records.value = emptyList()
    }

    /** Saves a finished game. It shows up in [records] right away, even offline. */
    fun add(uid: String, record: Record) {
        if (!firebaseReady) return
        userNode(uid).push().setValue(RemoteRecord.from(record))
            .addOnFailureListener { Log.e(TAG, "Could not save record", it) }
    }

    /** Deletes every record of [uid] on the server. */
    suspend fun deleteAll(uid: String) {
        if (!firebaseReady) return
        userNode(uid).removeValue().await()
    }
}
