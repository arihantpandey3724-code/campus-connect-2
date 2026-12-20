package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val adminRepository: AdminRepository = AdminRepository(db)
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

    suspend fun getAdminProfile(email: String?): AdminProfile? {
        return runCatching {
            adminRepository.getAdminProfile(email)
        }.getOrNull()
    }

    suspend fun login(email: String, password: String): Result<FirebaseUser> {
        val cleanEmail = email.trim().lowercase()
        return runCatching {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user == null || !user.isEmailVerified) {
                auth.signOut()
                throw IllegalStateException("Verify your email first!")
            }
            val adminProfile = runCatching { adminRepository.getAdminProfile(cleanEmail) }.getOrNull()
            if (adminProfile != null && adminProfile.isActive) {
                auth.signOut()
                throw IllegalStateException("Official account detected. Please sign in via Official / Admin Portal Login.")
            }
            user
        }
    }

    suspend fun loginAsAdmin(
        email: String,
        password: String,
        expectedRole: AdminRole?
    ): Result<AdminProfile> {
        val cleanEmail = email.trim().lowercase()
        return runCatching {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user == null || !user.isEmailVerified) {
                auth.signOut()
                throw IllegalStateException("Verify your email first!")
            }

            val profile = adminRepository.getAdminProfile(cleanEmail)
            if (profile == null) {
                auth.signOut()
                throw IllegalStateException("Access Denied: No administrative privileges assigned to this account.")
            }
            if (!profile.isActive) {
                auth.signOut()
                throw IllegalStateException("Access Denied: This administrative account is deactivated.")
            }
            if (expectedRole != null && !profile.isLegacyDoc && profile.role != expectedRole) {
                auth.signOut()
                throw IllegalStateException(
                    "Role mismatch: This account is assigned as ${profile.role.displayName}, not ${expectedRole.displayName}."
                )
            }
            profile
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
