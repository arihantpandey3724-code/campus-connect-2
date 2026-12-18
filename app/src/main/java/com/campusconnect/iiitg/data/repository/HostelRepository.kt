package com.campusconnect.iiitg.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class HostelRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeLeaves(isAdmin: Boolean, userEmail: String): Flow<Result<List<Map<String, Any>>>> = callbackFlow {
        val collectionRef = db.collection("leaves")
        val query = if (isAdmin) collectionRef else collectionRef.whereEqualTo("userEmail", userEmail)
        val listener = query.orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    val m = doc.data?.toMutableMap() ?: mutableMapOf()
                    m["docId"] = doc.id
                    m.toMap()
                } ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    suspend fun submitLeave(
        destination: String,
        departureDate: String,
        returnDate: String = "",
        reason: String = "",
        parentContact: String,
        userEmail: String
    ): Result<Unit> = runCatching {
        val leave = hashMapOf<String, Any>(
            "destination" to destination.trim(),
            "departureDate" to departureDate.trim(),
            "returnDate" to returnDate.trim(),
            "reason" to reason.trim(),
            "parentContact" to parentContact.trim(),
            "userEmail" to userEmail.trim().lowercase(),
            "status" to "Pending",
            "timestamp" to Timestamp.now()
        )
        db.collection("leaves").add(leave).await()
    }

    suspend fun updateLeaveStatus(docId: String, status: String): Result<Unit> = runCatching {
        db.collection("leaves").document(docId).update("status", status).await()
    }

    suspend fun withdrawLeave(docId: String): Result<Unit> = runCatching {
        db.collection("leaves").document(docId).delete().await()
    }
}
