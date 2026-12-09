package com.example.du_attendace_system.ui.screens.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.datasource.CourseCatalogDataSource
import com.example.du_attendace_system.data.model.Course
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudentRosterItem(
    val studentId: String,
    val studentName: String,
    val attendancePercentage: Int,
    val status: String
)

data class CourseDetailUiState(
    val course: Course? = null,
    val enrolledStudents: List<StudentRosterItem> = emptyList(),
    val isLoading: Boolean = false
)

class CourseDetailViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CourseDetailUiState())
    val uiState: StateFlow<CourseDetailUiState> = _uiState.asStateFlow()

    fun loadCourseDetails(courseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val course = CourseCatalogDataSource.findCourseByCodeOrId(courseId) ?: CourseCatalogDataSource.officialCourseCatalog.first()
            val sampleRoster = listOf(
                StudentRosterItem("DU-CS-101", "Abebe Bikila", 92, "Regular"),
                StudentRosterItem("DU-CS-102", "Kebede Michael", 85, "Regular"),
                StudentRosterItem("DU-CS-103", "Marta Worku", 96, "Regular"),
                StudentRosterItem("DU-CS-104", "Tadesse Gebre", 78, "Warning (<80%)"),
                StudentRosterItem("DU-CS-105", "Zewditu Haile", 90, "Regular")
            )
            _uiState.update {
                it.copy(
                    isLoading = false,
                    course = course,
                    enrolledStudents = sampleRoster
                )
            }
        }
    }
}
