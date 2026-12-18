package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.campusconnect.iiitg.model.AuditLogEntry
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun parseAdminProfile(doc: DocumentSnapshot): AdminProfile {
        val email = doc.id.trim().lowercase()
        val rawRole = doc.getString("role")
        val isLegacy = rawRole.isNullOrBlank()
        val role = AdminRole.fromKey(rawRole)
        val name = doc.getString("name").orEmpty()
        val designation = doc.getString("designation") ?: role.displayName
        val scope = doc.getString("scope")?.takeIf { it.isNotBlank() } ?: "ALL"
        val phone = doc.getString("phone").orEmpty()
        val isActive = doc.getBoolean("isActive") ?: true
        return AdminProfile(
            email = email,
            name = name,
            role = role,
            designation = designation,
            scope = scope,
            phone = phone,
            isActive = isActive,
            isLegacyDoc = isLegacy
        )
    }

    suspend fun getAdminProfile(email: String?): AdminProfile? {
        val clean = email?.trim()?.lowercase().orEmpty()
        if (clean.isEmpty()) return null
        val doc = db.collection("admins").document(clean).get().await()
        if (!doc.exists()) return null
        return parseAdminProfile(doc)
    }

    suspend fun fetchOfficialsByRole(role: AdminRole): Result<List<AdminProfile>> = runCatching {
        val snap = db.collection("admins").get().await()
        snap.documents
            .map { parseAdminProfile(it) }
            .filter { it.isActive && it.role == role }
            .sortedBy { it.displayLabel.lowercase() }
    }

    fun observeAllAdmins(): Flow<Result<List<AdminProfile>>> = callbackFlow {
        val listener = db.collection("admins")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.map { parseAdminProfile(it) }
                    ?.sortedWith(compareBy({ it.role.ordinal }, { it.displayLabel.lowercase() }))
                    ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveAdminOfficial(
        official: AdminProfile,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        val cleanEmail = official.email.trim().lowercase()
        val payload = hashMapOf<String, Any>(
            "email" to cleanEmail,
            "name" to official.name.trim(),
            "role" to official.role.key,
            "designation" to official.designation.trim().ifBlank { official.role.displayName },
            "scope" to official.scope.ifBlank { "ALL" },
            "phone" to official.phone.trim(),
            "isActive" to official.isActive
        )
        db.collection("admins").document(cleanEmail).set(payload).await()
        logAction(
            actor = actor,
            action = "SAVE_OFFICIAL",
            targetCollection = "admins",
            targetId = cleanEmail,
            details = "${official.name.trim()} (${official.role.key} / ${official.scope}, active=${official.isActive})"
        )
    }

    suspend fun deleteAdminOfficial(
        targetEmail: String,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        val clean = targetEmail.trim().lowercase()
        db.collection("admins").document(clean).delete().await()
        logAction(
            actor = actor,
            action = "DELETE_OFFICIAL",
            targetCollection = "admins",
            targetId = clean,
            details = "Removed official $clean"
        )
    }

    suspend fun decideLeave(
        docId: String,
        newStatus: String,
        remark: String,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        val updates = hashMapOf<String, Any>(
            "status" to newStatus,
            "adminRemark" to remark.trim(),
            "reviewedBy" to actor.email,
            "reviewedAt" to Timestamp.now(),
            "hasOpenQuery" to false
        )
        db.collection("leaves").document(docId).update(updates).await()
        logAction(
            actor = actor,
            action = "LEAVE_${newStatus.uppercase()}",
            targetCollection = "leaves",
            targetId = docId,
            details = remark.trim().ifBlank { "Marked $newStatus" }
        )
    }

    suspend fun decideRebate(
        docId: String,
        newStatus: String,
        remark: String,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        val updates = hashMapOf<String, Any>(
            "status" to newStatus,
            "adminRemark" to remark.trim(),
            "reviewedBy" to actor.email,
            "reviewedAt" to Timestamp.now(),
            "hasOpenQuery" to false
        )
        db.collection("mess_rebates").document(docId).update(updates).await()
        logAction(
            actor = actor,
            action = "REBATE_${newStatus.uppercase()}",
            targetCollection = "mess_rebates",
            targetId = docId,
            details = remark.trim().ifBlank { "Marked $newStatus" }
        )
    }

    suspend fun updateGrievance(
        docId: String,
        newStatus: String,
        remark: String,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        val updates = hashMapOf<String, Any>(
            "status" to newStatus,
            "adminRemark" to remark.trim(),
            "reviewedBy" to actor.email,
            "reviewedAt" to Timestamp.now(),
            "hasOpenQuery" to false
        )
        db.collection("all_grievances").document(docId).update(updates).await()
        runCatching {
            db.collection("urgent_alerts").document(docId).update(updates).await()
        }
        logAction(
            actor = actor,
            action = "GRIEVANCE_${newStatus.uppercase().replace(" ", "_")}",
            targetCollection = "all_grievances",
            targetId = docId,
            details = remark.trim().ifBlank { "Status updated to $newStatus" }
        )
    }

    suspend fun logAction(
        actor: AdminProfile,
        action: String,
        targetCollection: String,
        targetId: String,
        details: String
    ) {
        runCatching {
            val payload = hashMapOf<String, Any>(
                "actorEmail" to actor.email,
                "actorName" to actor.displayLabel,
                "actorRole" to actor.role.key,
                "action" to action,
                "targetCollection" to targetCollection,
                "targetId" to targetId,
                "details" to details,
                "timestamp" to Timestamp.now()
            )
            db.collection("audit_logs").add(payload).await()
        }
    }

    fun observeAuditLogs(): Flow<Result<List<AuditLogEntry>>> = callbackFlow {
        val listener = db.collection("audit_logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    AuditLogEntry(
                        id = doc.id,
                        actorEmail = doc.getString("actorEmail").orEmpty(),
                        actorName = doc.getString("actorName").orEmpty(),
                        actorRole = doc.getString("actorRole").orEmpty(),
                        action = doc.getString("action").orEmpty(),
                        targetCollection = doc.getString("targetCollection").orEmpty(),
                        targetId = doc.getString("targetId").orEmpty(),
                        details = doc.getString("details").orEmpty(),
                        timestamp = doc.getTimestamp("timestamp") ?: Timestamp.now()
                    )
                } ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }
}
