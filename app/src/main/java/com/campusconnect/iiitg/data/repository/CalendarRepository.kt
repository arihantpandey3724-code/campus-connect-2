package com.campusconnect.iiitg.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CalendarRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeGlobalEvents(): Flow<List<Map<String, Any>>> = callbackFlow {
        val listener = db.collection("campus_calendar").addSnapshotListener { snap, _ ->
            if (snap != null) {
                trySend(snap.documents.map { it.data?.plus("docId" to it.id) ?: emptyMap() })
            }
        }
        awaitClose { listener.remove() }
    }

    fun observePersonalEvents(userEmail: String): Flow<List<Map<String, Any>>> = callbackFlow {
        val listener = db.collection("user_events")
            .whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    trySend(snap.documents.map { it.data?.plus("docId" to it.id) ?: emptyMap() })
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun addEvent(
        isGlobalHoliday: Boolean,
        title: String,
        date: String,
        userEmail: String
    ): Result<Unit> = runCatching {
        val collection = if (isGlobalHoliday) "campus_calendar" else "user_events"
        db.collection(collection).add(
            hashMapOf(
                "title" to title,
                "date" to date,
                "type" to if (isGlobalHoliday) "Holiday" else "Personal",
                "userEmail" to userEmail
            )
        ).await()
    }

    suspend fun deleteEvent(collection: String, docId: String): Result<Unit> = runCatching {
        db.collection(collection).document(docId).delete().await()
    }
}
