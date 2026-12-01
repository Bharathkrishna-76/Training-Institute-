package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.components.AppUpdateNotificationHelper
import com.example.ui.components.AuroraBackground
import com.example.ui.components.AnimatedSplashScreen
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
  private var openUpdateRequestId by mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (FirebaseApp.getApps(this).isEmpty()) {
      runCatching { FirebaseApp.initializeApp(this) }
    }
    handleIncomingUpdateIntent(intent)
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

      DisposableEffect(isDarkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (isDarkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          },
          navigationBarStyle = if (isDarkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          },
        )
        onDispose {}
      }

      LearningPortalTheme(darkTheme = isDarkTheme) {
        AppContent(
          themePreference = themePreference,
          openUpdateRequestId = openUpdateRequestId,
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

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingUpdateIntent(intent)
  }

  private fun handleIncomingUpdateIntent(incoming: Intent?) {
    if (incoming?.getBooleanExtra(AppUpdateNotificationHelper.EXTRA_OPEN_APP_UPDATE, false) == true) {
      openUpdateRequestId += 1
      incoming.removeExtra(AppUpdateNotificationHelper.EXTRA_OPEN_APP_UPDATE)
    }
  }
}

@Composable
private fun AppContent(
  themePreference: ThemePreference,
  openUpdateRequestId: Int,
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

  LaunchedEffect(openUpdateRequestId) {
    if (openUpdateRequestId > 0) {
      showLaunchWelcome = false
    }
  }

  val authenticatedState = sessionState as? SessionUiState.Authenticated
  if (showLaunchWelcome && authenticatedState != null) {
    val authUser = authenticatedState.profile
    PortalWelcomeDialog(
      userName = authUser.displayName,
      roleLabel = authUser.parsedRole.displayLabel,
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
        is SessionUiState.Authenticated -> "auth_${state.user.uid}_${state.profile.role}"
      }
    },
    label = "root_session_transition",
  ) { state ->
    when (state) {
      SessionUiState.Loading -> {
        AnimatedSplashScreen()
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
        key(state.user.uid, state.profile.role) {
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
                openUpdateRequestId = openUpdateRequestId,
                onCycleTheme = onCycleTheme,
                onSignOut = { authViewModel.signOut(context) },
              )
            }
            UserRole.STUDENT -> {
              val resolvedStudentEmail = PortalRepository.normalizeEmail(
                state.user.email?.takeIf { it.isNotBlank() } ?: state.profile.email
              )
              val studentViewModel: StudentPortalViewModel = viewModel(
                key = "student_${state.user.uid}_$resolvedStudentEmail",
                factory = androidx.lifecycle.viewmodel.viewModelFactory {
                  addInitializer(StudentPortalViewModel::class) {
                    StudentPortalViewModel(
                      portalRepository = PortalRepository(appContext),
                      driveRepository = GoogleDriveRepository(),
                      studentEmail = resolvedStudentEmail,
                      studentDisplayName = state.profile.displayName,
                    )
                  }
                }
              )
              StudentPortalScreen(
                profile = state.profile.copy(email = resolvedStudentEmail.ifBlank { state.profile.email }),
                viewModel = studentViewModel,
                themePreference = themePreference,
                openUpdateRequestId = openUpdateRequestId,
                onCycleTheme = onCycleTheme,
                onRefreshRole = { authViewModel.refreshSessionRole() },
                onSignOut = { authViewModel.signOut(context) },
              )
            }
          }
        }
      }
    }
  }
}
