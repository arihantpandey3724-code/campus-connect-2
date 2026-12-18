package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.RequestQueryMessage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class RequestDetailRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val adminRepository: AdminRepository = AdminRepository(db)
) {
    fun observeQueries(collectionName: String, docId: String): Flow<List<RequestQueryMessage>> = callbackFlow {
        if (collectionName.isBlank() || docId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val listener = db.collection(collectionName).document(docId)
            .collection("queries")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    RequestQueryMessage(
                        id = doc.id,
                        senderEmail = doc.getString("senderEmail").orEmpty(),
                        senderName = doc.getString("senderName").orEmpty(),
                        senderRole = doc.getString("senderRole").orEmpty(),
                        isFromAdmin = doc.getBoolean("isFromAdmin") ?: false,
                        fieldRef = doc.getString("fieldRef")?.ifBlank { "General" } ?: "General",
                        message = doc.getString("message").orEmpty(),
                        timestamp = doc.getTimestamp("timestamp") ?: Timestamp.now()
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun verifyRequest(
        collectionName: String,
        docId: String,
        note: String,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        val updates = hashMapOf<String, Any>(
            "isVerified" to true,
            "verifiedBy" to actor.email,
            "verifiedAt" to Timestamp.now(),
            "verificationNote" to note.trim()
        )
        db.collection(collectionName).document(docId).update(updates).await()
        if (collectionName == "all_grievances") {
            runCatching {
                db.collection("urgent_alerts").document(docId).update(updates).await()
            }
        }
        adminRepository.logAction(
            actor = actor,
            action = "VERIFY_${collectionName.uppercase()}",
            targetCollection = collectionName,
            targetId = docId,
            details = note.trim().ifBlank { "Details verified by ${actor.role.shortLabel}" }
        )
    }

    suspend fun raiseAdminQuery(
        collectionName: String,
        docId: String,
        fieldRef: String,
        message: String,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        val cleanMsg = message.trim()
        require(cleanMsg.isNotEmpty()) { "Enter a query message for the student." }

        val now = Timestamp.now()
        val queryDoc = hashMapOf<String, Any>(
            "senderEmail" to actor.email.trim().lowercase(),
            "senderName" to actor.displayLabel,
            "senderRole" to actor.role.key,
            "isFromAdmin" to true,
            "fieldRef" to fieldRef.ifBlank { "General" },
            "message" to cleanMsg,
            "timestamp" to now
        )
        db.collection(collectionName).document(docId)
            .collection("queries").add(queryDoc).await()

        val parentUpdates = hashMapOf<String, Any>(
            "status" to "Query Raised",
            "hasOpenQuery" to true,
            "lastQueryText" to cleanMsg,
            "lastQueryBy" to actor.email.trim().lowercase(),
            "lastQueryAt" to now
        )
        db.collection(collectionName).document(docId).update(parentUpdates).await()
        if (collectionName == "all_grievances") {
            runCatching {
                db.collection("urgent_alerts").document(docId).update(parentUpdates).await()
            }
        }
        adminRepository.logAction(
            actor = actor,
            action = "RAISE_QUERY_${collectionName.uppercase()}",
            targetCollection = collectionName,
            targetId = docId,
            details = "[$fieldRef] $cleanMsg"
        )
    }

    suspend fun replyToQueryAsStudent(
        collectionName: String,
        docId: String,
        studentEmail: String,
        studentName: String,
        replyMessage: String
    ): Result<Unit> = runCatching {
        val cleanReply = replyMessage.trim()
        val cleanEmail = studentEmail.trim().lowercase()
        require(cleanReply.isNotEmpty()) { "Please enter your reply." }

        val now = Timestamp.now()
        val queryDoc = hashMapOf<String, Any>(
            "senderEmail" to cleanEmail,
            "senderName" to studentName.ifBlank { cleanEmail.substringBefore("@") },
            "senderRole" to "STUDENT",
            "isFromAdmin" to false,
            "fieldRef" to "Student Reply",
            "message" to cleanReply,
            "timestamp" to now
        )
        db.collection(collectionName).document(docId)
            .collection("queries").add(queryDoc).await()

        val parentUpdates = hashMapOf<String, Any>(
            "status" to "Query Replied",
            "hasOpenQuery" to false,
            "lastReplyText" to cleanReply,
            "lastReplyAt" to now
        )
        db.collection(collectionName).document(docId).update(parentUpdates).await()
        if (collectionName == "all_grievances") {
            runCatching {
                db.collection("urgent_alerts").document(docId).update(parentUpdates).await()
            }
        }
    }
}
