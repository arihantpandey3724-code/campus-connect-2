package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.BuildConfig
import com.google.ai.client.generativeai.GenerativeModel
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AcademicsRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = BuildConfig.GEMINI_API_KEY
        )
    }

    suspend fun generateStudyPlan(topicsOrExam: String): Result<String> = runCatching {
        val result = generativeModel.generateContent("Create a study plan for: $topicsOrExam")
        result.text ?: "No response received."
    }

    fun observeCourses(userEmail: String): Flow<Result<List<Map<String, Any>>>> = callbackFlow {
        val listener = db.collection("user_courses")
            .whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    doc.data?.plus("docId" to doc.id) ?: emptyMap()
                } ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    suspend fun addCourse(courseCode: String, courseName: String, userEmail: String): Result<Unit> = runCatching {
        val courseData = hashMapOf<String, Any>(
            "courseName" to courseName,
            "courseCode" to courseCode,
            "userEmail" to userEmail,
            "timestamp" to Timestamp.now()
        )
        db.collection("user_courses").add(courseData).await()
    }

    suspend fun deleteCourse(docId: String): Result<Unit> = runCatching {
        db.collection("user_courses").document(docId).delete().await()
    }

    fun observeAttendance(userEmail: String): Flow<Result<Map<String, Map<String, Any>>>> = callbackFlow {
        val listener = db.collection("attendance")
            .whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val map = mutableMapOf<String, Map<String, Any>>()
                snap?.documents?.forEach { doc ->
                    val data = doc.data ?: emptyMap()
                    val courseId = data["courseId"].toString()
                    map[courseId] = data.plus("attDocId" to doc.id)
                }
                trySend(Result.success(map))
            }
        awaitClose { listener.remove() }
    }

    suspend fun updateAttendance(
        userEmail: String,
        courseId: String,
        docId: String?,
        attended: Int,
        total: Int
    ): Result<Unit> = runCatching {
        val data = hashMapOf<String, Any>(
            "userEmail" to userEmail,
            "courseId" to courseId,
            "attended" to attended,
            "total" to total,
            "lastUpdated" to Timestamp.now()
        )
        if (docId != null) {
            db.collection("attendance").document(docId).set(data).await()
        } else {
            db.collection("attendance").add(data).await()
        }
    }
}
