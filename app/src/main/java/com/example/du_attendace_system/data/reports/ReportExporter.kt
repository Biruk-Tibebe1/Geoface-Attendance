package com.example.du_attendace_system.data.reports

import com.example.du_attendace_system.ui.screens.reports.CourseAttendanceSummary

object ReportExporter {

    fun generateCsvReport(
        instructorName: String,
        department: String,
        summaries: List<CourseAttendanceSummary>
    ): String {
        val builder = StringBuilder()
        builder.append("DILLA UNIVERSITY - COMPUTER SCIENCE DEPARTMENT\n")
        builder.append("ATTENDANCE SUMMARY REPORT\n")
        builder.append("Instructor: $instructorName\n")
        builder.append("Department: $department\n")
        builder.append("Generated On: 2026-12-04\n\n")

        builder.append("Course Code,Course Title,Total Conducted Sessions,Average Attendance (%),Students Under 80% Warning\n")

        summaries.forEach { item ->
            builder.append("\"${item.courseCode}\",")
            builder.append("\"${item.courseName}\",")
            builder.append("${item.totalSessionsCount},")
            builder.append("${item.averageAttendancePercentage}%,")
            builder.append("${item.warningStudentsCount}\n")
        }

        return builder.toString()
    }

    fun generatePdfDocumentText(
        instructorName: String,
        department: String,
        summaries: List<CourseAttendanceSummary>
    ): String {
        val builder = StringBuilder()
        builder.append("====================================================\n")
        builder.append("           DILLA UNIVERSITY - GREEN LAND            \n")
        builder.append("       COMPUTER SCIENCE DEPARTMENT REPORT           \n")
        builder.append("====================================================\n\n")
        builder.append("Faculty Instructor: $instructorName\n")
        builder.append("Department: $department\n")
        builder.append("Generated Date: 04 December 2026\n")
        builder.append("System: Geofencing Student Attendance Platform\n\n")

        builder.append("----------------------------------------------------\n")
        builder.append("COURSE ATTENDANCE ANALYTICS BREAKDOWN\n")
        builder.append("----------------------------------------------------\n")

        summaries.forEach { summary ->
            builder.append("• Course: ${summary.courseCode} - ${summary.courseName}\n")
            builder.append("  Total Sessions Conducted: ${summary.totalSessionsCount}\n")
            builder.append("  Average Class Attendance: ${summary.averageAttendancePercentage}%\n")
            builder.append("  Students <80% Warning Status: ${summary.warningStudentsCount}\n")
            builder.append("----------------------------------------------------\n")
        }

        return builder.toString()
    }
}
