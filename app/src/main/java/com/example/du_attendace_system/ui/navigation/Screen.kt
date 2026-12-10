package com.example.du_attendace_system.ui.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Dashboard : Screen("dashboard")
    object MyCourses : Screen("my_courses")
    object CourseDetails : Screen("course_details/{courseId}") {
        fun createRoute(courseId: String) = "course_details/$courseId"
    }
    object CreateSession : Screen("create_session/{courseId}") {
        fun createRoute(courseId: String) = "create_session/$courseId"
    }
    object GeofenceMap : Screen("geofence_map/{courseId}") {
        fun createRoute(courseId: String) = "geofence_map/$courseId"
    }
    object LiveAttendance : Screen("live_attendance/{courseId}") {
        fun createRoute(courseId: String) = "live_attendance/$courseId"
    }
    object AttendanceHistory : Screen("attendance_history")
    object AttendanceReports : Screen("attendance_reports")
    object ExcuseRequests : Screen("excuse_requests")
    object ProfileSettings : Screen("profile_settings")
}
