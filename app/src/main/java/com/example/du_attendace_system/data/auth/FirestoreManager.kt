package com.example.du_attendace_system.data.auth

import android.util.Log
import com.example.du_attendace_system.data.datasource.CourseCatalogDataSource
import com.example.du_attendace_system.data.model.Course
import com.example.du_attendace_system.data.model.InstructorUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object FirestoreManager {

    private const val TAG = "MyCoursesFlow"

    suspend fun saveInstructorProfile(profile: InstructorUser) {
        try {
            val firestore = FirebaseFirestore.getInstance()
            val uid = FirebaseAuthManager.getCurrentUser()?.uid ?: profile.id

            // 1. Save instructor user profile in "users" collection
            val userMap = hashMapOf(
                "uid" to uid,
                "name" to profile.name,
                "email" to profile.email,
                "employeeId" to profile.employeeId,
                "department" to profile.department,
                "role" to "INSTRUCTOR",
                "assignedCourseCodes" to profile.assignedCourseCodes,
                "createdAt" to System.currentTimeMillis()
            )
            firestore.collection("users").document(uid).set(userMap).await()

            // 2. Save instructor course selections in "instructor_courses" collection (Requirement 2)
            val instructorCoursesMap = hashMapOf(
                "instructorId" to uid,
                "courseCodes" to profile.assignedCourseCodes,
                "updatedAt" to System.currentTimeMillis()
            )
            firestore.collection("instructor_courses").document(uid).set(instructorCoursesMap).await()

            Log.d(TAG, "Saved instructor_courses mapping for ID '$uid' with ${profile.assignedCourseCodes.size} selected courses to Cloud Firestore.")
        } catch (e: Exception) {
            Log.d(TAG, "Error saving instructor_courses to Firestore: ${e.localizedMessage}")
        }
    }

    suspend fun fetchInstructorProfile(uid: String): InstructorUser? {
        return try {
            val firestore = FirebaseFirestore.getInstance()
            val doc = firestore.collection("users").document(uid).get().await()
            if (doc.exists()) {
                val name = doc.getString("name") ?: "Ins. Instructor"
                val email = doc.getString("email") ?: ""
                val empId = doc.getString("employeeId") ?: "DU-CS-EMP"
                val dept = doc.getString("department") ?: "Computer Science"
                val role = doc.getString("role") ?: "Instructor"
                @Suppress("UNCHECKED_CAST")
                val assignedCodes = (doc.get("assignedCourseCodes") as? List<String>) ?: emptyList()
                InstructorUser(
                    id = uid,
                    name = name,
                    email = email,
                    department = dept,
                    role = role,
                    employeeId = empId,
                    assignedCourseCodes = assignedCodes
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.d(TAG, "Error fetching profile from Firestore: ${e.localizedMessage}")
            null
        }
    }

    suspend fun fetchInstructorSelectedCourses(instructorId: String): List<Course> {
        val effectiveUid = instructorId.ifBlank { FirebaseAuthManager.getCurrentUser()?.uid ?: "" }
        if (effectiveUid.isBlank()) {
            Log.d(TAG, "Instructor ID is blank. Loaded 0 courses.")
            return emptyList()
        }

        return try {
            val firestore = FirebaseFirestore.getInstance()

            // 1. Fetch from "instructor_courses" collection
            val doc = firestore.collection("instructor_courses").document(effectiveUid).get().await()
            @Suppress("UNCHECKED_CAST")
            var selectedCodes = if (doc.exists()) {
                (doc.get("courseCodes") as? List<String>) ?: emptyList()
            } else {
                emptyList()
            }

            // Fallback to "users" collection document if instructor_courses record is pending
            if (selectedCodes.isEmpty()) {
                val userProfile = fetchInstructorProfile(effectiveUid)
                selectedCodes = userProfile?.assignedCourseCodes ?: emptyList()
            }

            if (selectedCodes.isEmpty()) {
                Log.d(TAG, "No course selections found in 'instructor_courses' for Instructor ID '$effectiveUid'. Loaded 0 courses.")
                return emptyList()
            }

            // 2. Perform JOIN with CourseCatalogDataSource to get full Course details (Requirement 3)
            val joinedCourses = selectedCodes.mapNotNull { code ->
                CourseCatalogDataSource.findCourseByCodeOrId(code) ?: Course(
                    id = code.lowercase().replace(" ", "-"),
                    code = code,
                    name = "Course $code",
                    department = "Computer Science",
                    enrolledStudentsCount = 38,
                    buildingRoom = "Tech Block B - Lab 204",
                    schedule = "Mon / Wed 10:30 AM",
                    classYear = "Year IV",
                    semester = "Semester I"
                )
            }

            Log.d(TAG, "Loaded ${joinedCourses.size} selected courses for Instructor ID '$effectiveUid' from instructor_courses.")
            joinedCourses
        } catch (e: Exception) {
            Log.d(TAG, "Error fetching instructor_courses from Firestore: ${e.localizedMessage}")
            emptyList()
        }
    }
}
