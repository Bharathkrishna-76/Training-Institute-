package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ThemePreference
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.repository.GoogleDriveRepository
import com.example.data.repository.PortalRepository
import com.example.ui.components.AuroraBackground
import com.example.ui.components.PortalWelcomeDialog
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.theme.LearningPortalTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.viewmodel.AdminPortalViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.SessionUiState
import com.example.ui.viewmodel.StudentPortalViewModel
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (FirebaseApp.getApps(this).isEmpty()) {
      runCatching { FirebaseApp.initializeApp(this) }
    }
    enableEdgeToEdge()
    setContent {
      val context = LocalContext.current
      var themePreference by remember {
        mutableStateOf(ThemePreferences.loadThemePreference(context))
      }
      val systemDark = isSystemInDarkTheme()
      val isDarkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
      }

      LearningPortalTheme(darkTheme = isDarkTheme) {
        AppContent(
          themePreference = themePreference,
          onCycleTheme = {
            val next = when (themePreference) {
              ThemePreference.SYSTEM -> ThemePreference.LIGHT
              ThemePreference.LIGHT -> ThemePreference.DARK
              ThemePreference.DARK -> ThemePreference.SYSTEM
            }
            themePreference = next
            ThemePreferences.saveThemePreference(context, next)
          },
        )
      }
    }
  }
}

@Composable
private fun AppContent(
  themePreference: ThemePreference,
  onCycleTheme: () -> Unit,
) {
  val context = LocalContext.current
  val appContext = context.applicationContext

  val authViewModel: AuthViewModel = viewModel(
    factory = androidx.lifecycle.viewmodel.viewModelFactory {
      addInitializer(AuthViewModel::class) {
        AuthViewModel(AuthRepository(appContext))
      }
    }
  )

  val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
  val isSigningIn by authViewModel.isSigningIn.collectAsStateWithLifecycle()
  var showLaunchWelcome by rememberSaveable { mutableStateOf(true) }

  LaunchedEffect(Unit) {
    authViewModel.attemptSilentSignIn(context)
  }

  val authenticatedState = sessionState as? SessionUiState.Authenticated
  if (showLaunchWelcome && authenticatedState != null) {
    val authUser = authenticatedState.profile
    val tags = when (authUser.parsedRole) {
      UserRole.SUPER_ADMIN -> listOf("Institute Leader", "Drive & Sheet Sync", "Reexam Controller", "Full RBAC")
      UserRole.STAFF -> listOf("Faculty Mentor", "Exam Architect", "Reexam Evaluator", "Analytics Viewer")
      UserRole.STUDENT -> listOf("Active Scholar", "Protected Mode", "Practice Ready", "Daily Streak")
    }
    PortalWelcomeDialog(
      userName = authUser.displayName,
      roleLabel = authUser.parsedRole.displayLabel,
      achievementTags = tags,
      onDismiss = { showLaunchWelcome = false },
    )
  }

  AnimatedContent(
    targetState = sessionState,
    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
    contentKey = { state ->
      when (state) {
        SessionUiState.Loading -> "loading"
        is SessionUiState.Unauthenticated -> "login"
        is SessionUiState.Authenticated -> "auth_${state.user.uid}"
      }
    },
    label = "root_session_transition",
  ) { state ->
    when (state) {
      SessionUiState.Loading -> {
        AuroraBackground {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
      }
      is SessionUiState.Unauthenticated -> {
        LoginScreen(
          isSigningIn = isSigningIn,
          errorMessage = state.errorMessage,
          themePreference = themePreference,
          onCycleTheme = onCycleTheme,
          onSignInClick = { activity -> authViewModel.signInWithGoogle(activity) },
          onClearError = { authViewModel.clearError() },
        )
      }
      is SessionUiState.Authenticated -> {
        key(state.user.uid) {
          val role = state.profile.parsedRole
          when (role) {
            UserRole.SUPER_ADMIN, UserRole.STAFF -> {
              val adminViewModel: AdminPortalViewModel = viewModel(
                key = "admin_${state.user.uid}_${role.name}",
                factory = androidx.lifecycle.viewmodel.viewModelFactory {
                  addInitializer(AdminPortalViewModel::class) {
                    AdminPortalViewModel(
                      portalRepository = PortalRepository(appContext),
                      driveRepository = GoogleDriveRepository(),
                      actorRole = role,
                      actorName = state.profile.displayName,
                    )
                  }
                }
              )
              AdminPortalScreen(
                profile = state.profile,
                viewModel = adminViewModel,
                themePreference = themePreference,
                onCycleTheme = onCycleTheme,
                onSignOut = { authViewModel.signOut(context) },
              )
            }
            UserRole.STUDENT -> {
              val studentViewModel: StudentPortalViewModel = viewModel(
                key = "student_${state.user.uid}",
                factory = androidx.lifecycle.viewmodel.viewModelFactory {
                  addInitializer(StudentPortalViewModel::class) {
                    StudentPortalViewModel(
                      portalRepository = PortalRepository(appContext),
                      driveRepository = GoogleDriveRepository(),
                      studentEmail = state.profile.email,
                      studentDisplayName = state.profile.displayName,
                    )
                  }
                }
              )
              StudentPortalScreen(
                profile = state.profile,
                viewModel = studentViewModel,
                themePreference = themePreference,
                onCycleTheme = onCycleTheme,
                onSignOut = { authViewModel.signOut(context) },
              )
            }
          }
        }
      }
    }
  }
}
