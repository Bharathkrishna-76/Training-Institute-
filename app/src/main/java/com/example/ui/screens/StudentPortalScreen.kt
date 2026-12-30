package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import com.example.BuildConfig
import com.example.R
import com.example.data.local.StudyPreferences
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseCatalogEntry
import com.example.data.model.CourseMaterial
import com.example.data.model.CourseRequestRecord
import com.example.data.model.CourseSuggestion
import com.example.data.model.FreeCourse
import com.example.data.model.ImprovementActionType
import com.example.data.model.StudentEngagementEngine
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.AccentRailCard
import com.example.ui.components.AdaptiveActionPair
import com.example.ui.components.AnimatedExamTimer
import com.example.ui.components.CourseListSkeleton
import com.example.ui.components.DashboardMetricsSkeleton
import com.example.ui.components.ExamSessionSkeleton
import com.example.ui.components.FreeCourseCard
import com.example.ui.components.FreeCourseWebRegistrationDialog
import com.example.ui.components.GradientHeroBannerCard
import com.example.ui.components.IconBadgeStyle
import com.example.ui.components.MaterialListSkeleton
import com.example.ui.components.OutlinedEditorialCard
import com.example.ui.components.StudentFreeCoursesSectionHeader
import com.example.ui.components.PortalOutlinedActionButton
import com.example.ui.components.PortalPrimaryButton
import com.example.ui.components.PortalSoftActionButton
import com.example.ui.components.ProvidePortalLayoutMetrics
import com.example.ui.components.ResponsiveDialogBody
import com.example.ui.components.StylishIconBadge
import com.example.ui.components.TonalInsetCard
import com.example.ui.components.currentPortalLayoutMetrics
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.AppUpdateNotificationHelper
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.PortalAppDiagnosticsCard
import com.example.ui.components.PortalAppUpdateCheckSection
import com.example.ui.components.AuroraBackground
import com.example.ui.components.CategorizedOptionItem
import com.example.ui.components.CategorizedOptionsSection
import com.example.ui.components.CategorySectionHeader
import com.example.ui.components.CourseSummaryCard
import com.example.ui.components.DesignStudioTopBarButton
import com.example.ui.components.DesignerSymbolButton
import com.example.ui.components.GlassCard
import com.example.ui.components.InAppDocumentPreviewDialog
import com.example.ui.components.InitialsMonogram
import com.example.ui.components.LicenseStatusBadge
import com.example.ui.components.MaterialItemCard
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.PortalCategorizedDrawerSheet
import com.example.ui.components.PortalCategoryTabItem
import com.example.ui.components.PortalCategoryTabStrip
import com.example.ui.components.PortalClassicBottomBar
import com.example.ui.components.PortalCurvedBottomNavBar
import com.example.ui.components.PortalCurvedNavItem
import com.example.ui.components.PortalDesignStudioDialog
import com.example.ui.components.PortalDesignStudioSection
import com.example.ui.components.PortalDrawerCategory
import com.example.ui.components.PortalDrawerEntry
import com.example.ui.components.PortalExportHelper
import com.example.ui.components.PortalFloatingDock
import com.example.ui.components.PortalFloatingPillNavBar
import com.example.ui.components.PortalFormatters
import com.example.ui.components.PortalTopTabBar
import com.example.ui.components.PortalWishesCatalog
import com.example.ui.components.ChooseCourseRequestDialog
import com.example.ui.components.SecureDialogWindowFlag
import com.example.ui.components.StudentLoginStreakCard
import com.example.ui.components.StudentStudyHubCard
import com.example.ui.components.StudyFocusTimerDialog
import com.example.ui.components.SuggestedCoursesSection
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.WelcomeAchievementBanner
import com.example.ui.components.bounceClick
import com.example.ui.components.openAppUpdateLink
import com.example.ui.components.portalDockItemColors
import com.example.ui.theme.LocalPortalDesignConfig
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.PortalDesignConfig
import com.example.ui.theme.PortalNavLayoutStyle
import com.example.ui.viewmodel.ExamSessionState
import com.example.ui.viewmodel.MaterialOpenState
import com.example.ui.viewmodel.StudentPortalViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class StudentRoleNavItem(
  val index: Int,
  val label: String,
  val railLabel: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val contentDescription: String,
  val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalScreen(
  profile: UserProfile,
  viewModel: StudentPortalViewModel,
  onSignOut: () -> Unit,
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  designConfig: PortalDesignConfig = LocalPortalDesignConfig.current,
  openUpdateRequestId: Int = 0,
  onCycleTheme: () -> Unit = {},
  onSelectThemePreference: (ThemePreference) -> Unit = {},
  onUpdateDesignConfig: (PortalDesignConfig) -> Unit = {},
  onRefreshRole: () -> Unit = {},
) {
  val context = LocalContext.current
  val tokens = LocalPortalGlassTokens.current
  val studentRecordState by viewModel.studentRecordState.collectAsStateWithLifecycle()
  val enrolledCoursesState by viewModel.enrolledCoursesState.collectAsStateWithLifecycle()
  val selectedCourseId by viewModel.selectedCourseId.collectAsStateWithLifecycle()
  val materialsState by viewModel.selectedCourseMaterialsState.collectAsStateWithLifecycle()
  val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
  val profileSetupError by viewModel.profileSetupError.collectAsStateWithLifecycle()
  val materialOpenState by viewModel.materialOpenState.collectAsStateWithLifecycle()
  val examSessionState by viewModel.examSessionState.collectAsStateWithLifecycle()
  val appUpdateRelease by viewModel.appUpdateState.collectAsStateWithLifecycle()
  val isRefreshingEnrollment by viewModel.isRefreshingEnrollment.collectAsStateWithLifecycle()
  val courseCatalogEntries by viewModel.courseCatalogState.collectAsStateWithLifecycle()
  val freeCourses by viewModel.freeCoursesState.collectAsStateWithLifecycle()
  val serverLoginDates by viewModel.serverLoginDatesState.collectAsStateWithLifecycle()
  val serverCourseRequests by viewModel.serverCourseRequestsState.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showUpdateDialog by remember { mutableStateOf(false) }
  var autoStartUpdateDownload by remember { mutableStateOf(false) }
  var isCheckingUpdates by remember { mutableStateOf(false) }
  var showGlobalFocusTimer by remember { mutableStateOf(false) }
  var showDesignStudioDialog by remember { mutableStateOf(false) }
  var webRegistrationFreeCourse by remember { mutableStateOf<FreeCourse?>(null) }
  var dismissedUpdateKey by rememberSaveable { mutableStateOf("") }
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  if (showDesignStudioDialog) {
    PortalDesignStudioDialog(
      themePreference = themePreference,
      designConfig = designConfig,
      onSelectThemePreference = onSelectThemePreference,
      onUpdateDesignConfig = onUpdateDesignConfig,
      onDismiss = { showDesignStudioDialog = false },
    )
  }

  if (webRegistrationFreeCourse != null) {
    FreeCourseWebRegistrationDialog(
      course = webRegistrationFreeCourse!!,
      onDismiss = { webRegistrationFreeCourse = null },
    )
  }

  val userKey = profile.email.ifBlank { profile.uid }
  var quickFocusSessions by remember(userKey) {
    mutableIntStateOf(StudyPreferences.loadFocusSessions(context, userKey))
  }
  var quickFocusMinutes by remember(userKey) {
    mutableIntStateOf(StudyPreferences.loadFocusMinutes(context, userKey))
  }
  if (showGlobalFocusTimer) {
    StudyFocusTimerDialog(
      completedSessions = quickFocusSessions,
      completedMinutes = quickFocusMinutes,
      onSessionCompleted = { durationMinutes ->
        val (sessions, mins) = StudyPreferences.recordCompletedFocusSession(context, userKey, durationMinutes)
        quickFocusSessions = sessions
        quickFocusMinutes = mins
      },
      onDismiss = { showGlobalFocusTimer = false },
    )
  }

  val studentRecord = (studentRecordState as? UiState.Success)?.data
  val enrolledCourses = (enrolledCoursesState as? UiState.Success)?.data.orEmpty()
  val selectedCourse = enrolledCourses.firstOrNull { it.id == selectedCourseId }
  val isUpdateAvailable = appUpdateRelease?.isUpdateAvailable(BuildConfig.VERSION_CODE) == true

  LaunchedEffect(userKey, studentRecord?.id) {
    viewModel.syncDailyLoginStreak(context, studentRecord?.id.orEmpty())
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    val rel = appUpdateRelease
    if (granted && isUpdateAvailable && rel != null) {
      AppUpdateNotificationHelper.notifyUpdateAvailable(context, rel)
    }
  }

  val latestStudentRecord by rememberUpdatedState(studentRecord)
  val latestOnRefreshRole by rememberUpdatedState(onRefreshRole)
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAppUpdatesSilently(context)
        if (latestStudentRecord == null) {
          latestOnRefreshRole()
          viewModel.refreshEnrollmentFromServer()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    AppUpdateNotificationHelper.ensureChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !AppUpdateNotificationHelper.hasNotificationPermission(context)
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    while (true) {
      delay(5 * 60_000L)
      viewModel.refreshAppUpdatesSilently(context)
    }
  }

  LaunchedEffect(openUpdateRequestId, isUpdateAvailable) {
    if (openUpdateRequestId > 0 && isUpdateAvailable) {
      autoStartUpdateDownload = true
      showUpdateDialog = true
    }
  }

  LaunchedEffect(
    isUpdateAvailable,
    appUpdateRelease?.versionCode,
    appUpdateRelease?.publishedAtMillis,
    appUpdateRelease?.mandatory,
    appUpdateRelease?.downloadUrl,
  ) {
    val rel = appUpdateRelease
    if (isUpdateAvailable && rel != null) {
      AppUpdateNotificationHelper.notifyUpdateAvailable(context, rel)
      val releaseKey = "${rel.versionCode}_${rel.publishedAtMillis}"
      if (rel.mandatory || releaseKey != dismissedUpdateKey) {
        showUpdateDialog = true
      }
    }
  }

  // Tests tab stays COMPLETELY HIDDEN unless Staff or Super Admin has enabled Practice, Final, or Reexam access
  val hasTestAccess = studentRecord?.hasAnyTestPermission() == true

  LaunchedEffect(hasTestAccess) {
    if (!hasTestAccess && selectedTab == 2) {
      selectedTab = 0
    }
  }

  if (isUpdateAvailable && showUpdateDialog && appUpdateRelease != null && examSessionState is ExamSessionState.Idle) {
    val activeRelease = appUpdateRelease!!
    AppUpdatePromptDialog(
      release = activeRelease,
      currentVersionName = BuildConfig.VERSION_NAME,
      currentVersionCode = BuildConfig.VERSION_CODE,
      autoStartDownload = autoStartUpdateDownload,
      onDismiss = {
        dismissedUpdateKey = "${activeRelease.versionCode}_${activeRelease.publishedAtMillis}"
        autoStartUpdateDownload = false
        showUpdateDialog = false
      },
    )
  }

  // Automatically open 1st-time login profile setup popup when student logs in first time
  if (studentRecord != null && !studentRecord.profileCompleted) {
    FirstTimeProfileSetupDialog(
      student = studentRecord,
      isSaving = isSavingProfile,
      errorMessage = profileSetupError,
      onSubmit = { fullName, phone ->
        viewModel.completeProfileSetup(studentRecord.id, fullName, phone)
      },
    )
  }

  LaunchedEffect(materialOpenState) {
    if (materialOpenState is MaterialOpenState.Message) {
      snackbarHostState.showSnackbar((materialOpenState as MaterialOpenState.Message).text)
      viewModel.clearMaterialOpenState()
    }
  }

  when (val openState = materialOpenState) {
    is MaterialOpenState.PdfReady -> {
      PdfViewerDialog(
        material = openState.material,
        pdfFile = openState.file,
        onDismiss = { viewModel.clearMaterialOpenState() },
      )
    }
    is MaterialOpenState.DocumentPreviewReady -> {
      InAppDocumentPreviewDialog(
        material = openState.material,
        previewUrl = openState.previewUrl,
        onDismiss = { viewModel.clearMaterialOpenState() },
      )
    }
    else -> Unit
  }

  if (examSessionState !is ExamSessionState.Idle && studentRecord != null) {
    OnlineMcqExamDialog(
      examSessionState = examSessionState,
      onSelectAnswer = { qIdx, optIdx -> viewModel.selectAnswer(qIdx, optIdx) },
      onGoToQuestion = { qIdx -> viewModel.goToQuestion(qIdx) },
      onSubmitExam = { timedOut -> viewModel.submitExam(studentRecord, timedOut = timedOut) },
      onClose = { viewModel.closeExamSession() },
    )
  }

  if (selectedCourse != null) {
    BackHandler { viewModel.selectCourse(null) }
  }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  BackHandler(enabled = drawerState.isOpen) {
    coroutineScope.launch { drawerState.close() }
  }
  BackHandler(enabled = selectedCourse == null && !drawerState.isOpen && selectedTab != 0) {
    selectedTab = 0
  }
  val closeAndRun: (() -> Unit) -> Unit = { action ->
    coroutineScope.launch {
      drawerState.close()
      action()
    }
  }

  val studentSidebarCategories = remember(
    selectedTab,
    enrolledCourses.size,
    hasTestAccess,
    quickFocusSessions,
    isUpdateAvailable,
    tokens,
  ) {
    buildList {
      add(
        PortalDrawerCategory(
          title = "Learning",
          accentColor = tokens.tealAccent,
          items = listOf(
            PortalDrawerEntry(
              id = "stu_sb_courses",
              label = "My Courses",
              icon = Icons.Filled.MenuBook,
              selected = selectedTab == 0,
              badgeText = "${enrolledCourses.size}",
              testTag = "sidebar_item_courses",
              onClick = { closeAndRun { selectedTab = 0 } },
            ),
            PortalDrawerEntry(
              id = "stu_sb_focus",
              label = "Study Focus Timer",
              icon = Icons.Filled.Timer,
              badgeText = if (quickFocusSessions > 0) "$quickFocusSessions" else null,
              accentColor = tokens.amberAccent,
              testTag = "sidebar_item_focus",
              onClick = { closeAndRun { showGlobalFocusTimer = true } },
            ),
          ),
        )
      )
      if (hasTestAccess) {
        add(
          PortalDrawerCategory(
            title = "Assessments",
            accentColor = tokens.roseAccent,
            items = listOf(
              PortalDrawerEntry(
                id = "stu_sb_exams",
                label = "Online Exams",
                icon = Icons.Filled.Quiz,
                selected = selectedTab == 2,
                badgeText = "OPEN",
                testTag = "sidebar_item_exams",
                onClick = { closeAndRun { selectedTab = 2 } },
              ),
            ),
          )
        )
      }
      add(
        PortalDrawerCategory(
          title = "Account & App",
          accentColor = tokens.primaryAccent,
          items = listOf(
            PortalDrawerEntry(
              id = "stu_sb_design_studio",
              label = "Appearance & Layout",
              icon = Icons.Filled.Palette,
              accentColor = tokens.primaryAccent,
              testTag = "sidebar_item_design_studio",
              onClick = { closeAndRun { showDesignStudioDialog = true } },
            ),
            PortalDrawerEntry(
              id = "stu_sb_profile",
              label = "Profile & Check Update",
              icon = Icons.Filled.Person,
              selected = selectedTab == 1,
              badgeText = if (isUpdateAvailable) "New" else null,
              testTag = "sidebar_item_profile",
              onClick = { closeAndRun { selectedTab = 1 } },
            ),
            PortalDrawerEntry(
              id = "stu_sb_updates",
              label = "Check for Updates",
              icon = Icons.Filled.SystemUpdate,
              accentColor = tokens.cyanAccent,
              testTag = "sidebar_item_updates",
              onClick = {
                closeAndRun {
                  viewModel.checkForAppUpdates(
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    context = context,
                  ) { available, message, release ->
                    if (available && release != null) {
                      AppUpdateNotificationHelper.notifyUpdateAvailable(context, release, force = true)
                      showUpdateDialog = true
                    }
                    coroutineScope.launch {
                      snackbarHostState.showSnackbar(message)
                    }
                  }
                }
              },
            ),
            PortalDrawerEntry(
              id = "stu_sb_signout",
              label = "Sign Out",
              icon = Icons.AutoMirrored.Filled.Logout,
              isDanger = true,
              testTag = "sidebar_item_sign_out",
              onClick = { closeAndRun { onSignOut() } },
            ),
          ),
        )
      )
    }
  }

  AuroraBackground {
    ProvidePortalLayoutMetrics(modifier = Modifier.fillMaxSize()) { metrics ->
      val isExpanded = metrics.useNavigationRail

      ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selectedCourse == null,
        drawerContent = {
          PortalCategorizedDrawerSheet(
            userName = studentRecord?.fullName ?: profile.displayName,
            userEmail = profile.email,
            roleLabel = "Student Learner",
            categories = studentSidebarCategories,
          )
        },
      ) {
      Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          Column(modifier = Modifier.fillMaxWidth()) {
            TopAppBar(
              colors = TopAppBarDefaults.topAppBarColors(
                containerColor = tokens.glassSurfaceElevated,
                scrolledContainerColor = tokens.glassSurfaceElevated,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurface,
              ),
              title = {
                Column {
                  Text(
                    text = selectedCourse?.title ?: when (selectedTab) {
                      1 -> "Profile"
                      2 -> "Online Exams"
                      else -> "Learning Portal"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = selectedCourse?.let { "${it.code} • ${it.category}" }
                      ?: (studentRecord?.fullName ?: profile.displayName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              },
              navigationIcon = {
                if (selectedCourse != null) {
                  IconButton(onClick = { viewModel.selectCourse(null) }) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                      contentDescription = "Back to courses",
                    )
                  }
                } else {
                  IconButton(
                    onClick = { coroutineScope.launch { drawerState.open() } },
                    modifier = Modifier.testTag("portal_drawer_menu_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Menu,
                      contentDescription = "Open navigation sidebar",
                    )
                  }
                }
              },
              actions = {
                DesignStudioTopBarButton(
                  onClick = { showDesignStudioDialog = true },
                )
                ThemeToggleButton(
                  themePreference = themePreference,
                  onCycleTheme = onCycleTheme,
                )
                Spacer(Modifier.width(2.dp))
                val isProfileActive = selectedTab == 1
                IconButton(
                  onClick = { selectedTab = 1 },
                  modifier = Modifier.testTag("student_tab_profile"),
                ) {
                  Icon(
                    imageVector = if (isProfileActive) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = "My Profile & Check Update",
                    tint = when {
                      isUpdateAvailable -> tokens.successText
                      isProfileActive -> tokens.primaryAccent
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                  )
                }
              },
            )
            HorizontalDivider(thickness = 1.dp, color = tokens.glassBorder)
            if (!isExpanded && selectedCourse == null && designConfig.navLayout == PortalNavLayoutStyle.TOP_TABS) {
              val topItems = buildList {
                add(
                  PortalCurvedNavItem(
                    index = 0,
                    label = "Learn",
                    selectedIcon = Icons.Filled.MenuBook,
                    unselectedIcon = Icons.Outlined.MenuBook,
                    contentDescription = "My Courses & Study Notes",
                    testTag = "student_tab_courses",
                  )
                )
                if (hasTestAccess) {
                  add(
                    PortalCurvedNavItem(
                      index = 2,
                      label = "Exams",
                      selectedIcon = Icons.Filled.Quiz,
                      unselectedIcon = Icons.Outlined.Quiz,
                      contentDescription = "Practice & Final Online Exams",
                      testTag = "student_tab_tests",
                    )
                  )
                }
                add(
                  PortalCurvedNavItem(
                    index = 99,
                    label = "Focus",
                    selectedIcon = Icons.Filled.Timer,
                    unselectedIcon = Icons.Outlined.Timer,
                    contentDescription = "Study Focus Timer",
                    testTag = "student_tab_focus",
                  )
                )
              }
              PortalTopTabBar(
                items = topItems,
                selectedIndex = if (showGlobalFocusTimer) 99 else selectedTab,
                onSelect = { idx ->
                  if (idx == 99) showGlobalFocusTimer = true else selectedTab = idx
                },
              )
            }
          }
        },
        bottomBar = {
          if (!isExpanded && selectedCourse == null && designConfig.navLayout != PortalNavLayoutStyle.TOP_TABS) {
            val studentFlatItems = buildList {
              add(
                PortalCurvedNavItem(
                  index = 0,
                  label = "Learn",
                  selectedIcon = Icons.Filled.MenuBook,
                  unselectedIcon = Icons.Outlined.MenuBook,
                  contentDescription = "My Courses & Study Notes",
                  testTag = "student_tab_courses",
                )
              )
              if (hasTestAccess) {
                add(
                  PortalCurvedNavItem(
                    index = 2,
                    label = "Exams",
                    selectedIcon = Icons.Filled.Quiz,
                    unselectedIcon = Icons.Outlined.Quiz,
                    contentDescription = "Practice & Final Online Exams",
                    testTag = "student_tab_tests",
                  )
                )
              }
              add(
                PortalCurvedNavItem(
                  index = 99,
                  label = "Focus",
                  selectedIcon = Icons.Filled.Timer,
                  unselectedIcon = Icons.Outlined.Timer,
                  contentDescription = "Study Focus Timer",
                  testTag = if (hasTestAccess) "student_tab_focus" else "student_center_focus_fab",
                )
              )
            }
            when (designConfig.navLayout) {
              PortalNavLayoutStyle.FLOATING_PILL -> {
                PortalFloatingPillNavBar(
                  items = studentFlatItems,
                  selectedIndex = if (showGlobalFocusTimer) 99 else selectedTab,
                  onSelect = { idx ->
                    if (idx == 99) showGlobalFocusTimer = true else selectedTab = idx
                  },
                )
              }
              PortalNavLayoutStyle.CLASSIC_BAR -> {
                PortalClassicBottomBar(
                  items = studentFlatItems,
                  selectedIndex = if (showGlobalFocusTimer) 99 else selectedTab,
                  onSelect = { idx ->
                    if (idx == 99) showGlobalFocusTimer = true else selectedTab = idx
                  },
                )
              }
              PortalNavLayoutStyle.CURVED_DOCK -> {
                if (hasTestAccess) {
                  val leftItems = listOf(studentFlatItems.first())
                  val rightItems = listOf(studentFlatItems.last())
                  PortalCurvedBottomNavBar(
                    leftItems = leftItems,
                    rightItems = rightItems,
                    selectedIndex = if (showGlobalFocusTimer) 99 else selectedTab,
                    onSelect = { idx ->
                      if (idx == 99) showGlobalFocusTimer = true else selectedTab = idx
                    },
                    centerIcon = Icons.Filled.Quiz,
                    centerContentDescription = "Practice & Final Online Exams",
                    centerTag = "student_tab_tests",
                    onCenterClick = { selectedTab = 2 },
                    centerSelected = selectedTab == 2,
                    centerLabel = "Exams",
                  )
                } else {
                  PortalFloatingDock {
                    val navItemColors = NavigationBarItemDefaults.colors(
                      selectedIconColor = tokens.primaryAccent,
                      selectedTextColor = tokens.primaryAccent,
                      indicatorColor = tokens.primaryAccent.copy(alpha = if (tokens.isDark) 0.22f else 0.12f),
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NavigationBarItem(
                      selected = selectedTab == 0 && !showGlobalFocusTimer,
                      onClick = { selectedTab = 0 },
                      colors = navItemColors,
                      icon = {
                        Icon(
                          imageVector = if (selectedTab == 0 && !showGlobalFocusTimer) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                          contentDescription = "My Courses & Study Notes",
                        )
                      },
                      label = { Text("Learn", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                      modifier = Modifier.testTag("student_tab_courses"),
                    )
                    NavigationBarItem(
                      selected = showGlobalFocusTimer,
                      onClick = { showGlobalFocusTimer = true },
                      colors = navItemColors,
                      icon = {
                        Icon(
                          imageVector = if (showGlobalFocusTimer) Icons.Filled.Timer else Icons.Outlined.Timer,
                          contentDescription = "Study Focus Timer",
                        )
                      },
                      label = { Text("Focus", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                      modifier = Modifier.testTag("student_center_focus_fab"),
                    )
                  }
                }
              }
              PortalNavLayoutStyle.TOP_TABS -> Unit
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (isExpanded && selectedCourse == null) {
            val studentNavItems = buildList {
              add(
                StudentRoleNavItem(
                  index = 0,
                  label = "Learn",
                  railLabel = "Courses",
                  selectedIcon = Icons.Filled.MenuBook,
                  unselectedIcon = Icons.Outlined.MenuBook,
                  contentDescription = "My Courses & Study Notes",
                  testTag = "student_tab_courses",
                )
              )
              if (hasTestAccess) {
                add(
                  StudentRoleNavItem(
                    index = 2,
                    label = "Exams",
                    railLabel = "Online Tests",
                    selectedIcon = Icons.Filled.Quiz,
                    unselectedIcon = Icons.Outlined.Quiz,
                    contentDescription = "Practice & Final Online Exams",
                    testTag = "student_tab_tests",
                  )
                )
              }
              add(
                StudentRoleNavItem(
                  index = 1,
                  label = "Account",
                  railLabel = "Profile",
                  selectedIcon = Icons.Filled.Person,
                  unselectedIcon = Icons.Outlined.Person,
                  contentDescription = "My Profile & App Updates",
                  testTag = "student_tab_profile",
                )
              )
            }
            NavigationRail(
              containerColor = tokens.glassSurfaceElevated,
              contentColor = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.fillMaxHeight(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxHeight()
                  .verticalScroll(rememberScrollState())
                  .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                studentNavItems.forEach { navItem ->
                  val isSelected = selectedTab == navItem.index
                  NavigationRailItem(
                    selected = isSelected,
                    onClick = { selectedTab = navItem.index },
                    icon = {
                      Icon(
                        imageVector = if (isSelected) navItem.selectedIcon else navItem.unselectedIcon,
                        contentDescription = navItem.contentDescription,
                      )
                    },
                    label = {
                      Text(
                        text = navItem.railLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.testTag(navItem.testTag),
                  )
                }
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Column(
              modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            ) {
              if (materialOpenState is MaterialOpenState.Loading) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                      text = "Opening ${(materialOpenState as MaterialOpenState.Loading).title} in protected mode...",
                      style = MaterialTheme.typography.bodySmall,
                    )
                  }
                }
              }

              if (isUpdateAvailable && appUpdateRelease != null) {
                val activeRelease = appUpdateRelease!!
                AppUpdateNotificationBanner(
                  release = activeRelease,
                  currentVersionName = BuildConfig.VERSION_NAME,
                  onInstallClick = {
                    autoStartUpdateDownload = true
                    showUpdateDialog = true
                  },
                  onDetailsClick = {
                    autoStartUpdateDownload = false
                    showUpdateDialog = true
                  },
                )
              }

              AnimatedContent(
                targetState = (selectedCourse?.id ?: "TAB_$selectedTab"),
                transitionSpec = {
                  (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 18 })
                    .togetherWith(fadeOut(tween(160)))
                },
                label = "student_content_transition",
                modifier = Modifier.fillMaxSize(),
              ) { _ ->
                if (selectedCourse != null) {
                  val isLicenseBlocked = studentRecord?.isLicenseExpired() == true
                  val activeStudentId = studentRecord?.id.orEmpty()
                  StudentCourseMaterialsContent(
                    course = selectedCourse,
                    materialsState = materialsState,
                    isLicenseBlocked = isLicenseBlocked,
                    onOpenMaterial = { mat -> viewModel.openMaterial(context, mat, activeStudentId) },
                    onRefreshMaterials = { viewModel.refreshSelectedCourseMaterials() },
                  )
                } else {
                  when (selectedTab) {
                    0 -> StudentCoursesTab(
                      profile = profile,
                      studentRecordState = studentRecordState,
                      coursesState = enrolledCoursesState,
                      onCourseClick = { course -> viewModel.selectCourse(course.id) },
                      onNavigateToTab = { selectedTab = it },
                      isRefreshingAccess = isRefreshingEnrollment,
                      onRefreshRole = {
                        onRefreshRole()
                        viewModel.refreshEnrollmentFromServer { _, message ->
                          coroutineScope.launch {
                            snackbarHostState.showSnackbar(message)
                          }
                        }
                      },
                      courseCatalog = courseCatalogEntries,
                      freeCourses = freeCourses,
                      onRegisterFreeCourse = { freeCourse ->
                        webRegistrationFreeCourse = freeCourse
                      },
                      serverLoginDates = serverLoginDates,
                      serverCourseRequests = serverCourseRequests,
                      onRecordCheckIn = {
                        viewModel.syncDailyLoginStreak(context, studentRecord?.id.orEmpty())
                      },
                      onRequestSuggestedCourse = { suggestion, note, onResult ->
                        viewModel.requestCourseChoice(
                          context = context,
                          studentId = studentRecord?.id.orEmpty(),
                          suggestion = suggestion,
                          note = note,
                          onResult = onResult,
                        )
                      },
                      onShowMessage = { msg ->
                        coroutineScope.launch {
                          snackbarHostState.showSnackbar(msg)
                        }
                      },
                    )
                    2 -> {
                      val activeStudent = studentRecord
                      if (activeStudent != null && activeStudent.hasAnyTestPermission()) {
                        StudentTestsTab(
                          studentRecord = activeStudent,
                          courses = enrolledCourses,
                          onStartExam = { course, mode ->
                            viewModel.startExam(activeStudent, course, mode)
                          },
                        )
                      }
                    }
                    else -> StudentProfileTab(
                      profile = profile,
                      studentRecord = studentRecord,
                      assignedCourseCount = enrolledCourses.size,
                      appUpdateRelease = appUpdateRelease,
                      isCheckingUpdates = isCheckingUpdates,
                      isRefreshingAccess = isRefreshingEnrollment,
                      onRefreshRole = {
                        onRefreshRole()
                        viewModel.refreshEnrollmentFromServer { _, message ->
                          coroutineScope.launch {
                            snackbarHostState.showSnackbar(message)
                          }
                        }
                      },
                      onInstallUpdate = { _ ->
                        autoStartUpdateDownload = true
                        showUpdateDialog = true
                      },
                      onCheckUpdates = {
                        isCheckingUpdates = true
                        viewModel.checkForAppUpdates(
                          currentVersionCode = BuildConfig.VERSION_CODE,
                          currentVersionName = BuildConfig.VERSION_NAME,
                          context = context,
                        ) { available, message, release ->
                          isCheckingUpdates = false
                          if (available && release != null) {
                            AppUpdateNotificationHelper.notifyUpdateAvailable(context, release, force = true)
                            autoStartUpdateDownload = false
                            showUpdateDialog = true
                          }
                          coroutineScope.launch {
                            snackbarHostState.showSnackbar(message)
                          }
                        }
                      },
                      onSignOut = onSignOut,
                      themePreference = themePreference,
                      designConfig = designConfig,
                      onSelectThemePreference = onSelectThemePreference,
                      onUpdateDesignConfig = onUpdateDesignConfig,
                      onOpenDesignStudio = { showDesignStudioDialog = true },
                      onFeedbackMessage = { msg ->
                        coroutineScope.launch {
                          snackbarHostState.showSnackbar(msg)
                        }
                      },
                    )
                  }
                }
              }
            }
          }
        }
      }
      }
    }
  }
}

@Composable
internal fun StudentTestsTab(
  studentRecord: StudentRecord,
  courses: List<Course>,
  onStartExam: (Course, TestMode) -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val isLicenseBlocked = studentRecord.isLicenseExpired()
  var selectedExamCategory by remember { mutableStateOf("all") }

  val examCategoryTabs = remember(
    studentRecord.practiceTestEnabled,
    studentRecord.finalTestEnabled,
    studentRecord.reexamEnabled,
  ) {
    buildList {
      add(PortalCategoryTabItem("all", "All Exams", Icons.Filled.Dashboard, testTag = "exam_cat_all"))
      if (studentRecord.practiceTestEnabled) {
        add(PortalCategoryTabItem("practice", "Practice", Icons.Filled.Quiz, testTag = "exam_cat_practice"))
      }
      if (studentRecord.finalTestEnabled || studentRecord.reexamEnabled) {
        add(PortalCategoryTabItem("final", "Final & Reexam", Icons.Filled.FactCheck, testTag = "exam_cat_final"))
      }
    }
  }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("student_tests_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(if (metrics.isVeryCompactWidth) 8.dp else 14.dp),
  ) {
    item {
      GradientHeroBannerCard(
        accentColor = tokens.successText,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("pre_exam_best_wishes_banner"),
      ) {
        Column(
          modifier = Modifier.padding(
            horizontal = if (metrics.isVeryCompactWidth) 12.dp else 16.dp,
            vertical = if (metrics.isVeryCompactWidth) 10.dp else 14.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
            text = PortalWishesCatalog.examBestWishesGreeting(studentRecord.fullName),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text = "Read each question carefully before submitting.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.88f),
          )
        }
      }
    }

    item {
      PortalCategoryTabStrip(
        tabs = examCategoryTabs,
        selectedKey = selectedExamCategory,
        onSelect = { selectedExamCategory = it },
        modifier = Modifier.testTag("student_exam_category_tabs"),
      )
    }

    item {
      Surface(
          color = tokens.primaryAccentBg,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Security,
              contentDescription = null,
              tint = tokens.primaryAccent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Randomized Online MCQ Exams • Auto-Validated",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Medium,
              color = tokens.primaryAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (isLicenseBlocked) {
        item {
          Surface(
            color = tokens.dangerBg,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Your license has expired or is inactive. Contact your institute administrator to unlock online exams.",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.dangerText,
              modifier = Modifier.padding(14.dp),
            )
          }
        }
      }

      val visibleExamCourses = courses.filter { course ->
        val showPractice = (selectedExamCategory == "all" || selectedExamCategory == "practice") &&
          studentRecord.isCourseAllowedForTest(course.id, TestMode.PRACTICE)
        val showFinal = (selectedExamCategory == "all" || selectedExamCategory == "final") &&
          studentRecord.isCourseAllowedForTest(course.id, TestMode.FINAL)
        val showReexam = (selectedExamCategory == "all" || selectedExamCategory == "final") &&
          studentRecord.isCourseAllowedForTest(course.id, TestMode.REEXAM)
        showPractice || showFinal || showReexam
      }

      if (courses.isEmpty()) {
        item {
          TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "No courses assigned yet. Once assigned, your permitted Practice and Final exams will appear here.",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(18.dp),
            )
          }
        }
      } else if (visibleExamCourses.isEmpty()) {
        item {
          TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "No courses are currently selected for this exam. Ask Staff or Super Admin to select a course for you.",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(18.dp),
            )
          }
        }
      } else {
        items(visibleExamCourses, key = { "exam_course_${it.id}" }) { course ->
          val showPractice = (selectedExamCategory == "all" || selectedExamCategory == "practice") &&
            studentRecord.isCourseAllowedForTest(course.id, TestMode.PRACTICE)
          val showFinal = (selectedExamCategory == "all" || selectedExamCategory == "final") &&
            studentRecord.isCourseAllowedForTest(course.id, TestMode.FINAL)
          val showReexam = (selectedExamCategory == "all" || selectedExamCategory == "final") &&
            studentRecord.isCourseAllowedForTest(course.id, TestMode.REEXAM)

          if (showPractice || showFinal || showReexam) {
            AccentRailCard(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("student_exam_course_${course.id}"),
              accentColor = tokens.primaryAccent,
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(metrics.cardPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column {
                  Text(
                    text = "${course.code} • ${course.category}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }

                // Practice Test: shows question qty, timer, 1-time vs multi-times attempt counter
                if (showPractice) {
                  val practiceQty = studentRecord.effectiveQuestionCount(course.practiceQuestionCount, TestMode.PRACTICE)
                  val practiceTimeMin = studentRecord.timeLimitMinutesFor(TestMode.PRACTICE)
                  val attemptLabel = if (studentRecord.practiceAllowMultiple) {
                    "Multiple (${studentRecord.practiceAttemptsUsed} taken)"
                  } else {
                    "1 Time (${studentRecord.practiceAttemptsUsed}/1)"
                  }
                  val canStartPractice = !isLicenseBlocked && practiceQty > 0L && studentRecord.canTakePracticeExam()
                  ExamModeActionRow(
                    title = TestMode.PRACTICE.label,
                    questionCount = practiceQty,
                    timeLimitMinutes = practiceTimeMin,
                    extraBadge = attemptLabel,
                    badgeColor = tokens.warningBg,
                    badgeTextColor = tokens.warningText,
                    enabled = canStartPractice,
                    buttonTag = "start_practice_${course.id}",
                    buttonText = when {
                      practiceQty <= 0L -> "No Questions"
                      !studentRecord.canTakePracticeExam() -> "Attempt Used"
                      else -> "Start Test"
                    },
                    onStart = { onStartExam(course, TestMode.PRACTICE) },
                  )
                }

                // Final Completion Exam: shows question qty, timer, 1-attempt lock
                if (showFinal) {
                  val finalQty = studentRecord.effectiveQuestionCount(course.finalQuestionCount, TestMode.FINAL)
                  val finalTimeMin = studentRecord.timeLimitMinutesFor(TestMode.FINAL)
                  val finalAttemptLabel = "1 Attempt (${studentRecord.finalAttemptsUsed}/1)"
                  val canStartFinal = !isLicenseBlocked && finalQty > 0L && studentRecord.canTakeFinalExam()
                  ExamModeActionRow(
                    title = TestMode.FINAL.label,
                    questionCount = finalQty,
                    timeLimitMinutes = finalTimeMin,
                    extraBadge = finalAttemptLabel,
                    badgeColor = tokens.primaryAccentBg,
                    badgeTextColor = tokens.primaryAccent,
                    enabled = canStartFinal,
                    buttonTag = "start_final_${course.id}",
                    buttonText = when {
                      finalQty <= 0L -> "No Questions"
                      !studentRecord.canTakeFinalExam() -> "Completed"
                      else -> "Start Test"
                    },
                    onStart = { onStartExam(course, TestMode.FINAL) },
                  )
                }

                // Reexamination: visible when Admin or Staff grants Reexamination access
                if (showReexam) {
                  val reexamQty = studentRecord.effectiveQuestionCount(course.finalQuestionCount, TestMode.REEXAM)
                  val reexamTimeMin = studentRecord.timeLimitMinutesFor(TestMode.REEXAM)
                  ExamModeActionRow(
                    title = "Reexamination (Approved Retake)",
                    questionCount = reexamQty,
                    timeLimitMinutes = reexamTimeMin,
                    extraBadge = "Taken: ${studentRecord.reexamAttemptsUsed}x",
                    badgeColor = tokens.dangerBg,
                    badgeTextColor = tokens.dangerText,
                    enabled = !isLicenseBlocked && reexamQty > 0L && studentRecord.canTakeReexam(),
                    buttonTag = "start_reexam_${course.id}",
                    buttonText = if (reexamQty <= 0L) "No Questions" else "Start Reexam",
                    onStart = { onStartExam(course, TestMode.REEXAM) },
                  )
                }
              }
            }
          }
        }
      }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamModeActionRow(
  title: String,
  questionCount: Long,
  timeLimitMinutes: Int,
  badgeColor: Color,
  badgeTextColor: Color,
  enabled: Boolean,
  buttonTag: String,
  onStart: () -> Unit,
  extraBadge: String? = null,
  buttonText: String = if (questionCount <= 0L) "No Questions" else "Start Test",
) {
  val metrics = currentPortalLayoutMetrics()
  val tokens = LocalPortalGlassTokens.current
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    val infoColumn: @Composable (Modifier) -> Unit = { colModifier ->
      Column(
        modifier = colModifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(color = badgeColor, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = if (questionCount == 1L) "1 Question" else "$questionCount Questions",
              color = badgeTextColor,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = if (timeLimitMinutes > 0) "${timeLimitMinutes} min" else "Untimed",
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        if (!extraBadge.isNullOrBlank()) {
          Text(
            text = extraBadge,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }

    val startButton: @Composable (Modifier) -> Unit = { btnModifier ->
      DesignerSymbolButton(
        icon = if (enabled) Icons.Filled.PlayArrow else Icons.Filled.CheckCircle,
        contentDescription = "$title — $buttonText",
        onClick = onStart,
        enabled = enabled,
        accentColor = if (enabled) badgeTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
        filled = enabled,
        modifier = btnModifier.testTag(buttonTag),
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(if (metrics.isVeryCompactWidth) 10.dp else 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      infoColumn(Modifier.weight(1f))
      Spacer(Modifier.width(8.dp))
      startButton(Modifier)
    }
  }
}

@Composable
internal fun OnlineMcqExamDialog(
  examSessionState: ExamSessionState,
  onSelectAnswer: (questionIndex: Int, optionIndex: Int) -> Unit,
  onGoToQuestion: (Int) -> Unit,
  onSubmitExam: (timedOut: Boolean) -> Unit,
  onClose: () -> Unit,
) {
  var showExitConfirm by remember { mutableStateOf(false) }
  var showUnansweredConfirm by remember { mutableStateOf(false) }

  if (examSessionState is ExamSessionState.InProgress) {
    BackHandler {
      if (!examSessionState.isSubmitting) {
        showExitConfirm = true
      }
    }
  }

  if (showExitConfirm) {
    AlertDialog(
      onDismissRequest = { showExitConfirm = false },
      title = { Text("Leave Exam?") },
      text = {
        SecureDialogWindowFlag()
        Text("Your current answers are not submitted yet. Leave this exam session?")
      },
      confirmButton = {
        Button(
          onClick = {
            showExitConfirm = false
            onClose()
          }
        ) { Text("Leave") }
      },
      dismissButton = {
        TextButton(onClick = { showExitConfirm = false }) { Text("Continue Exam") }
      },
    )
  }

  if (showUnansweredConfirm) {
    AlertDialog(
      onDismissRequest = { showUnansweredConfirm = false },
      title = { Text("Submit Incomplete Exam?") },
      text = {
        SecureDialogWindowFlag()
        Text("You still have unanswered questions. Submit this exam to Faculty/Admin anyway?")
      },
      confirmButton = {
        Button(
          onClick = {
            showUnansweredConfirm = false
            onSubmitExam(false)
          }
        ) { Text("Submit Now") }
      },
      dismissButton = {
        TextButton(onClick = { showUnansweredConfirm = false }) { Text("Review Questions") }
      },
    )
  }

  Dialog(
    onDismissRequest = {
      if (examSessionState !is ExamSessionState.InProgress) onClose()
    },
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      dismissOnBackPress = examSessionState !is ExamSessionState.InProgress,
      dismissOnClickOutside = false,
      securePolicy = com.example.ui.components.currentDialogSecurePolicy(),
    ),
  ) {
    // Enforce FLAG_SECURE inside the exam dialog window as well
    SecureDialogWindowFlag()

    val tokens = LocalPortalGlassTokens.current
    val dialogMetrics = currentPortalLayoutMetrics()
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding()
        .padding(if (dialogMetrics.isVeryCompactWidth) 6.dp else 12.dp),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      when (examSessionState) {
        is ExamSessionState.Loading -> {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
          ) {
            ExamSessionSkeleton(
              title = "Preparing randomized ${examSessionState.testMode.label}...",
              wishText = PortalWishesCatalog.examBestWishesGreeting(),
            )
          }
        }
        is ExamSessionState.Error -> {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            StylishIconBadge(
              icon = Icons.Filled.WarningAmber,
              contentDescription = null,
              accentColor = MaterialTheme.colorScheme.error,
              style = IconBadgeStyle.RINGED_CIRCLE,
              size = 64.dp,
              iconSize = 32.dp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
              text = examSessionState.message,
              style = MaterialTheme.typography.bodyLarge,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            PortalPrimaryButton(onClick = onClose) { Text("Close", fontWeight = FontWeight.Bold) }
          }
        }
        is ExamSessionState.Submitted -> {
          val practiceReport = examSessionState.practiceReport
          if (examSessionState.testMode == TestMode.PRACTICE && practiceReport != null) {
            // Practice Exam ONLY: student can see score, attempt count, and correct answers
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                color = if (practiceReport.passed) tokens.successBg else tokens.warningBg,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = if (examSessionState.timedOut) {
                      "Practice Time Expired • Auto-Validated"
                    } else {
                      "Practice Exam Review • Attempt #${examSessionState.practiceAttemptNumber}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (practiceReport.passed) tokens.successText else tokens.warningText,
                  )
                  Text(
                    text = "${examSessionState.courseTitle} • Score: ${practiceReport.scorePercent}% (${practiceReport.correctAnswers}/${practiceReport.totalQuestions} Correct)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Wrong: ${practiceReport.wrongAnswers} • Skipped: ${practiceReport.unansweredCount} • Access Mode: ${
                      if (examSessionState.practiceAllowMultiple) "Multiple Attempts" else "1 Time Only"
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Text(
                text = "Your Answers & Answer Key",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )

              LazyColumn(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                itemsIndexed(practiceReport.reviewLines) { idx, line ->
                  val parts = line.split("|")
                  val status = parts.getOrNull(0).orEmpty()
                  val qText = parts.getOrNull(1).orEmpty()
                  val yourAns = parts.getOrNull(2).orEmpty()
                  val correctAns = parts.getOrNull(3).orEmpty()
                  val isOk = status == "OK"
                  val bg = if (isOk) tokens.successBg else tokens.dangerBg
                  val fg = if (isOk) tokens.successText else tokens.dangerText

                  Surface(
                    color = bg,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = "Q${idx + 1}. $qText",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = "Your Answer: $yourAns",
                        style = MaterialTheme.typography.bodySmall,
                        color = fg,
                        fontWeight = FontWeight.Medium,
                      )
                      if (!isOk) {
                        Text(
                          text = "Correct Answer: $correctAns",
                          style = MaterialTheme.typography.bodySmall,
                          color = tokens.successText,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                }
              }

              val examContext = LocalContext.current
              AdaptiveActionPair(
                spacing = 10.dp,
                primary = { actionModifier ->
                  PortalOutlinedActionButton(
                    onClick = {
                      PortalExportHelper.sharePracticeReportSummary(
                        context = examContext,
                        courseTitle = examSessionState.courseTitle,
                        attemptNumber = examSessionState.practiceAttemptNumber,
                        report = practiceReport,
                      )
                    },
                    accentColor = tokens.primaryAccent,
                    modifier = actionModifier.testTag("share_practice_report_button"),
                  ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Score")
                  }
                },
                secondary = { actionModifier ->
                  PortalPrimaryButton(
                    onClick = onClose,
                    accentColor = tokens.primaryButtonBg,
                    modifier = actionModifier.testTag("exam_done_button"),
                  ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                  }
                },
              )
            }
          } else {
            // Final Completion Exam & Reexamination: strictly submission confirmation only (no scores shown)
            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              StylishIconBadge(
                icon = Icons.Filled.CheckCircle,
                contentDescription = "Submitted",
                accentColor = tokens.successText,
                style = IconBadgeStyle.RINGED_CIRCLE,
                size = 76.dp,
                iconSize = 40.dp,
              )
              Spacer(Modifier.height(16.dp))
              Text(
                text = if (examSessionState.timedOut) {
                  "Time Expired — Auto-Submitted"
                } else {
                  "Assessment Submitted & Auto-Validated"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = if (examSessionState.timedOut) {
                  "The timer reached 00:00. Your ${examSessionState.testMode.label} for ${examSessionState.courseTitle} was automatically submitted and validated."
                } else {
                  "Your ${examSessionState.testMode.label} for ${examSessionState.courseTitle} has been submitted and automatically validated."
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = "Final Exam and Reexamination scores are reviewed exclusively by Institute Staff and Super Admin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(24.dp))
              PortalPrimaryButton(
                onClick = onClose,
                accentColor = tokens.primaryButtonBg,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("exam_done_button"),
              ) {
                Text("Done", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
        is ExamSessionState.InProgress -> {
          var elapsedSeconds by remember(examSessionState.startedAtMillis) { mutableLongStateOf(0L) }
          var autoSubmitted by remember(examSessionState.startedAtMillis) { mutableStateOf(false) }
          val timeLimitSeconds = examSessionState.timeLimitMinutes * 60L
          val latestOnSubmit by rememberUpdatedState(onSubmitExam)

          LaunchedEffect(examSessionState.startedAtMillis, timeLimitSeconds) {
            while (true) {
              val elapsed = ((System.currentTimeMillis() - examSessionState.startedAtMillis) / 1000L)
                .coerceAtLeast(0L)
              elapsedSeconds = elapsed
              if (timeLimitSeconds > 0L && elapsed >= timeLimitSeconds && !autoSubmitted && !examSessionState.isSubmitting) {
                autoSubmitted = true
                latestOnSubmit(true)
                break
              }
              delay(1000L)
            }
          }

          val isCountdown = timeLimitSeconds > 0L
          val displaySeconds = if (isCountdown) {
            (timeLimitSeconds - elapsedSeconds).coerceAtLeast(0L)
          } else {
            elapsedSeconds
          }
          val isLowTime = isCountdown && displaySeconds <= 60L
          val animatedTimeBar by animateFloatAsState(
            targetValue = if (isCountdown && timeLimitSeconds > 0L) {
              (displaySeconds.toFloat() / timeLimitSeconds.toFloat()).coerceIn(0f, 1f)
            } else {
              1f
            },
            animationSpec = tween(durationMillis = 750),
            label = "exam_time_bar",
          )

          val currentItem = examSessionState.questions[examSessionState.currentIndex]
          val chosenIndex = examSessionState.selectedAnswers[examSessionState.currentIndex]
          val optionLabels = listOf("A", "B", "C", "D")
          val totalCount = examSessionState.questions.size
          val answeredCount = examSessionState.selectedAnswers.size

          Column(modifier = Modifier.fillMaxSize()) {
            // Header with Animated Circular Timer & All the Best Wish
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${examSessionState.course.code} • ${examSessionState.testMode.label}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "$answeredCount / $totalCount answered",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "🍀 All the Best!",
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.successText,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.testTag("exam_dialog_best_wishes"),
                )
              }
              AnimatedExamTimer(
                displaySeconds = displaySeconds,
                totalLimitSeconds = timeLimitSeconds,
                isCountdown = isCountdown,
              )
              Spacer(Modifier.width(4.dp))
              IconButton(
                onClick = { if (!examSessionState.isSubmitting) showExitConfirm = true },
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Close exam")
              }
            }

            if (isCountdown) {
              LinearProgressIndicator(
                progress = { animatedTimeBar },
                color = if (isLowTime) tokens.dangerText else tokens.primaryAccent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(4.dp),
              )
            }

            LinearProgressIndicator(
              progress = { (examSessionState.currentIndex + 1).toFloat() / totalCount.coerceAtLeast(1) },
              modifier = Modifier.fillMaxWidth(),
            )

            // Quick question pills
            val isPracticeMode = examSessionState.testMode == TestMode.PRACTICE
            val revealPracticeAnswer = isPracticeMode && chosenIndex != null

            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              itemsIndexed(examSessionState.questions) { idx, qItem ->
                val isCurrent = idx == examSessionState.currentIndex
                val ansForIdx = examSessionState.selectedAnswers[idx]
                val isAnswered = ansForIdx != null
                val isPracticeWrong = isPracticeMode && isAnswered && ansForIdx != qItem.correctShuffledIndex
                Surface(
                  onClick = { onGoToQuestion(idx) },
                  shape = RoundedCornerShape(10.dp),
                  color = when {
                    isCurrent -> MaterialTheme.colorScheme.primary
                    isPracticeWrong -> tokens.dangerBg
                    isAnswered -> tokens.successBg
                    else -> MaterialTheme.colorScheme.surfaceVariant
                  },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "${idx + 1}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = when {
                        isCurrent -> MaterialTheme.colorScheme.onPrimary
                        isPracticeWrong -> tokens.dangerText
                        isAnswered -> tokens.successText
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                      },
                    )
                  }
                }
              }
            }

            // Question Body & Shuffled Choices
            Column(
              modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = "Question ${examSessionState.currentIndex + 1} of $totalCount",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = currentItem.questionText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )

              currentItem.shuffledOptions.forEachIndexed { optIdx, optionText ->
                val selected = chosenIndex == optIdx
                val isCorrectOption = optIdx == currentItem.correctShuffledIndex
                val isWrongSelected = revealPracticeAnswer && selected && !isCorrectOption
                val isCorrectRevealed = revealPracticeAnswer && isCorrectOption

                val optionBg = when {
                  isCorrectRevealed -> tokens.successBg
                  isWrongSelected -> tokens.dangerBg
                  selected -> MaterialTheme.colorScheme.primaryContainer
                  else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
                val optionBorder = when {
                  isCorrectRevealed -> BorderStroke(1.5.dp, tokens.successText)
                  isWrongSelected -> BorderStroke(1.5.dp, tokens.dangerText)
                  else -> null
                }
                val optionClickable = !examSessionState.isSubmitting && !revealPracticeAnswer

                Surface(
                  shape = MaterialTheme.shapes.medium,
                  color = optionBg,
                  border = optionBorder,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = optionClickable) {
                      onSelectAnswer(examSessionState.currentIndex, optIdx)
                    }
                    .testTag("exam_option_${examSessionState.currentIndex}_$optIdx"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    RadioButton(
                      selected = selected,
                      enabled = optionClickable,
                      onClick = {
                        if (optionClickable) {
                          onSelectAnswer(examSessionState.currentIndex, optIdx)
                        }
                      },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                      text = "${optionLabels.getOrElse(optIdx) { "${optIdx + 1}" }}. $optionText",
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = if (selected || isCorrectRevealed) FontWeight.SemiBold else FontWeight.Normal,
                      color = when {
                        isCorrectRevealed -> tokens.successText
                        isWrongSelected -> tokens.dangerText
                        else -> MaterialTheme.colorScheme.onSurface
                      },
                      modifier = Modifier.weight(1f),
                    )
                    if (isCorrectRevealed) {
                      Spacer(Modifier.width(6.dp))
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Correct Answer",
                        tint = tokens.successText,
                        modifier = Modifier.size(20.dp),
                      )
                    } else if (isWrongSelected) {
                      Spacer(Modifier.width(6.dp))
                      Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Incorrect Selection",
                        tint = tokens.dangerText,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }
              }

              // Practice Test ONLY: Reveal the correct answer immediately for every question once answered
              if (revealPracticeAnswer) {
                val answeredCorrectly = chosenIndex == currentItem.correctShuffledIndex
                val correctLabel = optionLabels.getOrElse(currentItem.correctShuffledIndex) {
                  "${currentItem.correctShuffledIndex + 1}"
                }
                val correctOptionText = currentItem.shuffledOptions.getOrNull(currentItem.correctShuffledIndex).orEmpty()
                Surface(
                  color = if (answeredCorrectly) tokens.successBg else tokens.dangerBg,
                  border = BorderStroke(
                    1.dp,
                    if (answeredCorrectly) tokens.successText else tokens.dangerText,
                  ),
                  shape = MaterialTheme.shapes.medium,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_answer_reveal_banner"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = if (answeredCorrectly) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                      contentDescription = null,
                      tint = if (answeredCorrectly) tokens.successText else tokens.dangerText,
                      modifier = Modifier.size(22.dp),
                    )
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Text(
                        text = if (answeredCorrectly) "Correct Answer!" else "Incorrect Answer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (answeredCorrectly) tokens.successText else tokens.dangerText,
                      )
                      Text(
                        text = "Correct Answer: $correctLabel. $correctOptionText",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.successText,
                      )
                    }
                  }
                }
              }
            }

            HorizontalDivider()

            // Footer Navigation
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(if (dialogMetrics.isVeryCompactWidth) 10.dp else 14.dp),
            ) {
              AdaptiveActionPair(
                spacing = 10.dp,
                primary = { actionModifier ->
                  PortalOutlinedActionButton(
                    onClick = { onGoToQuestion(examSessionState.currentIndex - 1) },
                    enabled = examSessionState.currentIndex > 0 && !examSessionState.isSubmitting,
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = actionModifier,
                  ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                    Text("Previous")
                  }
                },
                secondary = { actionModifier ->
                  if (examSessionState.currentIndex < totalCount - 1) {
                    PortalPrimaryButton(
                      onClick = { onGoToQuestion(examSessionState.currentIndex + 1) },
                      enabled = !examSessionState.isSubmitting,
                      accentColor = tokens.primaryButtonBg,
                      modifier = actionModifier,
                    ) {
                      Text("Next", fontWeight = FontWeight.Bold)
                      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                  } else {
                    PortalPrimaryButton(
                      onClick = {
                        if (answeredCount < totalCount) {
                          showUnansweredConfirm = true
                        } else {
                          onSubmitExam(false)
                        }
                      },
                      enabled = !examSessionState.isSubmitting,
                      accentColor = tokens.successButtonBg,
                      modifier = actionModifier.testTag("submit_exam_button"),
                    ) {
                      if (examSessionState.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                      }
                      Text("Submit Exam", fontWeight = FontWeight.Bold)
                    }
                  }
                },
              )
            }
          }
        }
        ExamSessionState.Idle -> Unit
      }
    }
  }
}

@Composable
private fun FirstTimeProfileSetupDialog(
  student: StudentRecord,
  isSaving: Boolean,
  errorMessage: String?,
  onSubmit: (fullName: String, phone: String) -> Unit,
) {
  var fullName by remember(student.id) { mutableStateOf(student.fullName) }
  var phone by remember(student.id) { mutableStateOf(student.phone) }
  var localError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    icon = {
      InitialsMonogram(
        name = fullName.ifBlank { student.fullName },
        size = 56.dp,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.profile_setup_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody {
        Text(
          text = stringResource(R.string.profile_setup_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "Enrollment: ${student.enrollmentNumber} • ${student.batchName.ifBlank { "General Batch" }}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = student.email,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        OutlinedTextField(
          value = fullName,
          onValueChange = {
            fullName = it
            localError = null
          },
          label = { Text("Full Name") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("first_login_name_input"),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = {
            phone = it
            localError = null
          },
          label = { Text("Contact Phone Number") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("first_login_phone_input"),
        )
        val shownError = localError ?: errorMessage
        if (!shownError.isNullOrBlank()) {
          Text(
            text = shownError,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (fullName.trim().length < 2) {
            localError = "Please enter your full name (at least 2 characters)."
          } else {
            onSubmit(fullName.trim(), phone.trim())
          }
        },
        enabled = !isSaving,
        modifier = Modifier.testTag("complete_profile_setup_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Spacer(Modifier.width(8.dp))
        }
        Text("Save & Continue")
      }
    },
  )
}

@Composable
internal fun StudentCoursesTab(
  profile: UserProfile,
  studentRecordState: UiState<StudentRecord?>,
  coursesState: UiState<List<Course>>,
  onCourseClick: (Course) -> Unit,
  onNavigateToTab: (Int) -> Unit = {},
  isRefreshingAccess: Boolean = false,
  onRefreshRole: () -> Unit = {},
  courseCatalog: List<CourseCatalogEntry> = emptyList(),
  freeCourses: List<FreeCourse> = emptyList(),
  onRegisterFreeCourse: (FreeCourse) -> Unit = {},
  serverLoginDates: Set<String> = emptySet(),
  serverCourseRequests: List<CourseRequestRecord> = emptyList(),
  onRecordCheckIn: () -> Unit = {},
  onRequestSuggestedCourse: (CourseSuggestion, String, (Boolean, String) -> Unit) -> Unit = { _, _, cb ->
    cb(true, "Saved your course choice.")
  },
  onShowMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val tokens = LocalPortalGlassTokens.current
  val userKey = profile.email.ifBlank { profile.uid }
  val studentData = (studentRecordState as? UiState.Success)?.data
  val enrolledList = (coursesState as? UiState.Success)?.data.orEmpty()
  var selectedViewCategory by remember { mutableStateOf("all") }
  var selectedCategory by remember { mutableStateOf("All") }
  var bookmarkedCourseIds by remember(userKey) {
    mutableStateOf(StudyPreferences.loadBookmarkedCourses(context, userKey))
  }
  var focusSessionsCompleted by remember(userKey) {
    mutableIntStateOf(StudyPreferences.loadFocusSessions(context, userKey))
  }
  var focusMinutesCompleted by remember(userKey) {
    mutableIntStateOf(StudyPreferences.loadFocusMinutes(context, userKey))
  }
  var localLoginDates by remember(userKey) {
    mutableStateOf(StudyPreferences.loadLoginDates(context, userKey))
  }
  var localBestStreak by remember(userKey) {
    mutableIntStateOf(StudyPreferences.loadBestStreak(context, userKey))
  }
  var localRequestedCourseIds by remember(userKey) {
    mutableStateOf(StudyPreferences.loadRequestedCourseIds(context, userKey))
  }
  var pendingChoiceSuggestion by remember { mutableStateOf<CourseSuggestion?>(null) }
  var isSubmittingCourseChoice by remember { mutableStateOf(false) }
  var showFocusTimerDialog by remember { mutableStateOf(false) }

  LaunchedEffect(serverLoginDates) {
    if (serverLoginDates.isNotEmpty()) {
      localLoginDates = localLoginDates + serverLoginDates
    }
  }

  val handleCheckIn: () -> Unit = {
    val (dates, best) = StudyPreferences.recordLoginDate(context, userKey)
    localLoginDates = dates + serverLoginDates
    localBestStreak = maxOf(localBestStreak, best)
    onRecordCheckIn()
    onShowMessage("Today's login strike recorded! Streak: ${maxOf(1, localBestStreak)} day(s).")
  }

  val mergedLoginDates = remember(localLoginDates, serverLoginDates) {
    localLoginDates + serverLoginDates
  }
  val requestedIds = remember(localRequestedCourseIds, serverCourseRequests) {
    localRequestedCourseIds + serverCourseRequests.map { it.courseId }.filter { it.isNotBlank() }
  }
  val requestedTitles = remember(serverCourseRequests) {
    serverCourseRequests.map { it.courseTitle.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
  }
  val courseSuggestions = remember(courseCatalog, enrolledList, requestedIds, requestedTitles) {
    StudentEngagementEngine.buildCourseSuggestions(
      catalogEntries = courseCatalog,
      enrolledCourses = enrolledList,
      requestedCourseIds = requestedIds,
      requestedCourseTitles = requestedTitles,
    )
  }
  val streakSummary = remember(
    mergedLoginDates,
    localBestStreak,
    focusSessionsCompleted,
    focusMinutesCompleted,
    enrolledList.size,
    requestedIds.size,
    studentData,
    courseSuggestions.isNotEmpty(),
  ) {
    StudentEngagementEngine.computeStreakSummary(
      loginDateKeys = mergedLoginDates,
      savedBestStreak = localBestStreak,
      focusSessionsCompleted = focusSessionsCompleted,
      focusMinutesCompleted = focusMinutesCompleted,
      enrolledCoursesCount = enrolledList.size,
      requestedCoursesCount = requestedIds.size,
      studentRecord = studentData,
      hasSuggestedCourses = courseSuggestions.isNotEmpty(),
    )
  }

  pendingChoiceSuggestion?.let { chosen ->
    ChooseCourseRequestDialog(
      suggestion = chosen,
      isSubmitting = isSubmittingCourseChoice,
      onConfirm = { note ->
        isSubmittingCourseChoice = true
        onRequestSuggestedCourse(chosen, note) { ok, msg ->
          isSubmittingCourseChoice = false
          if (ok) {
            localRequestedCourseIds = StudyPreferences.recordRequestedCourseId(context, userKey, chosen.courseId)
            pendingChoiceSuggestion = null
          }
          onShowMessage(msg)
        }
      },
      onDismiss = {
        if (!isSubmittingCourseChoice) pendingChoiceSuggestion = null
      },
    )
  }

  if (showFocusTimerDialog) {
    StudyFocusTimerDialog(
      completedSessions = focusSessionsCompleted,
      completedMinutes = focusMinutesCompleted,
      onSessionCompleted = { durationMinutes ->
        val (sessions, mins) = StudyPreferences.recordCompletedFocusSession(context, userKey, durationMinutes)
        focusSessionsCompleted = sessions
        focusMinutesCompleted = mins
      },
      onDismiss = { showFocusTimerDialog = false },
    )
  }

  val activeBookmarkCount = remember(enrolledList, bookmarkedCourseIds) {
    enrolledList.count { it.id in bookmarkedCourseIds }
  }

  val visibleFreeCourses = remember(freeCourses) {
    freeCourses.filterNot { it.blocked }
  }
  val openFreeCoursesCount = remember(visibleFreeCourses) {
    visibleFreeCourses.count { it.canRegister() }
  }

  val viewCategoryTabs = remember(enrolledList.size, openFreeCoursesCount) {
    listOf(
      PortalCategoryTabItem("all", "Overview", Icons.Filled.Dashboard, testTag = "student_view_cat_all"),
      PortalCategoryTabItem("courses", "Courses", Icons.Filled.MenuBook, badgeCount = enrolledList.size, testTag = "student_view_cat_courses"),
      PortalCategoryTabItem("free", "Free Online", Icons.Filled.Language, badgeCount = openFreeCoursesCount, testTag = "student_view_cat_free"),
      PortalCategoryTabItem("focus", "Focus", Icons.Filled.SelfImprovement, testTag = "student_view_cat_focus"),
    )
  }

  val categories = remember(enrolledList, activeBookmarkCount) {
    buildList {
      add("All")
      if (activeBookmarkCount > 0) add("★ Saved")
      addAll(enrolledList.map { it.category.trim().ifBlank { "General" } }.distinct().sorted())
    }
  }
  LaunchedEffect(categories) {
    if (selectedCategory !in categories) selectedCategory = "All"
  }

  val categoryCounts = remember(enrolledList) {
    enrolledList.groupingBy { it.category.trim().ifBlank { "General" } }.eachCount()
  }
  val subjectCategoryTabs = remember(categories, enrolledList.size, activeBookmarkCount, categoryCounts) {
    categories.map { cat ->
      val count = when (cat) {
        "All" -> enrolledList.size
        "★ Saved" -> activeBookmarkCount
        else -> categoryCounts[cat] ?: 0
      }
      val icon = when (cat) {
        "All" -> Icons.Filled.Dashboard
        "★ Saved" -> Icons.Filled.Bookmark
        else -> Icons.Filled.MenuBook
      }
      PortalCategoryTabItem(key = cat, label = cat, icon = icon, badgeCount = count)
    }
  }

  val groupedCourses = remember(enrolledList, selectedCategory, bookmarkedCourseIds) {
    enrolledList
      .filter { course ->
        when (selectedCategory) {
          "All" -> true
          "★ Saved" -> course.id in bookmarkedCourseIds
          else -> course.category.trim().ifBlank { "General" }.equals(selectedCategory, ignoreCase = true)
        }
      }
      .groupBy { it.category.trim().ifBlank { "General" } }
      .toSortedMap(String.CASE_INSENSITIVE_ORDER)
  }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("student_courses_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(if (metrics.isVeryCompactWidth) 6.dp else 14.dp),
  ) {
    item {
      WelcomeAchievementBanner(
        userName = studentData?.fullName ?: profile.displayName,
        roleLabel = "Student Learner",
      )
    }

    item {
      PortalCategoryTabStrip(
        tabs = viewCategoryTabs,
        selectedKey = selectedViewCategory,
        onSelect = { selectedViewCategory = it },
        modifier = Modifier.testTag("student_view_category_tabs"),
      )
    }

    if (selectedViewCategory == "all" || selectedViewCategory == "focus") {
      item {
        StudentStudyHubCard(
          studentRecord = studentData,
          enrolledCount = enrolledList.size,
          bookmarkedCount = activeBookmarkCount,
          focusSessionsCompleted = focusSessionsCompleted,
          focusMinutesCompleted = focusMinutesCompleted,
          onOpenFocusTimer = { showFocusTimerDialog = true },
        )
      }

      if (selectedViewCategory == "focus") {
        item(key = "student_login_streak_focus_section") {
          StudentLoginStreakCard(
            summary = streakSummary,
            onCheckInNow = handleCheckIn,
            onImprovementAction = { actionType ->
              when (actionType) {
                ImprovementActionType.DAILY_CHECK_IN -> handleCheckIn()
                ImprovementActionType.FOCUS_TIMER -> showFocusTimerDialog = true
                ImprovementActionType.TAKE_PRACTICE -> {
                  if (studentData?.hasAnyTestPermission() == true) {
                    onNavigateToTab(2)
                  } else {
                    onShowMessage("Ask your Staff or Admin to enable Practice Tests for your account.")
                  }
                }
                ImprovementActionType.EXPLORE_COURSES -> selectedViewCategory = "courses"
              }
            },
          )
        }
      }

      when (studentRecordState) {
        UiState.Loading -> {
          item {
            DashboardMetricsSkeleton()
          }
        }
        is UiState.Error -> {
          item {
            ErrorBannerCard(studentRecordState.message)
          }
        }
        is UiState.Success -> {
          val student = studentRecordState.data
          if (student == null) {
            item {
              PendingEnrollmentCard(
                email = profile.email,
                isRefreshing = isRefreshingAccess,
                onRefreshRole = onRefreshRole,
              )
            }
          } else {
            item {
              StudentLicenseCard(student = student)
            }
          }
        }
      }
    }

    if (selectedViewCategory == "all" || selectedViewCategory == "courses") {
      item {
        Text(
          text = "My Assigned Courses",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      if (categories.size > 1) {
        item {
          PortalCategoryTabStrip(
            tabs = subjectCategoryTabs,
            selectedKey = selectedCategory,
            onSelect = { selectedCategory = it },
            modifier = Modifier.testTag("student_course_category_chips"),
          )
        }
      }

      when (coursesState) {
        UiState.Loading -> {
          item {
            CourseListSkeleton(count = 3)
          }
        }
        is UiState.Error -> {
          item { ErrorBannerCard(coursesState.message) }
        }
        is UiState.Success -> {
          if (enrolledList.isEmpty()) {
            item {
              TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Image(
                    painter = painterResource(id = R.drawable.img_empty_courses),
                    contentDescription = "No assigned courses yet",
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(160.dp)
                      .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop,
                  )
                  Text(
                    text = "No Courses Assigned Yet",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = "Your enrolled courses will appear here as soon as the institute administrator assigns them to your email.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          } else {
            groupedCourses.forEach { (category, catCourses) ->
              item(key = "student_cat_$category") {
                CategorySectionHeader(category = category, count = catCourses.size)
              }
              items(catCourses, key = { it.id }) { course ->
                val isBookmarked = course.id in bookmarkedCourseIds
                CourseSummaryCard(
                  course = course,
                  onClick = { onCourseClick(course) },
                  modifier = Modifier.testTag("student_course_${course.id}"),
                  trailingContent = {
                    IconButton(
                      onClick = {
                        bookmarkedCourseIds = StudyPreferences.toggleBookmarkedCourse(context, userKey, course.id)
                      },
                      modifier = Modifier.testTag("bookmark_course_${course.id}"),
                    ) {
                      Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark course",
                        tint = if (isBookmarked) tokens.warningText else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  },
                )
              }
            }
          }
        }
      }

      if (visibleFreeCourses.isNotEmpty()) {
        item(key = "student_free_courses_hdr_inline") {
          StudentFreeCoursesSectionHeader(
            openCount = openFreeCoursesCount,
            totalCount = visibleFreeCourses.size,
          )
        }
        items(visibleFreeCourses, key = { "student_free_course_${it.id}" }) { freeCourse ->
          FreeCourseCard(
            course = freeCourse,
            isSuperAdmin = false,
            onRegisterInApp = onRegisterFreeCourse,
          )
        }
      }

      if (courseSuggestions.isNotEmpty()) {
        item(key = "suggested_courses_block") {
          SuggestedCoursesSection(
            suggestions = courseSuggestions,
            onChooseCourse = { suggestion -> pendingChoiceSuggestion = suggestion },
          )
        }
      }
    }

    if (selectedViewCategory == "free") {
      item(key = "student_free_courses_hdr_tab") {
        StudentFreeCoursesSectionHeader(
          openCount = openFreeCoursesCount,
          totalCount = visibleFreeCourses.size,
        )
      }
      if (visibleFreeCourses.isEmpty()) {
        item(key = "student_free_courses_empty") {
          TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StylishIconBadge(
                icon = Icons.Filled.Language,
                contentDescription = null,
                accentColor = tokens.tealAccent,
                size = 48.dp,
                iconSize = 24.dp,
              )
              Text(
                text = "No Free Online Courses Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "When your Admin posts free online courses with registration links, they will appear right here so you can register inside the app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        items(visibleFreeCourses, key = { "student_free_tab_course_${it.id}" }) { freeCourse ->
          FreeCourseCard(
            course = freeCourse,
            isSuperAdmin = false,
            onRegisterInApp = onRegisterFreeCourse,
          )
        }
      }
    }

    if (selectedViewCategory == "all") {
      item(key = "student_login_streak_section") {
        StudentLoginStreakCard(
          summary = streakSummary,
          onCheckInNow = handleCheckIn,
          onImprovementAction = { actionType ->
            when (actionType) {
              ImprovementActionType.DAILY_CHECK_IN -> handleCheckIn()
              ImprovementActionType.FOCUS_TIMER -> showFocusTimerDialog = true
              ImprovementActionType.TAKE_PRACTICE -> {
                if (studentData?.hasAnyTestPermission() == true) {
                  onNavigateToTab(2)
                } else {
                  onShowMessage("Ask your Staff or Admin to enable Practice Tests for your account.")
                }
              }
              ImprovementActionType.EXPLORE_COURSES -> selectedViewCategory = "courses"
            }
          },
        )
      }
    }
  }
}

@Composable
private fun StudentCourseMaterialsContent(
  course: Course,
  materialsState: UiState<List<CourseMaterial>>,
  isLicenseBlocked: Boolean,
  onOpenMaterial: (CourseMaterial) -> Unit,
  onRefreshMaterials: () -> Unit = {},
) {
  val tokens = LocalPortalGlassTokens.current
  var selectedFolderTab by remember(course.id) { mutableStateOf("ALL") }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding(),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      GradientHeroBannerCard(
        accentColor = tokens.primaryAccent,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "${course.code} • ${course.category}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f),
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = course.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          if (course.description.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
              text = course.description,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.88f),
            )
          }
        }
      }
    }

    item {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "View-Only Protected Mode • Screenshots, Downloads & Document Sharing Disabled",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (isLicenseBlocked) {
      item {
        Surface(
          color = tokens.dangerBg,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = tokens.dangerText,
            )
            Text(
              text = "Your subscription license has expired or is inactive. Contact your institute administrator to extend your license and unlock course files.",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.dangerText,
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Study Materials (PDF Notes, PPT, DOCX)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = onRefreshMaterials,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("refresh_course_materials_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "Refresh course materials",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    when (materialsState) {
      UiState.Loading -> {
        item {
          MaterialListSkeleton(count = 4)
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(materialsState.message) }
      }
      is UiState.Success -> {
        val materials = materialsState.data
        if (materials.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                StylishIconBadge(
                  icon = Icons.Filled.FolderOpen,
                  contentDescription = null,
                  accentColor = tokens.primaryAccent,
                  style = IconBadgeStyle.OUTLINED_GEM,
                  size = 40.dp,
                  iconSize = 20.dp,
                )
                Text(
                  text = "No PDF notes or PPT slides have been uploaded to this course yet.",
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
        } else {
          val groupedFolders = materials.groupBy {
            it.folderPathLabel().ifBlank { "Course Root" }
          }
          if (groupedFolders.size > 1) {
            val folderTabs = listOf(
              PortalCategoryTabItem("ALL", "All Folders", Icons.Filled.Folder, badgeCount = materials.size)
            ) + groupedFolders.map { (folderLabel, list) ->
              PortalCategoryTabItem(folderLabel, folderLabel, Icons.Filled.Folder, badgeCount = list.size)
            }
            item {
              PortalCategoryTabStrip(
                tabs = folderTabs,
                selectedKey = if (selectedFolderTab in groupedFolders.keys) selectedFolderTab else "ALL",
                onSelect = { selectedFolderTab = it },
                modifier = Modifier.testTag("student_material_folder_tabs"),
              )
            }
          }
          val visibleFolders = if (selectedFolderTab == "ALL" || selectedFolderTab !in groupedFolders.keys) {
            groupedFolders
          } else {
            groupedFolders.filterKeys { it == selectedFolderTab }
          }
          visibleFolders.forEach { (folderLabel, folderMaterials) ->
            item(key = "student_folder_$folderLabel") {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Folder,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "$folderLabel (${folderMaterials.size})",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            items(folderMaterials, key = { it.id }) { mat ->
              MaterialItemCard(
                material = mat,
                isLocked = isLicenseBlocked,
                onOpenClick = { onOpenMaterial(mat) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudentLicenseCard(student: StudentRecord) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val expired = student.isLicenseExpired()
  val accent = if (expired) tokens.dangerText else tokens.successText

  AccentRailCard(
    modifier = Modifier.fillMaxWidth(),
    accentColor = accent,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = metrics.cardPadding,
          vertical = if (metrics.isVeryCompactWidth) 6.dp else 14.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StylishIconBadge(
          icon = if (expired) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
          contentDescription = null,
          accentColor = accent,
          style = IconBadgeStyle.RINGED_CIRCLE,
          size = if (metrics.isVeryCompactWidth) 36.dp else 42.dp,
          iconSize = 20.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (expired) "License Expired" else "Portal License Active",
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Expires: ${PortalFormatters.formatDate(student.licenseExpiryMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (!metrics.isLargeFontScale) {
          LicenseStatusBadge(student = student)
        }
      }
      if (metrics.isLargeFontScale) {
        LicenseStatusBadge(student = student)
      }
    }
  }
}

@Composable
private fun PendingEnrollmentCard(
  email: String,
  isRefreshing: Boolean = false,
  onRefreshRole: () -> Unit = {},
) {
  val tokens = LocalPortalGlassTokens.current
  TonalInsetCard(
    modifier = Modifier.fillMaxWidth(),
    accentColor = tokens.warningText,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Enrollment Pending",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Signed in as $email. Ask your institute administrator to add this email to the staff or student roster, then tap Refresh Access.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = onRefreshRole,
        enabled = !isRefreshing,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("pending_refresh_role_button"),
      ) {
        if (isRefreshing) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
          )
          Spacer(Modifier.width(8.dp))
          Text("Checking Access...")
        } else {
          Icon(
            imageVector = Icons.Filled.Replay,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Refresh Access")
        }
      }
    }
  }
}

@Composable
private fun StudentProfileTab(
  profile: UserProfile,
  studentRecord: StudentRecord?,
  assignedCourseCount: Int,
  appUpdateRelease: AppUpdateRelease? = null,
  isCheckingUpdates: Boolean = false,
  isRefreshingAccess: Boolean = false,
  onRefreshRole: () -> Unit = {},
  onInstallUpdate: (String) -> Unit = {},
  onCheckUpdates: () -> Unit = {},
  onSignOut: () -> Unit,
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  designConfig: PortalDesignConfig = LocalPortalDesignConfig.current,
  onSelectThemePreference: (ThemePreference) -> Unit = {},
  onUpdateDesignConfig: (PortalDesignConfig) -> Unit = {},
  onOpenDesignStudio: () -> Unit = {},
  onFeedbackMessage: (String) -> Unit = {},
) {
  val tokens = LocalPortalGlassTokens.current
  val hasUpdate = appUpdateRelease?.isUpdateAvailable(BuildConfig.VERSION_CODE) == true
  var selectedProfileCategory by remember { mutableStateOf("all") }

  val profileCategoryTabs = remember(hasUpdate) {
    listOf(
      PortalCategoryTabItem("all", "Overview", Icons.Filled.Dashboard, testTag = "profile_cat_all"),
      PortalCategoryTabItem("appearance", "Appearance", Icons.Filled.Palette, testTag = "profile_cat_appearance"),
      PortalCategoryTabItem("academic", "Enrollment", Icons.Filled.Badge, testTag = "profile_cat_academic"),
      PortalCategoryTabItem(
        key = "updates",
        label = "Check Update",
        icon = Icons.Filled.SystemUpdate,
        badgeCount = if (hasUpdate) 1 else null,
        testTag = "profile_cat_updates",
      ),
    )
  }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("student_profile_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      PortalCategoryTabStrip(
        tabs = profileCategoryTabs,
        selectedKey = selectedProfileCategory,
        onSelect = { selectedProfileCategory = it },
        modifier = Modifier.testTag("student_profile_category_tabs"),
      )
    }

    item {
      // Intentionally NO student profile photo — clean initials monogram on gradient hero
      GradientHeroBannerCard(
        accentColor = tokens.primaryAccent,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          InitialsMonogram(
            name = studentRecord?.fullName ?: profile.displayName,
            size = 72.dp,
            containerColor = Color.White.copy(alpha = 0.22f),
            contentColor = Color.White,
          )
          Text(
            text = studentRecord?.fullName ?: profile.displayName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text = profile.email,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
          )
          if (studentRecord != null) {
            LicenseStatusBadge(student = studentRecord)
          }
        }
      }
    }

    if (selectedProfileCategory == "all" || selectedProfileCategory == "academic") {
      if (studentRecord != null) {
        item {
          OutlinedEditorialCard(
            modifier = Modifier.fillMaxWidth(),
            accentColor = tokens.primaryAccent,
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              ProfileDetailRow(
                icon = Icons.Filled.Badge,
                label = "Enrollment Number",
                value = studentRecord.enrollmentNumber,
              )
              HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
              ProfileDetailRow(
                icon = Icons.Filled.Schedule,
                label = "Batch",
                value = studentRecord.batchName.ifBlank { "General Batch" },
              )
              HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
              ProfileDetailRow(
                icon = Icons.Filled.Phone,
                label = "Phone",
                value = studentRecord.phone.ifBlank { "Not provided" },
              )
              HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
              ProfileDetailRow(
                icon = Icons.Filled.MenuBook,
                label = "Assigned Courses",
                value = "$assignedCourseCount course(s)",
              )
              HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
              ProfileDetailRow(
                icon = Icons.Filled.CalendarMonth,
                label = "License Expiry Date",
                value = PortalFormatters.formatDate(studentRecord.licenseExpiryMillis),
              )
            }
          }
        }
      } else {
        item {
          PendingEnrollmentCard(
            email = profile.email,
            isRefreshing = isRefreshingAccess,
            onRefreshRole = onRefreshRole,
          )
        }
      }
    }

    if (selectedProfileCategory == "appearance") {
      item {
        PortalDesignStudioSection(
          themePreference = themePreference,
          designConfig = designConfig,
          onSelectThemePreference = onSelectThemePreference,
          onUpdateDesignConfig = onUpdateDesignConfig,
        )
      }
    }

    if (selectedProfileCategory == "all" || selectedProfileCategory == "appearance" || selectedProfileCategory == "academic") {
      item {
        PortalAppDiagnosticsCard(
          roleLabel = "Student Learner",
          onOpenDesignStudio = {
            if (selectedProfileCategory == "appearance") {
              onOpenDesignStudio()
            } else {
              selectedProfileCategory = "appearance"
            }
          },
          onCacheCleared = onFeedbackMessage,
        )
      }
    }

    if (selectedProfileCategory == "all" || selectedProfileCategory == "updates") {
      item {
        PortalAppUpdateCheckSection(
          appUpdateRelease = appUpdateRelease,
          currentVersionCode = BuildConfig.VERSION_CODE,
          currentVersionName = BuildConfig.VERSION_NAME,
          isChecking = isCheckingUpdates,
          onInstallUpdate = {
            appUpdateRelease?.let { onInstallUpdate(it.downloadUrl) }
          },
          onCheckUpdates = onCheckUpdates,
          installButtonTestTag = "student_profile_install_update_button",
          checkButtonTestTag = "student_check_update_button",
        )
      }
    }

    item {
      PortalOutlinedActionButton(
        onClick = onSignOut,
        accentColor = tokens.dangerText,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.sign_out))
      }
    }
  }
}

@Composable
private fun ProfileDetailRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
) {
  val tokens = LocalPortalGlassTokens.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    StylishIconBadge(
      icon = icon,
      contentDescription = null,
      accentColor = tokens.primaryAccent,
      style = IconBadgeStyle.OUTLINED_GEM,
      size = 36.dp,
      iconSize = 18.dp,
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
fun ErrorBannerCard(message: String) {
  Surface(
    color = MaterialTheme.colorScheme.errorContainer,
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = message,
      color = MaterialTheme.colorScheme.onErrorContainer,
      style = MaterialTheme.typography.bodySmall,
      modifier = Modifier.padding(14.dp),
    )
  }
}
