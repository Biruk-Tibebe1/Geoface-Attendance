package com.example.du_attendace_system.ui.screens.session

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.model.AttendanceSession
import com.example.du_attendace_system.data.model.NetworkResult
import com.example.du_attendace_system.data.model.SessionStatus
import com.example.du_attendace_system.data.model.StudentCheckIn
import com.example.du_attendace_system.data.qr.QrCodeGenerator
import com.example.du_attendace_system.data.repository.AttendanceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class SessionUiState(
    val session: AttendanceSession? = null,
    val liveCheckIns: List<StudentCheckIn> = emptyList(),
    val selectedDurationMinutes: Int = 30,
    val selectedGeofenceId: String = "CS_BUILDING_ZONE_A",
    val isQrDialogVisible: Boolean = false,
    val qrBitmap: Bitmap? = null,
    val selectedStudentForOverride: StudentCheckIn? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val formattedRemainingTime: String = "30:00"
)

class SessionViewModel(
    private val attendanceRepository: AttendanceRepository = AttendanceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var liveCheckInsJob: Job? = null

    fun loadOrCreateSession(courseId: String) {
        val existingSession = _uiState.value.session
        // Do not recreate a new session if one is already in progress or completed for this course
        if (existingSession != null && (existingSession.courseId == courseId || existingSession.courseCode == courseId)) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = attendanceRepository.createSession(courseId = courseId, durationMinutes = _uiState.value.selectedDurationMinutes)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            session = result.data,
                            formattedRemainingTime = formatSeconds(result.data.remainingSeconds)
                        )
                    }
                    startTimer()
                    startLiveCheckInsStream(result.data.id)
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                NetworkResult.Loading -> {
                    _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val currentSession = _uiState.value.session ?: break
                if (currentSession.status == SessionStatus.ACTIVE && currentSession.remainingSeconds > 0) {
                    val newRemaining = currentSession.remainingSeconds - 1
                    val updatedSession = currentSession.copy(remainingSeconds = newRemaining)
                    _uiState.update {
                        it.copy(
                            session = updatedSession,
                            formattedRemainingTime = formatSeconds(newRemaining)
                        )
                    }
                } else if (currentSession.remainingSeconds <= 0 && currentSession.status == SessionStatus.ACTIVE) {
                    _uiState.update {
                        it.copy(
                            session = currentSession.copy(status = SessionStatus.COMPLETED, remainingSeconds = 0),
                            formattedRemainingTime = "00:00"
                        )
                    }
                    break
                }
            }
        }
    }

    private fun startLiveCheckInsStream(sessionId: String) {
        liveCheckInsJob?.cancel()
        liveCheckInsJob = viewModelScope.launch {
            while (true) {
                if (_uiState.value.session?.status == SessionStatus.COMPLETED) {
                    break
                }
                when (val result = attendanceRepository.getLiveCheckIns(sessionId = sessionId)) {
                    is NetworkResult.Success -> {
                        _uiState.update { state ->
                            val updatedSession = state.session?.copy(presentCount = result.data.size)
                            state.copy(
                                session = updatedSession,
                                liveCheckIns = result.data
                            )
                        }
                    }
                    else -> {}
                }
                delay(3000L) // Poll every 3 seconds for real-time check-in updates
            }
        }
    }

    fun pauseSession() {
        val currentSession = _uiState.value.session ?: return
        _uiState.update {
            it.copy(session = currentSession.copy(status = SessionStatus.PAUSED))
        }
    }

    fun resumeSession() {
        val currentSession = _uiState.value.session ?: return
        _uiState.update {
            it.copy(session = currentSession.copy(status = SessionStatus.ACTIVE))
        }
    }

    fun endSession() {
        timerJob?.cancel()
        liveCheckInsJob?.cancel()
        val currentSession = _uiState.value.session
        if (currentSession != null) {
            _uiState.update {
                it.copy(
                    session = currentSession.copy(status = SessionStatus.COMPLETED, remainingSeconds = 0),
                    formattedRemainingTime = "00:00"
                )
            }
        }
    }

    fun resetSessionState() {
        timerJob?.cancel()
        liveCheckInsJob?.cancel()
        _uiState.value = SessionUiState()
    }

    fun showBackupQrCode() {
        val currentSession = _uiState.value.session ?: return
        val payload = QrCodeGenerator.generateBackupSessionPayload(currentSession.id, currentSession.courseCode)
        val bitmap = QrCodeGenerator.generateQrBitmap(payload)
        _uiState.update {
            it.copy(
                isQrDialogVisible = true,
                qrBitmap = bitmap
            )
        }
    }

    fun hideBackupQrCode() {
        _uiState.update { it.copy(isQrDialogVisible = false) }
    }

    fun selectStudentForOverride(student: StudentCheckIn?) {
        _uiState.update { it.copy(selectedStudentForOverride = student) }
    }

    fun applyManualOverride(studentId: String, newStatus: String) {
        val currentSession = _uiState.value.session ?: return
        viewModelScope.launch {
            attendanceRepository.overrideAttendance(sessionId = currentSession.id, studentId = studentId, newStatus = newStatus)
            _uiState.update { state ->
                val updatedCheckIns = state.liveCheckIns.map { checkIn ->
                    if (checkIn.studentId == studentId) {
                        checkIn.copy(status = newStatus, method = "MANUAL_OVERRIDE")
                    } else checkIn
                }
                state.copy(
                    liveCheckIns = updatedCheckIns,
                    selectedStudentForOverride = null
                )
            }
        }
    }

    private fun formatSeconds(totalSeconds: Int): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        liveCheckInsJob?.cancel()
    }
}
