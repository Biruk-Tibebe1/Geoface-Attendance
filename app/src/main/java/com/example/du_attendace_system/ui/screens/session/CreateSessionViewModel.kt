package com.example.du_attendace_system.ui.screens.session

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.datasource.CourseCatalogDataSource
import com.example.du_attendace_system.data.location.GeofenceCalculator
import com.example.du_attendace_system.data.location.LabsData
import com.example.du_attendace_system.data.model.Course
import com.example.du_attendace_system.data.model.LabZone
import com.example.du_attendace_system.data.model.NetworkResult
import com.example.du_attendace_system.data.repository.AttendanceRepository
import com.example.du_attendace_system.data.repository.LabRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class CreateSessionUiState(
    val selectedCourse: Course? = null,
    val durationMinutes: Int = 30,
    val availableLabs: List<LabZone> = LabsData.fallbackLabs,
    val selectedLab: LabZone = LabsData.fallbackLabs.first(),
    val instructorLatitude: Double = GeofenceCalculator.DEFAULT_CS_LATITUDE,
    val instructorLongitude: Double = GeofenceCalculator.DEFAULT_CS_LONGITUDE,
    val isGpsAcquired: Boolean = false,
    val isQrBackupEnabled: Boolean = true,
    val isLoading: Boolean = false,
    val isSessionCreated: Boolean = false,
    val createdSessionId: String? = null
)

class CreateSessionViewModel(
    private val attendanceRepository: AttendanceRepository = AttendanceRepository(),
    private val labRepository: LabRepository = LabRepository()
) : ViewModel() {

    private companion object {
        const val TAG = "CreateSessionViewModel"
    }

    private val _uiState = MutableStateFlow(CreateSessionUiState())
    val uiState: StateFlow<CreateSessionUiState> = _uiState.asStateFlow()

    init {
        loadLabs()
    }

    private fun loadLabs() {
        viewModelScope.launch {
            val labs = labRepository.getLabs()
            _uiState.update { state ->
                val activeSelected = labs.find { it.id == state.selectedLab.id } ?: labs.firstOrNull() ?: state.selectedLab
                state.copy(
                    availableLabs = labs,
                    selectedLab = activeSelected
                )
            }
        }
    }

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
        _uiState.update { state ->
            state.copy(
                selectedLab = state.selectedLab.copy(radiusMeters = radiusMeters)
            )
        }
    }

    fun selectLab(lab: LabZone) {
        _uiState.update { it.copy(selectedLab = lab) }
    }

    fun selectLabById(labId: String) {
        val found = _uiState.value.availableLabs.find { it.id.equals(labId, ignoreCase = true) || it.name.equals(labId, ignoreCase = true) }
        if (found != null) {
            _uiState.update { it.copy(selectedLab = found) }
        }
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
        val lab = _uiState.value.selectedLab

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val zoneLabel = "${lab.name} (${lab.radiusMeters}m Radius)"

            when (val result = attendanceRepository.createSession(
                courseId = course.id,
                durationMinutes = _uiState.value.durationMinutes,
                geofenceId = zoneLabel
            )) {
                is NetworkResult.Success -> {
                    val sessionId = result.data.id

                    // Requirement 2: Save labId, labName, latitude, longitude, radiusMeters in session document
                    try {
                        val firestore = FirebaseFirestore.getInstance()
                        val sessionData = hashMapOf<String, Any>(
                            "id" to sessionId,
                            "courseId" to course.id,
                            "courseCode" to course.code,
                            "courseName" to course.name,
                            "durationMinutes" to _uiState.value.durationMinutes,
                            "labId" to lab.id,
                            "labName" to lab.name,
                            "latitude" to lab.latitude,
                            "longitude" to lab.longitude,
                            "radiusMeters" to lab.radiusMeters,
                            "createdAt" to System.currentTimeMillis()
                        )
                        firestore.collection("sessions").document(sessionId).set(sessionData).await()
                        Log.d(TAG, "Saved session $sessionId with lab '${lab.name}' (${lab.latitude}, ${lab.longitude}, radius ${lab.radiusMeters}m) to Cloud Firestore.")
                    } catch (e: Exception) {
                        Log.d(TAG, "Failed writing session to Firestore: ${e.localizedMessage}")
                    }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSessionCreated = true,
                            createdSessionId = sessionId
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
