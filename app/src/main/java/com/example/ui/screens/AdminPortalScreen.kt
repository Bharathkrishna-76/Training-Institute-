package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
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
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import com.example.BuildConfig
import com.example.R
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.CourseRequestRecord
import com.example.data.model.FreeCourse
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.GitHubReleaseInfo
import com.example.ui.components.AccentRailCard
import com.example.ui.components.AdminFreeCoursesTab
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.AppUpdateNotificationHelper
import com.example.data.local.CourseFolderPath
import com.example.data.local.CourseFolderStore
import com.example.ui.components.CourseFolderActionToolbar
import com.example.ui.components.CourseFolderBreadcrumbBar
import com.example.ui.components.CourseFolderCard
import com.example.ui.components.CourseListSkeleton
import com.example.ui.components.DesignerSymbolButton
import com.example.ui.components.FreeCourseDeadlineDialog
import com.example.ui.components.FreeCourseEditorDialog
import com.example.ui.components.FreeCourseWebRegistrationDialog
import com.example.ui.components.FreeCoursesQuickEntryCard
import com.example.ui.components.GradientHeroBannerCard
import com.example.ui.components.MaterialListSkeleton
import com.example.ui.components.IconBadgeStyle
import com.example.ui.components.PortalActionIconPill
import com.example.ui.components.PortalClassicBottomBar
import com.example.ui.components.PortalCurvedBottomNavBar
import com.example.ui.components.PortalCurvedNavItem
import com.example.ui.components.PortalFloatingPillNavBar
import com.example.ui.components.PortalOutlinedActionButton
import com.example.ui.components.PortalPrimaryButton
import com.example.ui.components.PortalSoftActionButton
import com.example.ui.components.PortalTopTabBar
import com.example.ui.components.StudentCourseRequestsAdminCard
import com.example.ui.components.StudentListSkeleton
import com.example.ui.components.StylishIconBadge
import com.example.ui.components.TonalInsetCard
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.AuroraBackground
import com.example.ui.components.CategorizedOptionItem
import com.example.ui.components.CategorizedOptionTile
import com.example.ui.components.CategorySectionHeader
import com.example.ui.components.CourseSummaryCard
import com.example.ui.components.GlassCard
import com.example.ui.components.InAppDocumentPreviewDialog
import com.example.ui.components.InitialsMonogram
import com.example.ui.components.LaunchAppUpdateDialog
import com.example.ui.components.LicenseStatusBadge
import com.example.ui.components.MaterialItemCard
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.PortalCategorizedDrawerSheet
import com.example.ui.components.PortalCategoryTabItem
import com.example.ui.components.PortalCategoryTabStrip
import com.example.ui.components.PortalDrawerCategory
import com.example.ui.components.PortalDrawerEntry
import com.example.ui.components.PortalExportHelper
import com.example.ui.components.PortalFloatingDock
import com.example.ui.components.PortalFormatters
import com.example.ui.components.ProvidePortalLayoutMetrics
import com.example.ui.components.SecureDialogWindowFlag
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.bounceClick
import com.example.ui.components.currentPortalLayoutMetrics
import com.example.ui.components.openAppUpdateLink
import com.example.ui.components.portalDockItemColors
import com.example.ui.theme.LocalPortalDesignConfig
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.PortalDesignConfig
import com.example.ui.theme.PortalLayoutDensity
import com.example.ui.theme.PortalNavLayoutStyle
import com.example.ui.viewmodel.AdminActionState
import com.example.ui.viewmodel.AdminPortalViewModel
import com.example.ui.viewmodel.MaterialOpenState
import kotlinx.coroutines.launch

private data class AdminRoleNavItem(
  val index: Int,
  val label: String,
  val railLabel: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val contentDescription: String,
  val testTag: String,
)

