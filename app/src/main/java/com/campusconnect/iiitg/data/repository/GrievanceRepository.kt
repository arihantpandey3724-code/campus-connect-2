package com.campusconnect.iiitg.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class GrievanceSubmitResult(
    val isUrgent: Boolean,
    val urgencyReason: String,
    val adminEmails: List<String>
)

class GrievanceRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeGrievances(isAdmin: Boolean, cleanEmail: String): Flow<Result<List<Map<String, Any>>>> = callbackFlow {
        val query = if (isAdmin) {
            db.collection("all_grievances")
        } else {
            db.collection("all_grievances").whereEqualTo("userEmail", cleanEmail)
        }
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Result.failure(error))
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.map { doc ->
                val data = doc.data?.toMutableMap() ?: mutableMapOf()
                data["docId"] = doc.id
                data.toMap()
            }?.sortedByDescending {
                it["timestamp"] as? Timestamp
            } ?: emptyList()
            trySend(Result.success(items))
        }
        awaitClose { listener.remove() }
    }

    suspend fun submitGrievance(
        category: String,
        annex: String,
        problemType: String,
        location: String,
        description: String,
        userEmail: String,
        isUrgentManual: Boolean
    ): Result<GrievanceSubmitResult> = runCatching {
        val cleanEmail = userEmail.trim().lowercase()
        val keywords = listOf("ragging", "fight", "bully", "emergency", "medical", "suicide", "theft", "harass")
        val hasKeyword = keywords.any { description.lowercase().contains(it) } || problemType == "Ragging"

        val isRepeatedIssue = try {
            val snap = db.collection("all_grievances")
                .whereEqualTo("category", category)
                .whereEqualTo("problemType", problemType)
                .whereEqualTo("status", "Pending")
                .get()
                .await()
            snap.size() >= 2
        } catch (_: Exception) {
            // Under strict Firestore rules, non-admin students cannot query cross-user tickets.
            false
        }

        val finalUrgentStatus = isUrgentManual || hasKeyword || isRepeatedIssue
        val urgencyReason = when {
            isUrgentManual -> "Student Flagged"
            hasKeyword -> "Safety Keyword Detected"
            isRepeatedIssue -> "High Frequency Issue"
            else -> "Normal"
        }

        val report = hashMapOf<String, Any>(
            "category" to category,
            "annex" to annex,
            "problemType" to problemType,
            "location" to location,
            "description" to description,
            "userEmail" to cleanEmail,
            "status" to "Pending",
            "isUrgent" to finalUrgentStatus,
            "urgencyReason" to urgencyReason,
            "timestamp" to Timestamp.now()
        )

        val docRef = db.collection("all_grievances").add(report).await()
        var adminEmails = emptyList<String>()

        if (finalUrgentStatus) {
            runCatching {
                db.collection("urgent_alerts").document(docRef.id).set(report).await()
            }
            adminEmails = runCatching {
                db.collection("admins").get().await().documents.map { it.id }
            }.getOrDefault(emptyList())
        }

        GrievanceSubmitResult(
            isUrgent = finalUrgentStatus,
            urgencyReason = urgencyReason,
            adminEmails = adminEmails
        )
    }

    suspend fun updateStatus(docId: String, status: String): Result<Unit> = runCatching {
        db.collection("all_grievances").document(docId).update("status", status).await()
    }
}
