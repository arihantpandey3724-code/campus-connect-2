package com.campusconnect.iiitg.data.repository

import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.PortalControls
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class PortalConfigRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val adminRepository: AdminRepository = AdminRepository(db)
) {
    fun observePortalControls(): Flow<PortalControls> = callbackFlow {
        val listener = db.collection("app_config").document("portal_controls")
            .addSnapshotListener { doc, _ ->
                if (doc == null || !doc.exists()) {
                    trySend(PortalControls())
                    return@addSnapshotListener
                }
                val defaults = PortalControls()
                trySend(
                    PortalControls(
                        leavesFormEnabled = doc.getBoolean("leavesFormEnabled") ?: true,
                        leavesClosedMessage = doc.getString("leavesClosedMessage")
                            ?.takeIf { it.isNotBlank() } ?: defaults.leavesClosedMessage,
                        rebatesFormEnabled = doc.getBoolean("rebatesFormEnabled") ?: true,
                        rebatesClosedMessage = doc.getString("rebatesClosedMessage")
                            ?.takeIf { it.isNotBlank() } ?: defaults.rebatesClosedMessage,
                        grievancesFormEnabled = doc.getBoolean("grievancesFormEnabled") ?: true,
                        grievancesClosedMessage = doc.getString("grievancesClosedMessage")
                            ?.takeIf { it.isNotBlank() } ?: defaults.grievancesClosedMessage,
                        updatedBy = doc.getString("updatedBy").orEmpty(),
                        updatedAt = doc.getTimestamp("updatedAt") ?: Timestamp.now()
                    )
                )
            }
        awaitClose { listener.remove() }
    }

    suspend fun updatePortalControls(
        controls: PortalControls,
        actor: AdminProfile
    ): Result<Unit> = runCatching {
        require(actor.canManagePortalControls) {
            "Only IT Cell / Super Admin can change online form portal controls."
        }
        val payload = hashMapOf<String, Any>(
            "leavesFormEnabled" to controls.leavesFormEnabled,
            "leavesClosedMessage" to controls.leavesClosedMessage.trim(),
            "rebatesFormEnabled" to controls.rebatesFormEnabled,
            "rebatesClosedMessage" to controls.rebatesClosedMessage.trim(),
            "grievancesFormEnabled" to controls.grievancesFormEnabled,
            "grievancesClosedMessage" to controls.grievancesClosedMessage.trim(),
            "updatedBy" to actor.email.trim().lowercase(),
            "updatedAt" to Timestamp.now()
        )
        db.collection("app_config").document("portal_controls").set(payload).await()
        adminRepository.logAction(
            actor = actor,
            action = "UPDATE_PORTAL_CONTROLS",
            targetCollection = "app_config",
            targetId = "portal_controls",
            details = "Leaves=${controls.leavesFormEnabled}, Rebates=${controls.rebatesFormEnabled}, Grievances=${controls.grievancesFormEnabled}"
        )
    }
}
