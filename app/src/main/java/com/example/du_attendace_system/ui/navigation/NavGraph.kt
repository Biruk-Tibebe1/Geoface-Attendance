package com.example.du_attendace_system.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.du_attendace_system.ui.screens.courses.AssignedCoursesScreen
import com.example.du_attendace_system.ui.screens.courses.CourseDetailScreen
import com.example.du_attendace_system.ui.screens.dashboard.DashboardScreen
import com.example.du_attendace_system.ui.screens.excuse.ExcuseRequestsScreen
import com.example.du_attendace_system.ui.screens.geofence.GeofenceMapScreen
import com.example.du_attendace_system.ui.screens.history.AttendanceHistoryScreen
import com.example.du_attendace_system.ui.screens.login.LoginScreen
import com.example.du_attendace_system.ui.screens.profile.ProfileSettingsScreen
import com.example.du_attendace_system.ui.screens.register.RegisterScreen
import com.example.du_attendace_system.ui.screens.reports.AttendanceReportsScreen
import com.example.du_attendace_system.ui.screens.session.AttendanceSessionScreen
import com.example.du_attendace_system.ui.screens.session.CreateSessionScreen

@Composable
fun AppNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Login.route
    ) {
        // 1. Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        // Registration Screen
        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        // 2. Instructor Dashboard
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToCourses = {
                    navController.navigate(Screen.MyCourses.route)
                },
                onNavigateToSession = { courseId ->
                    navController.navigate(Screen.CreateSession.createRoute(courseId))
                },
                onNavigateToHistory = {
                    navController.navigate(Screen.AttendanceHistory.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.AttendanceReports.route)
                },
                onNavigateToExcuseRequests = {
                    navController.navigate(Screen.ExcuseRequests.route)
                },
                onNavigateToProfileSettings = {
                    navController.navigate(Screen.ProfileSettings.route)
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                }
            )
        }

        // 3. My Courses
        composable(Screen.MyCourses.route) {
            AssignedCoursesScreen(
                onNavigateBack = { navController.popBackStack() },
                onStartSession = { courseId ->
                    navController.navigate(Screen.CourseDetails.createRoute(courseId))
                }
            )
        }

        // 4. Course Details
        composable(
            route = Screen.CourseDetails.route,
            arguments = listOf(navArgument("courseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getString("courseId") ?: "CS-101-A"
            CourseDetailScreen(
                courseId = courseId,
                onNavigateBack = { navController.popBackStack() },
                onStartSession = { cId ->
                    navController.navigate(Screen.CreateSession.createRoute(cId))
                },
                onConfigureGeofence = { cId ->
                    navController.navigate(Screen.GeofenceMap.createRoute(cId))
                }
            )
        }

        // 5. Create Class Session
        composable(
            route = Screen.CreateSession.route,
            arguments = listOf(navArgument("courseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getString("courseId") ?: "CS-101-A"
            CreateSessionScreen(
                courseId = courseId,
                onNavigateBack = { navController.popBackStack() },
                onSessionCreated = { sessionId ->
                    navController.navigate(Screen.LiveAttendance.createRoute(sessionId)) {
                        popUpTo(Screen.CreateSession.route) { inclusive = true }
                    }
                }
            )
        }

        // 6. Geofence Configuration Map
        composable(
            route = Screen.GeofenceMap.route,
            arguments = listOf(navArgument("courseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getString("courseId") ?: "CS-101-A"
            GeofenceMapScreen(
                courseId = courseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 7. Live Attendance Monitoring
        composable(
            route = Screen.LiveAttendance.route,
            arguments = listOf(navArgument("courseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getString("courseId") ?: "CS-101-A"
            AttendanceSessionScreen(
                courseId = courseId,
                onNavigateBack = {
                    navController.popBackStack(Screen.Dashboard.route, false)
                }
            )
        }

        // 8. Attendance History
        composable(Screen.AttendanceHistory.route) {
            AttendanceHistoryScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 9. Attendance Reports
        composable(Screen.AttendanceReports.route) {
            AttendanceReportsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 10. Excuse & Leave Requests Management
        composable(Screen.ExcuseRequests.route) {
            ExcuseRequestsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 11. Profile and Settings
        composable(Screen.ProfileSettings.route) {
            ProfileSettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
