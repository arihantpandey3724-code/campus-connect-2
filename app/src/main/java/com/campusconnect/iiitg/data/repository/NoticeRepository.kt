package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.model.Notice
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

class NoticeRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeNotices(): Flow<Result<List<Notice>>> = callbackFlow {
        val listener = db.collection("notices")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject<Notice>()?.copy(id = doc.id)
                } ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    suspend fun addNotice(title: String, content: String): Result<Unit> = runCatching {
        val notice = Notice(
            title = title,
            content = content,
            date = LocalDate.now().toString()
        )
        db.collection("notices").add(notice).await()
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> = runCatching {
        db.collection("notices").document(noticeId).delete().await()
    }
}
