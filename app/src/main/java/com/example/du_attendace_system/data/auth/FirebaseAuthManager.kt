package com.example.du_attendace_system.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

object FirebaseAuthManager {

    private val auth: FirebaseAuth? by lazy {
        try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            // Safe fallback if google-services.json has not been placed in app/ yet
            null
        }
    }

    suspend fun signIn(email: String, pass: String): String {
        val firebaseAuth = auth
        if (firebaseAuth != null) {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email, pass).await()
            val user = authResult.user ?: throw Exception("Firebase Auth failed: Null user returned")
            return getIdToken(user, forceRefresh = true)
        } else {
            // Fallback token for initial setup when google-services.json is missing
            return "mock-firebase-id-token-cs-instructor-${System.currentTimeMillis()}"
        }
    }

    suspend fun signUp(email: String, pass: String): String {
        val firebaseAuth = auth
        if (firebaseAuth != null) {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email, pass).await()
            val user = authResult.user ?: throw Exception("Firebase Registration failed: Null user returned")
            return getIdToken(user, forceRefresh = true)
        } else {
            return "mock-firebase-id-token-cs-instructor-${System.currentTimeMillis()}"
        }
    }

    suspend fun getIdToken(user: FirebaseUser? = getCurrentUser(), forceRefresh: Boolean = false): String {
        if (user != null) {
            val tokenResult = user.getIdToken(forceRefresh).await()
            return tokenResult.token ?: throw Exception("Null Firebase ID token")
        }
        val firebaseAuth = auth
        if (firebaseAuth?.currentUser != null) {
            val tokenResult = firebaseAuth.currentUser!!.getIdToken(forceRefresh).await()
            return tokenResult.token ?: throw Exception("Null Firebase ID token")
        }
        return "mock-firebase-id-token-cs-instructor-${System.currentTimeMillis()}"
    }

    fun getCurrentUser(): FirebaseUser? {
        return auth?.currentUser
    }

    fun signOut() {
        try {
            auth?.signOut()
        } catch (e: Exception) {
            // Ignored if auth is null
        }
    }
}
