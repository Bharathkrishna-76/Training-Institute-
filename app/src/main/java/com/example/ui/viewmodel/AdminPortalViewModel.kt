package com.example.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.CourseFolderStore
import com.example.data.model.ActivityLog
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.CourseRequestRecord
import com.example.data.model.FreeCourse
import com.example.data.model.MaterialFileType
import com.example.data.model.StaffMember
import com.example.data.model.StudentEngagementEngine
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.ParsedMcq
import com.example.data.model.TestResult
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.AppUpdateReleaseResolver
import com.example.data.repository.DriveAuthResult
import com.example.data.repository.GitHubReleaseConfigStore
import com.example.data.repository.GitHubReleaseFetchState
import com.example.data.repository.GitHubReleaseInfo
import com.example.data.repository.GitHubReleasesClient
import com.example.data.repository.GoogleDriveRepository
import com.example.data.repository.PortalRepository
import com.example.ui.components.AppUpdateLinkNormalizer
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

sealed interface PendingDriveAction {
  data class UploadMaterial(
    val course: Course,
    val title: String,
    val fileUri: Uri,
    val mainFolderName: String = "",
    val subFolderName: String = "",
  ) : PendingDriveAction

  data object SyncMasterGoogleSheet : PendingDriveAction
}

sealed interface AdminActionState {
  data object Idle : AdminActionState
  data class Busy(val label: String, val progress: Float? = null) : AdminActionState
  data class NeedsDriveConsent(val pendingIntent: PendingIntent) : AdminActionState
  data class ShareCsvFile(val file: java.io.File) : AdminActionState
  data class Feedback(val message: String, val isError: Boolean = false) : AdminActionState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminPortalViewModel(
  private val portalRepository: PortalRepository,
  private val driveRepository: GoogleDriveRepository,
  val actorRole: UserRole,
  val actorName: String,
) : ViewModel() {

  val isSuperAdmin: Boolean = actorRole == UserRole.SUPER_ADMIN

  val studentsState: StateFlow<UiState<List<StudentRecord>>> =
    portalRepository.observeAllStudents()
      .map<List<StudentRecord>, UiState<List<StudentRecord>>> { UiState.Success(it) }
      .catch { error -> emitStreamError(error, "students") { emit(it) } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val coursesState: StateFlow<UiState<List<Course>>> =
    portalRepository.observeAllCourses()
      .map<List<Course>, UiState<List<Course>>> { UiState.Success(it) }
      .catch { error -> emitStreamError(error, "courses") { emit(it) } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val freeCoursesState: StateFlow<UiState<List<FreeCourse>>> =
    portalRepository.observeFreeCourses()
      .map<List<FreeCourse>, UiState<List<FreeCourse>>> { UiState.Success(it) }
      .catch { error -> emitStreamError(error, "free courses") { emit(it) } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val staffState: StateFlow<UiState<List<StaffMember>>> =
    if (isSuperAdmin) {
      portalRepository.observeAllStaff()
        .map<List<StaffMember>, UiState<List<StaffMember>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "staff") { emit(it) } }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UiState.Loading,
        )
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
    portalRepository.observeActivityLogs()
      .map<List<ActivityLog>, UiState<List<ActivityLog>>> { UiState.Success(it) }
      .catch { error -> emitStreamError(error, "activity logs") { emit(it) } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val pendingCourseRequestsState: StateFlow<List<CourseRequestRecord>> =
    combine(activityLogsState, studentsState, coursesState) { logsUi, studentsUi, coursesUi ->
      val logs = (logsUi as? UiState.Success)?.data.orEmpty()
      val students = (studentsUi as? UiState.Success)?.data.orEmpty()
      val existingCourseIds = (coursesUi as? UiState.Success)?.data?.map { it.id }?.toSet()
      val studentsByEmail = students.associateBy { PortalRepository.normalizeEmail(it.email) }
      logs
        .mapNotNull { StudentEngagementEngine.decodeCourseRequestLog(it) }
        .filter { req ->
          val courseExists = existingCourseIds == null || req.courseId in existingCourseIds
          val stu = studentsByEmail[PortalRepository.normalizeEmail(req.studentEmail)]
          courseExists && (stu == null || req.courseId !in stu.assignedCourseIds)
        }
        .distinctBy { "${it.studentEmail}_${it.courseId}" }
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val testQuestionsState: StateFlow<UiState<List<TestQuestion>>> =
    portalRepository.observeAllTestQuestions()
      .map<List<TestQuestion>, UiState<List<TestQuestion>>> { UiState.Success(it) }
      .catch { error -> emitStreamError(error, "test questions") { emit(it) } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val testResultsState: StateFlow<UiState<List<TestResult>>> =
    portalRepository.observeAllTestResults()
      .map<List<TestResult>, UiState<List<TestResult>>> { UiState.Success(it) }
      .catch { error -> emitStreamError(error, "test results") { emit(it) } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private val _manualAppUpdateOverride = MutableStateFlow<AppUpdateRelease?>(null)

  val appUpdateState: StateFlow<AppUpdateRelease?> =
    combine(
      portalRepository.observeAppUpdateRelease()
        .onStart { emit(null) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing app update release", firestoreError ?: error)
          emit(null)
        },
      if (isSuperAdmin) {
        portalRepository.observeAdminPreReleaseUpdate()
          .onStart { emit(null) }
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing admin pre-release update", firestoreError ?: error)
            emit(null)
          }
      } else {
        flowOf(null)
      },
      _manualAppUpdateOverride,
    ) { live, adminPreRelease, manual ->
      AppUpdateReleaseResolver.pickBestRelease(
        stableFirestore = live,
        adminPreReleaseFirestore = adminPreRelease,
        githubRelease = manual,
        isSuperAdmin = isSuperAdmin,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
      )

  @Volatile
  private var lastSilentUpdateCheckMillis: Long = 0L

  @Volatile
  private var hasCompletedContextUpdateCheck: Boolean = false

  private val lastSyncedCatalogSignatures = mutableMapOf<String, Int>()

  init {
    refreshAppUpdatesSilently(force = true)
    if (isSuperAdmin) {
      viewModelScope.launch {
        portalRepository.ensureBootstrappedDirectoryAccounts()
      }
      viewModelScope.launch {
        coursesState.collect { ui ->
          val list = (ui as? UiState.Success)?.data.orEmpty()
          val changedCourses = list.filter { course ->
            val signature = listOf(
              course.title.trim(),
              course.code.trim().uppercase(),
              course.category.trim(),
              course.instructor.trim(),
              course.description.trim(),
              course.materialCount,
              course.practiceQuestionCount,
              course.finalQuestionCount,
            ).hashCode()
            lastSyncedCatalogSignatures[course.id] != signature
          }
          if (changedCourses.isNotEmpty()) {
            portalRepository.syncAllCoursesToCatalogSafe(changedCourses)
            changedCourses.forEach { course ->
              lastSyncedCatalogSignatures[course.id] = listOf(
                course.title.trim(),
                course.code.trim().uppercase(),
                course.category.trim(),
                course.instructor.trim(),
                course.description.trim(),
                course.materialCount,
                course.practiceQuestionCount,
                course.finalQuestionCount,
              ).hashCode()
            }
          }
        }
      }
    }
  }

  fun refreshAppUpdatesSilently(context: Context? = null, force: Boolean = false) {
    val now = System.currentTimeMillis()
    val needsInitialContextCheck = context != null && !hasCompletedContextUpdateCheck
    if (!force && !needsInitialContextCheck && now - lastSilentUpdateCheckMillis < SILENT_UPDATE_CHECK_COOLDOWN_MILLIS) return
    lastSilentUpdateCheckMillis = now
    if (context != null) {
      hasCompletedContextUpdateCheck = true
    }

    viewModelScope.launch {
      val firestoreRelease = portalRepository.fetchLatestAppUpdateFromServer().getOrNull()
      val adminPreRelease = if (isSuperAdmin) {
        portalRepository.fetchAdminPreReleaseUpdateFromServer().getOrNull()
      } else {
        null
      }
      val savedSlug = context?.let { GitHubReleaseConfigStore.loadRepoSlug(it) }.orEmpty()
      val repoSlug = savedSlug
        .ifBlank { _githubRepoSlug.value }
        .ifBlank { GitHubReleaseConfigStore.defaultRepoSlug() }
        .ifBlank { AppUpdateLinkNormalizer.extractGitHubRepoSlug(firestoreRelease?.downloadUrl.orEmpty()).orEmpty() }
        .ifBlank { AppUpdateLinkNormalizer.extractGitHubRepoSlug(adminPreRelease?.downloadUrl.orEmpty()).orEmpty() }

      val githubReleaseInfo = if (repoSlug.isNotBlank()) {
        GitHubReleasesClient.fetchLatestRelease(repoSlug, includePrereleases = isSuperAdmin).getOrNull()?.also { latest ->
          _githubRepoSlug.value = repoSlug
          _githubReleaseState.value = GitHubReleaseFetchState.Loaded(
            repoSlug = repoSlug,
            latestRelease = latest,
            recentReleases = listOf(latest),
            syncedAtMillis = System.currentTimeMillis(),
          )
        }
      } else {
        null
      }

      val githubAppRelease = githubReleaseInfo
        ?.takeIf { it.hasInstallableApk }
        ?.toAppUpdateRelease(currentVersionCode = BuildConfig.VERSION_CODE)

      val bestRelease = AppUpdateReleaseResolver.pickBestRelease(
        stableFirestore = firestoreRelease,
        adminPreReleaseFirestore = adminPreRelease,
        githubRelease = githubAppRelease,
        isSuperAdmin = isSuperAdmin,
      )
      if (bestRelease != null) {
        _manualAppUpdateOverride.value = bestRelease
      }
    }
  }

  private val _selectedCourseId = MutableStateFlow<String?>(null)
  val selectedCourseId: StateFlow<String?> = _selectedCourseId.asStateFlow()

  private val materialsMemoryCache = ConcurrentHashMap<String, List<CourseMaterial>>()

  val selectedCourseMaterialsState: StateFlow<UiState<List<CourseMaterial>>> =
    _selectedCourseId
      .flatMapLatest { courseId ->
        if (courseId.isNullOrBlank()) {
          flowOf<UiState<List<CourseMaterial>>>(UiState.Success(emptyList()))
        } else {
          portalRepository.observeAllMaterialsForCourse(courseId)
            .onEach { list -> materialsMemoryCache[courseId] = list }
            .map<List<CourseMaterial>, UiState<List<CourseMaterial>>> { UiState.Success(it) }
            .onStart {
              val cached = materialsMemoryCache[courseId]
              if (cached != null) emit(UiState.Success(cached))
            }
            .catch { error -> emitStreamError(error, "materials") { emit(it) } }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private val _actionState = MutableStateFlow<AdminActionState>(AdminActionState.Idle)
  val actionState: StateFlow<AdminActionState> = _actionState.asStateFlow()

  private val _materialOpenState = MutableStateFlow<MaterialOpenState>(MaterialOpenState.Idle)
  val materialOpenState: StateFlow<MaterialOpenState> = _materialOpenState.asStateFlow()

  private val _syncedSheetInfo = MutableStateFlow<Pair<String?, Long?>>(null to null)
  val syncedSheetInfo: StateFlow<Pair<String?, Long?>> = _syncedSheetInfo.asStateFlow()

  private val _githubRepoSlug = MutableStateFlow(GitHubReleaseConfigStore.defaultRepoSlug())
  val githubRepoSlug: StateFlow<String> = _githubRepoSlug.asStateFlow()

  private val _githubReleaseState = MutableStateFlow<GitHubReleaseFetchState>(GitHubReleaseFetchState.Idle)
  val githubReleaseState: StateFlow<GitHubReleaseFetchState> = _githubReleaseState.asStateFlow()

  private var pendingDriveAction: PendingDriveAction? = null

  fun refreshSyncedSheetInfo(context: Context) {
    _syncedSheetInfo.value = driveRepository.getLastSyncedSheetInfo(context)
    val savedRepo = GitHubReleaseConfigStore.loadRepoSlug(context)
    val inferredRepo = savedRepo.ifBlank {
      AppUpdateLinkNormalizer.extractGitHubRepoSlug(appUpdateState.value?.downloadUrl.orEmpty()).orEmpty()
    }
    if (inferredRepo.isNotBlank()) {
      _githubRepoSlug.value = inferredRepo
      if (_githubReleaseState.value is GitHubReleaseFetchState.Idle) {
        viewModelScope.launch {
          GitHubReleasesClient.fetchLatestRelease(inferredRepo, includePrereleases = isSuperAdmin).onSuccess { latest ->
            _githubReleaseState.value = GitHubReleaseFetchState.Loaded(
              repoSlug = inferredRepo,
              latestRelease = latest,
              recentReleases = listOf(latest),
              syncedAtMillis = System.currentTimeMillis(),
            )
            if (latest.hasInstallableApk) {
              val candidate = latest.toAppUpdateRelease(currentVersionCode = BuildConfig.VERSION_CODE)
              val best = AppUpdateReleaseResolver.pickBestRelease(
                stableFirestore = _manualAppUpdateOverride.value?.takeUnless { it.isAdminPreRelease() },
                adminPreReleaseFirestore = _manualAppUpdateOverride.value?.takeIf { it.isAdminPreRelease() },
                githubRelease = candidate,
                isSuperAdmin = isSuperAdmin,
              )
              if (best != null) {
                _manualAppUpdateOverride.value = best
              }
            }
          }
        }
      }
    }
  }

  fun syncGitHubReleases(context: Context, rawRepoInput: String) {
    val slug = GitHubReleasesClient.parseRepoSlug(rawRepoInput)
    if (slug == null) {
      val msg = "Enter a valid GitHub repo (e.g. username/repo-name or https://github.com/owner/repo)."
      _githubReleaseState.value = GitHubReleaseFetchState.Error(msg)
      _actionState.value = AdminActionState.Feedback(msg, isError = true)
      return
    }
    GitHubReleaseConfigStore.saveRepoSlug(context, slug)
    _githubRepoSlug.value = slug
    viewModelScope.launch {
      _githubReleaseState.value = GitHubReleaseFetchState.Loading
      val latestRes = GitHubReleasesClient.fetchLatestRelease(slug, includePrereleases = isSuperAdmin)
      val recentRes = GitHubReleasesClient.fetchRecentReleases(slug, limit = 10)
      latestRes.fold(
        onSuccess = { latest ->
          val allRecent = recentRes.getOrElse { listOf(latest) }.ifEmpty { listOf(latest) }
          val visibleRecent = if (isSuperAdmin) allRecent else allRecent.filter { !it.prerelease }
          _githubReleaseState.value = GitHubReleaseFetchState.Loaded(
            repoSlug = slug,
            latestRelease = latest,
            recentReleases = visibleRecent.ifEmpty { listOf(latest) },
            syncedAtMillis = System.currentTimeMillis(),
          )
          if (latest.hasInstallableApk) {
            val candidate = latest.toAppUpdateRelease(currentVersionCode = BuildConfig.VERSION_CODE)
            val best = AppUpdateReleaseResolver.pickBestRelease(
              stableFirestore = _manualAppUpdateOverride.value?.takeUnless { it.isAdminPreRelease() },
              adminPreReleaseFirestore = _manualAppUpdateOverride.value?.takeIf { it.isAdminPreRelease() },
              githubRelease = candidate,
              isSuperAdmin = isSuperAdmin,
            )
            if (best != null) {
              _manualAppUpdateOverride.value = best
            }
          }
          val channelTag = if (latest.prerelease) " [Admin Pre-Release]" else ""
          val apkNote = latest.apkAsset?.let { " • APK: ${it.name}" } ?: " • No .apk asset found"
          _actionState.value = AdminActionState.Feedback(
            "Synced GitHub ${latest.tagName}$channelTag (Build ${latest.versionCode})$apkNote"
          )
        },
        onFailure = { error ->
          val message = error.localizedMessage ?: "Unable to fetch releases from $slug."
          _githubReleaseState.value = GitHubReleaseFetchState.Error(message)
          _actionState.value = AdminActionState.Feedback(message, isError = true)
        },
      )
    }
  }

  fun fetchLatestGitHubReleaseForDialog(
    context: Context,
    rawRepoInput: String,
    onLoaded: (GitHubReleaseInfo) -> Unit,
    onError: (String) -> Unit,
  ) {
    val slug = GitHubReleasesClient.parseRepoSlug(rawRepoInput)
    if (slug == null) {
      onError("Enter a valid GitHub repo (e.g. username/repo-name).")
      return
    }
    GitHubReleaseConfigStore.saveRepoSlug(context, slug)
    _githubRepoSlug.value = slug
    viewModelScope.launch {
      val latestRes = GitHubReleasesClient.fetchLatestRelease(slug)
      latestRes.fold(
        onSuccess = { release ->
          val recent = GitHubReleasesClient.fetchRecentReleases(slug, limit = 8)
            .getOrElse { listOf(release) }
            .ifEmpty { listOf(release) }
          _githubReleaseState.value = GitHubReleaseFetchState.Loaded(
            repoSlug = slug,
            latestRelease = release,
            recentReleases = recent,
            syncedAtMillis = System.currentTimeMillis(),
          )
          onLoaded(release)
        },
        onFailure = { error ->
          onError(error.localizedMessage ?: "Failed to load GitHub release.")
        },
      )
    }
  }

  fun postFeedback(message: String, isError: Boolean = false) {
    _actionState.value = AdminActionState.Feedback(message, isError = isError)
  }

  fun selectCourse(courseId: String?) {
    _selectedCourseId.value = courseId
  }

  fun clearActionState() {
    _actionState.value = AdminActionState.Idle
  }

  fun clearMaterialOpenState() {
    _materialOpenState.value = MaterialOpenState.Idle
  }

  fun openMaterial(context: Context, material: CourseMaterial) {
    viewModelScope.launch {
      _materialOpenState.value = MaterialOpenState.Loading(material.title)
      // Keep document viewing free of extra Firestore writes/reads
      if (material.parsedType == MaterialFileType.PDF) {
        val cacheResult = driveRepository.downloadMaterialToCache(context, material)
        cacheResult.fold(
          onSuccess = { cachedFile ->
            _materialOpenState.value = MaterialOpenState.PdfReady(material, cachedFile)
          },
          onFailure = {
            val previewUrl = buildDrivePreviewUrl(material)
            _materialOpenState.value = if (previewUrl != null) {
              MaterialOpenState.DocumentPreviewReady(material, previewUrl)
            } else {
              MaterialOpenState.Message("Unable to open PDF inside viewer.")
            }
          },
        )
      } else {
        val previewUrl = buildDrivePreviewUrl(material)
        _materialOpenState.value = if (previewUrl != null) {
          MaterialOpenState.DocumentPreviewReady(material, previewUrl)
        } else {
          MaterialOpenState.Message("Preview unavailable for this file.")
        }
      }
    }
  }

  // --- SUPER ADMIN ONLY OPERATIONS ---

  private fun isActionBusy(): Boolean = _actionState.value is AdminActionState.Busy

  fun addStaffMember(fullName: String, email: String, department: String, designation: String) {
    if (!isSuperAdmin || isActionBusy()) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Adding staff member...")
      val result = portalRepository.addStaffMember(fullName, email, department, designation)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Staff member added.") },
        onFailure = { AdminActionState.Feedback(it.localizedMessage ?: "Failed to add staff", isError = true) },
      )
    }
  }

  fun toggleStaffActive(staff: StaffMember, active: Boolean) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      val result = portalRepository.toggleStaffActive(staff, active)
      result.onFailure {
        _actionState.value = AdminActionState.Feedback(it.localizedMessage ?: "Failed to update staff", isError = true)
      }
    }
  }

  fun deleteStaffMember(staffId: String) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      val result = portalRepository.deleteStaffMember(staffId)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Staff member removed.") },
        onFailure = { AdminActionState.Feedback(it.localizedMessage ?: "Failed to delete staff", isError = true) },
      )
    }
  }

  fun publishAppUpdate(
    versionCode: Int,
    versionName: String,
    releaseTitle: String,
    releaseNotes: String,
    downloadUrl: String,
    mandatory: Boolean,
  ) {
    if (!isSuperAdmin || isActionBusy()) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Publishing v$versionName update alert to Staff & Students...")
      val result = portalRepository.publishAppUpdateRelease(
        versionCode = versionCode,
        versionName = versionName,
        releaseTitle = releaseTitle,
        releaseNotes = releaseNotes,
        downloadUrl = downloadUrl,
        mandatory = mandatory,
        active = true,
        actorName = actorName,
      )
      _actionState.value = result.fold(
        onSuccess = {
          AdminActionState.Feedback("v$versionName launched! Staff & Students are notified in real time.")
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to publish app update", isError = true)
        },
      )
    }
  }

