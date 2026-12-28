package com.example.du_attendace_system.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.du_attendace_system.data.auth.FirebaseAuthManager
import com.example.du_attendace_system.data.auth.GoogleSignInException
import com.example.du_attendace_system.data.auth.GoogleSignInFailure
import com.example.du_attendace_system.data.model.PendingCourse
import com.example.du_attendace_system.data.model.TeacherProfile
import com.example.du_attendace_system.data.remote.TeacherAuthRepository
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

enum class TeacherRoute {
    WELCOME,
    VERIFY,
    COMPLETE_PROFILE,
    HOME
}

enum class TeacherAuthError {
    EMAIL_IN_USE,
    INVALID_EMAIL,
    WEAK_PASSWORD,
    WRONG_CREDENTIALS,
    NOT_ALLOWED,
    TOO_MANY_ATTEMPTS,
    NETWORK,
    RESEND_WAIT,
    GOOGLE_NO_ACCOUNT,
    GOOGLE_FAILED,
    CANCELLED,
    GENERIC,
    NO_TEACHER_ACCOUNT
}

class TeacherAuthViewModel(
    private val repository: TeacherAuthRepository = TeacherAuthRepository()
) : ViewModel() {

    private val _verificationEmail = MutableStateFlow("")
    val verificationEmail: StateFlow<String> = _verificationEmail.asStateFlow()

    private val _cooldownSeconds = MutableStateFlow(0)
    val cooldownSeconds: StateFlow<Int> = _cooldownSeconds.asStateFlow()

    private val _googleProfileDraft = MutableStateFlow<TeacherProfile?>(null)
    val googleProfileDraft: StateFlow<TeacherProfile?> = _googleProfileDraft.asStateFlow()

    private fun errorFor(error: Throwable): TeacherAuthError = when (error) {
        is FirebaseAuthWeakPasswordException -> TeacherAuthError.WEAK_PASSWORD
        is FirebaseAuthUserCollisionException -> TeacherAuthError.EMAIL_IN_USE
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> TeacherAuthError.WRONG_CREDENTIALS
        else -> TeacherAuthError.GENERIC
    }

    fun registerEmail(
        fullName: String,
        email: String,
        password: String,
        college: String,
        department: String,
        employeeId: String,
        pendingCourses: List<PendingCourse>,
        onVerificationSent: () -> Unit,
        onError: (TeacherAuthError) -> Unit
    ) {
        viewModelScope.launch {
            val uidResult = repository.createEmailAccount(email.trim(), password)
            uidResult.fold(
                onSuccess = { uid ->
                    val profile = TeacherProfile(
                        uid = uid,
                        role = "teacher",
                        fullName = fullName,
                        email = email.trim(),
                        college = college,
                        department = department,
                        employeeId = employeeId
                    )
                    val profileResult = repository.saveTeacherProfile(profile)
                    if (profileResult.isFailure) {
                        onError(TeacherAuthError.GENERIC)
                        return@fold
                    }
                    pendingCourses.forEach { course ->
                        repository.createCourse(uid, fullName, college, department, course).getOrNull()
                    }
                    _verificationEmail.value = email.trim()
                    val verification = repository.sendVerificationEmail()
                    if (verification.isSuccess) onVerificationSent()
                    else onError(TeacherAuthError.GENERIC)
                },
                onFailure = { onError(errorFor(it)) }
            )
        }
    }

    fun signInWithEmail(
        email: String,
        password: String,
        onRouted: (TeacherRoute) -> Unit,
        onError: (TeacherAuthError) -> Unit
    ) {
        viewModelScope.launch {
            repository.signInWithEmail(email.trim(), password).fold(
                onSuccess = { uid ->
                    val profile = repository.getTeacherProfile(uid).getOrElse {
                        onError(TeacherAuthError.NETWORK)
                        return@fold
                    }
                    if (profile == null) {
                        onRouted(TeacherRoute.COMPLETE_PROFILE)
                    } else if (!FirebaseAuthManager.getCurrentUser()?.isEmailVerified!!) {
                        _verificationEmail.value = email.trim()
                        onRouted(TeacherRoute.VERIFY)
                    } else if (!TeacherAuthRepository.isTeacherProfile(profile)) {
                        onError(TeacherAuthError.NO_TEACHER_ACCOUNT)
                    } else if (!profile.approved) {
                        onError(TeacherAuthError.NOT_ALLOWED)
                    } else {
                        onRouted(TeacherRoute.HOME)
                    }
                },
                onFailure = { onError(errorFor(it)) }
            )
        }
    }

    fun signInWithGoogle(
        idToken: String,
        onNeedsProfile: (String, String) -> Unit,
        onReady: (TeacherRoute) -> Unit,
        onError: (TeacherAuthError) -> Unit
    ) {
        viewModelScope.launch {
            repository.signInWithGoogle(idToken).fold(
                onSuccess = { hasProfile ->
                    val user = repository.currentUser()
                    if (!hasProfile) {
                        _googleProfileDraft.value = TeacherProfile(
                            uid = user?.uid.orEmpty(),
                            role = "teacher",
                            fullName = user?.displayName.orEmpty(),
                            email = user?.email.orEmpty()
                        )
                        onNeedsProfile(user?.displayName.orEmpty(), user?.email.orEmpty())
                    } else {
                        checkApproval(onReady)
                    }
                },
                onFailure = { onError(errorFor(it)) }
            )
        }
    }

    fun completeGoogleProfile(
        fullName: String,
        email: String,
        college: String,
        department: String,
        employeeId: String,
        pendingCourses: List<PendingCourse>,
        onSuccess: () -> Unit,
        onError: (TeacherAuthError) -> Unit
    ) {
        viewModelScope.launch {
            val user = repository.currentUser()
            if (user == null) {
                onError(TeacherAuthError.GENERIC)
                return@launch
            }
            val profile = TeacherProfile(
                uid = user.uid,
                role = "teacher",
                fullName = fullName,
                email = email,
                college = college,
                department = department,
                employeeId = employeeId
            )
            repository.saveTeacherProfile(profile).fold(
                onSuccess = {
                    pendingCourses.forEach { course ->
                        repository.createCourse(user.uid, fullName, college, department, course).getOrNull()
                    }
                    _googleProfileDraft.value = null
                    onSuccess()
                },
                onFailure = { onError(TeacherAuthError.GENERIC) }
            )
        }
    }

    fun checkVerified(
        onVerified: (TeacherRoute) -> Unit,
        onNotYet: () -> Unit,
        onVerificationFailed: (String) -> Unit,
        onSaveFailed: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                if (repository.refreshVerification()) {
                    val uid = repository.currentUser()?.uid
                    if (uid == null) {
                        onVerificationFailed("No signed-in teacher account.")
                        return@launch
                    }
                    val profile = repository.getTeacherProfile(uid).getOrElse {
                        onSaveFailed(it.localizedMessage ?: "Could not load teacher profile.")
                        return@launch
                    }
                    if (profile == null) onVerified(TeacherRoute.COMPLETE_PROFILE)
                    else if (!profile.approved) onVerified(TeacherRoute.WELCOME)
                    else onVerified(TeacherRoute.HOME)
                } else onNotYet()
            } catch (error: Throwable) {
                onVerificationFailed(error.localizedMessage ?: "Verification check failed.")
            }
        }
    }

    fun checkApproval(onRouted: (TeacherRoute) -> Unit) {
        viewModelScope.launch {
            val user = repository.currentUser()
            if (user == null) {
                onRouted(TeacherRoute.WELCOME)
                return@launch
            }
            if (!user.isEmailVerified) {
                _verificationEmail.value = user.email.orEmpty()
                onRouted(TeacherRoute.VERIFY)
                return@launch
            }
            val profile = repository.getTeacherProfile(user.uid).getOrElse { null }
            if (profile == null) onRouted(TeacherRoute.COMPLETE_PROFILE)
            else if (!profile.approved) onRouted(TeacherRoute.WELCOME)
            else onRouted(TeacherRoute.HOME)
        }
    }

    fun resendVerification(onError: (TeacherAuthError?) -> Unit) {
        viewModelScope.launch {
            if (_cooldownSeconds.value > 0) {
                onError(TeacherAuthError.RESEND_WAIT)
                return@launch
            }
            repository.sendVerificationEmail().fold(
                onSuccess = {
                    onError(null)
                    _cooldownSeconds.value = 30
                    launch {
                        while (_cooldownSeconds.value > 0) {
                            delay(1000)
                            _cooldownSeconds.value -= 1
                        }
                    }
                },
                onFailure = { onError(errorFor(it)) }
            )
        }
    }

    fun sendPasswordReset(email: String, onError: (TeacherAuthError?) -> Unit) {
        viewModelScope.launch {
            repository.sendPasswordReset(email).fold(
                onSuccess = { onError(null) },
                onFailure = { onError(errorFor(it)) }
            )
        }
    }

    fun signOut() {
        repository.signOut()
        _googleProfileDraft.value = null
    }

    companion object {
        fun googleError(error: Throwable): TeacherAuthError = when (error) {
            is GoogleSignInException -> when (error.failure) {
                GoogleSignInFailure.CANCELLED -> TeacherAuthError.CANCELLED
                GoogleSignInFailure.NO_ACCOUNT -> TeacherAuthError.GOOGLE_NO_ACCOUNT
                GoogleSignInFailure.FAILED -> TeacherAuthError.GOOGLE_FAILED
            }
            else -> TeacherAuthError.GOOGLE_FAILED
        }
    }
}
