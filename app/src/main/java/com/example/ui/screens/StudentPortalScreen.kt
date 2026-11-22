package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.style.TextOverflow
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedExamTimer
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.AuroraBackground
import com.example.ui.components.CategorySectionHeader
import com.example.ui.components.CourseSummaryCard
import com.example.ui.components.GlassCard
import com.example.ui.components.InAppDocumentPreviewDialog
import com.example.ui.components.InitialsMonogram
import com.example.ui.components.LicenseStatusBadge
import com.example.ui.components.MaterialItemCard
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.PortalFloatingDock
import com.example.ui.components.PortalFormatters
import com.example.ui.components.PortalWishesCatalog
import com.example.ui.components.SecureDialogWindowFlag
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.WelcomeAchievementBanner
import com.example.ui.components.bounceClick
import com.example.ui.components.openAppUpdateLink
import com.example.ui.components.portalDockItemColors
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.viewmodel.ExamSessionState
import com.example.ui.viewmodel.MaterialOpenState
import com.example.ui.viewmodel.StudentPortalViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalScreen(
  profile: UserProfile,
  viewModel: StudentPortalViewModel,
  onSignOut: () -> Unit,
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  onCycleTheme: () -> Unit = {},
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

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showUpdateDialog by remember { mutableStateOf(false) }
  var dismissedUpdateVersionCode by rememberSaveable { mutableIntStateOf(0) }
  val snackbarHostState = remember { SnackbarHostState() }

  val studentRecord = (studentRecordState as? UiState.Success)?.data
  val enrolledCourses = (enrolledCoursesState as? UiState.Success)?.data.orEmpty()
  val selectedCourse = enrolledCourses.firstOrNull { it.id == selectedCourseId }
  val isUpdateAvailable = appUpdateRelease?.isUpdateAvailable(BuildConfig.VERSION_CODE) == true

  LaunchedEffect(isUpdateAvailable, appUpdateRelease?.versionCode, appUpdateRelease?.mandatory) {
    val rel = appUpdateRelease
    if (isUpdateAvailable && rel != null) {
      if (rel.mandatory || rel.versionCode != dismissedUpdateVersionCode) {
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
      onInstallClick = { openAppUpdateLink(context, activeRelease.downloadUrl) },
      onDismiss = {
        dismissedUpdateVersionCode = activeRelease.versionCode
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

  AuroraBackground {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isExpanded = maxWidth >= 640.dp

      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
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
                  text = selectedCourse?.title ?: "Student Learning Portal",
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = selectedCourse?.let { "${it.code} • ${it.category} • ${it.instructor}" }
                    ?: (studentRecord?.fullName ?: profile.displayName),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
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
              }
            },
            actions = {
              ThemeToggleButton(
                themePreference = themePreference,
                onCycleTheme = onCycleTheme,
              )
              Spacer(Modifier.width(4.dp))
              IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("student_sign_out_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Logout,
                  contentDescription = stringResource(R.string.sign_out),
                )
              }
            },
          )
        },
        bottomBar = {
          if (!isExpanded && selectedCourse == null) {
            val dockColors = portalDockItemColors()
            PortalFloatingDock {
              NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Filled.MenuBook, contentDescription = "My Courses") },
                label = { Text("Courses", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = dockColors,
                modifier = Modifier.testTag("student_tab_courses"),
              )
              if (hasTestAccess) {
                NavigationBarItem(
                  selected = selectedTab == 2,
                  onClick = { selectedTab = 2 },
                  icon = { Icon(Icons.Filled.Quiz, contentDescription = "Online Tests") },
                  label = { Text("Tests", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                  colors = dockColors,
                  modifier = Modifier.testTag("student_tab_tests"),
                )
              }
              NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Filled.Person, contentDescription = "My Profile") },
                label = { Text("Profile", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = dockColors,
                modifier = Modifier.testTag("student_tab_profile"),
              )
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
            NavigationRail(
              containerColor = tokens.glassSurfaceElevated,
              modifier = Modifier.fillMaxHeight(),
            ) {
              NavigationRailItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Filled.MenuBook, contentDescription = "My Courses") },
                label = { Text("Courses") },
              )
              if (hasTestAccess) {
                NavigationRailItem(
                  selected = selectedTab == 2,
                  onClick = { selectedTab = 2 },
                  icon = { Icon(Icons.Filled.Quiz, contentDescription = "Online Tests") },
                  label = { Text("Tests") },
                )
              }
              NavigationRailItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Filled.Person, contentDescription = "My Profile") },
                label = { Text("Profile") },
              )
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
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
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
                  onInstallClick = { openAppUpdateLink(context, activeRelease.downloadUrl) },
                  onDetailsClick = { showUpdateDialog = true },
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
                  )
                } else {
                  when (selectedTab) {
                    0 -> StudentCoursesTab(
                      profile = profile,
                      studentRecordState = studentRecordState,
                      coursesState = enrolledCoursesState,
                      onCourseClick = { course -> viewModel.selectCourse(course.id) },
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
                      onInstallUpdate = { url -> openAppUpdateLink(context, url) },
                      onSignOut = onSignOut,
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

@Composable
internal fun StudentTestsTab(
  studentRecord: StudentRecord,
  courses: List<Course>,
  onStartExam: (Course, TestMode) -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val isLicenseBlocked = studentRecord.isLicenseExpired()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("student_tests_lazy_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      GlassCard(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("pre_exam_best_wishes_banner"),
        accentColor = tokens.successText,
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = PortalWishesCatalog.examBestWishesGreeting(studentRecord.fullName),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.successText,
          )
          Text(
            text = "Read each question carefully before submitting.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = tokens.primaryAccent,
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Security,
            contentDescription = null,
            tint = tokens.primaryAccent,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Randomized Online MCQ Exams",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Questions and option choices are randomized for every student. Final Exam results are reviewed exclusively by Staff and Super Admin.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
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

    if (courses.isEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "No courses assigned yet. Once assigned, your permitted Practice and Final exams will appear here.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(courses, key = { "exam_course_${it.id}" }) { course ->
        GlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_exam_course_${course.id}"),
          accentColor = tokens.primaryAccent,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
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
            if (studentRecord.practiceTestEnabled) {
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
            if (studentRecord.finalTestEnabled) {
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
            if (studentRecord.reexamEnabled) {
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
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = MaterialTheme.shapes.small,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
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
      Spacer(Modifier.width(12.dp))
      Button(
        onClick = onStart,
        enabled = enabled,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .bounceClick(enabled)
          .testTag(buttonTag),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(buttonText)
      }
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
      text = { Text("Your current answers are not submitted yet. Leave this exam session?") },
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
      text = { Text("You still have unanswered questions. Submit this exam to Faculty/Admin anyway?") },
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
      dismissOnBackPress = examSessionState !is ExamSessionState.InProgress,
      dismissOnClickOutside = false,
    ),
  ) {
    // Enforce FLAG_SECURE inside the exam dialog window as well
    SecureDialogWindowFlag()

    val tokens = LocalPortalGlassTokens.current
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .padding(12.dp),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      when (examSessionState) {
        is ExamSessionState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              CircularProgressIndicator()
              Text(
                text = "Preparing randomized ${examSessionState.testMode.label}...",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = PortalWishesCatalog.examBestWishesGreeting(),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.successText,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
        is ExamSessionState.Error -> {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
              text = examSessionState.message,
              style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onClose) { Text("Close") }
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

              Button(
                onClick = onClose,
                modifier = Modifier
                  .fillMaxWidth()
                  .bounceClick()
                  .testTag("exam_done_button"),
              ) {
                Text("Done")
              }
            }
          } else {
            // Final Completion Exam & Reexamination: strictly submission confirmation only (no scores shown)
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Surface(
                color = tokens.successBg,
                shape = RoundedCornerShape(50),
                modifier = Modifier.size(72.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Submitted",
                    tint = tokens.successText,
                    modifier = Modifier.size(42.dp),
                  )
                }
              }
              Spacer(Modifier.height(16.dp))
              Text(
                text = if (examSessionState.timedOut) {
                  "Time Expired — Auto-Submitted"
                } else {
                  "Assessment Submitted & Auto-Validated"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = if (examSessionState.timedOut) {
                  "The timer reached 00:00. Your ${examSessionState.testMode.label} for ${examSessionState.courseTitle} was automatically submitted and validated."
                } else {
                  "Your ${examSessionState.testMode.label} for ${examSessionState.courseTitle} has been submitted and automatically validated."
                },
                style = MaterialTheme.typography.bodyMedium,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = "Final Exam and Reexamination scores are reviewed exclusively by Institute Staff and Super Admin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(24.dp))
              Button(
                onClick = onClose,
                modifier = Modifier
                  .fillMaxWidth()
                  .bounceClick()
                  .testTag("exam_done_button"),
              ) {
                Text("Done")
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
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              itemsIndexed(examSessionState.questions) { idx, _ ->
                val isCurrent = idx == examSessionState.currentIndex
                val isAnswered = examSessionState.selectedAnswers.containsKey(idx)
                Surface(
                  onClick = { onGoToQuestion(idx) },
                  shape = RoundedCornerShape(8.dp),
                  color = when {
                    isCurrent -> MaterialTheme.colorScheme.primary
                    isAnswered -> tokens.successBg
                    else -> MaterialTheme.colorScheme.surfaceVariant
                  },
                ) {
                  Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                      isCurrent -> MaterialTheme.colorScheme.onPrimary
                      isAnswered -> tokens.successText
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  )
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
                Surface(
                  shape = MaterialTheme.shapes.medium,
                  color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !examSessionState.isSubmitting) {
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
                      onClick = {
                        if (!examSessionState.isSubmitting) {
                          onSelectAnswer(examSessionState.currentIndex, optIdx)
                        }
                      },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                      text = "${optionLabels.getOrElse(optIdx) { "${optIdx + 1}" }}. $optionText",
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                  }
                }
              }
            }

            HorizontalDivider()

            // Footer Navigation
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = { onGoToQuestion(examSessionState.currentIndex - 1) },
                enabled = examSessionState.currentIndex > 0 && !examSessionState.isSubmitting,
                modifier = Modifier.bounceClick(examSessionState.currentIndex > 0),
              ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                Text("Previous")
              }

              if (examSessionState.currentIndex < totalCount - 1) {
                Button(
                  onClick = { onGoToQuestion(examSessionState.currentIndex + 1) },
                  enabled = !examSessionState.isSubmitting,
                  modifier = Modifier.bounceClick(!examSessionState.isSubmitting),
                ) {
                  Text("Next")
                  Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
              } else {
                Button(
                  onClick = {
                    if (answeredCount < totalCount) {
                      showUnansweredConfirm = true
                    } else {
                      onSubmitExam(false)
                    }
                  },
                  enabled = !examSessionState.isSubmitting,
                  modifier = Modifier
                    .bounceClick(!examSessionState.isSubmitting)
                    .testTag("submit_exam_button"),
                ) {
                  if (examSessionState.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                  }
                  Text("Submit Exam")
                }
              }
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
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
) {
  val studentData = (studentRecordState as? UiState.Success)?.data
  val enrolledList = (coursesState as? UiState.Success)?.data.orEmpty()
  var selectedCategory by remember { mutableStateOf("All") }

  val categories = remember(enrolledList) {
    listOf("All") + enrolledList.map { it.category.trim().ifBlank { "General" } }.distinct().sorted()
  }
  LaunchedEffect(categories) {
    if (selectedCategory !in categories) selectedCategory = "All"
  }

  val groupedCourses = remember(enrolledList, selectedCategory) {
    enrolledList
      .filter { course ->
        selectedCategory == "All" ||
          course.category.trim().ifBlank { "General" }.equals(selectedCategory, ignoreCase = true)
      }
      .groupBy { it.category.trim().ifBlank { "General" } }
      .toSortedMap(String.CASE_INSENSITIVE_ORDER)
  }

  val achievementTags = remember(studentData, enrolledList.size) {
    buildList {
      add("${enrolledList.size} Course(s) Enrolled")
      if (studentData != null) {
        if (!studentData.isLicenseExpired()) add("Active License (${studentData.daysRemaining()}d)")
        if (studentData.practiceAttemptsUsed > 0) add("Practice Taken ${studentData.practiceAttemptsUsed}x")
        if (studentData.finalAttemptsUsed > 0) add("Final Exam Completed")
        if (studentData.reexamEnabled) add("Reexam Unlocked")
      }
      add("Daily Streak Learner")
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("student_courses_lazy_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      WelcomeAchievementBanner(
        userName = studentData?.fullName ?: profile.displayName,
        roleLabel = "Student Learner",
        achievementTags = achievementTags,
      )
    }

    when (studentRecordState) {
      UiState.Loading -> {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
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
            PendingEnrollmentCard(email = profile.email)
          }
        } else {
          item {
            StudentLicenseCard(student = student)
          }
        }
      }
    }

    item {
      Text(
        text = "My Assigned Courses",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    if (categories.size > 2) {
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.testTag("student_course_category_chips"),
        ) {
          items(categories) { category ->
            FilterChip(
              selected = selectedCategory == category,
              onClick = { selectedCategory = category },
              label = { Text(category) },
            )
          }
        }
      }
    }

    when (coursesState) {
      UiState.Loading -> {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(coursesState.message) }
      }
      is UiState.Success -> {
        if (enrolledList.isEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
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
              CourseSummaryCard(
                course = course,
                onClick = { onCourseClick(course) },
                modifier = Modifier.testTag("student_course_${course.id}"),
              )
            }
          }
        }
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
) {
  val tokens = LocalPortalGlassTokens.current
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        accentColor = tokens.primaryAccent,
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "${course.code} • ${course.category}",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.primaryAccent,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = course.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          if (course.description.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
              text = course.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            text = "Protected Full-Screen Mode • Scroll & Zoom Enabled",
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
      Text(
        text = "Study Materials (PDF Notes, PPT, DOCX)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )
    }

    when (materialsState) {
      UiState.Loading -> {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(materialsState.message) }
      }
      is UiState.Success -> {
        val materials = materialsState.data
        if (materials.isEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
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
          groupedFolders.forEach { (folderLabel, folderMaterials) ->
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
  val expired = student.isLicenseExpired()
  val accent = if (expired) tokens.dangerText else tokens.successText

  GlassCard(
    modifier = Modifier.fillMaxWidth(),
    accentColor = accent,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Icon(
        imageVector = if (expired) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(30.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (expired) "License Expired" else "Portal License Active",
          style = MaterialTheme.typography.titleSmall,
          color = accent,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Expires: ${PortalFormatters.formatDate(student.licenseExpiryMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      LicenseStatusBadge(student = student)
    }
  }
}

@Composable
private fun PendingEnrollmentCard(email: String) {
  val tokens = LocalPortalGlassTokens.current
  GlassCard(
    modifier = Modifier.fillMaxWidth(),
    accentColor = tokens.warningText,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "Enrollment Pending",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Signed in as $email. Ask your institute administrator to add this email to the student roster and assign your courses.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun StudentProfileTab(
  profile: UserProfile,
  studentRecord: StudentRecord?,
  assignedCourseCount: Int,
  appUpdateRelease: AppUpdateRelease? = null,
  onInstallUpdate: (String) -> Unit = {},
  onSignOut: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val hasUpdate = appUpdateRelease?.isUpdateAvailable(BuildConfig.VERSION_CODE) == true

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      // Intentionally NO student profile photo — clean initials monogram only
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        accentColor = tokens.primaryAccent,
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
          )
          Text(
            text = studentRecord?.fullName ?: profile.displayName,
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text = profile.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (studentRecord != null) {
            LicenseStatusBadge(student = studentRecord)
          }
        }
      }
    }

    if (studentRecord != null) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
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
    }

    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = if (hasUpdate) tokens.successText else tokens.primaryAccent,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ProfileDetailRow(
            icon = Icons.Filled.SystemUpdate,
            label = "App Version",
            value = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
          )
          if (hasUpdate && appUpdateRelease != null) {
            Text(
              text = "New version v${appUpdateRelease.versionName} launched by Admin: ${appUpdateRelease.releaseTitle}",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.successText,
              fontWeight = FontWeight.SemiBold,
            )
            Button(
              onClick = { onInstallUpdate(appUpdateRelease.downloadUrl) },
              modifier = Modifier
                .fillMaxWidth()
                .bounceClick()
                .testTag("student_profile_install_update_button"),
            ) {
              Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Install v${appUpdateRelease.versionName}")
            }
          } else {
            Text(
              text = "You are running the latest version.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier
          .fillMaxWidth()
          .bounceClick(),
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
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
    Column {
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
