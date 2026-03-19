package com.arcentales.arteamazapp.data.repository

import com.arcentales.arteamazapp.data.model.toUser
import com.arcentales.arteamazapp.domain.model.User
import com.arcentales.arteamazapp.domain.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    val currentUser: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val fbUser = firebaseAuth.currentUser
            if (fbUser == null) {
                trySend(null)
            } else {
                // fetch role from Firestore
                firestore.collection("users").document(fbUser.uid)
                    .get()
                    .addOnSuccessListener { doc ->
                        trySend(if (doc.exists()) doc.toUser() else User(
                            uid = fbUser.uid,
                            email = fbUser.email ?: "",
                            displayName = fbUser.displayName ?: ""
                        ))
                    }
                    .addOnFailureListener { trySend(null) }
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    val isLoggedIn: Boolean get() = auth.currentUser != null
    val uid: String? get() = auth.currentUser?.uid

    suspend fun signIn(email: String, password: String): Result<User> = runCatching {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: error("No UID")
        val doc = firestore.collection("users").document(uid).get().await()
        if (doc.exists()) doc.toUser()
        else User(uid = uid, email = email)
    }

    suspend fun signUp(email: String, password: String, displayName: String): Result<User> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: error("No UID")
        val user = User(uid = uid, email = email, displayName = displayName, role = UserRole.USER)
        firestore.collection("users").document(uid).set(
            mapOf(
                "email" to email,
                "displayName" to displayName,
                "role" to UserRole.USER.name
            )
        ).await()
        user
    }

    fun signOut() = auth.signOut()

    suspend fun getUserRole(uid: String): UserRole {
        val doc = firestore.collection("users").document(uid).get().await()
        return runCatching { UserRole.valueOf(doc.getString("role") ?: "") }
            .getOrDefault(UserRole.USER)
    }
}
