package com.example.du_attendace_system.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.mock.MockDataFactory
import com.example.du_attendace_system.data.model.AttendanceSession
import com.example.du_attendace_system.data.model.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HistoryViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<List<AttendanceSession>>(emptyList())
    val uiState: StateFlow<List<AttendanceSession>> = _uiState.asStateFlow()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        viewModelScope.launch {
            val sampleHistory = listOf(
                AttendanceSession("SESS-1001", "CS-101-A", "CS 101", "Intro to Programming", "Lab 102", "09:00 AM", 30, 0, 42, 45, SessionStatus.COMPLETED),
                AttendanceSession("SESS-1002", "CS-302-B", "CS 302", "Data Structures", "Hall B", "11:00 AM", 45, 0, 35, 38, SessionStatus.COMPLETED),
                AttendanceSession("SESS-1003", "CS-405-A", "CS 405", "Software Architecture", "Innovation Lab", "02:00 PM", 30, 0, 27, 28, SessionStatus.COMPLETED)
            )
            _uiState.update { sampleHistory }
        }
    }
}
