package com.example.du_attendace_system.ui.screens.geofence

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.location.GeofenceCalculator
import com.example.du_attendace_system.data.model.Room
import com.example.du_attendace_system.data.repository.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GeofenceZoneConfig(
    val zoneName: String,
    val buildingName: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
    val isActive: Boolean = true
)

data class GeofenceMapUiState(
    val zoneConfig: GeofenceZoneConfig = GeofenceZoneConfig(
        zoneName = "CS_BUILDING_ZONE_ALPHA",
        buildingName = "Computer Science Main Building & Labs",
        latitude = GeofenceCalculator.DEFAULT_CS_LATITUDE,
        longitude = GeofenceCalculator.DEFAULT_CS_LONGITUDE,
        radiusMeters = 50
    ),
    val instructorDeviceDistanceMeters: Float = 12.5f,
    val isDeviceInsideGeofence: Boolean = true,
    val isLoading: Boolean = false
)

class GeofenceMapViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GeofenceMapUiState())
    val uiState: StateFlow<GeofenceMapUiState> = _uiState.asStateFlow()
    private val roomRepository = RoomRepository()
    private var courseId: String = ""

    fun initCourse(courseId: String) {
        if (courseId.isBlank() || courseId == this.courseId) return
        this.courseId = courseId
        viewModelScope.launch {
            val rooms = roomRepository.getRooms()
            val saved = rooms.firstOrNull { it.id == courseId }
            if (saved != null && saved.latitude != null && saved.longitude != null) {
                _uiState.update {
                    it.copy(
                        zoneConfig = it.zoneConfig.copy(
                            latitude = saved.latitude,
                            longitude = saved.longitude,
                            radiusMeters = saved.radiusMeters,
                            buildingName = saved.name.ifBlank { it.zoneConfig.buildingName }
                        )
                    )
                }
            }
        }
    }

    fun updateRadius(newRadius: Int) {
        _uiState.update { state ->
            val isInside = state.instructorDeviceDistanceMeters <= newRadius
            state.copy(
                zoneConfig = state.zoneConfig.copy(radiusMeters = newRadius),
                isDeviceInsideGeofence = isInside
            )
        }
    }

    fun calculateInstructorDistance(currentLat: Double, currentLng: Double) {
        val zone = _uiState.value.zoneConfig
        val distance = GeofenceCalculator.calculateDistanceMeters(currentLat, currentLng, zone.latitude, zone.longitude)
        val isInside = distance <= zone.radiusMeters
        _uiState.update {
            it.copy(
                instructorDeviceDistanceMeters = distance,
                isDeviceInsideGeofence = isInside
            )
        }
    }

    fun saveConfiguration(onResult: (Boolean) -> Unit) {
        val zone = _uiState.value.zoneConfig
        viewModelScope.launch {
            val saved = roomRepository.saveRoom(
                Room(
                    id = courseId,
                    name = zone.buildingName,
                    latitude = zone.latitude,
                    longitude = zone.longitude,
                    radiusMeters = zone.radiusMeters
                ),
                courseId
            )
            onResult(saved)
        }
    }
}
