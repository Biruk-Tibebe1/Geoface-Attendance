package com.example.du_attendace_system.data.repository

import com.example.du_attendace_system.data.auth.FirebaseAuthManager
import com.example.du_attendace_system.data.auth.FirestoreManager
import com.example.du_attendace_system.data.auth.UserSessionManager
import com.example.du_attendace_system.data.model.HealthResponse
import com.example.du_attendace_system.data.model.InstructorUser
import com.example.du_attendace_system.data.model.LoginResponse
import com.example.du_attendace_system.data.model.NetworkResult
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

class AuthRepository {

    suspend fun login(email: String, password: String): NetworkResult<LoginResponse> {
        return try {
            val token = FirebaseAuthManager.signIn(email, password)
            val user = FirebaseAuthManager.getCurrentUser()
                ?: return NetworkResult.Error("Firebase authentication returned no user.")
            if (!user.isEmailVerified) {
                return NetworkResult.Error("Please verify your email address before signing in.")
            }
            val profile = FirestoreManager.fetchInstructorProfile(user.uid)
            if (profile == null) {
                return NetworkResult.Error("Your instructor profile is not complete.")
            }
            if (!profile.role.equals("teacher", ignoreCase = true) &&
                !profile.role.equals("instructor", ignoreCase = true)
            ) {
                return NetworkResult.Error("This account is not authorized as an instructor.")
            }
            UserSessionManager.saveSession(profile)
            NetworkResult.Success(LoginResponse(token = token, instructor = profile))
        } catch (error: Exception) {
            NetworkResult.Error(error.localizedMessage ?: "Login failed.")
        }
    }

    suspend fun register(
        name: String,
        email: String,
        employeeId: String,
        password: String,
        selectedCourseCodes: List<String>,
        department: String = "Computer Science"
    ): NetworkResult<LoginResponse> {
        return try {
            val token = FirebaseAuthManager.signUp(email, password)
            val user = FirebaseAuthManager.getCurrentUser()
                ?: return NetworkResult.Error("Firebase registration returned no user.")
            val profile = InstructorUser(
                id = user.uid,
                name = name,
                email = email,
                department = department,
                role = "teacher",
                employeeId = employeeId,
                assignedCourseCodes = selectedCourseCodes
            )
            FirestoreManager.saveInstructorProfile(profile)
            val instructorProfile = FirestoreManager.fetchInstructorProfile(user.uid)
                ?: profile
            UserSessionManager.saveSession(instructorProfile)
            NetworkResult.Success(LoginResponse(token = token, instructor = instructorProfile))
        } catch (error: Exception) {
            NetworkResult.Error(error.localizedMessage ?: "Registration failed.")
        }
    }

    suspend fun resendVerificationEmail(): NetworkResult<Unit> {
        return try {
            FirebaseAuthManager.sendEmailVerification()
            NetworkResult.Success(Unit)
        } catch (error: Exception) {
            NetworkResult.Error(error.localizedMessage ?: "Could not resend verification email.")
        }
    }

    suspend fun fetchInstructorProfile(): NetworkResult<InstructorUser> {
        val uid = FirebaseAuthManager.getCurrentUser()?.uid
            ?: return NetworkResult.Error("No signed-in instructor.")
        val profile = FirestoreManager.fetchInstructorProfile(uid)
            ?: return NetworkResult.Error("Instructor profile was not found.")
        UserSessionManager.saveSession(profile)
        return NetworkResult.Success(profile)
    }

    suspend fun checkHealth(): NetworkResult<HealthResponse> {
        return try {
            val currentUser = FirebaseAuth.getInstance().currentUser
            NetworkResult.Success(
                HealthResponse(
                    status = if (currentUser != null) "online" else "ready",
                    message = "Firebase authentication and Firestore are available",
                    timestamp = System.currentTimeMillis().toString()
                )
            )
        } catch (error: Exception) {
            NetworkResult.Error(error.localizedMessage ?: "Firebase backend unavailable.")
        }
    }

    fun logout() {
        FirebaseAuthManager.signOut()
        UserSessionManager.clearSession()
    }
}
