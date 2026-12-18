package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.StudentProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class StudentRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val adminRepository: AdminRepository = AdminRepository(db)
) {
    fun parseStudentProfile(doc: DocumentSnapshot): StudentProfile {
        val email = (doc.getString("email") ?: doc.id).trim().lowercase()
        return StudentProfile(
            email = email,
            rollNumber = doc.getString("rollNumber").orEmpty(),
            fullName = doc.getString("fullName").orEmpty(),
            programme = doc.getString("programme")?.ifBlank { "B.Tech" } ?: "B.Tech",
            department = doc.getString("department")?.ifBlank { "CSE" } ?: "CSE",
            batchYear = doc.getString("batchYear").orEmpty(),
            semester = doc.getString("semester").orEmpty(),
            gender = doc.getString("gender").orEmpty(),
            hostel = doc.getString("hostel")?.ifBlank { "Annex-1" } ?: "Annex-1",
            roomNumber = doc.getString("roomNumber").orEmpty(),
            messPlan = doc.getString("messPlan")?.ifBlank { "Regular" } ?: "Regular",
            studentPhone = doc.getString("studentPhone").orEmpty(),
            parentName = doc.getString("parentName").orEmpty(),
            parentRelation = doc.getString("parentRelation")?.ifBlank { "Father" } ?: "Father",
            parentPhone = doc.getString("parentPhone").orEmpty(),
            emergencyContact = doc.getString("emergencyContact").orEmpty(),
            bloodGroup = doc.getString("bloodGroup").orEmpty(),
            homeAddress = doc.getString("homeAddress").orEmpty(),
            isVerified = doc.getBoolean("isVerified") ?: false,
            verifiedBy = doc.getString("verifiedBy").orEmpty(),
            isActive = doc.getBoolean("isActive") ?: true,
            updatedAt = doc.getTimestamp("updatedAt") ?: Timestamp.now()
        )
    }

    fun observeAllStudents(): Flow<Result<List<StudentProfile>>> = callbackFlow {
        val listener = db.collection("students")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.map { parseStudentProfile(it) }
                    ?.sortedWith(compareBy({ it.rollNumber.ifBlank { "zzz" } }, { it.displayLabel.lowercase() }))
                    ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    fun observeStudentProfile(email: String): Flow<StudentProfile?> = callbackFlow {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = db.collection("students").document(clean)
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    trySend(parseStudentProfile(doc))
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun getStudentProfile(email: String?): StudentProfile? {
        val clean = email?.trim()?.lowercase().orEmpty()
        if (clean.isEmpty()) return null
        return runCatching {
            val doc = db.collection("students").document(clean).get().await()
            if (doc.exists()) parseStudentProfile(doc) else null
        }.getOrNull()
    }

    suspend fun upsertStudentByAdmin(
        student: StudentProfile,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        require(actor.canManageStudents) { "Only IT Cell / Super Admin can add or edit student records." }
        val cleanEmail = student.email.trim().lowercase()
        require(cleanEmail.isNotBlank()) { "Student email is required." }

        val verifiedByValue = if (student.isVerified) {
            student.verifiedBy.ifBlank { actor.email }
        } else {
            ""
        }
        val payload = toPayload(student.copy(email = cleanEmail, verifiedBy = verifiedByValue))
        db.collection("students").document(cleanEmail).set(payload).await()
        adminRepository.logAction(
            actor = actor,
            action = if (student.isVerified) "SAVE_VERIFIED_STUDENT" else "SAVE_STUDENT",
            targetCollection = "students",
            targetId = cleanEmail,
            details = "${student.displayLabel} (${student.rollNumber.ifBlank { "No Roll" }}, ${student.hostel})"
        )
    }

    suspend fun importStudentsBulk(
        students: List<StudentProfile>,
        sourceLabel: String,
        actor: AdminProfile
    ): Result<Int> = runCatching {
        require(actor.canManageStudents) { "Only IT Cell / Super Admin can bulk import students." }
        if (students.isEmpty()) return@runCatching 0

        val now = Timestamp.now()
        val deduped = students.associateBy { it.email.trim().lowercase() }.values.toList()
        deduped.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { item ->
                val cleanEmail = item.email.trim().lowercase()
                val ref = db.collection("students").document(cleanEmail)
                val normalized = item.copy(
                    email = cleanEmail,
                    verifiedBy = if (item.isVerified) actor.email else "",
                    updatedAt = now
                )
                batch.set(ref, toPayload(normalized))
            }
            batch.commit().await()
        }

        adminRepository.logAction(
            actor = actor,
            action = "BULK_IMPORT_STUDENTS",
            targetCollection = "students",
            targetId = "${deduped.size}_records",
            details = "Imported ${deduped.size} student profiles via $sourceLabel"
        )
        deduped.size
    }

    suspend fun deleteStudentByAdmin(
        studentEmail: String,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        require(actor.canManageStudents) { "Only IT Cell / Super Admin can remove student records." }
        val clean = studentEmail.trim().lowercase()
        db.collection("students").document(clean).delete().await()
        adminRepository.logAction(
            actor = actor,
            action = "DELETE_STUDENT",
            targetCollection = "students",
            targetId = clean,
            details = "Removed student profile $clean"
        )
    }

    suspend fun updateOwnProfileByStudent(
        email: String,
        updated: StudentProfile,
        currentlyVerified: Boolean
    ): Result<Unit> = runCatching {
        val cleanEmail = email.trim().lowercase()
        require(cleanEmail.isNotBlank()) { "User email unavailable." }

        if (currentlyVerified) {
            // Official institute fields remain locked after IT Cell verification
            val personalUpdates = hashMapOf<String, Any>(
                "studentPhone" to updated.studentPhone.trim(),
                "parentName" to updated.parentName.trim(),
                "parentRelation" to updated.parentRelation.ifBlank { "Father" },
                "parentPhone" to updated.parentPhone.trim(),
                "emergencyContact" to updated.emergencyContact.trim(),
                "bloodGroup" to updated.bloodGroup.trim(),
                "homeAddress" to updated.homeAddress.trim(),
                "messPlan" to updated.messPlan.ifBlank { "Regular" },
                "updatedAt" to Timestamp.now()
            )
            db.collection("students").document(cleanEmail).update(personalUpdates).await()
        } else {
            val safeProfile = updated.copy(
                email = cleanEmail,
                isVerified = false,
                verifiedBy = "",
                isActive = true,
                updatedAt = Timestamp.now()
            )
            db.collection("students").document(cleanEmail).set(toPayload(safeProfile)).await()
        }
    }

    private fun toPayload(student: StudentProfile): HashMap<String, Any> = hashMapOf(
        "email" to student.email.trim().lowercase(),
        "rollNumber" to student.rollNumber.trim(),
        "fullName" to student.fullName.trim(),
        "programme" to student.programme.ifBlank { "B.Tech" },
        "department" to student.department.ifBlank { "CSE" },
        "batchYear" to student.batchYear.trim(),
        "semester" to student.semester.trim(),
        "gender" to student.gender.trim(),
        "hostel" to student.hostel.ifBlank { "Annex-1" },
        "roomNumber" to student.roomNumber.trim(),
        "messPlan" to student.messPlan.ifBlank { "Regular" },
        "studentPhone" to student.studentPhone.trim(),
        "parentName" to student.parentName.trim(),
        "parentRelation" to student.parentRelation.ifBlank { "Father" },
        "parentPhone" to student.parentPhone.trim(),
        "emergencyContact" to student.emergencyContact.trim(),
        "bloodGroup" to student.bloodGroup.trim(),
        "homeAddress" to student.homeAddress.trim(),
        "isVerified" to student.isVerified,
        "verifiedBy" to student.verifiedBy.trim().lowercase(),
        "isActive" to student.isActive,
        "updatedAt" to Timestamp.now()
    )
}