  fun toggleAppUpdateActive(active: Boolean) {
    if (!isSuperAdmin) return
    val current = appUpdateState.value ?: return
    viewModelScope.launch {
      val result = portalRepository.setAppUpdateActive(
        release = current,
        active = active,
        actorName = actorName,
      )
      _actionState.value = result.fold(
        onSuccess = {
          AdminActionState.Feedback(
            if (active) "Update alert v${current.versionName} resumed." else "Update alert paused."
          )
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to update release status", isError = true)
        },
      )
    }
  }

  fun checkForAppUpdates(
    currentVersionCode: Int,
    currentVersionName: String,
    context: Context? = null,
    onUpdateFound: (AppUpdateRelease) -> Unit = {},
  ) {
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Checking for app updates...")
      val firestoreResult = portalRepository.fetchLatestAppUpdateFromServer()
      val firestoreRelease = firestoreResult.getOrNull()
      val adminPreRelease = if (isSuperAdmin) {
        portalRepository.fetchAdminPreReleaseUpdateFromServer().getOrNull()
      } else {
        null
      }

      val savedSlug = context?.let { GitHubReleaseConfigStore.loadRepoSlug(it) }.orEmpty()
      val configuredSlug = savedSlug
        .ifBlank { _githubRepoSlug.value }
        .ifBlank { GitHubReleaseConfigStore.defaultRepoSlug() }
        .ifBlank { AppUpdateLinkNormalizer.extractGitHubRepoSlug(firestoreRelease?.downloadUrl.orEmpty()).orEmpty() }
        .ifBlank { AppUpdateLinkNormalizer.extractGitHubRepoSlug(adminPreRelease?.downloadUrl.orEmpty()).orEmpty() }

      val githubResult = if (configuredSlug.isNotBlank()) {
        GitHubReleasesClient.fetchLatestRelease(configuredSlug, includePrereleases = isSuperAdmin)
      } else {
        null
      }
      val githubReleaseInfo = githubResult?.getOrNull()?.also { latest ->
        _githubRepoSlug.value = configuredSlug
        _githubReleaseState.value = GitHubReleaseFetchState.Loaded(
          repoSlug = configuredSlug,
          latestRelease = latest,
          recentReleases = listOf(latest),
          syncedAtMillis = System.currentTimeMillis(),
        )
      }

      val githubAppRelease = githubReleaseInfo
        ?.takeIf { it.hasInstallableApk }
        ?.toAppUpdateRelease(currentVersionCode = currentVersionCode)
      val bestRelease = AppUpdateReleaseResolver.pickBestRelease(
        stableFirestore = firestoreRelease,
        adminPreReleaseFirestore = adminPreRelease,
        githubRelease = githubAppRelease,
        isSuperAdmin = isSuperAdmin,
      )

      if (bestRelease != null) {
        _manualAppUpdateOverride.value = bestRelease
      }

      val githubErrorMsg = githubResult?.exceptionOrNull()?.localizedMessage

      when {
        bestRelease == null && (firestoreResult.isFailure || githubErrorMsg != null) -> {
          _actionState.value = AdminActionState.Feedback(
            githubErrorMsg
              ?: firestoreResult.exceptionOrNull()?.localizedMessage
              ?: "Could not reach server to check for updates.",
            isError = true,
          )
        }
        bestRelease == null -> {
          _actionState.value = AdminActionState.Feedback(
            "No update release published yet. Running v$currentVersionName (Build $currentVersionCode)."
          )
        }
        !bestRelease.active -> {
          _actionState.value = AdminActionState.Feedback(
            "Latest release v${bestRelease.versionName} (Build ${bestRelease.versionCode}) is currently paused."
          )
        }
        bestRelease.isUpdateAvailable(currentVersionCode) -> {
          val tagLabel = if (bestRelease.isAdminPreRelease()) "Admin Pre-Release" else "Update"
          _actionState.value = AdminActionState.Feedback(
            "$tagLabel v${bestRelease.versionName} (Build ${bestRelease.versionCode}) is ready to download!"
          )
          onUpdateFound(bestRelease)
        }
        else -> {
          val githubNote = if (githubErrorMsg != null) " (GitHub check failed: $githubErrorMsg)" else ""
          _actionState.value = AdminActionState.Feedback(
            "Up to date: installed v$currentVersionName (Build $currentVersionCode) matches or exceeds v${bestRelease.versionName} (Build ${bestRelease.versionCode}).$githubNote",
            isError = githubErrorMsg != null,
          )
        }
      }
    }
  }

  fun addStudent(
    fullName: String,
    email: String,
    phone: String,
    batchName: String,
    enrollmentNumber: String,
    assignedCourseIds: List<String>,
    licenseExpiryMillis: Long,
    active: Boolean,
  ) {
    if (!isSuperAdmin || isActionBusy()) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Adding student...")
      val result = portalRepository.addStudent(
        fullName = fullName,
        email = email,
        phone = phone,
        batchName = batchName,
        enrollmentNumber = enrollmentNumber,
        assignedCourseIds = assignedCourseIds,
        licenseExpiryMillis = licenseExpiryMillis,
        active = active,
      )
      _actionState.value = result.fold(
        onSuccess = {
          AdminActionState.Feedback("Student added. Profile setup popup will open on their 1st login.")
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to add student", isError = true)
        },
      )
    }
  }

  fun editStudent(
    existingStudent: StudentRecord,
    fullName: String,
    email: String,
    phone: String,
    batchName: String,
    enrollmentNumber: String,
    assignedCourseIds: List<String>,
    licenseExpiryMillis: Long,
    active: Boolean,
  ) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Updating student...")
      val result = portalRepository.editStudent(
        existingStudent = existingStudent,
        fullName = fullName,
        email = email,
        phone = phone,
        batchName = batchName,
        enrollmentNumber = enrollmentNumber,
        assignedCourseIds = assignedCourseIds,
        licenseExpiryMillis = licenseExpiryMillis,
        active = active,
      )
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Student record updated.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to update student", isError = true)
        },
      )
    }
  }

  fun extendLicense(student: StudentRecord, newExpiryMillis: Long) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Extending license...")
      val result = portalRepository.extendStudentLicense(student, newExpiryMillis)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Student license extended.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to extend license", isError = true)
        },
      )
    }
  }

  fun assignRequestedCourse(student: StudentRecord, request: CourseRequestRecord) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Assigning ${request.courseCode} to ${student.fullName}...")
      val result = portalRepository.assignRequestedCourseToStudent(
        student = student,
        courseId = request.courseId,
        courseCode = request.courseCode,
      )
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Assigned ${request.courseTitle} to ${student.fullName}.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to assign requested course", isError = true)
        },
      )
    }
  }

  fun deleteStudent(student: StudentRecord) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Removing student...")
      val result = portalRepository.deleteStudent(student)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Student removed.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to delete student", isError = true)
        },
      )
    }
  }

  fun createCourse(
    title: String,
    code: String,
    category: String,
    instructor: String,
    description: String,
    initialFolders: List<String> = emptyList(),
    context: Context? = null,
  ) {
    if (!isSuperAdmin || isActionBusy()) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Creating course...")
      val result = portalRepository.createCourse(
        title = title,
        code = code,
        category = category,
        instructor = instructor,
        description = description,
        initialFolders = initialFolders,
        onCourseCreated = { createdCourseId ->
          if (context != null && initialFolders.isNotEmpty()) {
            val paths = initialFolders
              .map { CourseFolderStore.normalizePath(it, "") }
              .filter { !it.isRoot }
            CourseFolderStore.saveLocalFolders(context, createdCourseId, paths)
          }
        },
      )
      _actionState.value = result.fold(
        onSuccess = {
          val suffix = if (initialFolders.isNotEmpty()) " with ${initialFolders.size} folder(s)" else ""
          AdminActionState.Feedback("Course created$suffix.")
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to create course", isError = true)
        },
      )
    }
  }

  fun createCourseFolder(
    context: Context,
    course: Course,
    mainFolder: String,
    subFolder: String = "",
  ) {
    if (!isSuperAdmin || isActionBusy()) return
    val norm = CourseFolderStore.normalizePath(mainFolder, subFolder)
    if (norm.isRoot) {
      _actionState.value = AdminActionState.Feedback("Enter a valid folder name.", isError = true)
      return
    }
    viewModelScope.launch {
      CourseFolderStore.addLocalFolder(context, course.id, norm.mainFolder, norm.subFolder)
      val result = portalRepository.recordCourseFolderEvent(
        actorName = actorName,
        encodedDetails = CourseFolderStore.encodeAddEvent(course.id, norm.mainFolder, norm.subFolder),
      )
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Folder '${norm.displayLabel}' created.") },
        onFailure = {
          AdminActionState.Feedback(
            "Folder saved locally; cloud sync pending: ${it.localizedMessage ?: "Error"}",
            isError = true,
          )
        },
      )
    }
  }

  fun renameCourseFolder(
    context: Context,
    course: Course,
    oldMain: String,
    oldSub: String,
    newMain: String,
    newSub: String,
  ) {
    if (!isSuperAdmin || isActionBusy()) return
    val newNorm = CourseFolderStore.normalizePath(newMain, newSub)
    if (newNorm.isRoot) {
      _actionState.value = AdminActionState.Feedback("Folder name cannot be empty.", isError = true)
      return
    }
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Renaming folder...")
      val result = portalRepository.renameCourseFolder(
        courseId = course.id,
        oldMain = oldMain,
        oldSub = oldSub,
        newMain = newNorm.mainFolder,
        newSub = newNorm.subFolder,
        actorName = actorName,
      )
      if (result.isSuccess) {
        CourseFolderStore.renameLocalFolder(
          context = context,
          courseId = course.id,
          oldMain = oldMain,
          oldSub = oldSub,
          newMain = newNorm.mainFolder,
          newSub = newNorm.subFolder,
        )
      }
      _actionState.value = result.fold(
        onSuccess = { count ->
          val suffix = if (count > 0) " ($count file(s) updated)" else ""
          AdminActionState.Feedback("Renamed to '${newNorm.displayLabel}'$suffix.")
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to rename folder", isError = true)
        },
      )
    }
  }

  fun deleteEmptyCourseFolder(
    context: Context,
    course: Course,
    mainFolder: String,
    subFolder: String = "",
  ) {
    if (!isSuperAdmin || isActionBusy()) return
    val norm = CourseFolderStore.normalizePath(mainFolder, subFolder)
    if (norm.isRoot) return
    viewModelScope.launch {
      CourseFolderStore.removeLocalFolder(context, course.id, norm.mainFolder, norm.subFolder)
      val result = portalRepository.recordCourseFolderEvent(
        actorName = actorName,
        encodedDetails = CourseFolderStore.encodeDeleteEvent(course.id, norm.mainFolder, norm.subFolder),
      )
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Removed empty folder '${norm.displayLabel}'.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to remove folder", isError = true)
        },
      )
    }
  }

  fun moveMaterialToFolder(
    context: Context,
    course: Course,
    material: CourseMaterial,
    targetMainFolder: String,
    targetSubFolder: String = "",
  ) {
    if (!isSuperAdmin || isActionBusy()) return
    val norm = CourseFolderStore.normalizePath(targetMainFolder, targetSubFolder)
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Moving file...")
      val result = portalRepository.moveCourseMaterialToFolder(
        courseId = course.id,
        materialId = material.id,
        newMainFolder = norm.mainFolder,
        newSubFolder = norm.subFolder,
        actorName = actorName,
      )
      if (result.isSuccess && !norm.isRoot) {
        CourseFolderStore.addLocalFolder(context, course.id, norm.mainFolder, norm.subFolder)
      }
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Moved '${material.title}' to ${norm.displayLabel}.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to move file", isError = true)
        },
      )
    }
  }

  fun deleteCourse(course: Course) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Deleting course...")
      val result = portalRepository.deleteCourse(course)
      if (result.isSuccess && _selectedCourseId.value == course.id) {
        _selectedCourseId.value = null
      }
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Course deleted.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to delete course", isError = true)
        },
      )
    }
  }

  fun uploadMaterialToGoogleDrive(
    context: Context,
    course: Course,
    title: String,
    fileUri: Uri,
    mainFolderName: String = "",
    subFolderName: String = "",
  ) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      pendingDriveAction = PendingDriveAction.UploadMaterial(
        course = course,
        title = title,
        fileUri = fileUri,
        mainFolderName = mainFolderName,
        subFolderName = subFolderName,
      )
      _actionState.value = AdminActionState.Busy("Authorizing Google Drive...", 0.05f)
      when (val authRes = driveRepository.requestDriveAccessToken(context)) {
        is DriveAuthResult.Authorized -> {
          performDriveUpload(
            context = context,
            accessToken = authRes.accessToken,
            course = course,
            title = title,
            fileUri = fileUri,
            mainFolderName = mainFolderName,
            subFolderName = subFolderName,
          )
        }
        is DriveAuthResult.NeedsConsent -> {
          _actionState.value = AdminActionState.NeedsDriveConsent(authRes.pendingIntent)
        }
        is DriveAuthResult.Error -> {
          pendingDriveAction = null
          _actionState.value = AdminActionState.Feedback(authRes.message, isError = true)
        }
      }
    }
  }

  fun syncMasterGoogleSheet(context: Context) {
    viewModelScope.launch {
      pendingDriveAction = PendingDriveAction.SyncMasterGoogleSheet
      _actionState.value = AdminActionState.Busy("Authorizing Google Drive for Google Sheet sync...", 0.2f)
      when (val authRes = driveRepository.requestDriveAccessToken(context)) {
        is DriveAuthResult.Authorized -> {
          performGoogleSheetSync(context, authRes.accessToken)
        }
        is DriveAuthResult.NeedsConsent -> {
          _actionState.value = AdminActionState.NeedsDriveConsent(authRes.pendingIntent)
        }
        is DriveAuthResult.Error -> {
          pendingDriveAction = null
          _actionState.value = AdminActionState.Feedback(authRes.message, isError = true)
        }
      }
    }
  }

  fun exportMasterSheetCsv(context: Context) {
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Generating CSV Master Sheet...", 0.5f)
      val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
      val courses = (coursesState.value as? UiState.Success)?.data.orEmpty()
      val results = (testResultsState.value as? UiState.Success)?.data.orEmpty()
      val res = driveRepository.exportMasterSheetCsvFile(context, students, courses, results)
      _actionState.value = res.fold(
        onSuccess = { file -> AdminActionState.ShareCsvFile(file) },
        onFailure = { error ->
          AdminActionState.Feedback(error.localizedMessage ?: "Failed to export CSV", isError = true)
        },
      )
    }
  }

  fun handleDriveConsentResult(context: Context, intentData: Intent?) {
    val queued = pendingDriveAction
    if (queued == null) {
      _actionState.value = AdminActionState.Idle
      return
    }
    viewModelScope.launch {
      val tokenResult = driveRepository.extractAccessTokenFromIntent(context, intentData)
      tokenResult.fold(
        onSuccess = { token ->
          when (queued) {
            is PendingDriveAction.UploadMaterial -> {
              performDriveUpload(
                context = context,
                accessToken = token,
                course = queued.course,
                title = queued.title,
                fileUri = queued.fileUri,
                mainFolderName = queued.mainFolderName,
                subFolderName = queued.subFolderName,
              )
            }
            PendingDriveAction.SyncMasterGoogleSheet -> {
              performGoogleSheetSync(context, token)
            }
          }
        },
        onFailure = { error ->
          pendingDriveAction = null
          _actionState.value = AdminActionState.Feedback(
            error.localizedMessage ?: "Google Drive permission was not granted",
            isError = true,
          )
        },
      )
    }
  }

  fun addDriveLinkMaterial(
    course: Course,
    title: String,
    fileName: String,
    fileType: MaterialFileType,
    driveUrl: String,
    mainFolderName: String = "",
    subFolderName: String = "",
  ) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Saving material link...")
      val extractedId = extractDriveIdFromUrl(driveUrl)
      val result = portalRepository.addCourseMaterial(
        course = course,
        title = title,
        fileName = fileName.ifBlank { "${title.trim()}.${fileType.extension}" },
        fileType = fileType,
        mimeType = fileType.defaultMimeType,
        fileSizeBytes = 0L,
        driveFileId = extractedId,
        downloadUrl = driveUrl.trim(),
        actorRole = actorRole,
        actorName = actorName,
        mainFolderName = mainFolderName,
        subFolderName = subFolderName,
      )
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Material added to ${course.code}.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to save material", isError = true)
        },
      )
    }
  }

  fun deleteMaterial(courseId: String, materialId: String) {
    if (!isSuperAdmin) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Removing material...")
      val result = portalRepository.deleteCourseMaterial(courseId, materialId)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Material removed.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to remove material", isError = true)
        },
      )
    }
  }

  // --- STAFF & SUPER ADMIN OPERATIONS ---

  fun addTestQuestion(
    course: Course,
    testMode: TestMode,
    questionText: String,
    options: List<String>,
    correctOptionIndex: Int,
    includeInPractice: Boolean = (testMode == TestMode.PRACTICE),
    includeInFinal: Boolean = (testMode != TestMode.PRACTICE),
  ) {
    if (isActionBusy()) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Saving MCQ question...")
      val result = portalRepository.addTestQuestion(
        course = course,
        testMode = testMode,
        questionText = questionText,
        options = options,
        correctOptionIndex = correctOptionIndex,
        actorRole = actorRole,
        actorName = actorName,
        includeInPractice = includeInPractice,
        includeInFinal = includeInFinal,
      )
      val targetLabel = if (includeInPractice && includeInFinal) "Practice & Final" else testMode.label
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Added $targetLabel question to ${course.code}.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to add question", isError = true)
        },
      )
    }
  }

  fun addBulkTestQuestions(
    course: Course,
    questions: List<ParsedMcq>,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
  ) {
    if (isActionBusy()) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Importing ${questions.size} MCQ questions to ${course.code}...")
      val result = portalRepository.addBulkTestQuestions(
        course = course,
        questions = questions,
        includeInPractice = includeInPractice,
        includeInFinal = includeInFinal,
        actorRole = actorRole,
        actorName = actorName,
      )
      val modeDesc = when {
        includeInPractice && includeInFinal -> "Both Practice & Final Exam"
        includeInPractice -> "Practice Test only"
        else -> "Final Exam only"
      }
      _actionState.value = result.fold(
        onSuccess = { count ->
          AdminActionState.Feedback("Imported $count MCQ question(s) to ${course.code} for $modeDesc.")
        },
        onFailure = {
          AdminActionState.Feedback(
            it.localizedMessage ?: "Failed to import MCQ questions",
            isError = true,
          )
        },
      )
    }
  }

  fun updateTestQuestion(
    existingQuestion: TestQuestion,
    course: Course,
    testMode: TestMode,
    questionText: String,
    options: List<String>,
    correctOptionIndex: Int,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
  ) {
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Updating MCQ question...")
      val result = portalRepository.updateTestQuestion(
        existingQuestion = existingQuestion,
        course = course,
        testMode = testMode,
        questionText = questionText,
        options = options,
        correctOptionIndex = correctOptionIndex,
        includeInPractice = includeInPractice,
        includeInFinal = includeInFinal,
        actorRole = actorRole,
        actorName = actorName,
      )
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Updated MCQ question in ${course.code}.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to update MCQ question", isError = true)
        },
      )
    }
  }

  fun toggleQuestionExamInclusion(
    question: TestQuestion,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
  ) {
    viewModelScope.launch {
      val result = portalRepository.updateQuestionExamInclusion(
        question = question,
        includeInPractice = includeInPractice,
        includeInFinal = includeInFinal,
        actorRole = actorRole,
        actorName = actorName,
      )
      result.onFailure {
        _actionState.value = AdminActionState.Feedback(
          it.localizedMessage ?: "Failed to update exam inclusion",
          isError = true,
        )
      }
    }
  }

  fun assignFinalExamQuestions(
    course: Course,
    selectedQuestionIds: Set<String>,
  ) {
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Updating Final Exam question selection...")
      val result = portalRepository.setFinalExamQuestionsForCourse(
        course = course,
        selectedFinalQuestionIds = selectedQuestionIds,
        actorRole = actorRole,
        actorName = actorName,
      )
      _actionState.value = result.fold(
        onSuccess = { count ->
          AdminActionState.Feedback("Selected $count Final Exam question(s) for ${course.code}.")
        },
        onFailure = {
          AdminActionState.Feedback(
            it.localizedMessage ?: "Failed to assign Final Exam questions",
            isError = true,
          )
        },
      )
    }
  }

  fun deleteTestQuestion(question: TestQuestion) {
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Deleting question...")
      val result = portalRepository.deleteTestQuestion(question)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Question removed.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to delete question", isError = true)
        },
      )
    }
  }

  fun updateStudentTestPermissions(
    student: StudentRecord,
    practiceTestEnabled: Boolean,
    finalTestEnabled: Boolean,
    practiceQuestionLimit: Int = student.practiceQuestionLimit,
    practiceTimeLimitMinutes: Int = student.practiceTimeLimitMinutes,
    finalQuestionLimit: Int = student.finalQuestionLimit,
    finalTimeLimitMinutes: Int = student.finalTimeLimitMinutes,
    passingScorePercent: Int = student.passingScorePercent,
    practiceAllowMultiple: Boolean = student.practiceAllowMultiple,
    reexamEnabled: Boolean = student.reexamEnabled,
    practiceTestCourseIds: List<String>? = student.practiceTestCourseIds,
    finalTestCourseIds: List<String>? = student.finalTestCourseIds,
    reexamCourseIds: List<String>? = student.reexamCourseIds,
  ) {
    viewModelScope.launch {
      val result = portalRepository.updateStudentTestPermissions(
        student = student,
        practiceTestEnabled = practiceTestEnabled,
        finalTestEnabled = finalTestEnabled,
        practiceQuestionLimit = practiceQuestionLimit,
        practiceTimeLimitMinutes = practiceTimeLimitMinutes,
        finalQuestionLimit = finalQuestionLimit,
        finalTimeLimitMinutes = finalTimeLimitMinutes,
        passingScorePercent = passingScorePercent,
        practiceAllowMultiple = practiceAllowMultiple,
        reexamEnabled = reexamEnabled,
        practiceTestCourseIds = practiceTestCourseIds,
        finalTestCourseIds = finalTestCourseIds,
        reexamCourseIds = reexamCourseIds,
        actorRole = actorRole,
        actorName = actorName,
      )
      _actionState.value = result.fold(
        onSuccess = {
          AdminActionState.Feedback("Updated test settings for ${student.fullName}.")
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to update test access", isError = true)
        },
      )
    }
  }

  fun resetPracticeAttempt(student: StudentRecord) {
    viewModelScope.launch {
      val result = portalRepository.resetStudentPracticeAttempt(student, actorRole, actorName)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("Reset 1-Time Practice attempt for ${student.fullName}.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to reset practice attempt", isError = true)
        },
      )
    }
  }

  fun grantReexaminationToStudents(
    students: List<StudentRecord>,
    finalQuestionLimit: Int? = null,
    finalTimeLimitMinutes: Int? = null,
  ) {
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Granting Reexamination access...")
      val result = portalRepository.grantReexaminationToStudents(
        students = students,
        finalQuestionLimit = finalQuestionLimit,
        finalTimeLimitMinutes = finalTimeLimitMinutes,
        actorRole = actorRole,
        actorName = actorName,
      )
      _actionState.value = result.fold(
        onSuccess = { count ->
          AdminActionState.Feedback("Reexamination enabled for $count selected student(s).")
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to grant reexamination", isError = true)
        },
      )
    }
  }

  fun deactivateStudent(student: StudentRecord) {
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Deactivating student...")
      val result = portalRepository.deactivateStudent(student, actorRole, actorName)
      _actionState.value = result.fold(
        onSuccess = { AdminActionState.Feedback("${student.fullName} deactivated.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to deactivate student", isError = true)
        },
      )
    }
  }

  private suspend fun performDriveUpload(
    context: Context,
    accessToken: String,
    course: Course,
    title: String,
    fileUri: Uri,
    mainFolderName: String = "",
    subFolderName: String = "",
  ) {
    _actionState.value = AdminActionState.Busy("Uploading to Google Drive...", 0.15f)
    val uploadRes = driveRepository.uploadCourseMaterialToDrive(
      context = context,
      accessToken = accessToken,
      fileUri = fileUri,
      courseCode = course.code,
      mainFolderName = mainFolderName,
      subFolderName = subFolderName,
      onProgress = { pct ->
        _actionState.value = AdminActionState.Busy("Uploading to Google Drive...", pct)
      },
    )
    pendingDriveAction = null

    uploadRes.fold(
      onSuccess = { uploaded ->
        _actionState.value = AdminActionState.Busy("Saving metadata to Firestore...", 0.95f)
        val saveRes = portalRepository.addCourseMaterial(
          course = course,
          title = title,
          fileName = uploaded.fileName,
          fileType = uploaded.fileType,
          mimeType = uploaded.mimeType,
          fileSizeBytes = uploaded.fileSizeBytes,
          driveFileId = uploaded.driveFileId,
          downloadUrl = uploaded.webViewLink,
          actorRole = actorRole,
          actorName = actorName,
          mainFolderName = uploaded.mainFolderName,
          subFolderName = uploaded.subFolderName,
        )
        _actionState.value = saveRes.fold(
          onSuccess = { AdminActionState.Feedback("Uploaded '${uploaded.fileName}' to Google Drive!") },
          onFailure = {
            AdminActionState.Feedback(it.localizedMessage ?: "Failed to save material", isError = true)
          },
        )
      },
      onFailure = { error ->
        _actionState.value = AdminActionState.Feedback(
          error.localizedMessage ?: "Google Drive upload failed",
          isError = true,
        )
      },
    )
  }

  private suspend fun performGoogleSheetSync(
    context: Context,
    accessToken: String,
  ) {
    _actionState.value = AdminActionState.Busy("Syncing Institute Roster & Exam Results to Google Sheet...", 0.65f)
    val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
    val courses = (coursesState.value as? UiState.Success)?.data.orEmpty()
    val results = (testResultsState.value as? UiState.Success)?.data.orEmpty()

    val syncRes = driveRepository.syncMasterGoogleSheet(
      context = context,
      accessToken = accessToken,
      students = students,
      courses = courses,
      results = results,
    )
    pendingDriveAction = null

    syncRes.fold(
      onSuccess = { synced ->
        _syncedSheetInfo.value = synced.webViewLink to synced.syncedAtMillis
        portalRepository.logActivity(
          actorRole = actorRole,
          actorName = actorName,
          studentId = "",
          studentEmail = "",
          action = "SYNC_GOOGLE_SHEET",
          details = "Synced ${synced.studentRows} student(s) & ${synced.resultRows} exam result(s) to Google Sheet",
        )
        _actionState.value = AdminActionState.Feedback(
          "Google Sheet updated (${synced.studentRows} students, ${synced.resultRows} results)."
        )
      },
      onFailure = { error ->
        _actionState.value = AdminActionState.Feedback(
          error.localizedMessage ?: "Google Sheet sync failed",
          isError = true,
        )
      },
    )
  }

  fun createFreeCourse(
    title: String,
    provider: String,
    category: String,
    description: String,
    registrationUrl: String,
    deadlineMillis: Long,
    blocked: Boolean = false,
  ) {
    if (!isSuperAdmin) {
      _actionState.value = AdminActionState.Feedback("Only Super Admin can add free online courses.", isError = true)
      return
    }
    if (_actionState.value is AdminActionState.Busy) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Publishing free course...")
      val res = portalRepository.createFreeCourse(
        title = title,
        provider = provider,
        category = category,
        description = description,
        registrationUrl = registrationUrl,
        deadlineMillis = deadlineMillis,
        blocked = blocked,
        actorName = actorName,
      )
      _actionState.value = res.fold(
        onSuccess = {
          AdminActionState.Feedback(
            if (blocked) "Free course saved (currently blocked)." else "Free course published to Students & Staff!"
          )
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to add free course", isError = true)
        },
      )
    }
  }

  fun updateFreeCourse(
    existing: FreeCourse,
    title: String,
    provider: String,
    category: String,
    description: String,
    registrationUrl: String,
    deadlineMillis: Long,
    blocked: Boolean,
  ) {
    if (!isSuperAdmin) {
      _actionState.value = AdminActionState.Feedback("Only Super Admin can edit free online courses.", isError = true)
      return
    }
    if (_actionState.value is AdminActionState.Busy) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Updating free course...")
      val res = portalRepository.updateFreeCourse(
        existing = existing,
        title = title,
        provider = provider,
        category = category,
        description = description,
        registrationUrl = registrationUrl,
        deadlineMillis = deadlineMillis,
        blocked = blocked,
        actorName = actorName,
      )
      _actionState.value = res.fold(
        onSuccess = { AdminActionState.Feedback("Free course updated.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to update free course", isError = true)
        },
      )
    }
  }

  fun toggleFreeCourseBlocked(course: FreeCourse, blocked: Boolean) {
    if (!isSuperAdmin) {
      _actionState.value = AdminActionState.Feedback("Only Super Admin can block or unblock free courses.", isError = true)
      return
    }
    if (_actionState.value is AdminActionState.Busy) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy(if (blocked) "Blocking course..." else "Unblocking course...")
      val res = portalRepository.setFreeCourseBlocked(course, blocked, actorName)
      _actionState.value = res.fold(
        onSuccess = {
          AdminActionState.Feedback(
            if (blocked) "'${course.title}' blocked for students & staff." else "'${course.title}' is now open!"
          )
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to update block status", isError = true)
        },
      )
    }
  }

  fun updateFreeCourseDeadline(course: FreeCourse, deadlineMillis: Long) {
    if (!isSuperAdmin) {
      _actionState.value = AdminActionState.Feedback("Only Super Admin can change deadlines.", isError = true)
      return
    }
    if (_actionState.value is AdminActionState.Busy) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Saving deadline...")
      val res = portalRepository.updateFreeCourseDeadline(course, deadlineMillis, actorName)
      _actionState.value = res.fold(
        onSuccess = {
          AdminActionState.Feedback(
            if (deadlineMillis == 0L) "Deadline removed for '${course.title}'." else "Deadline updated for '${course.title}'."
          )
        },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to update deadline", isError = true)
        },
      )
    }
  }

  fun deleteFreeCourse(course: FreeCourse) {
    if (!isSuperAdmin) {
      _actionState.value = AdminActionState.Feedback("Only Super Admin can delete free courses.", isError = true)
      return
    }
    if (_actionState.value is AdminActionState.Busy) return
    viewModelScope.launch {
      _actionState.value = AdminActionState.Busy("Removing free course...")
      val res = portalRepository.deleteFreeCourse(course, actorName)
      _actionState.value = res.fold(
        onSuccess = { AdminActionState.Feedback("Removed '${course.title}'.") },
        onFailure = {
          AdminActionState.Feedback(it.localizedMessage ?: "Failed to remove free course", isError = true)
        },
      )
    }
  }

  private suspend inline fun <T> emitStreamError(
    error: Throwable,
    label: String,
    emit: (UiState<T>) -> Unit,
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val rootError = firestoreError ?: error
    Log.w(TAG, "Error observing $label", rootError)
    emit(UiState.Error(rootError.message ?: "Failed to load $label"))
  }

  private fun extractDriveIdFromUrl(url: String): String {
    val dMatch = Regex("/d/([a-zA-Z0-9_\\-]+)").find(url)
    if (dMatch != null) return dMatch.groupValues[1]
    val idMatch = Regex("[?&]id=([a-zA-Z0-9_\\-]+)").find(url)
    return idMatch?.groupValues?.get(1).orEmpty()
  }

  private fun buildDrivePreviewUrl(material: CourseMaterial): String? {
    if (material.driveFileId.isNotBlank()) {
      return "https://drive.google.com/file/d/${material.driveFileId}/preview"
    }
    val raw = material.downloadUrl.trim()
    if (!raw.startsWith("https://", ignoreCase = true)) return null
    val dMatch = Regex("/d/([a-zA-Z0-9_\\-]+)").find(raw)
    if (dMatch != null) {
      return "https://drive.google.com/file/d/${dMatch.groupValues[1]}/preview"
    }
    return raw
  }

  private companion object {
    const val TAG = "AdminPortalVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
    const val SILENT_UPDATE_CHECK_COOLDOWN_MILLIS = 15 * 60_000L
  }
}