private data class CenterDockAction(
  val icon: ImageVector,
  val contentDescription: String,
  val testTag: String,
  val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
  profile: UserProfile,
  viewModel: AdminPortalViewModel,
  onSignOut: () -> Unit,
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  designConfig: PortalDesignConfig = PortalDesignConfig.CuratedBest,
  openUpdateRequestId: Int = 0,
  onCycleTheme: () -> Unit = {},
  onSelectThemePreference: (ThemePreference) -> Unit = {},
) {
  val context = LocalContext.current
  val isSuperAdmin = viewModel.isSuperAdmin
  val tokens = LocalPortalGlassTokens.current

  val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
  val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
  val freeCoursesState by viewModel.freeCoursesState.collectAsStateWithLifecycle()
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
  val githubRepoSlug by viewModel.githubRepoSlug.collectAsStateWithLifecycle()
  val githubReleaseState by viewModel.githubReleaseState.collectAsStateWithLifecycle()
  val pendingCourseRequests by viewModel.pendingCourseRequestsState.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showCreateCourseDialog by remember { mutableStateOf(false) }
  var showAddFreeCourseDialog by remember { mutableStateOf(false) }
  var editingFreeCourse by remember { mutableStateOf<FreeCourse?>(null) }
  var deadlineFreeCourse by remember { mutableStateOf<FreeCourse?>(null) }
  var confirmDeleteFreeCourse by remember { mutableStateOf<FreeCourse?>(null) }
  var webRegistrationFreeCourse by remember { mutableStateOf<FreeCourse?>(null) }
  var showUploadMaterialDialog by remember { mutableStateOf(false) }
  var showAddStaffDialog by remember { mutableStateOf(false) }
  var showAddQuestionDialog by remember { mutableStateOf(false) }
  var editingQuestion by remember { mutableStateOf<TestQuestion?>(null) }
  var duplicatingQuestion by remember { mutableStateOf<TestQuestion?>(null) }
  var showSelectFinalQuestionsDialog by remember { mutableStateOf(false) }
  var showBulkUploadDialog by remember { mutableStateOf(false) }
  var showLaunchUpdateDialog by remember { mutableStateOf(false) }
  var prefilledGitHubRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
  var githubDirectInstallRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
  var showStaffUpdateDialog by remember { mutableStateOf(false) }
  var autoStartUpdateDownload by remember { mutableStateOf(false) }
  var dismissedUpdateKey by rememberSaveable { mutableStateOf("") }
  var showPreviewUpdateDialog by remember { mutableStateOf(false) }
  var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var showAddStudentDialog by remember { mutableStateOf(false) }
  var extendingStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var configuringTestsStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var bulkReexamStudents by remember { mutableStateOf<List<StudentRecord>>(emptyList()) }
  var confirmDeactivateStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var confirmDeleteStudent by remember { mutableStateOf<StudentRecord?>(null) }
  var confirmDeleteCourse by remember { mutableStateOf<Course?>(null) }
  var confirmDeleteQuestion by remember { mutableStateOf<TestQuestion?>(null) }
  var showQuickActionsSheet by remember { mutableStateOf(false) }
  var currentFolderPath by remember(selectedCourseId) { mutableStateOf(CourseFolderPath("", "")) }
  var folderRegistryVersion by remember { mutableIntStateOf(0) }
  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var renamingFolderTarget by remember { mutableStateOf<Pair<CourseFolderPath, Int>?>(null) }
  var movingMaterialTarget by remember { mutableStateOf<CourseMaterial?>(null) }
  var deletingEmptyFolderTarget by remember { mutableStateOf<CourseFolderPath?>(null) }

  val freeCourses = (freeCoursesState as? UiState.Success)?.data.orEmpty()
  val visibleFreeCoursesForRole = remember(freeCourses, isSuperAdmin) {
    if (isSuperAdmin) freeCourses else freeCourses.filterNot { it.blocked }
  }
  val openFreeCoursesCount = remember(visibleFreeCoursesForRole) {
    visibleFreeCoursesForRole.count { it.canRegister() }
  }

  val snackbarHostState = remember { SnackbarHostState() }
  val isUpdateAvailable = appUpdateRelease?.isUpdateAvailable(BuildConfig.VERSION_CODE) == true

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    val rel = appUpdateRelease
    if (granted && isUpdateAvailable && rel != null) {
      AppUpdateNotificationHelper.notifyUpdateAvailable(context, rel)
    }
  }

  LaunchedEffect(Unit) {
    AppUpdateNotificationHelper.ensureChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !AppUpdateNotificationHelper.hasNotificationPermission(context)
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(openUpdateRequestId, appUpdateRelease) {
    if (openUpdateRequestId > 0 && appUpdateRelease != null) {
      autoStartUpdateDownload = isUpdateAvailable
      showStaffUpdateDialog = true
      if (!isUpdateAvailable) {
        showPreviewUpdateDialog = true
      }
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
      if ((rel.mandatory && !isSuperAdmin) || releaseKey != dismissedUpdateKey) {
        showStaffUpdateDialog = true
      }
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAppUpdatesSilently(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    viewModel.refreshSyncedSheetInfo(context)
    while (true) {
      delay(5 * 60_000L)
      viewModel.refreshAppUpdatesSilently(context)
    }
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

  val allCourseLogs = (logsState as? UiState.Success)?.data.orEmpty()
  val currentCourseMaterials = (courseMaterialsState as? UiState.Success)?.data.orEmpty()
  val mergedCourseFolders = remember(selectedCourse?.id, folderRegistryVersion, allCourseLogs, currentCourseMaterials) {
    val cid = selectedCourse?.id.orEmpty()
    if (cid.isBlank()) {
      emptyList()
    } else {
      val local = CourseFolderStore.loadLocalFolders(context, cid)
      val synced = CourseFolderStore.replayFoldersFromLogs(cid, allCourseLogs)
      CourseFolderStore.mergeAllFolders(local, synced, currentCourseMaterials)
    }
  }

  if (selectedCourse != null) {
    BackHandler {
      when {
        currentFolderPath.subFolder.isNotBlank() ->
          currentFolderPath = CourseFolderPath(currentFolderPath.mainFolder, "")
        !currentFolderPath.isRoot ->
          currentFolderPath = CourseFolderPath("", "")
        else -> viewModel.selectCourse(null)
      }
    }
  }

  // Dialogs
  if (isSuperAdmin && showLaunchUpdateDialog) {
    LaunchAppUpdateDialog(
      existingRelease = appUpdateRelease,
      currentVersionCode = BuildConfig.VERSION_CODE,
      currentVersionName = BuildConfig.VERSION_NAME,
      prefilledGitHubRelease = prefilledGitHubRelease,
      savedGitHubRepo = githubRepoSlug,
      onFetchFromGitHub = { repoInput, onLoaded, onError ->
        viewModel.fetchLatestGitHubReleaseForDialog(
          context = context,
          rawRepoInput = repoInput,
          onLoaded = onLoaded,
          onError = onError,
        )
      },
      onPublish = { versionCode, versionName, title, notes, url, mandatory ->
        showLaunchUpdateDialog = false
        prefilledGitHubRelease = null
        viewModel.publishAppUpdate(
          versionCode = versionCode,
          versionName = versionName,
          releaseTitle = title,
          releaseNotes = notes,
          downloadUrl = url,
          mandatory = mandatory,
        )
      },
      onDismiss = {
        showLaunchUpdateDialog = false
        prefilledGitHubRelease = null
      },
    )
  }

  githubDirectInstallRelease?.let { ghRelease ->
    AppUpdatePromptDialog(
      release = ghRelease.toAppUpdateRelease(),
      currentVersionName = BuildConfig.VERSION_NAME,
      currentVersionCode = BuildConfig.VERSION_CODE,
      allowDismissEvenIfMandatory = true,
      expectedSha256 = ghRelease.apkAsset?.sha256Digest,
      onDismiss = { githubDirectInstallRelease = null },
    )
  }

  if ((isUpdateAvailable && showStaffUpdateDialog || showPreviewUpdateDialog) && appUpdateRelease != null) {
    val activeRelease = appUpdateRelease!!
    AppUpdatePromptDialog(
      release = activeRelease,
      currentVersionName = BuildConfig.VERSION_NAME,
      currentVersionCode = BuildConfig.VERSION_CODE,
      allowDismissEvenIfMandatory = isSuperAdmin || showPreviewUpdateDialog,
      autoStartDownload = autoStartUpdateDownload && isUpdateAvailable,
      onDismiss = {
        dismissedUpdateKey = "${activeRelease.versionCode}_${activeRelease.publishedAtMillis}"
        autoStartUpdateDownload = false
        showStaffUpdateDialog = false
        showPreviewUpdateDialog = false
      },
    )
  }

  if (isSuperAdmin && showCreateCourseDialog) {
    CreateCourseDialog(
      onConfirm = { title, code, category, instructor, description ->
        showCreateCourseDialog = false
        viewModel.createCourse(title, code, category, instructor, description, context = context)
      },
      onConfirmWithFolders = { title, code, category, instructor, description, initialFolders ->
        showCreateCourseDialog = false
        viewModel.createCourse(
          title = title,
          code = code,
          category = category,
          instructor = instructor,
          description = description,
          initialFolders = initialFolders,
          context = context,
        )
      },
      onDismiss = { showCreateCourseDialog = false },
    )
  }

  if (isSuperAdmin && (showAddStudentDialog || editingStudent != null)) {
    val otherStudentEmails = remember(students, editingStudent) {
      students
        .filter { it.id != editingStudent?.id }
        .map { com.example.data.repository.PortalRepository.normalizeEmail(it.email) }
        .filter { it.isNotBlank() }
        .toSet()
    }
    val existingStaffEmails = remember(staffState) {
      (staffState as? UiState.Success)?.data
        .orEmpty()
        .map { com.example.data.repository.PortalRepository.normalizeEmail(it.email) }
        .filter { it.isNotBlank() }
        .toSet()
    }
    StudentEditorDialog(
      existingStudent = editingStudent,
      availableCourses = courses,
      existingStudentEmails = otherStudentEmails,
      existingStaffEmails = existingStaffEmails,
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
    val existingStaffEmails = remember(staffState) {
      (staffState as? UiState.Success)?.data
        .orEmpty()
        .map { com.example.data.repository.PortalRepository.normalizeEmail(it.email) }
        .filter { it.isNotBlank() }
        .toSet()
    }
    val existingStudentEmails = remember(students) {
      students
        .map { com.example.data.repository.PortalRepository.normalizeEmail(it.email) }
        .filter { it.isNotBlank() }
        .toSet()
    }
    AddStaffDialog(
      existingStaffEmails = existingStaffEmails,
      existingStudentEmails = existingStudentEmails,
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
      onConfirmWithCourses = { pEnabled, fEnabled, pQty, pMin, fQty, fMin, passPct, allowMultiple, reexamEnabled, pCourses, fCourses, rCourses ->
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
          practiceTestCourseIds = pCourses,
          finalTestCourseIds = fCourses,
          reexamCourseIds = rCourses,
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

  val courseQuestionCountLookup: (String) -> Int = { courseId ->
    testQuestions.count { it.courseId == courseId }
  }

  if (showAddQuestionDialog) {
    AddTestQuestionDialog(
      courses = courses,
      initialCourse = selectedCourse,
      existingCourseQuestionCount = courseQuestionCountLookup,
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

  if (editingQuestion != null) {
    val targetQ = editingQuestion!!
    AddTestQuestionDialog(
      courses = courses,
      initialCourse = courses.firstOrNull { it.id == targetQ.courseId } ?: selectedCourse,
      existingQuestion = targetQ,
      isDuplicateMode = false,
      existingCourseQuestionCount = courseQuestionCountLookup,
      onConfirm = { course, mode, questionText, options, correctIdx, includeInPractice, includeInFinal ->
        editingQuestion = null
        viewModel.updateTestQuestion(
          existingQuestion = targetQ,
          course = course,
          testMode = mode,
          questionText = questionText,
          options = options,
          correctOptionIndex = correctIdx,
          includeInPractice = includeInPractice,
          includeInFinal = includeInFinal,
        )
      },
      onDismiss = { editingQuestion = null },
    )
  }

  if (duplicatingQuestion != null) {
    val sourceQ = duplicatingQuestion!!
    AddTestQuestionDialog(
      courses = courses,
      initialCourse = courses.firstOrNull { it.id == sourceQ.courseId } ?: selectedCourse,
      existingQuestion = sourceQ,
      isDuplicateMode = true,
      existingCourseQuestionCount = courseQuestionCountLookup,
      onConfirm = { course, mode, questionText, options, correctIdx, includeInPractice, includeInFinal ->
        duplicatingQuestion = null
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
      onDismiss = { duplicatingQuestion = null },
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
      existingCourseQuestionCount = courseQuestionCountLookup,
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
      existingFolders = mergedCourseFolders,
      initialMainFolder = currentFolderPath.mainFolder.ifBlank { selectedCourse.code },
      initialSubFolder = currentFolderPath.subFolder,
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

  if (isSuperAdmin && showCreateFolderDialog && selectedCourse != null) {
    CreateCourseFolderDialog(
      parentPath = currentFolderPath,
      onConfirm = { newFolderName ->
        showCreateFolderDialog = false
        val targetMain = if (currentFolderPath.isRoot) newFolderName else currentFolderPath.mainFolder
        val targetSub = if (currentFolderPath.isRoot) "" else newFolderName
        viewModel.createCourseFolder(context, selectedCourse, targetMain, targetSub)
        folderRegistryVersion += 1
      },
      onDismiss = { showCreateFolderDialog = false },
    )
  }

  if (isSuperAdmin && renamingFolderTarget != null && selectedCourse != null) {
    val (targetPath, count) = renamingFolderTarget!!
    RenameCourseFolderDialog(
      targetPath = targetPath,
      fileCount = count,
      onConfirm = { newName ->
        renamingFolderTarget = null
        val newMain = if (targetPath.subFolder.isBlank()) newName else targetPath.mainFolder
        val newSub = if (targetPath.subFolder.isBlank()) "" else newName
        viewModel.renameCourseFolder(
          context = context,
          course = selectedCourse,
          oldMain = targetPath.mainFolder,
          oldSub = targetPath.subFolder,
          newMain = newMain,
          newSub = newSub,
        )
        if (currentFolderPath.mainFolder.equals(targetPath.mainFolder, ignoreCase = true) &&
          (targetPath.subFolder.isBlank() || currentFolderPath.subFolder.equals(targetPath.subFolder, ignoreCase = true))
        ) {
          currentFolderPath = CourseFolderPath(
            mainFolder = newMain,
            subFolder = if (targetPath.subFolder.isBlank()) currentFolderPath.subFolder else newSub,
          )
        }
        folderRegistryVersion += 1
      },
      onDismiss = { renamingFolderTarget = null },
    )
  }

  if (isSuperAdmin && movingMaterialTarget != null && selectedCourse != null) {
    val mat = movingMaterialTarget!!
    MoveMaterialToFolderDialog(
      material = mat,
      existingFolders = mergedCourseFolders,
      onConfirm = { targetMain, targetSub ->
        movingMaterialTarget = null
        viewModel.moveMaterialToFolder(
          context = context,
          course = selectedCourse,
          material = mat,
          targetMainFolder = targetMain,
          targetSubFolder = targetSub,
        )
        folderRegistryVersion += 1
      },
      onDismiss = { movingMaterialTarget = null },
    )
  }

  if (isSuperAdmin && deletingEmptyFolderTarget != null && selectedCourse != null) {
    val target = deletingEmptyFolderTarget!!
    AlertDialog(
      onDismissRequest = { deletingEmptyFolderTarget = null },
      title = { Text("Delete Empty Folder?") },
      text = {
        SecureDialogWindowFlag()
        Text("Remove empty folder '${target.displayLabel}' from ${selectedCourse.code}?")
      },
      confirmButton = {
        Button(
          onClick = {
            deletingEmptyFolderTarget = null
            viewModel.deleteEmptyCourseFolder(context, selectedCourse, target.mainFolder, target.subFolder)
            if (currentFolderPath.key == target.key) {
              currentFolderPath = if (target.subFolder.isNotBlank()) {
                CourseFolderPath(target.mainFolder, "")
              } else {
                CourseFolderPath("", "")
              }
            }
            folderRegistryVersion += 1
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_empty_folder_button"),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingEmptyFolderTarget = null }) { Text("Cancel") }
      },
    )
  }

  if (confirmDeactivateStudent != null) {
    val target = confirmDeactivateStudent!!
    AlertDialog(
      onDismissRequest = { confirmDeactivateStudent = null },
      title = { Text("Deactivate Student?") },
      text = {
        SecureDialogWindowFlag()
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
      text = {
        SecureDialogWindowFlag()
        Text("Permanently remove ${target.fullName} (${target.email}) from the institute roster?")
      },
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
      text = {
        SecureDialogWindowFlag()
        Text("Delete ${target.code} — ${target.title} and all linked material entries?")
      },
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
      text = {
        SecureDialogWindowFlag()
        Text("Remove this ${target.parsedMode.label} question from ${target.courseCode}?")
      },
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

  if (isSuperAdmin && (showAddFreeCourseDialog || editingFreeCourse != null)) {
    val existing = editingFreeCourse
    FreeCourseEditorDialog(
      existingCourse = existing,
      onConfirm = { title, provider, category, description, registrationUrl, deadlineMillis, blocked ->
        showAddFreeCourseDialog = false
        editingFreeCourse = null
        if (existing == null) {
          viewModel.createFreeCourse(
            title = title,
            provider = provider,
            category = category,
            description = description,
            registrationUrl = registrationUrl,
            deadlineMillis = deadlineMillis,
            blocked = blocked,
          )
        } else {
          viewModel.updateFreeCourse(
            existing = existing,
            title = title,
            provider = provider,
            category = category,
            description = description,
            registrationUrl = registrationUrl,
            deadlineMillis = deadlineMillis,
            blocked = blocked,
          )
        }
      },
      onDismiss = {
        showAddFreeCourseDialog = false
        editingFreeCourse = null
      },
    )
  }

  if (isSuperAdmin && deadlineFreeCourse != null) {
    val target = deadlineFreeCourse!!
    FreeCourseDeadlineDialog(
      course = target,
      onConfirm = { newDeadline ->
        deadlineFreeCourse = null
        viewModel.updateFreeCourseDeadline(target, newDeadline)
      },
      onDismiss = { deadlineFreeCourse = null },
    )
  }

  if (isSuperAdmin && confirmDeleteFreeCourse != null) {
    val target = confirmDeleteFreeCourse!!
    AlertDialog(
      onDismissRequest = { confirmDeleteFreeCourse = null },
      title = { Text("Remove Free Course?") },
      text = {
        SecureDialogWindowFlag()
        Text("Remove '${target.title}' (${target.provider}) from Students and Staff?")
      },
      confirmButton = {
        Button(
          onClick = {
            confirmDeleteFreeCourse = null
            viewModel.deleteFreeCourse(target)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Remove") }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteFreeCourse = null }) { Text("Cancel") }
      },
    )
  }

  if (webRegistrationFreeCourse != null) {
    FreeCourseWebRegistrationDialog(
      course = webRegistrationFreeCourse!!,
      onDismiss = { webRegistrationFreeCourse = null },
    )
  }

  if (showQuickActionsSheet) {
    ModalBottomSheet(
      onDismissRequest = { showQuickActionsSheet = false },
      properties = androidx.compose.material3.ModalBottomSheetProperties(
        securePolicy = com.example.ui.components.currentDialogSecurePolicy(),
      ),
      containerColor = tokens.glassSurfaceElevated,
      contentColor = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.testTag("admin_quick_actions_sheet"),
    ) {
      SecureDialogWindowFlag()
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = if (isSuperAdmin) "Quick Actions" else "Faculty Quick Actions",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(bottom = 4.dp),
        )
        if (isSuperAdmin) {
          CategorizedOptionTile(
            item = CategorizedOptionItem(
              id = "qa_free_course",
              title = "Add Free Course Link",
              icon = Icons.Filled.Language,
              accentColor = tokens.tealAccent,
              testTag = "quick_action_add_free_course",
              onClick = {
                showQuickActionsSheet = false
                selectedTab = 7
                showAddFreeCourseDialog = true
              },
            ),
          )
          CategorizedOptionTile(
            item = CategorizedOptionItem(
              id = "qa_course",
              title = "Create Course",
              icon = Icons.Filled.Add,
              accentColor = tokens.primaryAccent,
              testTag = "quick_action_create_course",
              onClick = {
                showQuickActionsSheet = false
                showCreateCourseDialog = true
              },
            ),
          )
          CategorizedOptionTile(
            item = CategorizedOptionItem(
              id = "qa_student",
              title = "Enroll Student",
              icon = Icons.Filled.PersonAdd,
              accentColor = tokens.successText,
              testTag = "quick_action_add_student",
              onClick = {
                showQuickActionsSheet = false
                showAddStudentDialog = true
              },
            ),
          )
          CategorizedOptionTile(
            item = CategorizedOptionItem(
              id = "qa_staff",
              title = "Add Staff Member",
              icon = Icons.Filled.Badge,
              accentColor = MaterialTheme.colorScheme.secondary,
              testTag = "quick_action_add_staff",
              onClick = {
                showQuickActionsSheet = false
                showAddStaffDialog = true
              },
            ),
          )
        } else {
          CategorizedOptionTile(
            item = CategorizedOptionItem(
              id = "qa_free_courses_staff",
              title = "Free Online Courses",
              icon = Icons.Filled.Language,
              accentColor = tokens.tealAccent,
              testTag = "quick_action_free_courses_staff",
              onClick = {
                showQuickActionsSheet = false
                selectedTab = 7
              },
            ),
          )
        }
        if (courses.isNotEmpty()) {
          CategorizedOptionTile(
            item = CategorizedOptionItem(
              id = "qa_mcq",
              title = "Add MCQ Question",
              icon = Icons.Filled.Quiz,
              accentColor = tokens.primaryAccent,
              testTag = "quick_action_add_mcq",
              onClick = {
                showQuickActionsSheet = false
                showAddQuestionDialog = true
              },
            ),
          )
          CategorizedOptionTile(
            item = CategorizedOptionItem(
              id = "qa_bulk_mcq",
              title = "Bulk Upload MCQs",
              icon = Icons.Filled.UploadFile,
              accentColor = MaterialTheme.colorScheme.secondary,
              testTag = "quick_action_bulk_mcq",
              onClick = {
                showQuickActionsSheet = false
                showBulkUploadDialog = true
              },
            ),
          )
        }
        CategorizedOptionTile(
          item = CategorizedOptionItem(
            id = "qa_analytics",
            title = "Analytics & Charts",
            icon = Icons.Filled.Analytics,
            accentColor = tokens.roseAccent,
            testTag = "quick_action_analytics",
            onClick = {
              showQuickActionsSheet = false
              selectedTab = 5
            },
          ),
        )
        CategorizedOptionTile(
          item = CategorizedOptionItem(
            id = "qa_sync",
            title = "Logs & Sheets",
            icon = Icons.Filled.History,
            accentColor = tokens.amberAccent,
            testTag = "quick_action_sync_hub",
            onClick = {
              showQuickActionsSheet = false
              selectedTab = 3
            },
          ),
        )
      }
    }
  }

  val roleNavItems = remember(isSuperAdmin) {
    if (isSuperAdmin) {
      listOf(
        AdminRoleNavItem(
          index = 0,
          label = "Home",
          railLabel = "Dashboard",
          selectedIcon = Icons.Filled.Home,
          unselectedIcon = Icons.Outlined.Home,
          contentDescription = "Super Admin Home & Results",
          testTag = "admin_tab_analytics",
        ),
        AdminRoleNavItem(
          index = 1,
          label = "Courses",
          railLabel = "Courses",
          selectedIcon = Icons.Filled.MenuBook,
          unselectedIcon = Icons.Outlined.MenuBook,
          contentDescription = "Courses & Drive Library",
          testTag = "admin_tab_courses",
        ),
        AdminRoleNavItem(
          index = 2,
          label = "Students",
          railLabel = "Students",
          selectedIcon = Icons.Filled.School,
          unselectedIcon = Icons.Outlined.School,
          contentDescription = "Student Roster & Licenses",
          testTag = "admin_tab_students",
        ),
        AdminRoleNavItem(
          index = 3,
          label = "Hub",
          railLabel = "Logs & Sync",
          selectedIcon = Icons.Filled.History,
          unselectedIcon = Icons.Outlined.History,
          contentDescription = "Logs & Sheets",
          testTag = "admin_tab_sheet_sync",
        ),
        AdminRoleNavItem(
          index = 4,
          label = "Exams",
          railLabel = "Staff & Exams",
          selectedIcon = Icons.Filled.Quiz,
          unselectedIcon = Icons.Outlined.Quiz,
          contentDescription = "Staff & MCQ Exam Bank",
          testTag = "admin_tab_exams_staff",
        ),
        AdminRoleNavItem(
          index = 5,
          label = "Analytics",
          railLabel = "Analytics",
          selectedIcon = Icons.Filled.Analytics,
          unselectedIcon = Icons.Outlined.Analytics,
          contentDescription = "Analytics & Data Charts",
          testTag = "admin_tab_analytics_charts",
        ),
        AdminRoleNavItem(
          index = 6,
          label = "Profile",
          railLabel = "Profile",
          selectedIcon = Icons.Filled.Person,
          unselectedIcon = Icons.Outlined.Person,
          contentDescription = "My Profile & Check Update",
          testTag = "admin_tab_profile",
        ),
        AdminRoleNavItem(
          index = 7,
          label = "Free",
          railLabel = "Free Courses",
          selectedIcon = Icons.Filled.Language,
          unselectedIcon = Icons.Outlined.Language,
          contentDescription = "Free Online Courses Hub",
          testTag = "admin_tab_free_courses",
        ),
      )
    } else {
      listOf(
        AdminRoleNavItem(
          index = 0,
          label = "Home",
          railLabel = "Staff Home",
          selectedIcon = Icons.Filled.Home,
          unselectedIcon = Icons.Outlined.Home,
          contentDescription = "Staff Dashboard",
          testTag = "admin_tab_analytics",
        ),
        AdminRoleNavItem(
          index = 1,
          label = "Notes",
          railLabel = "Course Notes",
          selectedIcon = Icons.Filled.MenuBook,
          unselectedIcon = Icons.Outlined.MenuBook,
          contentDescription = "Course Study Notes",
          testTag = "admin_tab_courses",
        ),
        AdminRoleNavItem(
          index = 2,
          label = "Students",
          railLabel = "Students",
          selectedIcon = Icons.Filled.School,
          unselectedIcon = Icons.Outlined.School,
          contentDescription = "Student Exam Controls",
          testTag = "admin_tab_students",
        ),
        AdminRoleNavItem(
          index = 3,
          label = "Sync",
          railLabel = "Logs & Sync",
          selectedIcon = Icons.Filled.History,
          unselectedIcon = Icons.Outlined.History,
          contentDescription = "Logs & Sheets",
          testTag = "admin_tab_sheet_sync",
        ),
        AdminRoleNavItem(
          index = 4,
          label = "MCQs",
          railLabel = "MCQ Bank",
          selectedIcon = Icons.Filled.Quiz,
          unselectedIcon = Icons.Outlined.Quiz,
          contentDescription = "MCQ Exam Question Bank",
          testTag = "admin_tab_exams_staff",
        ),
        AdminRoleNavItem(
          index = 5,
          label = "Analytics",
          railLabel = "Analytics",
          selectedIcon = Icons.Filled.Analytics,
          unselectedIcon = Icons.Outlined.Analytics,
          contentDescription = "Analytics & Data Charts",
          testTag = "admin_tab_analytics_charts",
        ),
        AdminRoleNavItem(
          index = 6,
          label = "Profile",
          railLabel = "Profile",
          selectedIcon = Icons.Filled.Person,
          unselectedIcon = Icons.Outlined.Person,
          contentDescription = "My Profile & Check Update",
          testTag = "admin_tab_profile",
        ),
        AdminRoleNavItem(
          index = 7,
          label = "Free",
          railLabel = "Free Courses",
          selectedIcon = Icons.Filled.Language,
          unselectedIcon = Icons.Outlined.Language,
          contentDescription = "Free Online Courses Hub",
          testTag = "admin_tab_free_courses",
        ),
      )
    }
  }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val drawerScope = rememberCoroutineScope()
  val questionsCount = (testQuestionsState as? UiState.Success)?.data?.size ?: 0
  val staffCount = (staffState as? UiState.Success)?.data?.size ?: 0

  BackHandler(enabled = drawerState.isOpen) {
    drawerScope.launch { drawerState.close() }
  }
  BackHandler(enabled = selectedCourse == null && !drawerState.isOpen && selectedTab != 0) {
    selectedTab = 0
  }

  val closeAndRun: (() -> Unit) -> Unit = { action ->
    drawerScope.launch {
      drawerState.close()
      action()
    }
  }

  val sidebarCategories = remember(
    isSuperAdmin,
    selectedTab,
    courses.size,
    visibleFreeCoursesForRole.size,
    students.size,
    questionsCount,
    staffCount,
    isUpdateAvailable,
    tokens,
  ) {
    if (isSuperAdmin) {
      listOf(
        PortalDrawerCategory(
          title = "Overview",
          accentColor = tokens.primaryAccent,
          items = listOf(
            PortalDrawerEntry(
              id = "sb_home",
              label = "Dashboard",
              icon = Icons.Filled.Home,
              selected = selectedTab == 0,
              accentColor = tokens.primaryAccent,
              testTag = "sidebar_item_dashboard",
              onClick = { closeAndRun { selectedTab = 0 } },
            ),
            PortalDrawerEntry(
              id = "sb_analytics",
              label = "Analytics & Charts",
              icon = Icons.Filled.Analytics,
              selected = selectedTab == 5,
              accentColor = tokens.roseAccent,
              testTag = "sidebar_item_analytics",
              onClick = { closeAndRun { selectedTab = 5 } },
            ),
          ),
        ),
        PortalDrawerCategory(
          title = "Academics",
          accentColor = tokens.tealAccent,
          items = buildList {
            add(
              PortalDrawerEntry(
                id = "sb_courses",
                label = "Courses & Drive",
                icon = Icons.Filled.MenuBook,
                selected = selectedTab == 1,
                badgeText = "${courses.size}",
                testTag = "sidebar_item_courses",
                onClick = { closeAndRun { selectedTab = 1 } },
              )
            )
            add(
              PortalDrawerEntry(
                id = "sb_free_courses",
                label = "Free Online Courses",
                icon = Icons.Filled.Language,
                selected = selectedTab == 7,
                badgeText = "${visibleFreeCoursesForRole.size}",
                testTag = "sidebar_item_free_courses",
                onClick = { closeAndRun { selectedTab = 7 } },
              )
            )
            add(
              PortalDrawerEntry(
                id = "sb_add_free_course",
                label = "Add Free Course Link",
                icon = Icons.Filled.Add,
                testTag = "sidebar_item_add_free_course",
                onClick = { closeAndRun { selectedTab = 7; showAddFreeCourseDialog = true } },
              )
            )
            add(
              PortalDrawerEntry(
                id = "sb_mcqs",
                label = "MCQ Exam Bank",
                icon = Icons.Filled.Quiz,
                selected = selectedTab == 4,
                badgeText = "$questionsCount",
                testTag = "sidebar_item_exams",
                onClick = { closeAndRun { selectedTab = 4 } },
              )
            )
            add(
              PortalDrawerEntry(
                id = "sb_create_course",
                label = "Create Course",
                icon = Icons.Filled.Add,
                testTag = "sidebar_item_create_course",
                onClick = { closeAndRun { showCreateCourseDialog = true } },
              )
            )
            if (courses.isNotEmpty()) {
              add(
                PortalDrawerEntry(
                  id = "sb_bulk_mcq",
                  label = "Bulk Upload MCQs",
                  icon = Icons.Filled.UploadFile,
                  testTag = "sidebar_item_bulk_mcq",
                  onClick = { closeAndRun { showBulkUploadDialog = true } },
                )
              )
            }
          },
        ),
        PortalDrawerCategory(
          title = "People",
          accentColor = tokens.successText,
          items = listOf(
            PortalDrawerEntry(
              id = "sb_students",
              label = "Students & Licenses",
              icon = Icons.Filled.School,
              selected = selectedTab == 2,
              badgeText = "${students.size}",
              testTag = "sidebar_item_students",
              onClick = { closeAndRun { selectedTab = 2 } },
            ),
            PortalDrawerEntry(
              id = "sb_enroll_student",
              label = "Enroll Student",
              icon = Icons.Filled.PersonAdd,
              testTag = "sidebar_item_enroll_student",
              onClick = { closeAndRun { showAddStudentDialog = true } },
            ),
            PortalDrawerEntry(
              id = "sb_staff",
              label = "Staff Team",
              icon = Icons.Filled.Badge,
              badgeText = "$staffCount",
              testTag = "sidebar_item_staff",
              onClick = { closeAndRun { selectedTab = 4 } },
            ),
            PortalDrawerEntry(
              id = "sb_add_staff",
              label = "Add Staff Member",
              icon = Icons.Filled.Add,
              testTag = "sidebar_item_add_staff",
              onClick = { closeAndRun { showAddStaffDialog = true } },
            ),
          ),
        ),
        PortalDrawerCategory(
          title = "Operations & Sync",
          accentColor = tokens.amberAccent,
          items = listOf(
            PortalDrawerEntry(
              id = "sb_sync",
              label = "Logs & Sheets",
              icon = Icons.Filled.History,
              selected = selectedTab == 3,
              testTag = "sidebar_item_sync",
              onClick = { closeAndRun { selectedTab = 3 } },
            ),
          ),
        ),
        PortalDrawerCategory(
          title = "Account",
          accentColor = tokens.primaryAccent,
          items = listOf(
            PortalDrawerEntry(
              id = "sb_profile",
              label = "Profile & Check Update",
              icon = Icons.Filled.Person,
              selected = selectedTab == 6,
              badgeText = if (isUpdateAvailable) "New" else null,
              testTag = "sidebar_item_profile",
              onClick = { closeAndRun { selectedTab = 6 } },
            ),
            PortalDrawerEntry(
              id = "sb_signout",
              label = "Sign Out",
              icon = Icons.AutoMirrored.Filled.Logout,
              isDanger = true,
              testTag = "sidebar_item_sign_out",
              onClick = { closeAndRun { onSignOut() } },
            ),
          ),
        ),
      )
    } else {
      listOf(
        PortalDrawerCategory(
          title = "Overview",
          accentColor = tokens.primaryAccent,
          items = listOf(
            PortalDrawerEntry(
              id = "sb_home",
              label = "Dashboard",
              icon = Icons.Filled.Home,
              selected = selectedTab == 0,
              accentColor = tokens.primaryAccent,
              testTag = "sidebar_item_dashboard",
              onClick = { closeAndRun { selectedTab = 0 } },
            ),
            PortalDrawerEntry(
              id = "sb_analytics",
              label = "Analytics & Charts",
              icon = Icons.Filled.Analytics,
              selected = selectedTab == 5,
              accentColor = tokens.roseAccent,
              testTag = "sidebar_item_analytics",
              onClick = { closeAndRun { selectedTab = 5 } },
            ),
          ),
        ),
        PortalDrawerCategory(
          title = "Academics",
          accentColor = tokens.tealAccent,
          items = buildList {
            add(
              PortalDrawerEntry(
                id = "sb_notes",
                label = "Course Notes & PDFs",
                icon = Icons.Filled.MenuBook,
                selected = selectedTab == 1,
                badgeText = "${courses.size}",
                testTag = "sidebar_item_courses",
                onClick = { closeAndRun { selectedTab = 1 } },
              )
            )
            add(
              PortalDrawerEntry(
                id = "sb_free_courses_staff",
                label = "Free Online Courses",
                icon = Icons.Filled.Language,
                selected = selectedTab == 7,
                badgeText = "${visibleFreeCoursesForRole.size}",
                testTag = "sidebar_item_free_courses",
                onClick = { closeAndRun { selectedTab = 7 } },
              )
            )
            add(
              PortalDrawerEntry(
                id = "sb_mcqs",
                label = "MCQ Exam Bank",
                icon = Icons.Filled.Quiz,
                selected = selectedTab == 4,
                badgeText = "$questionsCount",
                testTag = "sidebar_item_exams",
                onClick = { closeAndRun { selectedTab = 4 } },
              )
            )
            if (courses.isNotEmpty()) {
              add(
                PortalDrawerEntry(
                  id = "sb_add_mcq",
                  label = "Add MCQ Question",
                  icon = Icons.Filled.Add,
                  testTag = "sidebar_item_add_mcq",
                  onClick = { closeAndRun { showAddQuestionDialog = true } },
                )
              )
              add(
                PortalDrawerEntry(
                  id = "sb_bulk_mcq",
                  label = "Bulk Upload MCQs",
                  icon = Icons.Filled.UploadFile,
                  testTag = "sidebar_item_bulk_mcq",
                  onClick = { closeAndRun { showBulkUploadDialog = true } },
                )
              )
            }
          },
        ),
        PortalDrawerCategory(
          title = "Students & Sync",
          accentColor = tokens.successText,
          items = listOf(
            PortalDrawerEntry(
              id = "sb_students",
              label = "Student Exam Access",
              icon = Icons.Filled.School,
              selected = selectedTab == 2,
              badgeText = "${students.size}",
              testTag = "sidebar_item_students",
              onClick = { closeAndRun { selectedTab = 2 } },
            ),
            PortalDrawerEntry(
              id = "sb_sync",
              label = "Logs & Sheets",
              icon = Icons.Filled.History,
              selected = selectedTab == 3,
              accentColor = tokens.amberAccent,
              testTag = "sidebar_item_sync",
              onClick = { closeAndRun { selectedTab = 3 } },
            ),
          ),
        ),
        PortalDrawerCategory(
          title = "Account",
          accentColor = tokens.primaryAccent,
          items = listOf(
            PortalDrawerEntry(
              id = "sb_profile",
              label = "Profile & Check Update",
              icon = Icons.Filled.Person,
              selected = selectedTab == 6,
              badgeText = if (isUpdateAvailable) "New" else null,
              testTag = "sidebar_item_profile",
              onClick = { closeAndRun { selectedTab = 6 } },
            ),
            PortalDrawerEntry(
              id = "sb_signout",
              label = "Sign Out",
              icon = Icons.AutoMirrored.Filled.Logout,
              isDanger = true,
              testTag = "sidebar_item_sign_out",
              onClick = { closeAndRun { onSignOut() } },
            ),
          ),
        ),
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
            userName = profile.displayName,
            userEmail = profile.email,
            roleLabel = if (isSuperAdmin) "Super Admin" else "Staff Faculty",
            categories = sidebarCategories,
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
                      3 -> "Logs & Sheets"
                      5 -> "Analytics"
                      6 -> "Profile"
                      7 -> "Free Courses"
                      else -> if (isSuperAdmin) "Super Admin" else "Staff Portal"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = selectedCourse?.let { "${it.code} • ${it.category}" }
                      ?: profile.displayName,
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
                    onClick = { drawerScope.launch { drawerState.open() } },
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
                if (!isExpanded && selectedCourse == null) {
                  val isFreeActive = selectedTab == 7
                  IconButton(
                    onClick = { selectedTab = 7 },
                    modifier = Modifier.testTag("admin_topbar_free_courses"),
                  ) {
                    Icon(
                      imageVector = if (isFreeActive) Icons.Filled.Language else Icons.Outlined.Language,
                      contentDescription = "Free Online Courses Hub",
                      tint = if (isFreeActive) tokens.tealAccent else MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  val isAnalyticsActive = selectedTab == 5
                  IconButton(
                    onClick = { selectedTab = 5 },
                    modifier = Modifier.testTag("admin_tab_analytics_charts"),
                  ) {
                    Icon(
                      imageVector = if (isAnalyticsActive) Icons.Filled.Analytics else Icons.Outlined.Analytics,
                      contentDescription = "Analytics & Data Charts",
                      tint = if (isAnalyticsActive) tokens.roseAccent else tokens.tealAccent,
                    )
                  }
                  val isSyncActive = selectedTab == 3
                  IconButton(
                    onClick = { selectedTab = 3 },
                    modifier = Modifier.testTag("admin_tab_sheet_sync"),
                  ) {
                    Icon(
                      imageVector = if (isSyncActive) Icons.Filled.History else Icons.Outlined.History,
                      contentDescription = "Logs & Sheets",
                      tint = if (isSyncActive) tokens.amberAccent else MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
                ThemeToggleButton(
                  themePreference = themePreference,
                  onCycleTheme = onCycleTheme,
                )
                Spacer(Modifier.width(2.dp))
                val isProfileActive = selectedTab == 6
                IconButton(
                  onClick = { selectedTab = 6 },
                  modifier = Modifier.testTag("admin_tab_profile"),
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
              val topNavItems = roleNavItems
                .filter { it.index != 3 && it.index != 5 && it.index != 6 && it.index != 7 }
                .map { nav ->
                  PortalCurvedNavItem(
                    index = nav.index,
                    label = nav.label,
                    selectedIcon = nav.selectedIcon,
                    unselectedIcon = nav.unselectedIcon,
                    contentDescription = nav.contentDescription,
                    testTag = nav.testTag,
                  )
                }
              PortalTopTabBar(
                items = topNavItems,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
              )
            }
          }
        },
        floatingActionButton = {
          // On compact phones, the Center FAB in PortalCurvedBottomNavBar handles primary actions.
          // Show the corner FAB only inside Course Materials detail or on Expanded (NavigationRail) screens.
          when {
            isSuperAdmin && selectedCourse != null -> {
              FloatingActionButton(
                onClick = { showUploadMaterialDialog = true },
                shape = RoundedCornerShape(16.dp),
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
                modifier = Modifier.testTag("upload_material_fab"),
              ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = "Upload material to Google Drive")
              }
            }
            isExpanded && isSuperAdmin && selectedTab == 1 -> {
              FloatingActionButton(
                onClick = { showCreateCourseDialog = true },
                shape = RoundedCornerShape(16.dp),
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_course_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Create new course")
              }
            }
            isExpanded && isSuperAdmin && selectedTab == 2 -> {
              FloatingActionButton(
                onClick = { showAddStudentDialog = true },
                shape = RoundedCornerShape(16.dp),
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_student_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add new student")
              }
            }
            isExpanded && selectedTab == 4 && selectedCourse == null && courses.isNotEmpty() -> {
              FloatingActionButton(
                onClick = { showAddQuestionDialog = true },
                shape = RoundedCornerShape(16.dp),
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_question_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add MCQ test question")
              }
            }
            isExpanded && isSuperAdmin && selectedTab == 7 -> {
              FloatingActionButton(
                onClick = { showAddFreeCourseDialog = true },
                shape = RoundedCornerShape(16.dp),
                containerColor = tokens.tealAccent,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_free_course_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add free online course")
              }
            }
            !isExpanded && selectedCourse == null && designConfig.navLayout != PortalNavLayoutStyle.CURVED_DOCK -> {
              FloatingActionButton(
                onClick = {
                  when {
                    isSuperAdmin && selectedTab == 1 -> showCreateCourseDialog = true
                    isSuperAdmin && selectedTab == 2 -> showAddStudentDialog = true
                    isSuperAdmin && selectedTab == 7 -> showAddFreeCourseDialog = true
                    selectedTab == 4 && courses.isNotEmpty() -> showAddQuestionDialog = true
                    else -> showQuickActionsSheet = true
                  }
                },
                shape = RoundedCornerShape(designConfig.corners.buttonDp),
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
                modifier = Modifier.testTag("admin_center_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Quick Actions")
              }
            }
          }
        },
        bottomBar = {
          if (!isExpanded && selectedCourse == null) {
            val dockNavItems = roleNavItems
              .filter { it.index != 3 && it.index != 5 && it.index != 6 && it.index != 7 }
              .map { nav ->
                PortalCurvedNavItem(
                  index = nav.index,
                  label = nav.label,
                  selectedIcon = nav.selectedIcon,
                  unselectedIcon = nav.unselectedIcon,
                  contentDescription = nav.contentDescription,
                  testTag = nav.testTag,
                )
              }
            val centerAction = when {
              isSuperAdmin && selectedTab == 1 -> CenterDockAction(
                icon = Icons.Filled.Add,
                contentDescription = "Create new course",
                testTag = "add_course_fab",
                onClick = { showCreateCourseDialog = true },
              )
              isSuperAdmin && selectedTab == 2 -> CenterDockAction(
                icon = Icons.Filled.PersonAdd,
                contentDescription = "Add new student",
                testTag = "add_student_fab",
                onClick = { showAddStudentDialog = true },
              )
              isSuperAdmin && selectedTab == 7 -> CenterDockAction(
                icon = Icons.Filled.Add,
                contentDescription = "Add free online course",
                testTag = "add_free_course_fab",
                onClick = { showAddFreeCourseDialog = true },
              )
              selectedTab == 4 && courses.isNotEmpty() -> CenterDockAction(
                icon = Icons.Filled.Add,
                contentDescription = "Add MCQ test question",
                testTag = "add_question_fab",
                onClick = { showAddQuestionDialog = true },
              )
              else -> CenterDockAction(
                icon = Icons.Filled.Add,
                contentDescription = if (isSuperAdmin) "Quick Actions" else "Faculty Quick Actions",
                testTag = "admin_center_fab",
                onClick = { showQuickActionsSheet = true },
              )
            }
            when (designConfig.navLayout) {
              PortalNavLayoutStyle.CURVED_DOCK -> PortalCurvedBottomNavBar(
                leftItems = dockNavItems.take(2),
                rightItems = dockNavItems.drop(2),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                centerIcon = centerAction.icon,
                centerContentDescription = centerAction.contentDescription,
                centerTag = centerAction.testTag,
                onCenterClick = centerAction.onClick,
                centerSelected = showQuickActionsSheet,
              )
              PortalNavLayoutStyle.FLOATING_PILL -> PortalFloatingPillNavBar(
                items = dockNavItems,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
              )
              PortalNavLayoutStyle.CLASSIC_BAR -> PortalClassicBottomBar(
                items = dockNavItems,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
              )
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
                roleNavItems.forEach { navItem ->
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

              if (isUpdateAvailable && appUpdateRelease != null) {
                val activeRelease = appUpdateRelease!!
                AppUpdateNotificationBanner(
                  release = activeRelease,
                  currentVersionName = BuildConfig.VERSION_NAME,
                  onInstallClick = {
                    autoStartUpdateDownload = true
                    showStaffUpdateDialog = true
                  },
                  onDetailsClick = {
                    autoStartUpdateDownload = false
                    showStaffUpdateDialog = true
                  },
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
                    allFolders = mergedCourseFolders,
                    currentPath = currentFolderPath,
                    onNavigatePath = { currentFolderPath = it },
                    onCreateFolderClick = { showCreateFolderDialog = true },
                    onRenameFolderClick = { path, fileCount -> renamingFolderTarget = path to fileCount },
                    onDeleteEmptyFolderClick = { path -> deletingEmptyFolderTarget = path },
                    onMoveMaterialClick = { mat -> movingMaterialTarget = mat },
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
                      activityLogsState = logsState,
                      onGrantReexamForStudent = { student ->
                        bulkReexamStudents = listOf(student)
                      },
                      onNavigateToTab = { selectedTab = it },
                      onOpenCreateCourse = { showCreateCourseDialog = true },
                      onOpenAddStudent = { showAddStudentDialog = true },
                      onOpenAddQuestion = { showAddQuestionDialog = true },
                      onOpenBulkUploadMcqs = { showBulkUploadDialog = true },
                      onOpenLaunchUpdate = { showLaunchUpdateDialog = true },
                    )
                    5 -> AdminAnalyticsChartsTab(
                      isSuperAdmin = isSuperAdmin,
                      students = students,
                      courses = courses,
                      testResultsState = testResultsState,
                      activityLogsState = logsState,
                    )
                    1 -> AdminCoursesTab(
                      isSuperAdmin = isSuperAdmin,
                      coursesState = coursesState,
                      onCourseClick = { viewModel.selectCourse(it.id) },
                      onDeleteCourse = { confirmDeleteCourse = it },
                      onCreateCourseClick = { showCreateCourseDialog = true },
                      freeCoursesTotalCount = visibleFreeCoursesForRole.size,
                      freeCoursesOpenCount = openFreeCoursesCount,
                      onOpenFreeCourses = { selectedTab = 7 },
                      onQuickAddFreeCourse = if (isSuperAdmin) {
                        {
                          selectedTab = 7
                          showAddFreeCourseDialog = true
                        }
                      } else {
                        null
                      },
                    )
                    7 -> AdminFreeCoursesTab(
                      isSuperAdmin = isSuperAdmin,
                      freeCoursesState = freeCoursesState,
                      onAddFreeCourse = { showAddFreeCourseDialog = true },
                      onRegisterInApp = { course -> webRegistrationFreeCourse = course },
                      onToggleBlocked = { course, blocked -> viewModel.toggleFreeCourseBlocked(course, blocked) },
                      onEditDeadline = { course -> deadlineFreeCourse = course },
                      onEditCourse = { course -> editingFreeCourse = course },
                      onDeleteCourse = { course -> confirmDeleteFreeCourse = course },
                    )
                    2 -> AdminStudentsTab(
                      isSuperAdmin = isSuperAdmin,
                      studentsState = studentsState,
                      courses = courses,
                      lowestFailedScoreByStudentId = lowestFailedScoreByStudentId,
                      onEditStudent = { editingStudent = it },
                      onExtendLicense = { extendingStudent = it },
                      onToggleTestPermissions = { student, practiceEnabled, finalEnabled ->
                        val nextPracticeCourses = if (practiceEnabled && student.practiceTestCourseIds?.isEmpty() == true) {
                          student.assignedCourseIds
                        } else {
                          student.practiceTestCourseIds
                        }
                        val nextFinalCourses = if (finalEnabled && student.finalTestCourseIds?.isEmpty() == true) {
                          student.assignedCourseIds
                        } else {
                          student.finalTestCourseIds
                        }
                        viewModel.updateStudentTestPermissions(
                          student = student,
                          practiceTestEnabled = practiceEnabled,
                          finalTestEnabled = finalEnabled,
                          practiceTestCourseIds = nextPracticeCourses,
                          finalTestCourseIds = nextFinalCourses,
                        )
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
                        val nextReexamCourses = if (reexamEnabled && student.reexamCourseIds?.isEmpty() == true) {
                          student.assignedCourseIds
                        } else {
                          student.reexamCourseIds
                        }
                        viewModel.updateStudentTestPermissions(
                          student = student,
                          practiceTestEnabled = student.practiceTestEnabled,
                          finalTestEnabled = student.finalTestEnabled,
                          reexamEnabled = reexamEnabled,
                          reexamCourseIds = nextReexamCourses,
                        )
                      },
                      onUpdateCourseTestScope = { student, mode, selectedIds ->
                        viewModel.updateStudentTestPermissions(
                          student = student,
                          practiceTestEnabled = student.practiceTestEnabled,
                          finalTestEnabled = student.finalTestEnabled,
                          practiceTestCourseIds = if (mode == TestMode.PRACTICE) selectedIds else student.practiceTestCourseIds,
                          finalTestCourseIds = if (mode == TestMode.FINAL) selectedIds else student.finalTestCourseIds,
                          reexamCourseIds = if (mode == TestMode.REEXAM) selectedIds else student.reexamCourseIds,
                        )
                      },
                      onResetPracticeAttempt = { student ->
                        viewModel.resetPracticeAttempt(student)
                      },
                      onConfigureTests = { student -> configuringTestsStudent = student },
                      onConductBulkReexam = { selected -> bulkReexamStudents = selected },
                      onDeactivateStudent = { confirmDeactivateStudent = it },
                      onDeleteStudent = { confirmDeleteStudent = it },
                      pendingCourseRequests = pendingCourseRequests,
                      onApproveCourseRequest = { stu, req -> viewModel.assignRequestedCourse(stu, req) },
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
                      onInstallAppUpdate = { _ ->
                        if (isUpdateAvailable) {
                          showStaffUpdateDialog = true
                        } else {
                          showPreviewUpdateDialog = true
                        }
                      },
                      onCheckAppUpdates = {
                        viewModel.checkForAppUpdates(
                          currentVersionCode = BuildConfig.VERSION_CODE,
                          currentVersionName = BuildConfig.VERSION_NAME,
                          context = context,
                          onUpdateFound = { release ->
                            AppUpdateNotificationHelper.notifyUpdateAvailable(context, release, force = true)
                            showStaffUpdateDialog = true
                          },
                        )
                      },
                      onPreviewUpdateAlert = {
                        appUpdateRelease?.let { release ->
                          AppUpdateNotificationHelper.notifyUpdateAvailable(context, release, force = true)
                          showPreviewUpdateDialog = true
                        }
                      },
                      githubRepoSlug = githubRepoSlug,
                      githubReleaseState = githubReleaseState,
                      onSyncGitHubRepo = { repoInput ->
                        viewModel.syncGitHubReleases(context, repoInput)
                      },
                      onBroadcastGitHubRelease = { ghRelease ->
                        prefilledGitHubRelease = ghRelease
                        showLaunchUpdateDialog = true
                      },
                      onInstallGitHubRelease = { ghRelease ->
                        githubDirectInstallRelease = ghRelease
                      },
                      onWorkflowCommandCopied = { message ->
                        viewModel.postFeedback(message)
                      },
                    )
                    6 -> AdminStaffProfileTab(
                      profile = profile,
                      isSuperAdmin = isSuperAdmin,
                      coursesCount = courses.size,
                      studentsCount = students.size,
                      staffCount = staffCount,
                      appUpdateRelease = appUpdateRelease,
                      isCheckingUpdates = actionState is AdminActionState.Busy,
                      onInstallUpdate = {
                        autoStartUpdateDownload = true
                        showStaffUpdateDialog = true
                      },
                      onCheckUpdates = {
                        viewModel.checkForAppUpdates(
                          currentVersionCode = BuildConfig.VERSION_CODE,
                          currentVersionName = BuildConfig.VERSION_NAME,
                          context = context,
                          onUpdateFound = { release ->
                            AppUpdateNotificationHelper.notifyUpdateAvailable(context, release, force = true)
                            autoStartUpdateDownload = false
                            showStaffUpdateDialog = true
                          },
                        )
                      },
                      onSignOut = onSignOut,
                      onFeedbackMessage = { message -> viewModel.postFeedback(message) },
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
                      onEditQuestion = { question -> editingQuestion = question },
                      onDuplicateQuestion = { question -> duplicatingQuestion = question },
                      onExportMcqBank = { questionsToExport, courseLabel ->
                        PortalExportHelper.exportMcqBankCsvAndShare(context, questionsToExport, courseLabel)
                      },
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
}

@Composable
internal fun AdminCoursesTab(
  isSuperAdmin: Boolean,
  coursesState: UiState<List<Course>>,
  onCourseClick: (Course) -> Unit,
  onDeleteCourse: (Course) -> Unit,
  onCreateCourseClick: () -> Unit = {},
  freeCoursesTotalCount: Int = 0,
  freeCoursesOpenCount: Int = 0,
  onOpenFreeCourses: (() -> Unit)? = null,
  onQuickAddFreeCourse: (() -> Unit)? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  var selectedCategory by remember { mutableStateOf("All") }
  var courseSearch by remember { mutableStateOf("") }

  val courses = (coursesState as? UiState.Success)?.data.orEmpty()
  val categories = remember(courses) {
    listOf("All") + courses.map { it.category.trim().ifBlank { "General" } }.distinct().sorted()
  }
  LaunchedEffect(categories) {
    if (selectedCategory !in categories) selectedCategory = "All"
  }

  val categoryCounts = remember(courses) {
    courses.groupingBy { it.category.trim().ifBlank { "General" } }.eachCount()
  }
  val categoryTabs = remember(categories, courses.size, categoryCounts) {
    categories.map { cat ->
      val count = if (cat == "All") courses.size else (categoryCounts[cat] ?: 0)
      PortalCategoryTabItem(
        key = cat,
        label = cat,
        icon = if (cat == "All") Icons.Filled.Dashboard else Icons.Filled.MenuBook,
        badgeCount = count,
      )
    }
  }

  val q = courseSearch.trim().lowercase()
  val groupedByCategory = remember(courses, selectedCategory, q) {
    courses
      .filter { course ->
        val matchesCat = selectedCategory == "All" ||
          course.category.trim().ifBlank { "General" }.equals(selectedCategory, ignoreCase = true)
        val matchesSearch = q.isBlank() ||
          course.title.lowercase().contains(q) ||
          course.code.lowercase().contains(q) ||
          course.category.lowercase().contains(q) ||
          course.instructor.lowercase().contains(q)
        matchesCat && matchesSearch
      }
      .groupBy { it.category.trim().ifBlank { "General" } }
      .toSortedMap(String.CASE_INSENSITIVE_ORDER)
  }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_courses_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (onOpenFreeCourses != null) {
      item(key = "admin_free_courses_quick_entry") {
        FreeCoursesQuickEntryCard(
          isSuperAdmin = isSuperAdmin,
          totalCount = freeCoursesTotalCount,
          openCount = freeCoursesOpenCount,
          onOpenFreeCourses = onOpenFreeCourses,
          onQuickAdd = onQuickAddFreeCourse,
        )
      }
    }
    if (courses.isNotEmpty()) {
      item {
        OutlinedTextField(
          value = courseSearch,
          onValueChange = { courseSearch = it },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          label = { Text("Search courses by title, code, or category") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_course_search_input"),
        )
      }
    }

    if (categories.size >= 2) {
      item {
        PortalCategoryTabStrip(
          tabs = categoryTabs,
          selectedKey = selectedCategory,
          onSelect = { selectedCategory = it },
          modifier = Modifier.testTag("admin_course_category_chips"),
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
        if (courses.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = if (isSuperAdmin) {
                  "No courses created yet. Tap 'Create New Course' or '+' to add your first course."
                } else {
                  "No courses created yet. Ask the Super Admin to create a course first."
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else if (groupedByCategory.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No courses match \"$courseSearch\" in $selectedCategory.",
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
                    PortalActionIconPill(
                      icon = Icons.Filled.DeleteOutline,
                      contentDescription = "Delete course ${course.title}",
                      onClick = { onDeleteCourse(course) },
                      tint = MaterialTheme.colorScheme.error,
                    )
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
  allFolders: List<CourseFolderPath>,
  currentPath: CourseFolderPath,
  onNavigatePath: (CourseFolderPath) -> Unit,
  onCreateFolderClick: () -> Unit,
  onRenameFolderClick: (CourseFolderPath, Int) -> Unit,
  onDeleteEmptyFolderClick: (CourseFolderPath) -> Unit,
  onMoveMaterialClick: (CourseMaterial) -> Unit,
  onUploadClick: () -> Unit,
  onOpenMaterial: (CourseMaterial) -> Unit,
  onDeleteMaterial: (CourseMaterial) -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_materials_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = isSuperAdmin),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      GradientHeroBannerCard(
        accentColor = tokens.primaryAccent,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "${course.code} • ${course.category} • ${course.enrolledEmails.size} enrolled students",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f),
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = course.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text = "Question Bank: ${course.practiceQuestionCount} Practice • ${course.finalQuestionCount} Final Exam",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.86f),
          )
        }
      }
    }

    item {
      CourseFolderBreadcrumbBar(
        courseCode = course.code,
        currentPath = currentPath,
        onNavigate = onNavigatePath,
      )
    }

    if (isSuperAdmin) {
      item {
        CourseFolderActionToolbar(
          currentPath = currentPath,
          onCreateFolderClick = onCreateFolderClick,
          onUploadHereClick = onUploadClick,
        )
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
        val childFolders = CourseFolderStore.childFoldersAt(currentPath, allFolders, materials)
        val directFiles = CourseFolderStore.materialsDirectlyAt(currentPath, materials)

        if (childFolders.isNotEmpty()) {
          item {
            Text(
              text = "Folders (${childFolders.size})",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 2.dp),
            )
          }
          items(childFolders, key = { "folder_${it.path.key}" }) { folderEntry ->
            CourseFolderCard(
              entry = folderEntry,
              onOpenClick = { onNavigatePath(folderEntry.path) },
              onRenameClick = if (isSuperAdmin) {
                { onRenameFolderClick(folderEntry.path, folderEntry.fileCount) }
              } else {
                null
              },
              onDeleteEmptyClick = if (isSuperAdmin) {
                { onDeleteEmptyFolderClick(folderEntry.path) }
              } else {
                null
              },
            )
          }
        }

        if (directFiles.isNotEmpty()) {
          item {
            Text(
              text = "Files (${directFiles.size})",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 4.dp),
            )
          }
          items(directFiles, key = { it.id }) { mat ->
            MaterialItemCard(
              material = mat,
              isLocked = false,
              onOpenClick = { onOpenMaterial(mat) },
              onMoveClick = if (isSuperAdmin) {
                { onMoveMaterialClick(mat) }
              } else {
                null
              },
              onDeleteClick = if (isSuperAdmin) {
                { onDeleteMaterial(mat) }
              } else {
                null
              },
            )
          }
        }

        if (childFolders.isEmpty() && directFiles.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = if (currentPath.isRoot) {
                  "No folders or study materials yet. Create a folder or upload files to get started."
                } else {
                  "This folder is empty. Tap Upload Here to place files inside '${currentPath.displayLabel}'."
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp),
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
  onUpdateCourseTestScope: (StudentRecord, TestMode, List<String>) -> Unit,
  onResetPracticeAttempt: (StudentRecord) -> Unit,
  onConfigureTests: (StudentRecord) -> Unit,
  onConductBulkReexam: (List<StudentRecord>) -> Unit,
  onDeactivateStudent: (StudentRecord) -> Unit,
  onDeleteStudent: (StudentRecord) -> Unit,
  pendingCourseRequests: List<CourseRequestRecord> = emptyList(),
  onApproveCourseRequest: (StudentRecord, CourseRequestRecord) -> Unit = { _, _ -> },
) {
  val tokens = LocalPortalGlassTokens.current
  var searchQuery by remember { mutableStateOf("") }
  var filterIndex by remember { mutableIntStateOf(0) }
  var reexamSelectionMode by remember { mutableStateOf(false) }
  var selectedReexamIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  val courseLookup = remember(courses) { courses.associateBy { it.id } }
  val catalogCourseIds = remember(courses) { courses.map { it.id }.toSet() }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding(),
    contentPadding = metrics.listContentPadding(hasFab = false),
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
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("All", "Active", "Expiring ≤14d", "Low Score", "Expired / Inactive").forEachIndexed { index, label ->
            FilterChip(
              selected = filterIndex == index,
              onClick = { filterIndex = index },
              label = { Text(label) },
              modifier = Modifier.testTag("student_filter_chip_$index"),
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
          StudentListSkeleton(count = 3)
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
          val expiringSoon = student.active && !student.isLicenseExpired(now) && student.daysRemaining(now) <= 14
          val matchesFilter = when (filterIndex) {
            1 -> !expiredOrInactive
            2 -> expiringSoon
            3 -> lowestFailedScoreByStudentId.containsKey(student.id)
            4 -> expiredOrInactive
            else -> true
          }
          matchesQuery && matchesFilter
        }

        if (pendingCourseRequests.isNotEmpty()) {
          item(key = "admin_pending_course_requests") {
            StudentCourseRequestsAdminCard(
              requests = pendingCourseRequests,
              students = studentsState.data,
              isSuperAdmin = isSuperAdmin,
              catalogCourseIds = catalogCourseIds,
              onApproveAssign = onApproveCourseRequest,
            )
          }
        }

        if (filtered.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No matching students found.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          item {
            Text(
              text = "Showing ${filtered.size} of ${studentsState.data.size} Student(s)",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          items(filtered, key = { it.id }) { student ->
            val tokens = LocalPortalGlassTokens.current
            val lowestScore = lowestFailedScoreByStudentId[student.id]
            val isCheckedForReexam = student.id in selectedReexamIds
            val cardAccent = when {
              lowestScore != null || !student.active || student.isLicenseExpired(now) -> tokens.dangerText
              else -> tokens.successText
            }

            AccentRailCard(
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
                  .padding(metrics.cardPadding),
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
                  InitialsMonogram(
                    name = student.fullName,
                    size = if (metrics.isVeryCompactWidth) 40.dp else 46.dp,
                  )
                  Spacer(Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = student.fullName,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${student.enrollmentNumber} • ${student.batchName.ifBlank { "General" }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = student.email,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (!metrics.preferWrappedHeaders) {
                    Spacer(Modifier.width(8.dp))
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
                }
                if (metrics.preferWrappedHeaders) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    FlowRow(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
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

                    // Inline Course Selection for Practice Test (for 1 or more courses)
                    val studentAssignedCourses = student.assignedCourseIds.mapNotNull { courseLookup[it] }
                    if (student.practiceTestEnabled && studentAssignedCourses.isNotEmpty()) {
                      val allowedPractice = student.allowedCourseIdsFor(TestMode.PRACTICE).toSet()
                      Text(
                        text = "Practice Test Course(s):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        studentAssignedCourses.forEach { assignedCourse ->
                          val selected = assignedCourse.id in allowedPractice
                          FilterChip(
                            selected = selected,
                            enabled = student.active,
                            onClick = {
                              val next = if (selected) {
                                allowedPractice - assignedCourse.id
                              } else {
                                allowedPractice + assignedCourse.id
                              }
                              onUpdateCourseTestScope(student, TestMode.PRACTICE, next.toList())
                            },
                            leadingIcon = if (selected) {
                              { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            label = { Text(assignedCourse.code) },
                            modifier = Modifier.testTag("card_practice_course_${student.id}_${assignedCourse.id}"),
                          )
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

                    if (student.finalTestEnabled && studentAssignedCourses.isNotEmpty()) {
                      val allowedFinal = student.allowedCourseIdsFor(TestMode.FINAL).toSet()
                      Text(
                        text = "Final Exam Course(s):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        studentAssignedCourses.forEach { assignedCourse ->
                          val selected = assignedCourse.id in allowedFinal
                          FilterChip(
                            selected = selected,
                            enabled = student.active,
                            onClick = {
                              val next = if (selected) {
                                allowedFinal - assignedCourse.id
                              } else {
                                allowedFinal + assignedCourse.id
                              }
                              onUpdateCourseTestScope(student, TestMode.FINAL, next.toList())
                            },
                            leadingIcon = if (selected) {
                              { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            label = { Text(assignedCourse.code) },
                            modifier = Modifier.testTag("card_final_course_${student.id}_${assignedCourse.id}"),
                          )
                        }
                      }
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

                    if (student.reexamEnabled && studentAssignedCourses.isNotEmpty()) {
                      val allowedReexam = student.allowedCourseIdsFor(TestMode.REEXAM).toSet()
                      Text(
                        text = "Reexamination Course(s):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        studentAssignedCourses.forEach { assignedCourse ->
                          val selected = assignedCourse.id in allowedReexam
                          FilterChip(
                            selected = selected,
                            enabled = student.active,
                            onClick = {
                              val next = if (selected) {
                                allowedReexam - assignedCourse.id
                              } else {
                                allowedReexam + assignedCourse.id
                              }
                              onUpdateCourseTestScope(student, TestMode.REEXAM, next.toList())
                            },
                            leadingIcon = if (selected) {
                              { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            label = { Text(assignedCourse.code) },
                            modifier = Modifier.testTag("card_reexam_course_${student.id}_${assignedCourse.id}"),
                          )
                        }
                      }
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "Pass >= ${student.passingScorePercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                      )
                      DesignerSymbolButton(
                        icon = Icons.Filled.Tune,
                        contentDescription = "Configure exam limits, time & pass percentage for ${student.fullName}",
                        onClick = { onConfigureTests(student) },
                        enabled = student.active,
                        accentColor = tokens.primaryAccent,
                        filled = true,
                        modifier = Modifier.testTag("configure_tests_${student.id}"),
                      )
                    }
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (isSuperAdmin) {
                    DesignerSymbolButton(
                      icon = Icons.Filled.Edit,
                      contentDescription = "Edit ${student.fullName}",
                      onClick = { onEditStudent(student) },
                      accentColor = tokens.primaryAccent,
                      modifier = Modifier.testTag("edit_student_${student.id}"),
                    )
                    DesignerSymbolButton(
                      icon = Icons.Filled.CalendarMonth,
                      contentDescription = "Extend license for ${student.fullName}",
                      onClick = { onExtendLicense(student) },
                      accentColor = tokens.successText,
                      modifier = Modifier.testTag("extend_license_${student.id}"),
                    )
                  }
                  if (student.active) {
                    DesignerSymbolButton(
                      icon = Icons.Filled.Block,
                      contentDescription = "Deactivate ${student.fullName}",
                      onClick = { onDeactivateStudent(student) },
                      accentColor = tokens.warningText,
                      modifier = Modifier.testTag("deactivate_student_${student.id}"),
                    )
                  }
                  if (isSuperAdmin) {
                    DesignerSymbolButton(
                      icon = Icons.Filled.DeleteOutline,
                      contentDescription = "Delete ${student.fullName}",
                      onClick = { onDeleteStudent(student) },
                      accentColor = MaterialTheme.colorScheme.error,
                      modifier = Modifier.testTag("delete_student_${student.id}"),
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
