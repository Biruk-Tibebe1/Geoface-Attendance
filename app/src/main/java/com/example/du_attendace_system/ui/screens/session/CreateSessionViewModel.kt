package com.example.du_attendace_system.ui.screens.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.datasource.CourseCatalogDataSource
import com.example.du_attendace_system.data.location.GeofenceCalculator
import com.example.du_attendace_system.data.model.Course
import com.example.du_attendace_system.data.model.NetworkResult
import com.example.du_attendace_system.data.repository.AttendanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateSessionUiState(
    val selectedCourse: Course? = null,
    val durationMinutes: Int = 30,
    val selectedGeofenceZone: String = "CS_BUILDING_ZONE_ALPHA",
    val geofenceRadiusMeters: Int = 50,
    val instructorLatitude: Double = GeofenceCalculator.DEFAULT_CS_LATITUDE,
    val instructorLongitude: Double = GeofenceCalculator.DEFAULT_CS_LONGITUDE,
    val isGpsAcquired: Boolean = false,
    val isQrBackupEnabled: Boolean = true,
    val isLoading: Boolean = false,
    val isSessionCreated: Boolean = false,
    val createdSessionId: String? = null
)

class CreateSessionViewModel(
    private val attendanceRepository: AttendanceRepository = AttendanceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateSessionUiState())
    val uiState: StateFlow<CreateSessionUiState> = _uiState.asStateFlow()

    fun initCourse(courseId: String) {
        val course = CourseCatalogDataSource.findCourseByCodeOrId(courseId) ?: CourseCatalogDataSource.officialCourseCatalog.first()
        _uiState.update { it.copy(selectedCourse = course) }
    }

    fun updateInstructorGps(lat: Double, lng: Double) {
        _uiState.update {
            it.copy(
                instructorLatitude = lat,
                instructorLongitude = lng,
                isGpsAcquired = true
            )
        }
    }

    fun setDuration(minutes: Int) {
        _uiState.update { it.copy(durationMinutes = minutes) }
    }

    fun setGeofenceRadius(radiusMeters: Int) {
        _uiState.update { it.copy(geofenceRadiusMeters = radiusMeters) }
    }

    fun setGeofenceZone(zone: String) {
        _uiState.update { it.copy(selectedGeofenceZone = zone) }
    }

    fun toggleQrBackup(enabled: Boolean) {
        _uiState.update { it.copy(isQrBackupEnabled = enabled) }
    }

    fun resetCreatedState() {
        _uiState.update {
            it.copy(
                isSessionCreated = false,
                createdSessionId = null,
                isLoading = false
            )
        }
    }

    fun createSession() {
        if (_uiState.value.isLoading || _uiState.value.isSessionCreated) return // Single-click guard

        val course = _uiState.value.selectedCourse ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val zoneLabel = "${_uiState.value.selectedGeofenceZone} (${_uiState.value.geofenceRadiusMeters}m Radius)"
            when (val result = attendanceRepository.createSession(
                courseId = course.id,
                durationMinutes = _uiState.value.durationMinutes,
                geofenceId = zoneLabel
            )) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSessionCreated = true,
                            createdSessionId = result.data.id
                        )
                    }
                }
                else -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }
}
