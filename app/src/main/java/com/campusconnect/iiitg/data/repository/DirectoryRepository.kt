package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.model.Contact
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class DirectoryRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeContacts(collectionName: String): Flow<Result<List<Contact>>> = callbackFlow {
        val listener = db.collection(collectionName).orderBy("name")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject<Contact>()?.copy(id = doc.id)
                } ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    suspend fun addContact(collectionName: String, contact: Contact): Result<Unit> = runCatching {
        db.collection(collectionName).add(contact).await()
    }

    suspend fun deleteContact(collectionName: String, contactId: String): Result<Unit> = runCatching {
        db.collection(collectionName).document(contactId).delete().await()
    }
}
