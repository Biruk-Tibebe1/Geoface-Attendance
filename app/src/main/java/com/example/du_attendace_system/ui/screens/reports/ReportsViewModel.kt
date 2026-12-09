package com.example.du_attendace_system.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.auth.UserSessionManager
import com.example.du_attendace_system.data.reports.ReportExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourseAttendanceSummary(
    val courseCode: String,
    val courseName: String,
    val totalSessionsCount: Int,
    val averageAttendancePercentage: Int,
    val warningStudentsCount: Int
)

data class ReportsUiState(
    val reports: List<CourseAttendanceSummary> = emptyList(),
    val exportedReportText: String? = null,
    val isExportModalVisible: Boolean = false,
    val exportFormat: String = "PDF" // "PDF" or "CSV"
)

class ReportsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    init {
        loadReports()
    }

    private fun loadReports() {
        viewModelScope.launch {
            val sampleSummaries = listOf(
                CourseAttendanceSummary("CS 101", "Intro to Programming & Logic", 14, 91, 2),
                CourseAttendanceSummary("CS 302", "Data Structures & Algorithms", 12, 88, 3),
                CourseAttendanceSummary("CS 405", "Software Architecture & Android Dev", 10, 95, 1)
            )
            _uiState.update { it.copy(reports = sampleSummaries) }
        }
    }

    fun exportReport(format: String = "PDF") {
        val instructor = UserSessionManager.getOrFallbackInstructor()
        val summaries = _uiState.value.reports
        val exportedText = if (format == "CSV") {
            ReportExporter.generateCsvReport(instructor.name, instructor.department, summaries)
        } else {
            ReportExporter.generatePdfDocumentText(instructor.name, instructor.department, summaries)
        }

        _uiState.update {
            it.copy(
                exportedReportText = exportedText,
                exportFormat = format,
                isExportModalVisible = true
            )
        }
    }

    fun closeExportModal() {
        _uiState.update { it.copy(isExportModalVisible = false) }
    }
}
