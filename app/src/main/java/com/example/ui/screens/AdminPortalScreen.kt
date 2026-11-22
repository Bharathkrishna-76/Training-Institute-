package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.StudentRecord
import com.example.data.model.TestQuestion
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.AuroraBackground
import com.example.ui.components.CategorySectionHeader
import com.example.ui.components.CourseSummaryCard
import com.example.ui.components.GlassCard
import com.example.ui.components.InAppDocumentPreviewDialog
import com.example.ui.components.InitialsMonogram
import com.example.ui.components.LaunchAppUpdateDialog
import com.example.ui.components.LicenseStatusBadge
import com.example.ui.components.MaterialItemCard
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.PortalFloatingDock
import com.example.ui.components.PortalFormatters
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.bounceClick
import com.example.ui.components.openAppUpdateLink
import com.example.ui.components.portalDockItemColors
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.viewmodel.AdminActionState
import com.example.ui.viewmodel.AdminPortalViewModel
import com.example.ui.viewmodel.MaterialOpenState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
  profile: UserProfile,
  viewModel: AdminPortalViewModel,
  onSignOut: () -> Unit,
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  onCycleTheme: () -> Unit = {},
) {
  val context = LocalContext.current
  val isSuperAdmin = viewModel.isSuperAdmin
  val tokens = LocalPortalGlassTokens.current

  val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
  val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
  val staffState by viewModel.staffState.collectAsStateWithLifecycle()
  val logsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
  val testQuestionsState by viewModel.testQuestionsState.collectAsStateWithLifecycle()
  val testResultsState by viewModel.testResultsState.collectAsStateWithLifecycle()
  val selectedCourseId by viewModel.selectedCourseId.collectAsStateWithLifecycle()
  val courseMaterialsState by viewModel.selectedCourseMaterialsState.collectAsStateWithLifecycle()
  val actionState by viewModel.actionState.collectAsStateWithLifecycle()
  val materialOpenState by viewModel.materialOpenState.collectAsStateWithLifecycle()
  val syncedSheetInfo by viewModel.syncedSheetInfo.collectAsStateWithLifecycle()
  val appUpdateRelease by viewModel.appUpdateState.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showCreateCourseDialog by remember { mutableStateOf(false) }
  var showUploadMaterialDialog by remember { mutableStateOf(false) }
  var showAddStaffDialog by remember { mutableStateOf(false) }
  var showAddQuestionDialog by remember { mutableStateOf(false) }
  var showSelectFinalQuestionsDialog by remember { mutableStateOf(false) }
  var showBulkUploadDialog by remember { mutableStateOf(false) }
  var showLaunchUpdateDialog by remember { mutableStateOf(false) }
  var showStaffUpdateDialog by remember { mutableStateOf(false) }
  var dismissedUpdateVersionCode by rememberSaveable { mutableIntStateOf(0) }
  var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var showAddStudentDialog by remember { mutableStateOf(false) }
  var extendingStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var configuringTestsStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var bulkReexamStudents by remember { mutableStateOf<List<StudentRecord>>(emptyList()) }
  var confirmDeactivateStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var confirmDeleteStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var confirmDeleteCourse by remember { mutableStateOf<Course?>(null) }
  var confirmDeleteQuestion by remember { mutableStateOf<TestQuestion?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  val isStaffUpdateAvailable = !isSuperAdmin &&
    appUpdateRelease?.isUpdateAvailable(BuildConfig.VERSION_CODE) == true

  LaunchedEffect(isStaffUpdateAvailable, appUpdateRelease?.versionCode, appUpdateRelease?.mandatory) {
    val rel = appUpdateRelease
    if (isStaffUpdateAvailable && rel != null) {
      if (rel.mandatory || rel.versionCode != dismissedUpdateVersionCode) {
        showStaffUpdateDialog = true
      }
    }
  }

  LaunchedEffect(Unit) {
    viewModel.refreshSyncedSheetInfo(context)
  }

  val driveConsentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartIntentSenderForResult()
  ) { result ->
    viewModel.handleDriveConsentResult(context, result.data)
  }

  LaunchedEffect(actionState) {
    when (val state = actionState) {
      is AdminActionState.NeedsDriveConsent -> {
        val intentReq = IntentSenderRequest.Builder(state.pendingIntent.intentSender).build()
        driveConsentLauncher.launch(intentReq)
      }
      is AdminActionState.ShareCsvFile -> {
        try {
          val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            state.file,
          )
          val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Institute Learning Portal - Master Sheet")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
          context.startActivity(Intent.createChooser(sendIntent, "Export Master Sheet CSV"))
          viewModel.clearActionState()
        } catch (e: Exception) {
          snackbarHostState.showSnackbar("Saved CSV: ${state.file.name}")
          viewModel.clearActionState()
        }
      }
      is AdminActionState.Feedback -> {
        snackbarHostState.showSnackbar(state.message)
        viewModel.clearActionState()
      }
      else -> Unit
    }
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

  val students = (studentsState as? UiState.Success)?.data.orEmpty()
  val courses = (coursesState as? UiState.Success)?.data.orEmpty()
  val testQuestions = (testQuestionsState as? UiState.Success)?.data.orEmpty()
  val testResults = (testResultsState as? UiState.Success)?.data.orEmpty()
  val selectedCourse = courses.firstOrNull { it.id == selectedCourseId }
  val lowestFailedScoreByStudentId = remember(testResults) {
    testResults
      .filter { !it.passed }
      .groupBy { it.studentId }
      .mapValues { (_, list) -> list.minOf { it.scorePercent } }
  }

  if (selectedCourse != null) {
    BackHandler { viewModel.selectCourse(null) }
  }

  // Dialogs
  if (isSuperAdmin && showLaunchUpdateDialog) {
    LaunchAppUpdateDialog(
      existingRelease = appUpdateRelease,
      currentVersionCode = BuildConfig.VERSION_CODE,
      currentVersionName = BuildConfig.VERSION_NAME,
      onPublish = { versionCode, versionName, title, notes, url, mandatory ->
        showLaunchUpdateDialog = false
        viewModel.publishAppUpdate(
          versionCode = versionCode,
          versionName = versionName,
          releaseTitle = title,
          releaseNotes = notes,
          downloadUrl = url,
          mandatory = mandatory,
        )
      },
      onDismiss = { showLaunchUpdateDialog = false },
    )
  }

  if (isStaffUpdateAvailable && showStaffUpdateDialog && appUpdateRelease != null) {
    val activeRelease = appUpdateRelease!!
    AppUpdatePromptDialog(
      release = activeRelease,
      currentVersionName = BuildConfig.VERSION_NAME,
      currentVersionCode = BuildConfig.VERSION_CODE,
      onInstallClick = { openAppUpdateLink(context, activeRelease.downloadUrl) },
      onDismiss = {
        dismissedUpdateVersionCode = activeRelease.versionCode
        showStaffUpdateDialog = false
      },
    )
  }

  if (isSuperAdmin && showCreateCourseDialog) {
    CreateCourseDialog(
      onConfirm = { title, code, category, instructor, description ->
        showCreateCourseDialog = false
        viewModel.createCourse(title, code, category, instructor, description)
      },
      onDismiss = { showCreateCourseDialog = false },
    )
  }

  if (isSuperAdmin && (showAddStudentDialog || editingStudent != null)) {
    StudentEditorDialog(
      existingStudent = editingStudent,
      availableCourses = courses,
      onConfirm = { fullName, email, phone, batch, enroll, assignedIds, expiry, active ->
        val currentEdit = editingStudent
        showAddStudentDialog = false
        editingStudent = null
        if (currentEdit == null) {
          viewModel.addStudent(fullName, email, phone, batch, enroll, assignedIds, expiry, active)
        } else {
          viewModel.editStudent(currentEdit, fullName, email, phone, batch, enroll, assignedIds, expiry, active)
        }
      },
      onDismiss = {
        showAddStudentDialog = false
        editingStudent = null
      },
    )
  }

  if (isSuperAdmin && extendingStudent != null) {
    val target = extendingStudent!!
    ExtendLicenseDialog(
      student = target,
      onConfirm = { newExpiry ->
        extendingStudent = null
        viewModel.extendLicense(target, newExpiry)
      },
      onDismiss = { extendingStudent = null },
    )
  }

  if (isSuperAdmin && showAddStaffDialog) {
    AddStaffDialog(
      onConfirm = { fullName, email, department, designation ->
        showAddStaffDialog = false
        viewModel.addStaffMember(fullName, email, department, designation)
      },
      onDismiss = { showAddStaffDialog = false },
    )
  }

  if (configuringTestsStudent != null) {
    val target = configuringTestsStudent!!
    val assignedCourses = courses.filter { it.id in target.assignedCourseIds }
    ConfigureStudentTestsDialog(
      student = target,
      assignedCourses = assignedCourses,
      onConfirm = { pEnabled, fEnabled, pQty, pMin, fQty, fMin, passPct, allowMultiple, reexamEnabled ->
        configuringTestsStudent = null
        viewModel.updateStudentTestPermissions(
          student = target,
          practiceTestEnabled = pEnabled,
          finalTestEnabled = fEnabled,
          practiceQuestionLimit = pQty,
          practiceTimeLimitMinutes = pMin,
          finalQuestionLimit = fQty,
          finalTimeLimitMinutes = fMin,
          passingScorePercent = passPct,
          practiceAllowMultiple = allowMultiple,
          reexamEnabled = reexamEnabled,
        )
      },
      onDismiss = { configuringTestsStudent = null },
    )
  }

  if (bulkReexamStudents.isNotEmpty()) {
    ConductReexaminationDialog(
      selectedStudents = bulkReexamStudents,
      lowestScoreByStudentId = lowestFailedScoreByStudentId,
      onConfirm = { finalQty, finalTimeMin ->
        val targets = bulkReexamStudents
        bulkReexamStudents = emptyList()
        viewModel.grantReexaminationToStudents(
          students = targets,
          finalQuestionLimit = finalQty,
          finalTimeLimitMinutes = finalTimeMin,
        )
      },
      onDismiss = { bulkReexamStudents = emptyList() },
    )
  }

  if (showAddQuestionDialog) {
    AddTestQuestionDialog(
      courses = courses,
      initialCourse = selectedCourse,
      onConfirm = { course, mode, questionText, options, correctIdx, includeInPractice, includeInFinal ->
        showAddQuestionDialog = false
        viewModel.addTestQuestion(
          course = course,
          testMode = mode,
          questionText = questionText,
          options = options,
          correctOptionIndex = correctIdx,
          includeInPractice = includeInPractice,
          includeInFinal = includeInFinal,
        )
      },
      onDismiss = { showAddQuestionDialog = false },
    )
  }

  if (showSelectFinalQuestionsDialog) {
    SelectFinalExamQuestionsDialog(
      courses = courses,
      allQuestions = testQuestions,
      initialCourse = selectedCourse,
      onConfirm = { course, selectedIds ->
        showSelectFinalQuestionsDialog = false
        viewModel.assignFinalExamQuestions(course, selectedIds)
      },
      onDismiss = { showSelectFinalQuestionsDialog = false },
    )
  }

  if (showBulkUploadDialog) {
    BulkUploadMcqDialog(
      courses = courses,
      initialCourse = selectedCourse,
      onConfirm = { course, questions, includeInPractice, includeInFinal ->
        showBulkUploadDialog = false
        viewModel.addBulkTestQuestions(
          course = course,
          questions = questions,
          includeInPractice = includeInPractice,
          includeInFinal = includeInFinal,
        )
      },
      onDismiss = { showBulkUploadDialog = false },
    )
  }

  if (isSuperAdmin && showUploadMaterialDialog && selectedCourse != null) {
    UploadMaterialDialog(
      course = selectedCourse,
      onUploadFile = { title, mainFolder, subFolder, uri ->
        showUploadMaterialDialog = false
        viewModel.uploadMaterialToGoogleDrive(
          context = context,
          course = selectedCourse,
          title = title,
          fileUri = uri,
          mainFolderName = mainFolder,
          subFolderName = subFolder,
        )
      },
      onAddDriveLink = { title, mainFolder, subFolder, fileName, fileType, driveUrl ->
        showUploadMaterialDialog = false
        viewModel.addDriveLinkMaterial(
          course = selectedCourse,
          title = title,
          fileName = fileName,
          fileType = fileType,
          driveUrl = driveUrl,
          mainFolderName = mainFolder,
          subFolderName = subFolder,
        )
      },
      onDismiss = { showUploadMaterialDialog = false },
    )
  }

  if (confirmDeactivateStudent != null) {
    val target = confirmDeactivateStudent!!
    AlertDialog(
      onDismissRequest = { confirmDeactivateStudent = null },
      title = { Text("Deactivate Student?") },
      text = {
        Text("Deactivating ${target.fullName} immediately blocks access to all study materials and online exams while preserving enrollment history.")
      },
      confirmButton = {
        Button(
          onClick = {
            confirmDeactivateStudent = null
            viewModel.deactivateStudent(target)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Deactivate")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeactivateStudent = null }) { Text("Cancel") }
      },
    )
  }

  if (isSuperAdmin && confirmDeleteStudent != null) {
    val target = confirmDeleteStudent!!
    AlertDialog(
      onDismissRequest = { confirmDeleteStudent = null },
      title = { Text("Delete Student?") },
      text = { Text("Permanently remove ${target.fullName} (${target.email}) from the institute roster?") },
      confirmButton = {
        Button(
          onClick = {
            confirmDeleteStudent = null
            viewModel.deleteStudent(target)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteStudent = null }) { Text("Cancel") }
      },
    )
  }

  if (isSuperAdmin && confirmDeleteCourse != null) {
    val target = confirmDeleteCourse!!
    AlertDialog(
      onDismissRequest = { confirmDeleteCourse = null },
      title = { Text("Delete Course?") },
      text = { Text("Delete ${target.code} — ${target.title} and all linked material entries?") },
      confirmButton = {
        Button(
          onClick = {
            confirmDeleteCourse = null
            viewModel.deleteCourse(target)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteCourse = null }) { Text("Cancel") }
      },
    )
  }

  if (confirmDeleteQuestion != null) {
    val target = confirmDeleteQuestion!!
    AlertDialog(
      onDismissRequest = { confirmDeleteQuestion = null },
      title = { Text("Delete Question?") },
      text = { Text("Remove this ${target.parsedMode.label} question from ${target.courseCode}?") },
      confirmButton = {
        Button(
          onClick = {
            confirmDeleteQuestion = null
            viewModel.deleteTestQuestion(target)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteQuestion = null }) { Text("Cancel") }
      },
    )
  }

  val fourthTabLabel = if (isSuperAdmin) "Staff & Exams" else "Exams"
  val fourthTabIcon = Icons.Filled.Quiz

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
                  text = selectedCourse?.title ?: if (isSuperAdmin) "Super Admin Console" else "Staff Portal",
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  text = selectedCourse?.let { "${it.code} • ${it.category} • Study Notes" }
                    ?: "${profile.displayName} • ${profile.parsedRole.displayLabel}",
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
                modifier = Modifier.testTag("admin_sign_out_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Logout,
                  contentDescription = stringResource(R.string.sign_out),
                )
              }
            },
          )
        },
        floatingActionButton = {
          when {
            isSuperAdmin && selectedCourse != null -> {
              FloatingActionButton(
                onClick = { showUploadMaterialDialog = true },
                modifier = Modifier
                  .bounceClick()
                  .testTag("upload_material_fab"),
              ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = "Upload material to Google Drive")
              }
            }
            isSuperAdmin && selectedTab == 1 -> {
              FloatingActionButton(
                onClick = { showCreateCourseDialog = true },
                modifier = Modifier
                  .bounceClick()
                  .testTag("add_course_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Create new course")
              }
            }
            isSuperAdmin && selectedTab == 2 -> {
              FloatingActionButton(
                onClick = { showAddStudentDialog = true },
                modifier = Modifier
                  .bounceClick()
                  .testTag("add_student_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add new student")
              }
            }
            selectedTab == 4 && selectedCourse == null && courses.isNotEmpty() -> {
              FloatingActionButton(
                onClick = { showAddQuestionDialog = true },
                modifier = Modifier
                  .bounceClick()
                  .testTag("add_question_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add MCQ test question")
              }
            }
          }
        },
        bottomBar = {
          if (!isExpanded && selectedCourse == null) {
            val dockColors = portalDockItemColors()
            PortalFloatingDock {
              NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Filled.Analytics, contentDescription = "Results & Analytics") },
                label = { Text("Results", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = dockColors,
                modifier = Modifier.testTag("admin_tab_analytics"),
              )
              NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Filled.MenuBook, contentDescription = "Courses") },
                label = { Text("Courses", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = dockColors,
                modifier = Modifier.testTag("admin_tab_courses"),
              )
              NavigationBarItem(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Filled.School, contentDescription = "Students") },
                label = { Text("Students", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = dockColors,
                modifier = Modifier.testTag("admin_tab_students"),
              )
              NavigationBarItem(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                icon = { Icon(Icons.Filled.History, contentDescription = "Logs & Sync") },
                label = { Text("Logs", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = dockColors,
                modifier = Modifier.testTag("admin_tab_sheet_sync"),
              )
              NavigationBarItem(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                icon = { Icon(Icons.Filled.Quiz, contentDescription = fourthTabLabel) },
                label = { Text(if (isSuperAdmin) "Exams" else "Exams", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = dockColors,
                modifier = Modifier.testTag("admin_tab_exams_staff"),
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
              contentColor = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.fillMaxHeight(),
            ) {
              NavigationRailItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Filled.Analytics, contentDescription = "Results & Analytics") },
                label = { Text("Results") },
              )
              NavigationRailItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Filled.MenuBook, contentDescription = "Courses") },
                label = { Text("Courses") },
              )
              NavigationRailItem(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Filled.School, contentDescription = "Students") },
                label = { Text("Students") },
              )
              NavigationRailItem(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                icon = { Icon(Icons.Filled.History, contentDescription = "Logs & Sync") },
                label = { Text("Logs & Sync") },
              )
              NavigationRailItem(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                icon = { Icon(Icons.Filled.Quiz, contentDescription = fourthTabLabel) },
                label = { Text(fourthTabLabel) },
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
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            ) {
              if (actionState is AdminActionState.Busy) {
                val busy = actionState as AdminActionState.Busy
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                      text = busy.label,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(6.dp))
                    val pct = busy.progress
                    if (pct != null) {
                      LinearProgressIndicator(
                        progress = { pct.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                      )
                    } else {
                      LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                  }
                }
              }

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
                      text = "Opening ${(materialOpenState as MaterialOpenState.Loading).title}...",
                      style = MaterialTheme.typography.bodySmall,
                    )
                  }
                }
              }

              if (isStaffUpdateAvailable && appUpdateRelease != null) {
                val activeRelease = appUpdateRelease!!
                AppUpdateNotificationBanner(
                  release = activeRelease,
                  currentVersionName = BuildConfig.VERSION_NAME,
                  onInstallClick = { openAppUpdateLink(context, activeRelease.downloadUrl) },
                  onDetailsClick = { showStaffUpdateDialog = true },
                )
              }

              AnimatedContent(
                targetState = (selectedCourse?.id ?: "TAB_$selectedTab"),
                transitionSpec = {
                  (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 18 })
                    .togetherWith(fadeOut(tween(160)))
                },
                label = "admin_content_transition",
                modifier = Modifier.fillMaxSize(),
              ) { _ ->
                if (selectedCourse != null) {
                  AdminCourseMaterialsView(
                    isSuperAdmin = isSuperAdmin,
                    course = selectedCourse,
                    materialsState = courseMaterialsState,
                    onUploadClick = { showUploadMaterialDialog = true },
                    onOpenMaterial = { mat -> viewModel.openMaterial(context, mat) },
                    onDeleteMaterial = { mat -> viewModel.deleteMaterial(selectedCourse.id, mat.id) },
                  )
                } else {
                  when (selectedTab) {
                    0 -> AdminAnalyticsAndResultsTab(
                      isSuperAdmin = isSuperAdmin,
                      actorName = profile.displayName,
                      students = students,
                      courses = courses,
                      testResultsState = testResultsState,
                      onGrantReexamForStudent = { student ->
                        bulkReexamStudents = listOf(student)
                      },
                    )
                    1 -> AdminCoursesTab(
                      isSuperAdmin = isSuperAdmin,
                      coursesState = coursesState,
                      onCourseClick = { viewModel.selectCourse(it.id) },
                      onDeleteCourse = { confirmDeleteCourse = it },
                    )
                    2 -> AdminStudentsTab(
                      isSuperAdmin = isSuperAdmin,
                      studentsState = studentsState,
                      courses = courses,
                      lowestFailedScoreByStudentId = lowestFailedScoreByStudentId,
                      onEditStudent = { editingStudent = it },
                      onExtendLicense = { extendingStudent = it },
                      onToggleTestPermissions = { student, practiceEnabled, finalEnabled ->
                        viewModel.updateStudentTestPermissions(student, practiceEnabled, finalEnabled)
                      },
                      onTogglePracticeMultiple = { student, allowMultiple ->
                        viewModel.updateStudentTestPermissions(
                          student = student,
                          practiceTestEnabled = student.practiceTestEnabled,
                          finalTestEnabled = student.finalTestEnabled,
                          practiceAllowMultiple = allowMultiple,
                        )
                      },
                      onToggleReexam = { student, reexamEnabled ->
                        viewModel.updateStudentTestPermissions(
                          student = student,
                          practiceTestEnabled = student.practiceTestEnabled,
                          finalTestEnabled = student.finalTestEnabled,
                          reexamEnabled = reexamEnabled,
                        )
                      },
                      onResetPracticeAttempt = { student ->
                        viewModel.resetPracticeAttempt(student)
                      },
                      onConfigureTests = { student -> configuringTestsStudent = student },
                      onConductBulkReexam = { selected -> bulkReexamStudents = selected },
                      onDeactivateStudent = { confirmDeactivateStudent = it },
                      onDeleteStudent = { confirmDeleteStudent = it },
                    )
                    3 -> AdminLogsAndSyncHubTab(
                      isSuperAdmin = isSuperAdmin,
                      activityLogsState = logsState,
                      syncedSheetUrl = syncedSheetInfo.first,
                      syncedSheetAtMillis = syncedSheetInfo.second,
                      onSyncGoogleSheet = { viewModel.syncMasterGoogleSheet(context) },
                      onExportCsvSheet = { viewModel.exportMasterSheetCsv(context) },
                      onOpenGoogleSheet = { url ->
                        openAppUpdateLink(context, url)
                      },
                      appUpdateRelease = appUpdateRelease,
                      currentVersionCode = BuildConfig.VERSION_CODE,
                      currentVersionName = BuildConfig.VERSION_NAME,
                      onLaunchAppUpdateClick = { showLaunchUpdateDialog = true },
                      onToggleAppUpdateActive = { active -> viewModel.toggleAppUpdateActive(active) },
                      onInstallAppUpdate = { url -> openAppUpdateLink(context, url) },
                    )
                    else -> AdminExamsAndStaffTab(
                      isSuperAdmin = isSuperAdmin,
                      courses = courses,
                      staffState = staffState,
                      testQuestionsState = testQuestionsState,
                      onAddStaffClick = { showAddStaffDialog = true },
                      onToggleStaffActive = { staff, active -> viewModel.toggleStaffActive(staff, active) },
                      onDeleteStaff = { staff -> viewModel.deleteStaffMember(staff.id) },
                      onAddQuestionClick = { showAddQuestionDialog = true },
                      onBulkUploadQuestionsClick = { showBulkUploadDialog = true },
                      onDeleteQuestion = { question -> confirmDeleteQuestion = question },
                      onSelectFinalQuestionsClick = { showSelectFinalQuestionsDialog = true },
                      onToggleQuestionFinal = { question, includeInFinal ->
                        val nextPractice = if (!includeInFinal && !question.isIncludedInPractice()) {
                          true
                        } else {
                          question.isIncludedInPractice()
                        }
                        viewModel.toggleQuestionExamInclusion(
                          question = question,
                          includeInPractice = nextPractice,
                          includeInFinal = includeInFinal,
                        )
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

@Composable
internal fun AdminCoursesTab(
  isSuperAdmin: Boolean,
  coursesState: UiState<List<Course>>,
  onCourseClick: (Course) -> Unit,
  onDeleteCourse: (Course) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf("All") }

  val courses = (coursesState as? UiState.Success)?.data.orEmpty()
  val categories = remember(courses) {
    listOf("All") + courses.map { it.category.trim().ifBlank { "General" } }.distinct().sorted()
  }
  LaunchedEffect(categories) {
    if (selectedCategory !in categories) selectedCategory = "All"
  }

  val groupedByCategory = remember(courses, selectedCategory) {
    courses
      .filter { course ->
        selectedCategory == "All" ||
          course.category.trim().ifBlank { "General" }.equals(selectedCategory, ignoreCase = true)
      }
      .groupBy { it.category.trim().ifBlank { "General" } }
      .toSortedMap(String.CASE_INSENSITIVE_ORDER)
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("admin_courses_lazy_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (isSuperAdmin) "Courses & Drive Library" else "Institute Courses & Notes",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = if (isSuperAdmin) {
            "Organized category-wise. Tap a course to manage Drive folders & upload up to 250 MB files."
          } else {
            "Organized category-wise. Tap any course to read uploaded PDF, PPT, or DOCX notes in full screen."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (categories.size > 2) {
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.testTag("admin_course_category_chips"),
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
              .padding(32.dp),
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
        if (courses.isEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = if (isSuperAdmin) {
                  "No courses created yet. Tap '+' to create your first course."
                } else {
                  "No courses created yet. Ask the Super Admin to create a course first."
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          groupedByCategory.forEach { (category, catCourses) ->
            item(key = "cat_hdr_$category") {
              CategorySectionHeader(category = category, count = catCourses.size)
            }
            items(catCourses, key = { it.id }) { course ->
              CourseSummaryCard(
                course = course,
                onClick = { onCourseClick(course) },
                modifier = Modifier.testTag("admin_course_${course.id}"),
                trailingContent = if (isSuperAdmin) {
                  {
                    IconButton(onClick = { onDeleteCourse(course) }) {
                      Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete course ${course.title}",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                } else {
                  null
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminCourseMaterialsView(
  isSuperAdmin: Boolean,
  course: Course,
  materialsState: UiState<List<CourseMaterial>>,
  onUploadClick: () -> Unit,
  onOpenMaterial: (CourseMaterial) -> Unit,
  onDeleteMaterial: (CourseMaterial) -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("admin_materials_lazy_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        accentColor = tokens.primaryAccent,
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${course.code} • ${course.category} • ${course.enrolledEmails.size} enrolled students",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.primaryAccent,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = course.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Question Bank: ${course.practiceQuestionCount} Practice • ${course.finalQuestionCount} Final Exam",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (isSuperAdmin) {
            Button(
              onClick = onUploadClick,
              modifier = Modifier
                .bounceClick()
                .testTag("course_upload_material_button"),
            ) {
              Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Upload Notes to Drive (Up to 250 MB)")
            }
          } else {
            Text(
              text = "Tap any note below to read it full-screen with zoom controls.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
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
              Text(
                text = "No study materials uploaded to this course yet.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          val groupedFolders = materials.groupBy {
            it.folderPathLabel().ifBlank { "Course Root" }
          }
          groupedFolders.forEach { (folderLabel, folderMaterials) ->
            item(key = "admin_folder_$folderLabel") {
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
                isLocked = false,
                onOpenClick = { onOpenMaterial(mat) },
                onDeleteClick = if (isSuperAdmin) {
                  { onDeleteMaterial(mat) }
                } else {
                  null
                },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminStudentsTab(
  isSuperAdmin: Boolean,
  studentsState: UiState<List<StudentRecord>>,
  courses: List<Course>,
  lowestFailedScoreByStudentId: Map<String, Int>,
  onEditStudent: (StudentRecord) -> Unit,
  onExtendLicense: (StudentRecord) -> Unit,
  onToggleTestPermissions: (StudentRecord, Boolean, Boolean) -> Unit,
  onTogglePracticeMultiple: (StudentRecord, Boolean) -> Unit,
  onToggleReexam: (StudentRecord, Boolean) -> Unit,
  onResetPracticeAttempt: (StudentRecord) -> Unit,
  onConfigureTests: (StudentRecord) -> Unit,
  onConductBulkReexam: (List<StudentRecord>) -> Unit,
  onDeactivateStudent: (StudentRecord) -> Unit,
  onDeleteStudent: (StudentRecord) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var filterIndex by remember { mutableIntStateOf(0) }
  var reexamSelectionMode by remember { mutableStateOf(false) }
  var selectedReexamIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  val courseLookup = remember(courses) { courses.associateBy { it.id } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          label = { Text("Search students by name, email, or roll no") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_search_input"),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("All", "Active", "Low Score", "Expired / Inactive").forEachIndexed { index, label ->
            FilterChip(
              selected = filterIndex == index,
              onClick = { filterIndex = index },
              label = { Text(label) },
            )
          }
        }
        val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = reexamSelectionMode,
            onClick = {
              reexamSelectionMode = !reexamSelectionMode
              if (!reexamSelectionMode) selectedReexamIds = emptySet()
            },
            leadingIcon = { Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(if (reexamSelectionMode) "Cancel Reexam Select" else "Select Students for Reexam") },
            modifier = Modifier.testTag("toggle_reexam_select_mode"),
          )
          if (reexamSelectionMode) {
            OutlinedButton(
              onClick = {
                selectedReexamIds = allStudents
                  .filter { it.active && lowestFailedScoreByStudentId.containsKey(it.id) }
                  .map { it.id }
                  .toSet()
              },
              modifier = Modifier.bounceClick(),
            ) {
              Text("Select Low-Score (${lowestFailedScoreByStudentId.size})")
            }
            Button(
              enabled = selectedReexamIds.isNotEmpty(),
              onClick = {
                val chosen = allStudents.filter { it.id in selectedReexamIds }
                selectedReexamIds = emptySet()
                reexamSelectionMode = false
                onConductBulkReexam(chosen)
              },
              modifier = Modifier
                .bounceClick(selectedReexamIds.isNotEmpty())
                .testTag("conduct_bulk_reexam_button"),
            ) {
              Text("Conduct Reexam (${selectedReexamIds.size})")
            }
          }
        }
      }
    }

    when (studentsState) {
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
        item { ErrorBannerCard(studentsState.message) }
      }
      is UiState.Success -> {
        val now = System.currentTimeMillis()
        val query = searchQuery.trim().lowercase()
        val filtered = studentsState.data.filter { student ->
          val matchesQuery = query.isBlank() ||
            student.fullName.lowercase().contains(query) ||
            student.email.lowercase().contains(query) ||
            student.enrollmentNumber.lowercase().contains(query)
          val expiredOrInactive = !student.active || student.isLicenseExpired(now)
          val matchesFilter = when (filterIndex) {
            1 -> !expiredOrInactive
            2 -> lowestFailedScoreByStudentId.containsKey(student.id)
            3 -> expiredOrInactive
            else -> true
          }
          matchesQuery && matchesFilter
        }

        if (filtered.isEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No matching students found.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          items(filtered, key = { it.id }) { student ->
            val tokens = LocalPortalGlassTokens.current
            val lowestScore = lowestFailedScoreByStudentId[student.id]
            val isCheckedForReexam = student.id in selectedReexamIds
            val cardAccent = when {
              lowestScore != null || !student.active || student.isLicenseExpired(now) -> tokens.dangerText
              else -> tokens.successText
            }

            GlassCard(
              accentColor = cardAccent,
              modifier = Modifier
                .fillMaxWidth()
                .then(
                  if (reexamSelectionMode && student.active) {
                    Modifier.clickable {
                      selectedReexamIds = if (isCheckedForReexam) {
                        selectedReexamIds - student.id
                      } else {
                        selectedReexamIds + student.id
                      }
                    }
                  } else {
                    Modifier
                  }
                )
                .testTag("student_card_${student.id}"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (reexamSelectionMode) {
                    Checkbox(
                      checked = isCheckedForReexam,
                      enabled = student.active,
                      onCheckedChange = { checked ->
                        selectedReexamIds = if (checked) {
                          selectedReexamIds + student.id
                        } else {
                          selectedReexamIds - student.id
                        }
                      },
                    )
                    Spacer(Modifier.width(4.dp))
                  }
                  InitialsMonogram(name = student.fullName, size = 46.dp)
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = student.fullName,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${student.enrollmentNumber} • ${student.batchName.ifBlank { "General" }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = student.email,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    LicenseStatusBadge(student = student)
                    if (lowestScore != null) {
                      Surface(color = tokens.dangerBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                          text = "Low Score: $lowestScore%",
                          color = tokens.dangerText,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                      }
                    }
                  }
                }

                val courseLabels = student.assignedCourseIds.mapNotNull { id ->
                  courseLookup[id]?.code
                }
                Text(
                  text = "Expires: ${PortalFormatters.formatDate(student.licenseExpiryMillis)} • Courses: ${
                    if (courseLabels.isEmpty()) "None" else courseLabels.joinToString(", ")
                  }",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider(color = LocalPortalGlassTokens.current.glassBorder)

                // Online MCQ Exam Permission Controls (Available to BOTH Staff & Super Admin)
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = "Online MCQ Test Permissions (Student Tests Tab)",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text("Allow Practice Test", style = MaterialTheme.typography.bodySmall)
                        Text(
                          text = "Max Qs: ${if (student.practiceQuestionLimit > 0) "${student.practiceQuestionLimit}" else "All"} • Timer: ${if (student.practiceTimeLimitMinutes > 0) "${student.practiceTimeLimitMinutes} min" else "Untimed"} • Taken: ${student.practiceAttemptsUsed}x",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Switch(
                        checked = student.practiceTestEnabled,
                        enabled = student.active,
                        onCheckedChange = { enabled ->
                          onToggleTestPermissions(student, enabled, student.finalTestEnabled)
                        },
                        modifier = Modifier.testTag("toggle_practice_${student.id}"),
                      )
                    }
                    // Primary Toggle Button: 1 Time vs Multiple Times Practice Access
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      FilterChip(
                        selected = !student.practiceAllowMultiple,
                        enabled = student.active,
                        onClick = { onTogglePracticeMultiple(student, false) },
                        label = { Text("1 Time") },
                        modifier = Modifier.testTag("practice_one_time_${student.id}"),
                      )
                      FilterChip(
                        selected = student.practiceAllowMultiple,
                        enabled = student.active,
                        onClick = { onTogglePracticeMultiple(student, true) },
                        label = { Text("Multiple Times") },
                        modifier = Modifier.testTag("practice_multi_time_${student.id}"),
                      )
                      if (!student.practiceAllowMultiple && student.practiceAttemptsUsed >= 1 && student.active) {
                        TextButton(
                          onClick = { onResetPracticeAttempt(student) },
                          modifier = Modifier.testTag("reset_practice_attempt_${student.id}"),
                        ) {
                          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                          Spacer(Modifier.width(3.dp))
                          Text("Reset")
                        }
                      }
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text("Allow Final Completion Exam", style = MaterialTheme.typography.bodySmall)
                        Text(
                          text = "Max Qs: ${if (student.finalQuestionLimit > 0) "${student.finalQuestionLimit}" else "All"} • Timer: ${if (student.finalTimeLimitMinutes > 0) "${student.finalTimeLimitMinutes} min" else "Untimed"} • Taken: ${student.finalAttemptsUsed}x",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Switch(
                        checked = student.finalTestEnabled,
                        enabled = student.active,
                        onCheckedChange = { enabled ->
                          onToggleTestPermissions(student, student.practiceTestEnabled, enabled)
                        },
                        modifier = Modifier.testTag("toggle_final_${student.id}"),
                      )
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text("Allow Reexamination", style = MaterialTheme.typography.bodySmall)
                        Text(
                          text = "For low-score students • Reexams Taken: ${student.reexamAttemptsUsed}x",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Switch(
                        checked = student.reexamEnabled,
                        enabled = student.active,
                        onCheckedChange = { enabled ->
                          onToggleReexam(student, enabled)
                        },
                        modifier = Modifier.testTag("toggle_reexam_${student.id}"),
                      )
                    }

                    Text(
                      text = "Auto-Validation Pass Threshold: >= ${student.passingScorePercent}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Medium,
                    )
                    OutlinedButton(
                      onClick = { onConfigureTests(student) },
                      enabled = student.active,
                      modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick(student.active)
                        .testTag("configure_tests_${student.id}"),
                    ) {
                      Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Set Max Question Qty, Time & Pass %")
                    }
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  if (isSuperAdmin) {
                    OutlinedButton(
                      onClick = { onEditStudent(student) },
                      modifier = Modifier
                        .bounceClick()
                        .testTag("edit_student_${student.id}"),
                    ) {
                      Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Edit")
                    }
                    OutlinedButton(
                      onClick = { onExtendLicense(student) },
                      modifier = Modifier
                        .bounceClick()
                        .testTag("extend_license_${student.id}"),
                    ) {
                      Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Extend")
                    }
                  }
                  if (student.active) {
                    OutlinedButton(
                      onClick = { onDeactivateStudent(student) },
                      modifier = Modifier
                        .bounceClick()
                        .testTag("deactivate_student_${student.id}"),
                    ) {
                      Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Deactivate")
                    }
                  }
                  if (isSuperAdmin) {
                    IconButton(
                      onClick = { onDeleteStudent(student) },
                      modifier = Modifier.testTag("delete_student_${student.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete ${student.fullName}",
                        tint = MaterialTheme.colorScheme.error,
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
