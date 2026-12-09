package com.example.du_attendace_system.data.location

import android.location.Location

object GeofenceCalculator {

    // Default Site Location (Dilla University Main Computer Science Building)
    const val DEFAULT_CS_LATITUDE = 6.4081
    const val DEFAULT_CS_LONGITUDE = 38.3122
    const val DEFAULT_RADIUS_METERS = 100 // Configurable default site radius: 100m

    fun calculateDistanceMeters(
        startLat: Double,
        startLng: Double,
        endLat: Double = DEFAULT_CS_LATITUDE,
        endLng: Double = DEFAULT_CS_LONGITUDE
    ): Float {
        val results = FloatArray(1)
        Location.distanceBetween(startLat, startLng, endLat, endLng, results)
        return results[0]
    }

    fun isWithinRadius(
        startLat: Double,
        startLng: Double,
        targetLat: Double = DEFAULT_CS_LATITUDE,
        targetLng: Double = DEFAULT_CS_LONGITUDE,
        radiusMeters: Int = DEFAULT_RADIUS_METERS
    ): Boolean {
        val distance = calculateDistanceMeters(startLat, startLng, targetLat, targetLng)
        return distance <= radiusMeters
    }
}
