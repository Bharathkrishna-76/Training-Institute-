package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthSignInResult
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SessionUiState {
  data object Loading : SessionUiState
  data class Unauthenticated(val errorMessage: String? = null) : SessionUiState
  data class Authenticated(val user: FirebaseUser, val profile: UserProfile) : SessionUiState
}

class AuthViewModel(
  private val authRepository: AuthRepository,
) : ViewModel() {

  private val _sessionState = MutableStateFlow<SessionUiState>(SessionUiState.Loading)
  val sessionState: StateFlow<SessionUiState> = _sessionState.asStateFlow()

  private val _isSigningIn = MutableStateFlow(false)
  val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

  private var autoSignInAttempted = false
  private val resolveMutex = Mutex()
  private var staffWatchJob: Job? = null
  private var staffWatchedUid: String? = null

  init {
    viewModelScope.launch {
      authRepository.authStateFlow().collect { firebaseUser ->
        if (firebaseUser == null) {
          stopStaffRoleWatcher()
          _sessionState.value = SessionUiState.Unauthenticated()
        } else {
          resolveUserRole(firebaseUser)
          startStaffRoleWatcher(firebaseUser)
        }
      }
    }
  }

  fun attemptSilentSignIn(context: Context) {
    if (autoSignInAttempted) return
    autoSignInAttempted = true
    viewModelScope.launch {
      authRepository.attemptAutoSignIn(context)
    }
  }

  fun signInWithGoogle(activity: Activity) {
    if (_isSigningIn.value) return
    _isSigningIn.value = true
    viewModelScope.launch {
      when (val result = authRepository.signInWithGoogle(activity)) {
        is AuthSignInResult.Success -> {
          resolveUserRole(result.user, forceRefresh = true)
          startStaffRoleWatcher(result.user)
          _isSigningIn.value = false
        }
        is AuthSignInResult.Cancelled -> {
          _isSigningIn.value = false
        }
        is AuthSignInResult.Error -> {
          _isSigningIn.value = false
          _sessionState.update {
            SessionUiState.Unauthenticated(errorMessage = result.message)
          }
        }
      }
    }
  }

  fun refreshSessionRole() {
    val current = _sessionState.value as? SessionUiState.Authenticated ?: return
    viewModelScope.launch {
      resolveUserRole(current.user, forceRefresh = true)
    }
  }

  fun clearError() {
    _sessionState.update { state ->
      if (state is SessionUiState.Unauthenticated) {
        state.copy(errorMessage = null)
      } else {
        state
      }
    }
  }

  fun signOut(context: Context) {
    viewModelScope.launch {
      stopStaffRoleWatcher()
      _sessionState.value = SessionUiState.Loading
      authRepository.signOut(context)
    }
  }

  private fun stopStaffRoleWatcher() {
    staffWatchJob?.cancel()
    staffWatchJob = null
    staffWatchedUid = null
  }

  private fun startStaffRoleWatcher(user: FirebaseUser) {
    if (staffWatchedUid == user.uid && staffWatchJob?.isActive == true) return
    stopStaffRoleWatcher()
    staffWatchedUid = user.uid
    staffWatchJob = viewModelScope.launch {
      authRepository.observeStaffAuthorization(user).collect { isAuthorizedStaff ->
        val current = _sessionState.value as? SessionUiState.Authenticated ?: return@collect
        if (current.user.uid != user.uid) return@collect
        if (current.profile.parsedRole == UserRole.SUPER_ADMIN) return@collect
        val currentlyStaff = current.profile.parsedRole == UserRole.STAFF
        if (isAuthorizedStaff != currentlyStaff) {
          resolveUserRole(user, forceRefresh = true)
        }
      }
    }
  }

  private suspend fun resolveUserRole(user: FirebaseUser, forceRefresh: Boolean = false) {
    resolveMutex.withLock {
      val current = _sessionState.value
      if (!forceRefresh && current is SessionUiState.Authenticated && current.user.uid == user.uid) {
        return
      }
      if (current !is SessionUiState.Authenticated) {
        _sessionState.value = SessionUiState.Loading
      }
      try {
        val profileResult = authRepository.resolveOrCreateUserProfile(
          user = user,
          forceTokenRefresh = forceRefresh,
        )
        profileResult.fold(
          onSuccess = { profile ->
            _sessionState.value = SessionUiState.Authenticated(user = user, profile = profile)
          },
          onFailure = { error ->
            if (current !is SessionUiState.Authenticated) {
              _sessionState.value = SessionUiState.Unauthenticated(
                errorMessage = error.localizedMessage ?: "Failed to load portal role"
              )
            }
          },
        )
      } catch (e: CancellationException) {
        throw e
      }
    }
  }
}
