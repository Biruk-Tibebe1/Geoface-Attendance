package com.example.du_attendace_system.data.repository

import android.util.Log
import com.example.du_attendace_system.data.model.Room
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class RoomRepository {

    private companion object {
        const val TAG = "RoomRepository"
    }

    suspend fun getRooms(): List<Room> = withContext(Dispatchers.IO) {
        try {
            val snapshot = FirebaseFirestore.getInstance().collection("rooms").get().await()
            snapshot.documents.map { doc ->
                Room(
                    id = doc.id,
                    name = doc.getString("name") ?: doc.id,
                    latitude = doc.getDouble("latitude"),
                    longitude = doc.getDouble("longitude"),
                    lengthMeters = doc.getDouble("lengthMeters"),
                    widthMeters = doc.getDouble("widthMeters"),
                    bearingDegrees = doc.getDouble("bearingDegrees"),
                    radiusMeters = (doc.getLong("radiusMeters") ?: 50L).toInt()
                )
            }
        } catch (e: Exception) {
            Log.d(TAG, "Error reading rooms: ${e.localizedMessage}")
            emptyList()
        }
    }

    suspend fun saveRoom(room: Room, courseId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val data = hashMapOf<String, Any>(
                "name" to room.name,
                "radiusMeters" to room.radiusMeters,
                "courseId" to courseId,
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )
            room.latitude?.let { data["latitude"] = it }
            room.longitude?.let { data["longitude"] = it }
            room.lengthMeters?.let { data["lengthMeters"] = it }
            room.widthMeters?.let { data["widthMeters"] = it }
            room.bearingDegrees?.let { data["bearingDegrees"] = it }
            FirebaseFirestore.getInstance()
                .collection("rooms")
                .document(courseId)
                .set(data, com.google.firebase.firestore.SetOptions.merge())
                .await()
            true
        } catch (error: Exception) {
            Log.d(TAG, "Error saving room geofence: ${error.localizedMessage}")
            false
        }
    }
}
