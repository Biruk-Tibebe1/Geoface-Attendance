package com.example.du_attendace_system.data.repository

import android.util.Log
import com.example.du_attendace_system.data.model.ExcuseRequest
import com.example.du_attendace_system.data.model.NetworkResult
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class ExcuseRepository {

    private companion object {
        const val TAG = "ExcuseRepository"
    }

    suspend fun getExcuseRequests(): NetworkResult<List<ExcuseRequest>> =
        withContext(Dispatchers.IO) {
            try {
                val snapshot = FirebaseFirestore.getInstance()
                    .collection("excuse_requests")
                    .get()
                    .await()
                val requests = snapshot.documents.mapNotNull { doc ->
                    val studentId = doc.getString("studentId") ?: return@mapNotNull null
                    ExcuseRequest(
                        id = doc.id,
                        studentId = studentId,
                        studentName = doc.getString("studentName") ?: "Student",
                        courseId = doc.getString("courseId") ?: "",
                        courseCode = doc.getString("courseCode") ?: "",
                        reason = doc.getString("reason") ?: "",
                        description = doc.getString("description") ?: "",
                        requestedDate = doc.getString("requestedDate") ?: "",
                        status = doc.getString("status") ?: "PENDING",
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                }
                NetworkResult.Success(requests)
            } catch (error: Exception) {
                Log.d(TAG, "Error reading excuse requests: ${error.localizedMessage}")
                NetworkResult.Error(
                    "Could not load excuse requests: ${error.localizedMessage ?: "unknown error"}"
                )
            }
        }

    suspend fun updateRequestStatus(
        requestId: String,
        newStatus: String
    ): NetworkResult<Boolean> = withContext(Dispatchers.IO) {
        try {
            FirebaseFirestore.getInstance()
                .collection("excuse_requests")
                .document(requestId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()
            NetworkResult.Success(true)
        } catch (error: Exception) {
            Log.d(TAG, "Error updating request '$requestId': ${error.localizedMessage}")
            NetworkResult.Error(
                "Could not update request: ${error.localizedMessage ?: "unknown error"}"
            )
        }
    }
}
