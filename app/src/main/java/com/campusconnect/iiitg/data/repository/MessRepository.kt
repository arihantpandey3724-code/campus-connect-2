package com.campusconnect.iiitg.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class MessDayMenu(
    val breakfast: String = "",
    val lunch: String = "",
    val dinner: String = ""
)

class MessRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun getMenu(day: String): Result<MessDayMenu> = runCatching {
        val doc = db.collection("mess_menu").document(day).get().await()
        if (doc.exists()) {
            MessDayMenu(
                breakfast = doc.getString("breakfast") ?: "",
                lunch = doc.getString("lunch") ?: "",
                dinner = doc.getString("dinner") ?: ""
            )
        } else {
            MessDayMenu()
        }
    }

    suspend fun updateMenu(day: String, menu: MessDayMenu): Result<Unit> = runCatching {
        val payload = hashMapOf<String, Any>(
            "breakfast" to menu.breakfast,
            "lunch" to menu.lunch,
            "dinner" to menu.dinner
        )
        db.collection("mess_menu").document(day).set(payload).await()
    }

    fun observeRebates(isAdmin: Boolean, userEmail: String): Flow<Result<List<Map<String, Any>>>> = callbackFlow {
        val query = if (isAdmin) {
            db.collection("mess_rebates")
        } else {
            db.collection("mess_rebates").whereEqualTo("userEmail", userEmail)
        }
        val listener = query.orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    val data = doc.data ?: emptyMap<String, Any>()
                    data + ("docId" to doc.id)
                } ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    suspend fun submitRebate(from: String, to: String, reason: String, userEmail: String): Result<Unit> = runCatching {
        val reb = hashMapOf<String, Any>(
            "from" to from,
            "to" to to,
            "reason" to reason,
            "userEmail" to userEmail,
            "status" to "Pending",
            "timestamp" to Timestamp.now()
        )
        db.collection("mess_rebates").add(reb).await()
    }

    suspend fun updateRebateStatus(docId: String, status: String): Result<Unit> = runCatching {
        db.collection("mess_rebates").document(docId).update("status", status).await()
    }

    suspend fun cancelRebate(docId: String): Result<Unit> = runCatching {
        db.collection("mess_rebates").document(docId).delete().await()
    }
}
