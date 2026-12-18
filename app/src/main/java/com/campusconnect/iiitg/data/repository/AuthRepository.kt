package com.campusconnect.iiitg.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun currentVerifiedUser(): FirebaseUser? {
        val user = auth.currentUser
        return if (user?.isEmailVerified == true) user else null
    }

    suspend fun reloadVerifiedUser(): FirebaseUser? {
        val user = auth.currentUser ?: return null
        return runCatching {
            user.reload().await()
            if (user.isEmailVerified) user else null
        }.getOrElse { currentVerifiedUser() }
    }

    suspend fun checkIsAdmin(email: String?): Boolean {
        val clean = email?.trim()?.lowercase().orEmpty()
        if (clean.isEmpty()) return false
        return runCatching {
            db.collection("admins").document(clean).get().await().exists()
        }.getOrDefault(false)
    }

    suspend fun login(email: String, password: String): Result<FirebaseUser> {
        val cleanEmail = email.trim().lowercase()
        return runCatching {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user != null && user.isEmailVerified) {
                user
            } else {
                auth.signOut()
                throw IllegalStateException("Verify your email first!")
            }
        }
    }

    suspend fun register(email: String, password: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        return runCatching {
            if (!cleanEmail.endsWith("@iiitg.ac.in")) {
                val doc = try {
                    db.collection("admins").document(cleanEmail).get().await()
                } catch (_: Exception) {
                    throw IllegalStateException("Whitelist check failed.")
                }
                if (!doc.exists()) {
                    throw IllegalStateException("Registration denied: Unauthorized domain.")
                }
            }

            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            try {
                result.user?.sendEmailVerification()?.await()
            } finally {
                auth.signOut()
            }
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        return runCatching {
            auth.sendPasswordResetEmail(cleanEmail).await()
        }
    }

    fun signOut() {
        auth.signOut()
    }
}
