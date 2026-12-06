package com.example.project_scansaji

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/** Profil pengguna dari dokumen users/{uid}. */
data class Profile(val role: String, val approved: Boolean, val name: String, val email: String) {
    val isAdmin: Boolean get() = role == RoleRouter.ROLE_ADMIN
    /** Admin selalu boleh masuk; staf hanya jika sudah disetujui admin. */
    val canAccess: Boolean get() = isAdmin || (role == RoleRouter.ROLE_STAFF && approved)
    val isPending: Boolean get() = role == RoleRouter.ROLE_STAFF && !approved
}

object RoleRouter {
    const val ROLE_ADMIN = "admin"
    const val ROLE_STAFF = "staff"
    const val ROLE_REJECTED = "rejected"

    /** onSuccess(null) berarti dokumen profil tidak ada. Kegagalan jaringan/izin masuk ke onError. */
    fun fetchProfile(onSuccess: (Profile?) -> Unit, onError: (Exception) -> Unit) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            onSuccess(null)
            return
        }
        FirebaseFirestore.getInstance().collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    onSuccess(null)
                } else {
                    onSuccess(
                        Profile(
                            role = doc.getString("role") ?: "",
                            approved = doc.getBoolean("approved") ?: false,
                            name = doc.getString("name") ?: "",
                            email = doc.getString("email") ?: user.email.orEmpty()
                        )
                    )
                }
            }
            .addOnFailureListener { onError(it) }
    }
}
