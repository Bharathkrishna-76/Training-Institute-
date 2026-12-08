package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.StudyPreferences
import com.example.data.model.ActivityLog
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseCatalogEntry
import com.example.data.model.CourseMaterial
import com.example.data.model.CourseRequestRecord
import com.example.data.model.CourseSuggestion
import com.example.data.model.ExamAutoValidationReport
import com.example.data.model.ExamValidationEngine
import com.example.data.model.FreeCourse
import com.example.data.model.MaterialFileType
import com.example.data.model.RandomizedMcqQuestion
import com.example.data.model.StudentEngagementEngine
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.AppUpdateReleaseResolver
import com.example.data.repository.GitHubReleaseConfigStore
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

sealed interface MaterialOpenState {
  data object Idle : MaterialOpenState
  data class Loading(val title: String) : MaterialOpenState
  data class PdfReady(val material: CourseMaterial, val file: File) : MaterialOpenState
  data class DocumentPreviewReady(val material: CourseMaterial, val previewUrl: String) : MaterialOpenState
  data class Message(val text: String) : MaterialOpenState
}

sealed interface ExamSessionState {
  data object Idle : ExamSessionState
  data class Loading(val courseTitle: String, val testMode: TestMode) : ExamSessionState
  data class InProgress(
    val course: Course,
    val testMode: TestMode,
    val questions: List<RandomizedMcqQuestion>,
    val currentIndex: Int,
    val selectedAnswers: Map<Int, Int>,
    val startedAtMillis: Long,
    val timeLimitMinutes: Int = 0,
    val isSubmitting: Boolean = false,
  ) : ExamSessionState
  data class Submitted(
    val courseTitle: String,
    val testMode: TestMode,
    val timedOut: Boolean = false,
    val practiceReport: ExamAutoValidationReport? = null,
    val practiceAttemptNumber: Int = 1,
    val practiceAllowMultiple: Boolean = false,
  ) : ExamSessionState
  data class Error(val message: String) : ExamSessionState
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudentPortalViewModel(
  private val portalRepository: PortalRepository,
  private val driveRepository: GoogleDriveRepository,
  private val studentEmail: String,
  private val studentDisplayName: String,
  private val appContext: Context? = null,
) : ViewModel() {

  private val _serverStudentOverride = MutableStateFlow<StudentRecord?>(null)
  private val _isRefreshingEnrollment = MutableStateFlow(false)
  val isRefreshingEnrollment: StateFlow<Boolean> = _isRefreshingEnrollment.asStateFlow()

  // Single shared real-time listener for the student's activity_logs (replaces 3 duplicate listeners)
  private val myActivityLogsState: StateFlow<List<ActivityLog>> =
    portalRepository.observeMyActivityLogs(studentEmail)
      .catch { error ->
        if (error is CancellationException) throw error
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val studentRecordState: StateFlow<UiState<StudentRecord?>> =
    combine(
      portalRepository.observeMyStudentRecordBase(studentEmail)
        .map<StudentRecord?, UiState<StudentRecord?>> { UiState.Success(it) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing student record", rootError)
          emit(UiState.Error(rootError.message ?: "Failed to load student profile"))
        },
      myActivityLogsState,
      _serverStudentOverride,
    ) { liveState, activityLogs, serverOverride ->
      val trustedScopeLog = activityLogs
        .filter {
          it.action == StudentRecord.COURSE_SCOPE_LOG_ACTION &&
            PortalRepository.isTrustedScopeActorRole(it.actorRole)
        }
        .maxByOrNull { it.createdAt?.seconds ?: 0L }
      when (liveState) {
        is UiState.Success -> {
          val resolved = (liveState.data ?: serverOverride)?.let {
            PortalRepository.mergeTrustedCourseScopeFromLog(it, trustedScopeLog)
          }
          UiState.Success(resolved)
        }
        is UiState.Error -> {
          if (serverOverride != null) {
            UiState.Success(PortalRepository.mergeTrustedCourseScopeFromLog(serverOverride, trustedScopeLog))
          } else {
            liveState
          }
        }
        UiState.Loading -> {
          if (serverOverride != null) {
            UiState.Success(PortalRepository.mergeTrustedCourseScopeFromLog(serverOverride, trustedScopeLog))
          } else {
            UiState.Loading
          }
        }
      }
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val enrolledCoursesState: StateFlow<UiState<List<Course>>> =
    portalRepository.observeEnrolledCourses(studentEmail)
      .map<List<Course>, UiState<List<Course>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing enrolled courses", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load assigned courses"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val courseCatalogState: StateFlow<List<CourseCatalogEntry>> =
    portalRepository.observeCourseCatalogForStudents()
      .catch { error ->
        if (error is CancellationException) throw error
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val freeCoursesState: StateFlow<List<FreeCourse>> =
    portalRepository.observeFreeCourses()
      .map { list -> list.filterNot { it.blocked } }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing free courses", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val serverLoginDatesState: StateFlow<Set<String>> =
    myActivityLogsState
      .map { logs -> StudentEngagementEngine.extractDateKeysFromLogs(logs) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  val serverCourseRequestsState: StateFlow<List<CourseRequestRecord>> =
    myActivityLogsState
      .map { logs ->
        logs.mapNotNull { StudentEngagementEngine.decodeCourseRequestLog(it) }
          .sortedByDescending { it.createdAtMillis }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  private val _manualAppUpdateOverride = MutableStateFlow<AppUpdateRelease?>(null)

  val appUpdateState: StateFlow<AppUpdateRelease?> =
    combine(
      portalRepository.observeAppUpdateRelease()
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing app update release", firestoreError ?: error)
          emit(null)
        },
      _manualAppUpdateOverride,
    ) { live, manual ->
      when {
        live != null && manual != null -> when {
          manual.versionCode > live.versionCode -> manual
          live.versionCode > manual.versionCode -> live
          manual.publishedAtMillis >= live.publishedAtMillis -> manual
          else -> live
        }
        live != null -> live
        else -> manual
      }
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
      )

  @Volatile
  private var lastSilentUpdateCheckMillis: Long = 0L

  init {
    refreshAppUpdatesSilently(force = true)
    refreshEnrollmentFromServer()
  }

  fun refreshEnrollmentFromServer(
    onResult: ((found: Boolean, message: String) -> Unit)? = null,
  ) {
    if (_isRefreshingEnrollment.value) return
    viewModelScope.launch {
      _isRefreshingEnrollment.value = true
      try {
        val result = portalRepository.fetchMyStudentRecordFromServer(studentEmail)
        result.fold(
          onSuccess = { record ->
            if (record != null) {
              _serverStudentOverride.value = record
              onResult?.invoke(true, "Access refreshed! Your enrollment is active.")
            } else {
              onResult?.invoke(
                false,
                "No roster record found yet for $studentEmail. Confirm the exact email in Admin Panel.",
              )
            }
          },
          onFailure = { err ->
            onResult?.invoke(
              false,
              err.localizedMessage ?: "Unable to refresh access right now.",
            )
          },
        )
      } finally {
        _isRefreshingEnrollment.value = false
      }
    }
  }

  fun refreshAppUpdatesSilently(context: Context? = null, force: Boolean = false) {
    val now = System.currentTimeMillis()
    if (!force && now - lastSilentUpdateCheckMillis < SILENT_UPDATE_CHECK_COOLDOWN_MILLIS) return
    lastSilentUpdateCheckMillis = now

    viewModelScope.launch {
      val firestoreRelease = portalRepository.fetchLatestAppUpdateFromServer().getOrNull()
      val repoSlug = context?.let { GitHubReleaseConfigStore.loadRepoSlug(it) }?.takeIf { it.isNotBlank() }
        ?: GitHubReleaseConfigStore.defaultRepoSlug().takeIf { it.isNotBlank() }
        ?: AppUpdateLinkNormalizer.extractGitHubRepoSlug(firestoreRelease?.downloadUrl.orEmpty())

      val githubRelease = if (!repoSlug.isNullOrBlank()) {
        GitHubReleasesClient.fetchLatestRelease(repoSlug, includePrereleases = false).getOrNull()
          ?.takeIf { it.hasInstallableApk }
          ?.toAppUpdateRelease(currentVersionCode = BuildConfig.VERSION_CODE)
      } else {
        null
      }
      val bestRelease = AppUpdateReleaseResolver.pickBestRelease(
        stableFirestore = firestoreRelease,
        adminPreReleaseFirestore = null,
        githubRelease = githubRelease,
        isSuperAdmin = false,
      )
      if (bestRelease != null) {
        _manualAppUpdateOverride.value = bestRelease
      }
    }
  }

  fun checkForAppUpdates(
    currentVersionCode: Int,
    currentVersionName: String,
    context: Context? = null,
    onResult: (updateAvailable: Boolean, message: String, release: AppUpdateRelease?) -> Unit,
  ) {
    viewModelScope.launch {
      val result = portalRepository.fetchLatestAppUpdateFromServer()
      val firestoreRelease = result.getOrNull()

      val repoSlug = context?.let { GitHubReleaseConfigStore.loadRepoSlug(it) }?.takeIf { it.isNotBlank() }
        ?: GitHubReleaseConfigStore.defaultRepoSlug().takeIf { it.isNotBlank() }
        ?: AppUpdateLinkNormalizer.extractGitHubRepoSlug(firestoreRelease?.downloadUrl.orEmpty())

      val githubRelease = if (!repoSlug.isNullOrBlank()) {
        GitHubReleasesClient.fetchLatestRelease(repoSlug, includePrereleases = false).getOrNull()
          ?.takeIf { it.hasInstallableApk }
          ?.toAppUpdateRelease(currentVersionCode = currentVersionCode)
      } else {
        null
      }

      val resolvedRelease = AppUpdateReleaseResolver.pickBestRelease(
        stableFirestore = firestoreRelease,
        adminPreReleaseFirestore = null,
        githubRelease = githubRelease,
        isSuperAdmin = false,
      )

      if (resolvedRelease != null) {
        _manualAppUpdateOverride.value = resolvedRelease
      }

      if (resolvedRelease != null && resolvedRelease.isUpdateAvailable(currentVersionCode)) {
        onResult(
          true,
          "New version v${resolvedRelease.versionName} (Build ${resolvedRelease.versionCode}) is ready to download!",
          resolvedRelease,
        )
      } else if (result.isFailure && resolvedRelease == null) {
        onResult(
          false,
          result.exceptionOrNull()?.localizedMessage ?: "Unable to check for updates right now.",
          null,
        )
      } else {
        val latestInfo = resolvedRelease?.let { " (Latest: v${it.versionName} Build ${it.versionCode})" }.orEmpty()
        onResult(
          false,
          "You are up to date on v$currentVersionName (Build $currentVersionCode)$latestInfo.",
          resolvedRelease,
        )
      }
    }
  }

  private val _selectedCourseId = MutableStateFlow<String?>(null)
  val selectedCourseId: StateFlow<String?> = _selectedCourseId.asStateFlow()

  private val _manualMaterialRefreshTick = MutableStateFlow(0)
  private val materialsMemoryCache = ConcurrentHashMap<String, Pair<String, List<CourseMaterial>>>()

  private fun courseMaterialSignature(course: Course?): String {
    if (course == null) return ""
    return "${course.materialCount}_${course.updatedAt?.seconds ?: 0L}"
  }

  val selectedCourseMaterialsState: StateFlow<UiState<List<CourseMaterial>>> =
    combine(
      _selectedCourseId,
      enrolledCoursesState,
      _manualMaterialRefreshTick,
    ) { courseId, coursesState, refreshTick ->
      val matchedCourse = (coursesState as? UiState.Success)?.data?.firstOrNull { it.id == courseId }
      Triple(courseId, courseMaterialSignature(matchedCourse), refreshTick)
    }
      .flatMapLatest { (courseId, signature, refreshTick) ->
        if (courseId.isNullOrBlank()) {
          flowOf<UiState<List<CourseMaterial>>>(UiState.Success(emptyList()))
        } else {
          flow {
            val cacheUserKey = studentEmail.ifBlank { "student" }
            val memCached = materialsMemoryCache[courseId]
            val diskCached = if (memCached == null && appContext != null) {
              StudyPreferences.loadCachedCourseMaterials(appContext, cacheUserKey, courseId)
                ?.let { it.signature to it.materials }
                ?.also { materialsMemoryCache[courseId] = it }
            } else {
              null
            }
            val cachedEntry = memCached ?: diskCached
            val hasFreshCache = cachedEntry != null &&
              (signature.isBlank() || cachedEntry.first == signature) &&
              refreshTick == 0

            if (cachedEntry != null) {
              emit(UiState.Success(cachedEntry.second))
            } else {
              emit(UiState.Loading)
            }

            if (hasFreshCache) {
              return@flow
            }

            val remoteResult = portalRepository.fetchCourseMaterialsForStudentOnce(courseId, studentEmail)
            remoteResult.fold(
              onSuccess = { fetched ->
                val resolvedSig = signature.ifBlank { "count_${fetched.size}" }
                materialsMemoryCache[courseId] = resolvedSig to fetched
                if (appContext != null) {
                  StudyPreferences.saveCachedCourseMaterials(
                    context = appContext,
                    userKey = cacheUserKey,
                    courseId = courseId,
                    signature = resolvedSig,
                    materials = fetched,
                  )
                }
                emit(UiState.Success(fetched))
              },
              onFailure = { error ->
                if (cachedEntry == null) {
                  val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                  if (firestoreError == null && error is CancellationException) throw error
                  val rootError = firestoreError ?: error
                  Log.w(TAG, "Error loading course materials", rootError)
                  emit(UiState.Error(rootError.message ?: "Failed to load study materials"))
                }
              },
            )
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private val _isSavingProfile = MutableStateFlow(false)
  val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

  private val _profileSetupError = MutableStateFlow<String?>(null)
  val profileSetupError: StateFlow<String?> = _profileSetupError.asStateFlow()

  private val _materialOpenState = MutableStateFlow<MaterialOpenState>(MaterialOpenState.Idle)
  val materialOpenState: StateFlow<MaterialOpenState> = _materialOpenState.asStateFlow()

  private val _examSessionState = MutableStateFlow<ExamSessionState>(ExamSessionState.Idle)
  val examSessionState: StateFlow<ExamSessionState> = _examSessionState.asStateFlow()

  fun selectCourse(courseId: String?) {
    _selectedCourseId.value = courseId
  }

  fun refreshSelectedCourseMaterials() {
    _manualMaterialRefreshTick.value += 1
  }

  fun completeProfileSetup(studentId: String, fullName: String, phone: String) {
    if (_isSavingProfile.value) return
    _isSavingProfile.value = true
    _profileSetupError.value = null
    viewModelScope.launch {
      val result = portalRepository.completeFirstTimeProfileSetup(
        studentId = studentId,
        studentEmail = studentEmail,
        fullName = fullName,
        phone = phone,
      )
      _isSavingProfile.value = false
      result.onFailure { error ->
        _profileSetupError.value = error.localizedMessage ?: "Unable to save profile"
      }
    }
  }

  fun openMaterial(context: Context, material: CourseMaterial, studentId: String) {
    viewModelScope.launch {
      _materialOpenState.value = MaterialOpenState.Loading(material.title)
      // Avoid redundant Firestore writes/reads whenever students read view-only study materials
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
              MaterialOpenState.Message("Unable to open PDF inside protected viewer.")
            }
          },
        )
      } else {
        val previewUrl = buildDrivePreviewUrl(material)
        _materialOpenState.value = if (previewUrl != null) {
          MaterialOpenState.DocumentPreviewReady(material, previewUrl)
        } else {
          MaterialOpenState.Message("Preview unavailable. File downloads are disabled.")
        }
      }
    }
  }

  fun clearMaterialOpenState() {
    _materialOpenState.value = MaterialOpenState.Idle
  }

  // --- ONLINE MCQ TEST SESSION (RANDOMIZED PER USER & ATTEMPT; NO RESULTS SHOWN TO STUDENT) ---

  fun startExam(student: StudentRecord, course: Course, testMode: TestMode) {
    if (_examSessionState.value is ExamSessionState.Loading || _examSessionState.value is ExamSessionState.InProgress) {
      return
    }
    val startError = ExamValidationEngine.validateExamStart(student, course, testMode)
    if (startError != null) {
      _examSessionState.value = ExamSessionState.Error(startError)
      return
    }
    viewModelScope.launch {
      _examSessionState.value = ExamSessionState.Loading(course.title, testMode)
      val res = portalRepository.fetchStudentExamQuestions(course.id, student.email, testMode)
      res.fold(
        onSuccess = { rawQuestions ->
          if (rawQuestions.isEmpty()) {
            _examSessionState.value = ExamSessionState.Error(
              "No ${testMode.label} questions added for ${course.code} yet."
            )
          } else {
            val maxQty = student.questionLimitFor(testMode)
            val randomized = ExamValidationEngine.buildRandomizedExam(
              rawQuestions = rawQuestions,
              maxQty = maxQty,
              seed = null,
              studentEntropyKey = "${student.id}|${course.id}|${testMode.name}|${student.practiceAttemptsUsed}|${student.finalAttemptsUsed}|${student.reexamAttemptsUsed}",
            )
            val timeLimitMinutes = student.timeLimitMinutesFor(testMode)
            portalRepository.logActivity(
              actorRole = UserRole.STUDENT,
              actorName = student.fullName,
              studentId = student.id,
              studentEmail = student.email,
              action = "START_TEST",
              details = "Started ${testMode.label} for ${course.code} (${randomized.size} Qs" +
                (if (timeLimitMinutes > 0) ", ${timeLimitMinutes}m limit)" else ")"),
            )
            _examSessionState.value = ExamSessionState.InProgress(
              course = course,
              testMode = testMode,
              questions = randomized,
              currentIndex = 0,
              selectedAnswers = emptyMap(),
              startedAtMillis = System.currentTimeMillis(),
              timeLimitMinutes = timeLimitMinutes,
            )
          }
        },
        onFailure = { error ->
          _examSessionState.value = ExamSessionState.Error(
            error.localizedMessage ?: "Failed to load exam questions"
          )
        },
      )
    }
  }

  fun selectAnswer(questionIndex: Int, optionIndex: Int) {
    val current = _examSessionState.value as? ExamSessionState.InProgress ?: return
    if (current.isSubmitting) return
    // In Practice Test mode, the correct answer is revealed immediately upon selection,
    // so lock the first chosen answer for that question to preserve honest practice scoring.
    if (current.testMode == TestMode.PRACTICE && current.selectedAnswers.containsKey(questionIndex)) {
      return
    }
    val updatedAnswers = current.selectedAnswers.toMutableMap().apply {
      put(questionIndex, optionIndex)
    }
    _examSessionState.value = current.copy(selectedAnswers = updatedAnswers)
  }

  fun goToQuestion(index: Int) {
    val current = _examSessionState.value as? ExamSessionState.InProgress ?: return
    if (index in current.questions.indices) {
      _examSessionState.value = current.copy(currentIndex = index)
    }
  }

  fun submitExam(student: StudentRecord, timedOut: Boolean = false) {
    val current = _examSessionState.value as? ExamSessionState.InProgress ?: return
    if (current.isSubmitting) return
    _examSessionState.value = current.copy(isSubmitting = true)

    viewModelScope.launch {
      val report = ExamValidationEngine.gradeExamAttempt(
        questions = current.questions,
        selectedAnswers = current.selectedAnswers,
        passingScorePercent = student.passingScorePercent,
        timedOut = timedOut,
      )
      val durationSec = ((System.currentTimeMillis() - current.startedAtMillis) / 1000L)
        .coerceAtLeast(1L)

      val submitRes = portalRepository.submitTestResult(
        student = student,
        course = current.course,
        testMode = current.testMode,
        report = report,
        durationSeconds = durationSec,
      )
      submitRes.fold(
        onSuccess = {
          // Practice exam shows the student's own answers & attempt count; Final/Reexam remain Admin/Staff-only
          _examSessionState.value = ExamSessionState.Submitted(
            courseTitle = current.course.title,
            testMode = current.testMode,
            timedOut = timedOut,
            practiceReport = if (current.testMode == TestMode.PRACTICE) report else null,
            practiceAttemptNumber = student.practiceAttemptsUsed + 1,
            practiceAllowMultiple = student.practiceAllowMultiple,
          )
        },
        onFailure = { error ->
          _examSessionState.value = ExamSessionState.Error(
            error.localizedMessage ?: "Failed to submit exam"
          )
        },
      )
    }
  }

  fun closeExamSession() {
    _examSessionState.value = ExamSessionState.Idle
  }

  fun syncDailyLoginStreak(context: Context, studentId: String) {
    val userKey = studentEmail.ifBlank { studentId }
    val todayKey = StudentEngagementEngine.todayDateKey()
    StudyPreferences.recordLoginDate(context, userKey, todayKey)
    if (StudyPreferences.wasStreakSyncedToday(context, userKey, todayKey)) return
    StudyPreferences.markStreakSyncedToday(context, userKey, todayKey)
    viewModelScope.launch {
      portalRepository.recordDailyLoginStreak(
        studentId = studentId,
        studentEmail = studentEmail,
        actorName = studentDisplayName,
        dateKey = todayKey,
      )
    }
  }

  private val inFlightCourseRequests = java.util.Collections.synchronizedSet(mutableSetOf<String>())

  fun requestCourseChoice(
    context: Context,
    studentId: String,
    suggestion: CourseSuggestion,
    note: String = "",
    onResult: (Boolean, String) -> Unit,
  ) {
    if (!inFlightCourseRequests.add(suggestion.courseId)) return
    val userKey = studentEmail.ifBlank { studentId }
    viewModelScope.launch {
      try {
        val result = portalRepository.requestSuggestedCourse(
          studentId = studentId,
          studentEmail = studentEmail,
          actorName = studentDisplayName,
          suggestion = suggestion,
          note = note,
        )
        result.fold(
          onSuccess = {
            StudyPreferences.recordRequestedCourseId(context, userKey, suggestion.courseId)
            onResult(true, "Requested ${suggestion.title}. Admin will review & assign it.")
          },
          onFailure = { err ->
            onResult(false, err.localizedMessage ?: "Unable to submit course request right now.")
          },
        )
      } finally {
        inFlightCourseRequests.remove(suggestion.courseId)
      }
    }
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
    const val TAG = "StudentPortalVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
    const val SILENT_UPDATE_CHECK_COOLDOWN_MILLIS = 15 * 60_000L
  }
}
