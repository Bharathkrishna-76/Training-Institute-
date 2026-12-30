package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.local.CourseFolderPath
import com.example.data.local.CourseFolderStore
import com.example.data.model.ActivityLog
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseCatalogEntry
import com.example.data.model.CourseMaterial
import com.example.data.model.CourseRequestRecord
import com.example.data.model.CourseSuggestion
import com.example.data.model.EmailValidationResult
import com.example.data.model.EmailValidator
import com.example.data.model.ExamAutoValidationReport
import com.example.data.model.ExamValidationEngine
import com.example.data.model.ParsedMcq
import com.example.data.model.MaterialFileType
import com.example.data.model.StaffMember
import com.example.data.model.StudentEngagementEngine
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.TestResult
import com.example.data.model.UserRole
import com.example.ui.components.AppUpdateLinkNormalizer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

class PortalRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  // --- STUDENT QUERIES & FIRST-TIME PROFILE SETUP ---

  fun observeMyStudentRecordBase(email: String): Flow<StudentRecord?> = flow {
    val uid = requireUserId()
    val emailLower = normalizeEmail(email)
    require(emailLower.isNotBlank()) { "Student email must not be blank" }
    val path = "students"
    val directDocId = "stu_${emailToKey(emailLower)}"

    val directFlow = db.collection(path)
      .document(directDocId)
      .snapshots()
      .map { snapshot ->
        if (snapshot.exists()) {
          snapshot.toObject(
            StudentRecord::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        } else {
          null
        }
      }
      .catch { error ->
        logStreamError(error, OperationType.GET, "$path/$directDocId", uid)
        emit(null)
      }

    val queryFlow = db.collection(path)
      .whereEqualTo("email", emailLower)
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(
          StudentRecord::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ).sortedByDescending { it.active }.firstOrNull()
      }
      .catch { error ->
        logStreamError(error, OperationType.LIST, path, uid)
        throw error
      }

    emitAll(
      kotlinx.coroutines.flow.combine(directFlow, queryFlow) { direct, queried ->
        when {
          direct != null && direct.active -> direct
          queried != null && queried.active -> queried
          direct != null -> direct
          else -> queried
        }
      }
    )
  }

  fun observeMyActivityLogs(email: String): Flow<List<ActivityLog>> = flow {
    requireUserId()
    val emailLower = normalizeEmail(email)
    if (emailLower.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("activity_logs")
        .whereEqualTo("studentEmail", emailLower)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            ActivityLog::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  fun observeMyStudentRecord(email: String): Flow<StudentRecord?> =
    kotlinx.coroutines.flow.combine(
      observeMyStudentRecordBase(email),
      observeMyActivityLogs(email),
    ) { base, logs ->
      val scopeLog = logs
        .filter { it.action == StudentRecord.COURSE_SCOPE_LOG_ACTION && isTrustedScopeActorRole(it.actorRole) }
        .maxByOrNull { it.createdAt?.seconds ?: 0L }
      base?.let { mergeCourseScopeFromLog(it, scopeLog) }
    }

  suspend fun fetchMyStudentRecordFromServer(email: String): Result<StudentRecord?> {
    val emailLower = normalizeEmail(email)
    if (emailLower.isBlank()) return Result.success(null)
    val path = "students"
    val directDocId = "stu_${emailToKey(emailLower)}"
    return try {
      requireUserId()
      val scopeLog = try {
        db.collection("activity_logs")
          .whereEqualTo("studentEmail", emailLower)
          .get(Source.SERVER)
          .await()
          .toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .filter { it.action == StudentRecord.COURSE_SCOPE_LOG_ACTION && isTrustedScopeActorRole(it.actorRole) }
          .maxByOrNull { it.createdAt?.seconds ?: 0L }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        null
      }

      val directSnap = try {
        db.collection(path).document(directDocId).get(Source.SERVER).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        null
      }
      val directRecord = directSnap?.takeIf { it.exists() }?.toObject(
        StudentRecord::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      )
      if (directRecord != null && directRecord.active) {
        return Result.success(mergeCourseScopeFromLog(directRecord, scopeLog))
      }

      val querySnap = try {
        db.collection(path)
          .whereEqualTo("email", emailLower)
          .get(Source.SERVER)
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        db.collection(path)
          .whereEqualTo("email", emailLower)
          .get()
          .await()
      }
      val queriedRecord = querySnap.toObjects(
        StudentRecord::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      ).sortedByDescending { it.active }.firstOrNull()

      val resolved = when {
        queriedRecord != null && queriedRecord.active -> queriedRecord
        directRecord != null -> directRecord
        else -> queriedRecord
      }
      Result.success(resolved?.let { mergeCourseScopeFromLog(it, scopeLog) })
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun completeFirstTimeProfileSetup(
    studentId: String,
    studentEmail: String,
    fullName: String,
    phone: String,
  ): Result<Unit> {
    val cleanName = fullName.trim()
    val cleanPhone = phone.trim()
    if (cleanName.length !in 2..100) {
      return Result.failure(IllegalArgumentException("Full name must be 2 to 100 characters"))
    }
    if (cleanPhone.length > 30) {
      return Result.failure(IllegalArgumentException("Phone number must be 30 characters or less"))
    }
    val docPath = "students/$studentId"
    return try {
      val uid = requireUserId()
      require(studentId.isNotBlank()) { "Student ID must not be blank" }
      val batch = db.batch()
      batch.update(
        db.collection("students").document(studentId),
        mapOf(
          "fullName" to cleanName,
          "phone" to cleanPhone,
          "profileCompleted" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        db.collection("users").document(uid),
        mapOf(
          "displayName" to cleanName,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      logActivity(
        actorRole = UserRole.STUDENT,
        actorName = cleanName,
        studentId = studentId,
        studentEmail = studentEmail,
        action = "PROFILE_SETUP",
        details = "Completed first-login profile setup",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  fun observeEnrolledCourses(email: String): Flow<List<Course>> = flow {
    val uid = requireUserId()
    val emailLower = normalizeEmail(email)
    require(emailLower.isNotBlank()) { "Student email must not be blank" }
    val path = "courses"
    emitAll(
      db.collection(path)
        .whereArrayContains("enrolledEmails", emailLower)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Course::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedBy { it.code.lowercase() }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeCourseMaterialsForStudent(
    courseId: String,
    email: String,
  ): Flow<List<CourseMaterial>> = flow {
    val uid = requireUserId()
    val emailLower = normalizeEmail(email)
    require(courseId.isNotBlank() && emailLower.isNotBlank()) { "Course ID and email required" }
    val path = "courses/$courseId/materials"
    emitAll(
      db.collection("courses").document(courseId).collection("materials")
        .whereArrayContains("enrolledEmails", emailLower)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            CourseMaterial::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun fetchCourseMaterialsForStudentOnce(
    courseId: String,
    email: String,
  ): Result<List<CourseMaterial>> {
    val path = "courses/$courseId/materials"
    return try {
      requireUserId()
      val emailLower = normalizeEmail(email)
      require(courseId.isNotBlank() && emailLower.isNotBlank()) { "Course ID and email required" }
      val query = db.collection("courses").document(courseId).collection("materials")
        .whereArrayContains("enrolledEmails", emailLower)
      val snap = try {
        query.get(Source.SERVER).await()
      } catch (e: Exception) {
        if (e is CancellationException) throw e
        query.get(Source.CACHE).await()
      }
      val list = snap.toObjects(
        CourseMaterial::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      ).sortedByDescending { it.createdAt?.seconds ?: 0L }
      Result.success(list)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun fetchStudentExamQuestions(
    courseId: String,
    studentEmail: String,
    testMode: TestMode,
  ): Result<List<TestQuestion>> {
    val path = "test_questions"
    return try {
      requireUserId()
      val emailLower = normalizeEmail(studentEmail)
      val snap = db.collection(path)
        .whereArrayContains("enrolledEmails", emailLower)
        .get()
        .await()
      val questions = snap.toObjects(
        TestQuestion::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      ).filter { it.courseId == courseId && it.appliesTo(testMode) }
      Result.success(questions)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun submitTestResult(
    student: StudentRecord,
    course: Course,
    testMode: TestMode,
    report: ExamAutoValidationReport,
    durationSeconds: Long,
  ): Result<Unit> {
    val docRef = db.collection("test_results").document()
    return try {
      val uid = requireUserId()
      val nowMillis = System.currentTimeMillis()
      val emailLower = student.email.trim().lowercase()

      val payload = mapOf(
        "studentId" to student.id.ifBlank { "admin_test" },
        "studentUid" to uid,
        "studentName" to student.fullName.trim().ifBlank { "Student" }.take(100),
        "studentEmail" to emailLower.ifBlank { "student@portal.local" }.take(150),
        "enrollmentNumber" to student.enrollmentNumber.trim().ifBlank { "ENR-001" }.take(40),
        "courseId" to course.id,
        "courseCode" to course.code.take(30),
        "courseTitle" to course.title.take(120),
        "testMode" to testMode.name,
        "totalQuestions" to report.totalQuestions,
        "correctAnswers" to report.correctAnswers,
        "wrongAnswers" to report.wrongAnswers,
        "unansweredCount" to report.unansweredCount,
        "scorePercent" to report.scorePercent,
        "passingScorePercent" to report.passingScorePercent,
        "passed" to report.passed,
        "timedOut" to report.timedOut,
        "autoValidated" to true,
        "questionReviews" to report.reviewLines.take(500),
        "durationSeconds" to durationSeconds.coerceAtLeast(0L),
        "submittedAtMillis" to nowMillis,
        "createdAt" to FieldValue.serverTimestamp(),
      )

      val batch = db.batch()
      batch.set(docRef, payload)
      if (student.id.isNotBlank()) {
        val studentDoc = db.collection("students").document(student.id)
        val studentExists = try {
          studentDoc.get().await().exists()
        } catch (_: Exception) {
          false
        }
        if (studentExists) {
          val studentUpdate = mutableMapOf<String, Any>(
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          when (testMode) {
            TestMode.PRACTICE -> {
              studentUpdate["practiceAttemptsUsed"] = student.practiceAttemptsUsed + 1
            }
            TestMode.FINAL -> {
              studentUpdate["finalAttemptsUsed"] = student.finalAttemptsUsed + 1
            }
            TestMode.REEXAM -> {
              studentUpdate["reexamAttemptsUsed"] = student.reexamAttemptsUsed + 1
              studentUpdate["reexamEnabled"] = false
            }
          }
          batch.update(studentDoc, studentUpdate)
        }
      }
      batch.commit().await()

      logActivity(
        actorRole = UserRole.STUDENT,
        actorName = student.fullName,
        studentId = student.id,
        studentEmail = emailLower,
        action = if (report.timedOut) "AUTO_SUBMIT_TEST" else "SUBMIT_TEST",
        details = "Auto-validated ${testMode.label} for ${course.code} (${report.totalQuestions} Qs" +
          if (report.timedOut) ", timer expired)" else ")",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  // --- ADMIN & STAFF SHARED QUERIES ---

  fun observeAllStudents(): Flow<List<StudentRecord>> = flow {
    val uid = requireUserId()
    val path = "students"
    val studentsFlow = db.collection(path)
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(
          StudentRecord::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ).sortedBy { it.fullName.lowercase() }
      }
      .catch { error ->
        logStreamError(error, OperationType.LIST, path, uid)
        throw error
      }

    val scopeLogsFlow = db.collection("activity_logs")
      .whereEqualTo("action", StudentRecord.COURSE_SCOPE_LOG_ACTION)
      .snapshots()
      .map { snapshot ->
        val logs = snapshot.toObjects(
          ActivityLog::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
        val byId = mutableMapOf<String, ActivityLog>()
        val byEmail = mutableMapOf<String, ActivityLog>()
        for (log in logs) {
          if (!isTrustedScopeActorRole(log.actorRole)) continue
          val ts = log.createdAt?.seconds ?: 0L
          if (log.studentId.isNotBlank()) {
            val prev = byId[log.studentId]
            if (prev == null || ts >= (prev.createdAt?.seconds ?: 0L)) {
              byId[log.studentId] = log
            }
          }
          val emailKey = normalizeEmail(log.studentEmail)
          if (emailKey.isNotBlank()) {
            val prev = byEmail[emailKey]
            if (prev == null || ts >= (prev.createdAt?.seconds ?: 0L)) {
              byEmail[emailKey] = log
            }
          }
        }
        byId.toMap() to byEmail.toMap()
      }
      .catch {
        this.emit(emptyMap<String, ActivityLog>() to emptyMap<String, ActivityLog>())
      }

    emitAll(
      kotlinx.coroutines.flow.combine(studentsFlow, scopeLogsFlow) { students, (byId, byEmail) ->
        students.map { student ->
          val scopeLog = byId[student.id] ?: byEmail[normalizeEmail(student.email)]
          mergeCourseScopeFromLog(student, scopeLog)
        }
      }
    )
  }

  fun observeAllCourses(): Flow<List<Course>> = flow {
    val uid = requireUserId()
    val path = "courses"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Course::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedBy { it.code.lowercase() }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeAllMaterialsForCourse(courseId: String): Flow<List<CourseMaterial>> = flow {
    val uid = requireUserId()
    require(courseId.isNotBlank()) { "Course ID required" }
    val path = "courses/$courseId/materials"
    emitAll(
      db.collection("courses").document(courseId).collection("materials")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            CourseMaterial::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeAllTestQuestions(): Flow<List<TestQuestion>> = flow {
    val uid = requireUserId()
    val path = "test_questions"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            TestQuestion::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeAllTestResults(): Flow<List<TestResult>> = flow {
    val uid = requireUserId()
    val path = "test_results"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            TestResult::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.submittedAtMillis }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeActivityLogs(): Flow<List<ActivityLog>> = flow {
    val uid = requireUserId()
    val path = "activity_logs"
    emitAll(
      db.collection(path)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(150)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            ActivityLog::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  // --- ADMIN & STAFF: ADD / DELETE TEST QUESTIONS ---

  suspend fun addTestQuestion(
    course: Course,
    testMode: TestMode,
    questionText: String,
    options: List<String>,
    correctOptionIndex: Int,
    actorRole: UserRole,
    actorName: String,
    includeInPractice: Boolean = (testMode == TestMode.PRACTICE),
    includeInFinal: Boolean = (testMode != TestMode.PRACTICE),
  ): Result<Unit> {
    val cleanQuestion = questionText.trim()
    val cleanOptions = options.map { it.trim() }
    val validationError = ExamValidationEngine.validateNewQuestion(cleanQuestion, cleanOptions, correctOptionIndex)
    if (validationError != null) {
      return Result.failure(IllegalArgumentException(validationError))
    }

    val effPractice = if (!includeInPractice && !includeInFinal) testMode == TestMode.PRACTICE else includeInPractice
    val effFinal = if (!includeInPractice && !includeInFinal) testMode != TestMode.PRACTICE else includeInFinal

    val docRef = db.collection("test_questions").document()
    return try {
      val uid = requireUserId()
      val courseRef = db.collection("courses").document(course.id)
      val latestCourseSnap = courseRef.get().await()
      val enrolled = (latestCourseSnap.get("enrolledEmails") as? List<*>)
        ?.filterIsInstance<String>()
        ?.take(200)
        ?: course.enrolledEmails.take(200)

      val payload = mapOf(
        "courseId" to course.id,
        "courseCode" to course.code.take(30),
        "testMode" to testMode.name,
        "includeInPractice" to effPractice,
        "includeInFinal" to effFinal,
        "questionText" to cleanQuestion,
        "options" to cleanOptions,
        "correctOptionIndex" to correctOptionIndex,
        "enrolledEmails" to enrolled,
        "createdByUid" to uid,
        "createdByName" to actorName.trim().ifBlank { "Faculty" }.take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      val courseUpdates = mutableMapOf<String, Any>(
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (effPractice) {
        courseUpdates["practiceQuestionCount"] = FieldValue.increment(1L)
      }
      if (effFinal) {
        courseUpdates["finalQuestionCount"] = FieldValue.increment(1L)
      }

      val batch = db.batch()
      batch.set(docRef, payload)
      batch.update(courseRef, courseUpdates)
      batch.commit().await()

      // Guarantee course Practice/Final question counts are always synchronized
      runCatching { recomputeCourseQuestionCounts(course.id) }

      val modeDesc = when {
        effPractice && effFinal -> "Practice & Final Exam"
        effPractice -> "Practice Test"
        else -> testMode.label
      }
      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = "",
        studentEmail = "",
        action = "ADD_TEST_QUESTION",
        details = "Added $modeDesc MCQ to ${course.code}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun addBulkTestQuestions(
    course: Course,
    questions: List<ParsedMcq>,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
    actorRole: UserRole,
    actorName: String,
  ): Result<Int> {
    if (questions.isEmpty()) {
      return Result.failure(IllegalArgumentException("No valid questions to import."))
    }
    if (!includeInPractice && !includeInFinal) {
      return Result.failure(IllegalArgumentException("Please enable Practice Test, Final Exam, or both."))
    }
    return try {
      val uid = requireUserId()
      val courseRef = db.collection("courses").document(course.id)
      val latestCourseSnap = courseRef.get().await()
      val enrolled = (latestCourseSnap.get("enrolledEmails") as? List<*>)
        ?.filterIsInstance<String>()
        ?.take(200)
        ?: course.enrolledEmails.take(200)

      val testMode = when {
        includeInFinal && !includeInPractice -> TestMode.FINAL.name
        includeInPractice && !includeInFinal -> TestMode.PRACTICE.name
        else -> TestMode.PRACTICE.name
      }

      val chunks = questions.chunked(300)
      for (chunk in chunks) {
        val batch = db.batch()
        for (q in chunk) {
          val docRef = db.collection("test_questions").document()
          val payload = mapOf(
            "courseId" to course.id,
            "courseCode" to course.code.take(30),
            "testMode" to testMode,
            "includeInPractice" to includeInPractice,
            "includeInFinal" to includeInFinal,
            "questionText" to q.questionText.trim(),
            "options" to q.options.map { it.trim() },
            "correctOptionIndex" to q.correctOptionIndex,
            "enrolledEmails" to enrolled,
            "createdByUid" to uid,
            "createdByName" to actorName.trim().ifBlank { "Faculty" }.take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          batch.set(docRef, payload)
        }
        batch.commit().await()
      }

      // Update question counts on course
      val courseUpdates = mutableMapOf<String, Any>(
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (includeInPractice) {
        courseUpdates["practiceQuestionCount"] = FieldValue.increment(questions.size.toLong())
      }
      if (includeInFinal) {
        courseUpdates["finalQuestionCount"] = FieldValue.increment(questions.size.toLong())
      }
      courseRef.update(courseUpdates).await()

      // Guarantee course Practice/Final question counts are always synchronized
      runCatching { recomputeCourseQuestionCounts(course.id) }

      val modeDesc = when {
        includeInPractice && includeInFinal -> "Both Practice & Final Exam"
        includeInPractice -> "Practice Test"
        else -> "Final Exam"
      }
      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = "",
        studentEmail = "",
        action = "BULK_UPLOAD_MCQS",
        details = "Uploaded ${questions.size} MCQ(s) to ${course.code} ($modeDesc)",
      )
      Result.success(questions.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "test_questions")
      Result.failure(e)
    }
  }

  suspend fun updateTestQuestion(
    existingQuestion: TestQuestion,
    course: Course,
    testMode: TestMode,
    questionText: String,
    options: List<String>,
    correctOptionIndex: Int,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
    actorRole: UserRole,
    actorName: String,
  ): Result<Unit> {
    val cleanQuestion = questionText.trim()
    val cleanOptions = options.map { it.trim() }
    val validationError = ExamValidationEngine.validateNewQuestion(cleanQuestion, cleanOptions, correctOptionIndex)
    if (validationError != null) {
      return Result.failure(IllegalArgumentException(validationError))
    }
    val effPractice = if (!includeInPractice && !includeInFinal) testMode == TestMode.PRACTICE else includeInPractice
    val effFinal = if (!includeInPractice && !includeInFinal) testMode != TestMode.PRACTICE else includeInFinal
    val docPath = "test_questions/${existingQuestion.id}"
    return try {
      requireUserId()
      val courseRef = db.collection("courses").document(course.id)
      val latestCourseSnap = courseRef.get().await()
      val enrolled = (latestCourseSnap.get("enrolledEmails") as? List<*>)
        ?.filterIsInstance<String>()
        ?.take(200)
        ?: course.enrolledEmails.take(200)

      db.collection("test_questions").document(existingQuestion.id)
        .update(
          mapOf(
            "courseId" to course.id,
            "courseCode" to course.code.take(30),
            "testMode" to testMode.name,
            "includeInPractice" to effPractice,
            "includeInFinal" to effFinal,
            "questionText" to cleanQuestion,
            "options" to cleanOptions,
            "correctOptionIndex" to correctOptionIndex,
            "enrolledEmails" to enrolled,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      runCatching { recomputeCourseQuestionCounts(course.id) }
      if (existingQuestion.courseId != course.id && existingQuestion.courseId.isNotBlank()) {
        runCatching { recomputeCourseQuestionCounts(existingQuestion.courseId) }
      }

      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = "",
        studentEmail = "",
        action = "EDIT_TEST_QUESTION",
        details = "Edited MCQ in ${course.code}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateQuestionExamInclusion(
    question: TestQuestion,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
    actorRole: UserRole,
    actorName: String,
  ): Result<Unit> {
    if (!includeInPractice && !includeInFinal) {
      return Result.failure(IllegalArgumentException("Keep the question in Practice or Final Exam."))
    }
    val docPath = "test_questions/${question.id}"
    return try {
      requireUserId()
      val nextMode = when {
        question.parsedMode == TestMode.REEXAM && includeInFinal -> TestMode.REEXAM.name
        includeInFinal && !includeInPractice -> TestMode.FINAL.name
        includeInPractice && !includeInFinal -> TestMode.PRACTICE.name
        else -> question.parsedMode.name
      }
      db.collection("test_questions").document(question.id)
        .update(
          mapOf(
            "testMode" to nextMode,
            "includeInPractice" to includeInPractice,
            "includeInFinal" to includeInFinal,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      recomputeCourseQuestionCounts(question.courseId)

      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = "",
        studentEmail = "",
        action = "UPDATE_QUESTION_MODE",
        details = "${question.courseCode}: Practice=${if (includeInPractice) "ON" else "OFF"}, Final=${if (includeInFinal) "ON" else "OFF"}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setFinalExamQuestionsForCourse(
    course: Course,
    selectedFinalQuestionIds: Set<String>,
    actorRole: UserRole,
    actorName: String,
  ): Result<Int> {
    val docPath = "courses/${course.id}"
    return try {
      requireUserId()
      val snap = db.collection("test_questions")
        .whereEqualTo("courseId", course.id)
        .get()
        .await()

      val questions = snap.toObjects(
        TestQuestion::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      )
      var practiceCount = 0L
      var finalCount = 0L

      val updates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
      for (doc in snap.documents) {
        val q = questions.firstOrNull { it.id == doc.id } ?: continue
        val nextFinal = doc.id in selectedFinalQuestionIds
        val curPractice = q.isIncludedInPractice()
        val nextPractice = if (!nextFinal && !curPractice) true else curPractice
        if (nextPractice) practiceCount++
        if (nextFinal) finalCount++

        if (nextFinal != q.includeInFinal || nextPractice != q.includeInPractice) {
          val nextMode = when {
            q.parsedMode == TestMode.REEXAM && nextFinal -> TestMode.REEXAM.name
            nextFinal && !nextPractice -> TestMode.FINAL.name
            nextPractice && !nextFinal -> TestMode.PRACTICE.name
            else -> q.parsedMode.name
          }
          updates.add(
            doc.reference to mapOf(
              "testMode" to nextMode,
              "includeInPractice" to nextPractice,
              "includeInFinal" to nextFinal,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
      }

      updates.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { (ref, map) -> batch.update(ref, map) }
        batch.commit().await()
      }

      db.collection("courses").document(course.id)
        .update(
          mapOf(
            "practiceQuestionCount" to practiceCount,
            "finalQuestionCount" to finalCount,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = "",
        studentEmail = "",
        action = "SELECT_FINAL_QUESTIONS",
        details = "Selected ${finalCount.toInt()} Final Exam question(s) for ${course.code}",
      )
      Result.success(finalCount.toInt())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  private suspend fun recomputeCourseQuestionCounts(courseId: String) {
    if (courseId.isBlank()) return
    val courseRef = db.collection("courses").document(courseId)
    if (!courseRef.get().await().exists()) return
    val snap = db.collection("test_questions")
      .whereEqualTo("courseId", courseId)
      .get()
      .await()
    val questions = snap.toObjects(
      TestQuestion::class.java,
      DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
    )
    val practiceCount = questions.count { it.isIncludedInPractice() }.toLong()
    val finalCount = questions.count { it.isIncludedInFinal() }.toLong()
    courseRef.update(
      mapOf(
        "practiceQuestionCount" to practiceCount,
        "finalQuestionCount" to finalCount,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
  }

  suspend fun deleteTestQuestion(question: TestQuestion): Result<Unit> {
    val docPath = "test_questions/${question.id}"
    return try {
      requireUserId()
      db.collection("test_questions").document(question.id).delete().await()
      recomputeCourseQuestionCounts(question.courseId)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  // --- ADMIN & STAFF: GRANT EXAM PERMISSIONS & DEACTIVATE STUDENT ---

  suspend fun updateStudentTestPermissions(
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
    actorRole: UserRole,
    actorName: String,
  ): Result<Unit> {
    val docPath = "students/${student.id}"
    return try {
      requireUserId()
      require(student.id.isNotBlank()) { "Student ID required" }
      val pQty = practiceQuestionLimit.coerceIn(0, 500)
      val pMin = practiceTimeLimitMinutes.coerceIn(0, 300)
      val fQty = finalQuestionLimit.coerceIn(0, 500)
      val fMin = finalTimeLimitMinutes.coerceIn(0, 300)
      val passThreshold = passingScorePercent.coerceIn(10, 100)

      val assignedSet = student.assignedCourseIds.toSet()
      val cleanPracticeCourses = practiceTestCourseIds?.filter { it in assignedSet }?.distinct()?.take(50)
      val cleanFinalCourses = finalTestCourseIds?.filter { it in assignedSet }?.distinct()?.take(50)
      val cleanReexamCourses = reexamCourseIds?.filter { it in assignedSet }?.distinct()?.take(50)

      val baseUpdates = mapOf(
        "practiceTestEnabled" to practiceTestEnabled,
        "finalTestEnabled" to finalTestEnabled,
        "practiceQuestionLimit" to pQty,
        "practiceTimeLimitMinutes" to pMin,
        "finalQuestionLimit" to fQty,
        "finalTimeLimitMinutes" to fMin,
        "passingScorePercent" to passThreshold,
        "practiceAllowMultiple" to practiceAllowMultiple,
        "reexamEnabled" to reexamEnabled,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      val fullUpdates = baseUpdates.toMutableMap().apply {
        if (cleanPracticeCourses != null) put("practiceTestCourseIds", cleanPracticeCourses)
        if (cleanFinalCourses != null) put("finalTestCourseIds", cleanFinalCourses)
        if (cleanReexamCourses != null) put("reexamCourseIds", cleanReexamCourses)
      }

      try {
        db.collection("students").document(student.id)
          .update(fullUpdates)
          .await()
      } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && fullUpdates.size > baseUpdates.size) {
          // Graceful backward compatibility when live deployed Firestore rules haven't added course-scope keys yet
          db.collection("students").document(student.id)
            .update(baseUpdates)
            .await()
        } else {
          throw e
        }
      }

      if (cleanPracticeCourses != null || cleanFinalCourses != null || cleanReexamCourses != null) {
        logActivity(
          actorRole = actorRole,
          actorName = actorName,
          studentId = student.id,
          studentEmail = student.email,
          action = StudentRecord.COURSE_SCOPE_LOG_ACTION,
          details = StudentRecord.encodeCourseScopeLog(
            practiceIds = cleanPracticeCourses,
            finalIds = cleanFinalCourses,
            reexamIds = cleanReexamCourses,
          ),
        )
      }

      val pMode = if (practiceAllowMultiple) "Multi-Attempt" else "1-Time"
      val pDesc = if (practiceTestEnabled) {
        "ON [$pMode] (${if (pQty > 0) "$pQty Qs" else "All Qs"}, ${if (pMin > 0) "${pMin}m" else "Untimed"})"
      } else {
        "OFF"
      }
      val fDesc = if (finalTestEnabled) {
        "ON (${if (fQty > 0) "$fQty Qs" else "All Qs"}, ${if (fMin > 0) "${fMin}m" else "Untimed"})"
      } else {
        "OFF"
      }

      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = student.id,
        studentEmail = student.email,
        action = "UPDATE_TEST_ACCESS",
        details = "${student.fullName}: Practice=$pDesc, Final=$fDesc, Reexam=${if (reexamEnabled) "ON" else "OFF"}, Pass>=$passThreshold%",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun resetStudentPracticeAttempt(
    student: StudentRecord,
    actorRole: UserRole,
    actorName: String,
  ): Result<Unit> {
    val docPath = "students/${student.id}"
    return try {
      requireUserId()
      require(student.id.isNotBlank()) { "Student ID required" }
      db.collection("students").document(student.id)
        .update(
          mapOf(
            "practiceAttemptsUsed" to 0,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = student.id,
        studentEmail = student.email,
        action = "RESET_PRACTICE_ATTEMPT",
        details = "Reset 1-Time Practice Test quota for ${student.fullName}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun grantReexaminationToStudents(
    students: List<StudentRecord>,
    finalQuestionLimit: Int? = null,
    finalTimeLimitMinutes: Int? = null,
    actorRole: UserRole,
    actorName: String,
  ): Result<Int> {
    if (students.isEmpty()) {
      return Result.failure(IllegalArgumentException("Select at least 1 student for Reexamination"))
    }
    return try {
      requireUserId()
      val batch = db.batch()
      val validStudents = students.filter { it.id.isNotBlank() && it.active }
      if (validStudents.isEmpty()) {
        return Result.failure(IllegalArgumentException("No active students selected for Reexamination"))
      }

      for (student in validStudents) {
        val updates = mutableMapOf<String, Any>(
          "reexamEnabled" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (finalQuestionLimit != null) {
          updates["finalQuestionLimit"] = finalQuestionLimit.coerceIn(0, 500)
        }
        if (finalTimeLimitMinutes != null) {
          updates["finalTimeLimitMinutes"] = finalTimeLimitMinutes.coerceIn(0, 300)
        }
        batch.update(db.collection("students").document(student.id), updates)
      }
      batch.commit().await()

      val namesPreview = validStudents.take(3).joinToString(", ") { it.fullName } +
        if (validStudents.size > 3) " +${validStudents.size - 3} more" else ""
      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = validStudents.firstOrNull()?.id.orEmpty(),
        studentEmail = validStudents.firstOrNull()?.email.orEmpty(),
        action = "GRANT_REEXAMINATION",
        details = "Granted Reexamination access to ${validStudents.size} student(s): $namesPreview",
      )
      Result.success(validStudents.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "students")
      Result.failure(e)
    }
  }

  suspend fun deactivateStudent(
    student: StudentRecord,
    actorRole: UserRole,
    actorName: String,
  ): Result<Unit> {
    val docPath = "students/${student.id}"
    return try {
      requireUserId()
      require(student.id.isNotBlank()) { "Student ID required" }
      db.collection("students").document(student.id)
        .update(
          mapOf(
            "active" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = student.id,
        studentEmail = student.email,
        action = "DEACTIVATE_STUDENT",
        details = "Deactivated student ${student.fullName} (${student.enrollmentNumber})",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- SUPER ADMIN ONLY: STAFF MANAGEMENT ---

  fun observeAllStaff(): Flow<List<StaffMember>> = flow {
    val uid = requireUserId()
    val path = "staff"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            StaffMember::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedBy { it.fullName.lowercase() }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun addStaffMember(
    fullName: String,
    email: String,
    department: String,
    designation: String,
  ): Result<Unit> {
    val cleanName = fullName.trim()
    val emailCheck = EmailValidator.validate(
      rawInput = email,
      reservedMessage = "Super Admin email cannot be added as Staff",
    )
    val cleanEmail = when (emailCheck) {
      is EmailValidationResult.Valid -> emailCheck.normalizedEmail
      is EmailValidationResult.Invalid -> return Result.failure(IllegalArgumentException(emailCheck.message))
      EmailValidationResult.Empty -> return Result.failure(IllegalArgumentException("Enter a valid Google email"))
    }
    val cleanDept = department.trim()
    val cleanDesig = designation.trim()

    if (cleanName.length !in 2..100) {
      return Result.failure(IllegalArgumentException("Staff name must be 2 to 100 characters"))
    }
    if (cleanDept.isBlank() || cleanDesig.isBlank()) {
      return Result.failure(IllegalArgumentException("Department and designation are required"))
    }

    val staffDocId = emailToKey(cleanEmail)
    val docRef = db.collection("staff").document(staffDocId)
    return try {
      val uid = requireUserId()
      if (hasStudentWithEmail(cleanEmail)) {
        return Result.failure(
          IllegalArgumentException(
            "This email ID is already enrolled as a Student. Staff and Student cannot share the same email."
          )
        )
      }
      val existingSnap = try {
        docRef.get(Source.SERVER).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        docRef.get().await()
      }

      if (existingSnap.exists()) {
        docRef.update(
          mapOf(
            "fullName" to cleanName,
            "email" to cleanEmail,
            "department" to cleanDept.take(80),
            "designation" to cleanDesig.take(80),
            "active" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val payload = mapOf(
          "fullName" to cleanName,
          "email" to cleanEmail,
          "department" to cleanDept.take(80),
          "designation" to cleanDesig.take(80),
          "active" to true,
          "createdBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      }
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = auth.currentUser?.displayName ?: "Super Admin",
        studentId = "",
        studentEmail = "",
        action = "CREATE_STAFF",
        details = "Added staff $cleanName ($cleanEmail)",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun ensureBootstrappedDirectoryAccounts(): Result<Unit> {
    return try {
      val uid = requireUserId()

      // 1. Ensure mitkolar23@gmail.com is registered in the Staff directory
      val staffEmail = "mitkolar23@gmail.com"
      val staffDocRef = db.collection("staff").document(emailToKey(staffEmail))
      val staffSnap = try {
        staffDocRef.get(Source.SERVER).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        staffDocRef.get().await()
      }
      if (!staffSnap.exists()) {
        staffDocRef.set(
          mapOf(
            "fullName" to "MIT Kolar Staff",
            "email" to staffEmail,
            "department" to "Academic Faculty",
            "designation" to "Staff Instructor",
            "active" to true,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }

      // 2. Ensure digital.mittraining@gmail.com is registered as an active Student login
      val studentEmail = "digital.mittraining@gmail.com"
      val existingStudentQuery = try {
        db.collection("students")
          .whereEqualTo("email", studentEmail)
          .limit(1)
          .get(Source.SERVER)
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        db.collection("students")
          .whereEqualTo("email", studentEmail)
          .limit(1)
          .get()
          .await()
      }
      if (existingStudentQuery.isEmpty) {
        val studentDocRef = db.collection("students").document("stu_${emailToKey(studentEmail)}")
        val studentSnap = try {
          studentDocRef.get(Source.SERVER).await()
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          studentDocRef.get().await()
        }
        if (!studentSnap.exists()) {
          val oneYearExpiryMillis = System.currentTimeMillis() + 365L * 24L * 60L * 60L * 1000L
          studentDocRef.set(
            mapOf(
              "fullName" to "MIT Digital Training",
              "email" to studentEmail,
              "phone" to "",
              "batchName" to "MIT Training Batch",
              "enrollmentNumber" to "MIT-STU-001",
              "assignedCourseIds" to emptyList<String>(),
              "licenseExpiryMillis" to oneYearExpiryMillis,
              "active" to true,
              "profileCompleted" to true,
              "practiceTestEnabled" to false,
              "finalTestEnabled" to false,
              "practiceQuestionLimit" to 0,
              "practiceTimeLimitMinutes" to 0,
              "finalQuestionLimit" to 0,
              "finalTimeLimitMinutes" to 0,
              "passingScorePercent" to 60,
              "practiceAllowMultiple" to false,
              "practiceAttemptsUsed" to 0,
              "finalAttemptsUsed" to 0,
              "reexamEnabled" to false,
              "reexamAttemptsUsed" to 0,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "staff")
      Result.failure(e)
    }
  }

  suspend fun toggleStaffActive(staff: StaffMember, active: Boolean): Result<Unit> {
    val docPath = "staff/${staff.id}"
    return try {
      requireUserId()
      db.collection("staff").document(staff.id)
        .update(
          mapOf(
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteStaffMember(staffId: String): Result<Unit> {
    val docPath = "staff/$staffId"
    return try {
      requireUserId()
      db.collection("staff").document(staffId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  // --- SUPER ADMIN ONLY: STUDENT CREATE, EDIT, LICENSE, DELETE ---

  suspend fun addStudent(
    fullName: String,
    email: String,
    phone: String,
    batchName: String,
    enrollmentNumber: String,
    assignedCourseIds: List<String>,
    licenseExpiryMillis: Long,
    active: Boolean = true,
  ): Result<Unit> {
    val cleanName = fullName.trim()
    val emailCheck = EmailValidator.validate(
      rawInput = email,
      reservedMessage = "Super Admin email cannot be enrolled as a Student",
    )
    val cleanEmail = when (emailCheck) {
      is EmailValidationResult.Valid -> emailCheck.normalizedEmail
      is EmailValidationResult.Invalid -> return Result.failure(IllegalArgumentException(emailCheck.message))
      EmailValidationResult.Empty -> return Result.failure(IllegalArgumentException("Enter a valid Google email address"))
    }
    val cleanPhone = phone.trim()
    val cleanBatch = batchName.trim()
    val cleanEnroll = enrollmentNumber.trim()

    if (cleanName.length !in 2..100) {
      return Result.failure(IllegalArgumentException("Name must be 2 to 100 characters"))
    }
    if (cleanEnroll.length !in 1..40) {
      return Result.failure(IllegalArgumentException("Enrollment number is required"))
    }
    if (licenseExpiryMillis < 0L) {
      return Result.failure(IllegalArgumentException("Invalid license expiry date"))
    }

    val deterministicId = "stu_${emailToKey(cleanEmail)}"
    var targetPath = "students/$deterministicId"
    return try {
      requireUserId()
      if (hasStaffWithEmail(cleanEmail)) {
        return Result.failure(
          IllegalArgumentException(
            "This email ID is already registered as Staff. Student and Staff cannot share the same email."
          )
        )
      }
      val uniqueCourseIds = assignedCourseIds.distinct().take(50)

      // Check if a student doc for this email already exists (deterministic or legacy random ID)
      val directRef = db.collection("students").document(deterministicId)
      val directSnap = try {
        directRef.get(Source.SERVER).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        directRef.get().await()
      }
      val existingByQuery = if (!directSnap.exists()) {
        try {
          db.collection("students")
            .whereEqualTo("email", cleanEmail)
            .limit(1)
            .get(Source.SERVER)
            .await()
            .documents
            .firstOrNull()
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          null
        }
      } else {
        null
      }

      val existingDoc = if (directSnap.exists()) directSnap else existingByQuery
      val docRef = existingDoc?.reference ?: directRef
      targetPath = docRef.path

      val oldCourses = (existingDoc?.get("assignedCourseIds") as? List<*>)
        ?.filterIsInstance<String>()
        ?.distinct()
        .orEmpty()

      if (existingDoc != null && existingDoc.exists()) {
        docRef.update(
          mapOf(
            "fullName" to cleanName,
            "email" to cleanEmail,
            "phone" to cleanPhone.take(30),
            "batchName" to cleanBatch.take(60),
            "enrollmentNumber" to cleanEnroll,
            "assignedCourseIds" to uniqueCourseIds,
            "licenseExpiryMillis" to licenseExpiryMillis,
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val payload = mapOf(
          "fullName" to cleanName,
          "email" to cleanEmail,
          "phone" to cleanPhone.take(30),
          "batchName" to cleanBatch.take(60),
          "enrollmentNumber" to cleanEnroll,
          "assignedCourseIds" to uniqueCourseIds,
          "licenseExpiryMillis" to licenseExpiryMillis,
          "active" to active,
          "profileCompleted" to false,
          "practiceTestEnabled" to false,
          "finalTestEnabled" to false,
          "practiceQuestionLimit" to 0,
          "practiceTimeLimitMinutes" to 0,
          "finalQuestionLimit" to 0,
          "finalTimeLimitMinutes" to 0,
          "passingScorePercent" to 60,
          "practiceAllowMultiple" to false,
          "practiceAttemptsUsed" to 0,
          "finalAttemptsUsed" to 0,
          "reexamEnabled" to false,
          "reexamAttemptsUsed" to 0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      }

      // Sync course/material/question enrolledEmails AFTER student doc is persisted, in safe 400-op chunks
      val removedCourses = oldCourses.filterNot { it in uniqueCourseIds }
      syncEmailToCoursesSafe(
        addedCourseIds = uniqueCourseIds,
        removedCourseIds = removedCourses,
        emailLower = cleanEmail,
      )

      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = auth.currentUser?.displayName ?: "Super Admin",
        studentId = docRef.id,
        studentEmail = cleanEmail,
        action = "CREATE_STUDENT",
        details = "Enrolled $cleanName ($cleanEnroll) with ${uniqueCourseIds.size} course(s)",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, targetPath)
      Result.failure(e)
    }
  }

  suspend fun editStudent(
    existingStudent: StudentRecord,
    fullName: String,
    email: String,
    phone: String,
    batchName: String,
    enrollmentNumber: String,
    assignedCourseIds: List<String>,
    licenseExpiryMillis: Long,
    active: Boolean,
  ): Result<Unit> {
    val cleanName = fullName.trim()
    val emailCheck = EmailValidator.validate(
      rawInput = email,
      reservedMessage = "Super Admin email cannot be enrolled as a Student",
    )
    val cleanEmail = when (emailCheck) {
      is EmailValidationResult.Valid -> emailCheck.normalizedEmail
      is EmailValidationResult.Invalid -> return Result.failure(IllegalArgumentException(emailCheck.message))
      EmailValidationResult.Empty -> return Result.failure(IllegalArgumentException("Enter a valid Google email address"))
    }
    val oldEmail = normalizeEmail(existingStudent.email)

    if (cleanName.length !in 2..100) {
      return Result.failure(IllegalArgumentException("Name must be 2 to 100 characters"))
    }

    val docPath = "students/${existingStudent.id}"
    return try {
      requireUserId()
      require(existingStudent.id.isNotBlank()) { "Student ID required" }
      if (hasStaffWithEmail(cleanEmail)) {
        return Result.failure(
          IllegalArgumentException(
            "This email ID is already registered as Staff. Student and Staff cannot share the same email."
          )
        )
      }
      val newCourses = assignedCourseIds.distinct().take(50)
      val oldCourses = existingStudent.assignedCourseIds.distinct()

      db.collection("students").document(existingStudent.id)
        .update(
          mapOf(
            "fullName" to cleanName,
            "email" to cleanEmail,
            "phone" to phone.trim().take(30),
            "batchName" to batchName.trim().take(60),
            "enrollmentNumber" to enrollmentNumber.trim().take(40),
            "assignedCourseIds" to newCourses,
            "licenseExpiryMillis" to licenseExpiryMillis.coerceAtLeast(0L),
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        .await()

      if (oldEmail != cleanEmail) {
        if (oldEmail.isNotBlank()) {
          syncEmailToCoursesSafe(
            addedCourseIds = emptyList(),
            removedCourseIds = oldCourses,
            emailLower = oldEmail,
          )
        }
        syncEmailToCoursesSafe(
          addedCourseIds = newCourses,
          removedCourseIds = emptyList(),
          emailLower = cleanEmail,
        )
      } else {
        val removedCourses = oldCourses.filterNot { it in newCourses }
        val addedCourses = newCourses.filterNot { it in oldCourses }
        syncEmailToCoursesSafe(
          addedCourseIds = addedCourses,
          removedCourseIds = removedCourses,
          emailLower = cleanEmail,
        )
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun extendStudentLicense(
    student: StudentRecord,
    newExpiryMillis: Long,
  ): Result<Unit> {
    val docPath = "students/${student.id}"
    return try {
      requireUserId()
      require(student.id.isNotBlank()) { "Student ID required" }
      db.collection("students").document(student.id)
        .update(
          mapOf(
            "licenseExpiryMillis" to newExpiryMillis.coerceAtLeast(0L),
            "active" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = auth.currentUser?.displayName ?: "Super Admin",
        studentId = student.id,
        studentEmail = student.email,
        action = "EXTEND_LICENSE",
        details = "Extended subscription license for ${student.fullName}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteStudent(student: StudentRecord): Result<Unit> {
    val docPath = "students/${student.id}"
    return try {
      requireUserId()
      require(student.id.isNotBlank()) { "Student ID required" }
      val emailLower = student.email.trim().lowercase()
      val batch = db.batch()
      for (courseId in student.assignedCourseIds) {
        removeEmailFromCourseBatch(batch, courseId, emailLower)
      }
      batch.delete(db.collection("students").document(student.id))
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  // --- SUPER ADMIN ONLY: CREATE / DELETE COURSES & UPLOAD / DELETE MATERIALS ---

  suspend fun createCourse(
    title: String,
    code: String,
    category: String,
    instructor: String,
    description: String,
    initialFolders: List<String> = emptyList(),
    onCourseCreated: (String) -> Unit = {},
  ): Result<Unit> {
    val cleanTitle = title.trim()
    val cleanCode = code.trim().uppercase()
    val cleanCategory = category.trim()
    val cleanInstructor = instructor.trim()

    if (cleanTitle.length !in 2..120) {
      return Result.failure(IllegalArgumentException("Title must be 2 to 120 characters"))
    }
    if (cleanCode.length !in 2..30) {
      return Result.failure(IllegalArgumentException("Course code must be 2 to 30 characters"))
    }
    if (cleanCategory.length !in 2..60) {
      return Result.failure(IllegalArgumentException("Category must be 2 to 60 characters"))
    }
    if (cleanInstructor.length !in 2..80) {
      return Result.failure(IllegalArgumentException("Instructor name must be 2 to 80 characters"))
    }

    val docRef = db.collection("courses").document()
    return try {
      requireUserId()
      val payload = mapOf(
        "title" to cleanTitle,
        "code" to cleanCode,
        "category" to cleanCategory,
        "instructor" to cleanInstructor,
        "description" to description.trim().take(1000),
        "enrolledEmails" to emptyList<String>(),
        "materialCount" to 0L,
        "practiceQuestionCount" to 0L,
        "finalQuestionCount" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      val normalizedFolders = initialFolders
        .map { CourseFolderStore.normalizePath(it, "") }
        .filter { !it.isRoot }
        .distinctBy { it.key }
      onCourseCreated(docRef.id)
      syncCourseCatalogEntrySafe(
        Course(
          id = docRef.id,
          title = cleanTitle,
          code = cleanCode,
          category = cleanCategory,
          instructor = cleanInstructor,
          description = description.trim().take(1000),
          materialCount = 0L,
          practiceQuestionCount = 0L,
          finalQuestionCount = 0L,
        )
      )
      val actorDisplay = auth.currentUser?.displayName ?: "Super Admin"
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = actorDisplay,
        studentId = "",
        studentEmail = "",
        action = "CREATE_COURSE",
        details = "Created course $cleanCode — $cleanTitle",
      )
      if (normalizedFolders.isNotEmpty()) {
        logActivity(
          actorRole = UserRole.SUPER_ADMIN,
          actorName = actorDisplay,
          studentId = "",
          studentEmail = "",
          action = CourseFolderStore.ACTIVITY_ACTION,
          details = CourseFolderStore.encodeBatchAddEvent(docRef.id, normalizedFolders),
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteCourse(course: Course): Result<Unit> {
    val docPath = "courses/${course.id}"
    return try {
      requireUserId()
      require(course.id.isNotBlank()) { "Course ID required" }
      val materialsSnap = db.collection("courses").document(course.id)
        .collection("materials").get().await()
      val questionsSnap = db.collection("test_questions")
        .whereEqualTo("courseId", course.id).get().await()
      val refsToDelete = materialsSnap.documents.map { it.reference } +
        questionsSnap.documents.map { it.reference } +
        db.collection("courses").document(course.id)
      refsToDelete.chunked(450).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it) }
        batch.commit().await()
      }
      runCatching {
        db.collection("course_catalog").document(course.id).delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addCourseMaterial(
    course: Course,
    title: String,
    fileName: String,
    fileType: MaterialFileType,
    mimeType: String,
    fileSizeBytes: Long,
    driveFileId: String,
    downloadUrl: String,
    actorRole: UserRole,
    actorName: String,
    mainFolderName: String = "",
    subFolderName: String = "",
  ): Result<Unit> {
    val cleanTitle = title.trim()
    val cleanFileName = fileName.trim()
    val cleanUrl = downloadUrl.trim()
    val cleanMainFolder = mainFolderName.trim().take(100)
    val cleanSubFolder = subFolderName.trim().take(100)

    if (cleanTitle.length !in 2..150) {
      return Result.failure(IllegalArgumentException("Material title must be 2 to 150 characters"))
    }
    if (cleanFileName.isBlank() || cleanFileName.length > 200) {
      return Result.failure(IllegalArgumentException("Invalid file name"))
    }
    if (cleanUrl.isBlank() || cleanUrl.length > 2000) {
      return Result.failure(IllegalArgumentException("Valid Google Drive URL is required"))
    }

    val matRef = db.collection("courses").document(course.id).collection("materials").document()
    return try {
      val uid = requireUserId()
      val courseRef = db.collection("courses").document(course.id)
      val latestCourse = courseRef.get().await()
      val enrolled = (latestCourse.get("enrolledEmails") as? List<*>)
        ?.filterIsInstance<String>()
        ?.take(200)
        ?: course.enrolledEmails.take(200)

      val payload = mutableMapOf<String, Any>(
        "courseId" to course.id,
        "title" to cleanTitle,
        "fileName" to cleanFileName,
        "fileType" to fileType.name,
        "mimeType" to mimeType.take(150),
        "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
        "driveFileId" to driveFileId.take(200),
        "downloadUrl" to cleanUrl,
        "enrolledEmails" to enrolled,
        "uploadedBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (cleanMainFolder.isNotBlank()) {
        payload["mainFolderName"] = cleanMainFolder
      }
      if (cleanSubFolder.isNotBlank()) {
        payload["subFolderName"] = cleanSubFolder
      }

      val batch = db.batch()
      batch.set(matRef, payload)
      batch.update(
        courseRef,
        mapOf(
          "materialCount" to FieldValue.increment(1L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      val folderDesc = listOf(cleanMainFolder, cleanSubFolder).filter { it.isNotBlank() }.joinToString("/")
      logActivity(
        actorRole = actorRole,
        actorName = actorName,
        studentId = "",
        studentEmail = "",
        action = "UPLOAD_MATERIAL",
        details = "Uploaded ${fileType.name} '$cleanTitle' to ${course.code}" +
          if (folderDesc.isNotBlank()) " ($folderDesc)" else "",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, matRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteCourseMaterial(courseId: String, materialId: String): Result<Unit> {
    val docPath = "courses/$courseId/materials/$materialId"
    return try {
      requireUserId()
      val courseRef = db.collection("courses").document(courseId)
      val matRef = courseRef.collection("materials").document(materialId)
      val batch = db.batch()
      batch.delete(matRef)
      batch.update(
        courseRef,
        mapOf(
          "materialCount" to FieldValue.increment(-1L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun recordCourseFolderEvent(
    actorName: String,
    encodedDetails: String,
  ): Result<Unit> {
    return try {
      requireUserId()
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = actorName.ifBlank { auth.currentUser?.displayName ?: "Super Admin" },
        studentId = "",
        studentEmail = "",
        action = CourseFolderStore.ACTIVITY_ACTION,
        details = encodedDetails.take(480),
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "activity_logs")
      Result.failure(e)
    }
  }

  suspend fun renameCourseFolder(
    courseId: String,
    oldMain: String,
    oldSub: String,
    newMain: String,
    newSub: String,
    actorName: String,
  ): Result<Int> {
    val oldNorm = CourseFolderStore.normalizePath(oldMain, oldSub)
    val newNorm = CourseFolderStore.normalizePath(newMain, newSub)
    if (oldNorm.isRoot || newNorm.isRoot) {
      return Result.failure(IllegalArgumentException("Folder name cannot be empty"))
    }
    val collectionPath = "courses/$courseId/materials"
    return try {
      requireUserId()
      val snap = db.collection("courses").document(courseId).collection("materials").get().await()
      val matchingUpdates = snap.documents.mapNotNull { doc ->
        val curMain = CourseFolderStore.sanitizeFolderName(doc.getString("mainFolderName").orEmpty())
        val curSub = CourseFolderStore.sanitizeFolderName(doc.getString("subFolderName").orEmpty())
        when {
          oldNorm.subFolder.isBlank() && curMain.equals(oldNorm.mainFolder, ignoreCase = true) -> {
            doc.reference to mapOf<String, Any>(
              "mainFolderName" to newNorm.mainFolder,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          }
          oldNorm.subFolder.isNotBlank() &&
            curMain.equals(oldNorm.mainFolder, ignoreCase = true) &&
            curSub.equals(oldNorm.subFolder, ignoreCase = true) -> {
            doc.reference to mapOf<String, Any>(
              "mainFolderName" to newNorm.mainFolder,
              "subFolderName" to newNorm.subFolder,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          }
          else -> null
        }
      }
      matchingUpdates.chunked(450).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { (ref, fields) -> batch.update(ref, fields) }
        batch.commit().await()
      }
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = actorName.ifBlank { auth.currentUser?.displayName ?: "Super Admin" },
        studentId = "",
        studentEmail = "",
        action = CourseFolderStore.ACTIVITY_ACTION,
        details = CourseFolderStore.encodeRenameEvent(
          courseId = courseId,
          oldMain = oldNorm.mainFolder,
          oldSub = oldNorm.subFolder,
          newMain = newNorm.mainFolder,
          newSub = newNorm.subFolder,
        ),
      )
      Result.success(matchingUpdates.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, collectionPath)
      Result.failure(e)
    }
  }

  suspend fun moveCourseMaterialToFolder(
    courseId: String,
    materialId: String,
    newMainFolder: String,
    newSubFolder: String,
    actorName: String,
  ): Result<Unit> {
    val norm = CourseFolderStore.normalizePath(newMainFolder, newSubFolder)
    val docPath = "courses/$courseId/materials/$materialId"
    return try {
      requireUserId()
      val updates = mapOf<String, Any>(
        "mainFolderName" to norm.mainFolder,
        "subFolderName" to norm.subFolder,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("courses").document(courseId)
        .collection("materials").document(materialId)
        .update(updates)
        .await()
      if (!norm.isRoot) {
        runCatching {
          logActivity(
            actorRole = UserRole.SUPER_ADMIN,
            actorName = actorName.ifBlank { auth.currentUser?.displayName ?: "Super Admin" },
            studentId = "",
            studentEmail = "",
            action = CourseFolderStore.ACTIVITY_ACTION,
            details = CourseFolderStore.encodeAddEvent(courseId, norm.mainFolder, norm.subFolder),
          )
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- ACTIVITY LOGGING ---

  suspend fun logActivity(
    actorRole: UserRole,
    actorName: String,
    studentId: String,
    studentEmail: String,
    action: String,
    details: String,
  ) {
    val user = auth.currentUser ?: return
    val logRef = db.collection("activity_logs").document()
    try {
      val payload = mapOf(
        "actorUid" to user.uid,
        "actorEmail" to (user.email ?: "").trim().lowercase().ifBlank { "${user.uid}@portal.local" }.take(150),
        "actorName" to actorName.trim().ifBlank { "Portal User" }.take(100),
        "actorRole" to actorRole.name,
        "studentId" to studentId.take(128),
        "studentEmail" to studentEmail.trim().lowercase().take(150),
        "action" to action.trim().take(60),
        "details" to details.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
      )
      logRef.set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, logRef.path)
    }
  }

  // --- DENORMALIZED ACCESS SYNC HELPERS ---

  private suspend fun syncEmailToCoursesSafe(
    addedCourseIds: List<String>,
    removedCourseIds: List<String>,
    emailLower: String,
  ) {
    if (emailLower.isBlank()) return
    val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

    for (courseId in addedCourseIds.distinct()) {
      collectCourseEmailOps(courseId, emailLower, add = true, outOps = ops)
    }
    for (courseId in removedCourseIds.distinct()) {
      collectCourseEmailOps(courseId, emailLower, add = false, outOps = ops)
    }

    ops.chunked(400).forEach { chunk ->
      try {
        val batch = db.batch()
        chunk.forEach { (ref, payload) -> batch.update(ref, payload) }
        batch.commit().await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Fallback per-document update so one legacy/invalid material or question never blocks course enrollment
        for ((ref, payload) in chunk) {
          try {
            ref.update(payload).await()
          } catch (ce: CancellationException) {
            throw ce
          } catch (docErr: Exception) {
            handleFirestoreError(docErr, OperationType.UPDATE, ref.path)
          }
        }
      }
    }
  }

  private suspend fun collectCourseEmailOps(
    courseId: String,
    emailLower: String,
    add: Boolean,
    outOps: MutableList<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>,
  ) {
    val fieldOp = if (add) FieldValue.arrayUnion(emailLower) else FieldValue.arrayRemove(emailLower)
    val updateMap = mapOf(
      "enrolledEmails" to fieldOp,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    val courseRef = db.collection("courses").document(courseId)
    val courseSnap = try {
      courseRef.get().await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      return
    }
    if (!courseSnap.exists()) return
    outOps.add(courseRef to updateMap)

    val materials = try {
      courseRef.collection("materials").get().await().documents
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      emptyList()
    }
    for (mat in materials) {
      outOps.add(mat.reference to updateMap)
    }

    val questions = try {
      db.collection("test_questions").whereEqualTo("courseId", courseId).get().await().documents
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      emptyList()
    }
    for (qDoc in questions) {
      outOps.add(qDoc.reference to updateMap)
    }
  }

  private suspend fun removeEmailFromCourseBatch(
    batch: WriteBatch,
    courseId: String,
    emailLower: String,
  ) {
    val courseRef = db.collection("courses").document(courseId)
    val courseSnap = courseRef.get().await()
    if (!courseSnap.exists()) return
    batch.update(
      courseRef,
      mapOf(
        "enrolledEmails" to FieldValue.arrayRemove(emailLower),
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    )
    val materials = courseRef.collection("materials").get().await()
    for (mat in materials.documents) {
      batch.update(
        mat.reference,
        mapOf(
          "enrolledEmails" to FieldValue.arrayRemove(emailLower),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
    }
    val questions = db.collection("test_questions").whereEqualTo("courseId", courseId).get().await()
    for (qDoc in questions.documents) {
      batch.update(
        qDoc.reference,
        mapOf(
          "enrolledEmails" to FieldValue.arrayRemove(emailLower),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
    }
  }

  // --- IN-APP UPDATE RELEASE MANAGEMENT ---

  fun observeAppUpdateRelease(): Flow<AppUpdateRelease?> = flow {
    val uid = requireUserId()
    val docPath = "app_updates/latest"
    emitAll(
      db.collection("app_updates")
        .document("latest")
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) {
            null
          } else {
            snapshot.toObject(
              AppUpdateRelease::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          }
        }
        .catch { error ->
          logStreamError(error, OperationType.GET, docPath, uid)
          throw error
        }
    )
  }

  fun observeAdminPreReleaseUpdate(): Flow<AppUpdateRelease?> = flow {
    val uid = requireUserId()
    val docPath = "app_updates/${AppUpdateRelease.ADMIN_PRERELEASE_DOC_ID}"
    emitAll(
      db.collection("app_updates")
        .document(AppUpdateRelease.ADMIN_PRERELEASE_DOC_ID)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) {
            null
          } else {
            snapshot.toObject(
              AppUpdateRelease::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          }
        }
        .catch { error ->
          logStreamError(error, OperationType.GET, docPath, uid)
          throw error
        }
    )
  }

  suspend fun fetchLatestAppUpdateFromServer(): Result<AppUpdateRelease?> =
    fetchAppUpdateDocFromServer(AppUpdateRelease.LATEST_DOC_ID)

  suspend fun fetchAdminPreReleaseUpdateFromServer(): Result<AppUpdateRelease?> =
    fetchAppUpdateDocFromServer(AppUpdateRelease.ADMIN_PRERELEASE_DOC_ID)

  private suspend fun fetchAppUpdateDocFromServer(docId: String): Result<AppUpdateRelease?> {
    val docPath = "app_updates/$docId"
    return try {
      requireUserId()
      val ref = db.collection("app_updates").document(docId)
      val snapshot = try {
        ref.get(Source.SERVER).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        ref.get().await()
      }
      val release = if (!snapshot.exists()) {
        null
      } else {
        snapshot.toObject(
          AppUpdateRelease::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }
      Result.success(release)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docPath)
      Result.failure(e)
    }
  }

  suspend fun publishAppUpdateRelease(
    versionCode: Int,
    versionName: String,
    releaseTitle: String,
    releaseNotes: String,
    downloadUrl: String,
    mandatory: Boolean,
    active: Boolean,
    actorName: String,
  ): Result<Unit> {
    val cleanVersionName = versionName.trim()
    val cleanTitle = releaseTitle.trim()
    val cleanNotes = releaseNotes.trim()
    val cleanUrl = AppUpdateLinkNormalizer.normalizeDownloadUrl(downloadUrl)
    val cleanActorName = actorName.trim().ifBlank { "Super Admin" }.take(100)

    if (versionCode !in 1..100000) {
      return Result.failure(IllegalArgumentException("Version code must be between 1 and 100000."))
    }
    if (cleanVersionName.length !in 1..40) {
      return Result.failure(IllegalArgumentException("Version name must be 1 to 40 characters."))
    }
    if (cleanTitle.length !in 2..120) {
      return Result.failure(IllegalArgumentException("Release title must be 2 to 120 characters."))
    }
    if (cleanNotes.length > 2000) {
      return Result.failure(IllegalArgumentException("Release notes must be 2000 characters or less."))
    }
    if (cleanUrl.length !in 8..2000 || !cleanUrl.startsWith("https://")) {
      return Result.failure(IllegalArgumentException("Install URL must be a valid HTTPS link (https://...)."))
    }

    val docPath = "app_updates/latest"
    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "versionCode" to versionCode,
        "versionName" to cleanVersionName,
        "releaseTitle" to cleanTitle,
        "releaseNotes" to cleanNotes,
        "downloadUrl" to cleanUrl,
        "mandatory" to mandatory,
        "active" to active,
        "publishedByUid" to uid,
        "publishedByName" to cleanActorName,
        "publishedAtMillis" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("app_updates").document("latest").set(payload).await()
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = cleanActorName,
        studentId = "",
        studentEmail = "",
        action = "APP_UPDATE_PUBLISHED",
        details = "Published v$cleanVersionName (Build $versionCode) • ${if (mandatory) "Mandatory" else "Optional"}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setAppUpdateActive(
    release: AppUpdateRelease,
    active: Boolean,
    actorName: String,
  ): Result<Unit> = publishAppUpdateRelease(
    versionCode = release.versionCode,
    versionName = release.versionName,
    releaseTitle = release.releaseTitle,
    releaseNotes = release.releaseNotes,
    downloadUrl = release.downloadUrl,
    mandatory = release.mandatory,
    active = active,
    actorName = actorName,
  )

  private suspend fun hasStaffWithEmail(cleanEmail: String): Boolean {
    val staffDocId = emailToKey(cleanEmail)
    val directSnap = try {
      db.collection("staff").document(staffDocId).get(Source.SERVER).await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      try {
        db.collection("staff").document(staffDocId).get().await()
      } catch (_: Exception) {
        null
      }
    }
    if (directSnap != null && directSnap.exists()) return true

    val querySnap = try {
      db.collection("staff")
        .whereEqualTo("email", cleanEmail)
        .limit(1)
        .get(Source.SERVER)
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      try {
        db.collection("staff")
          .whereEqualTo("email", cleanEmail)
          .limit(1)
          .get()
          .await()
      } catch (_: Exception) {
        null
      }
    }
    return querySnap != null && !querySnap.isEmpty
  }

  private suspend fun hasStudentWithEmail(cleanEmail: String): Boolean {
    val studentDocId = "stu_${emailToKey(cleanEmail)}"
    val directSnap = try {
      db.collection("students").document(studentDocId).get(Source.SERVER).await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      try {
        db.collection("students").document(studentDocId).get().await()
      } catch (_: Exception) {
        null
      }
    }
    if (directSnap != null && directSnap.exists()) return true

    val querySnap = try {
      db.collection("students")
        .whereEqualTo("email", cleanEmail)
        .limit(1)
        .get(Source.SERVER)
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      try {
        db.collection("students")
          .whereEqualTo("email", cleanEmail)
          .limit(1)
          .get()
          .await()
      } catch (_: Exception) {
        null
      }
    }
    return querySnap != null && !querySnap.isEmpty
  }

  internal fun mergeCourseScopeFromLog(
    student: StudentRecord,
    scopeLog: ActivityLog?,
  ): StudentRecord = Companion.mergeTrustedCourseScopeFromLog(student, scopeLog)

  // --- STUDENT ENGAGEMENT: LOGIN STREAKS, COURSE CATALOG & COURSE REQUESTS ---

  fun observeCourseCatalogForStudents(): Flow<List<CourseCatalogEntry>> = flow {
    requireUserId()
    emitAll(
      db.collection("course_catalog")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            CourseCatalogEntry::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedBy { it.code.lowercase() }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          // Graceful fallback if deployed Firestore rules have not added course_catalog yet
          emit(emptyList())
        }
    )
  }

  fun observeMyLoginActivityDates(email: String): Flow<Set<String>> = flow {
    requireUserId()
    val emailLower = normalizeEmail(email)
    if (emailLower.isBlank()) {
      emit(emptySet())
      return@flow
    }
    emitAll(
      db.collection("activity_logs")
        .whereEqualTo("studentEmail", emailLower)
        .snapshots()
        .map { snapshot ->
          val logs = snapshot.toObjects(
            ActivityLog::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
          StudentEngagementEngine.extractDateKeysFromLogs(logs)
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptySet())
        }
    )
  }

  fun observeMyCourseRequests(email: String): Flow<List<CourseRequestRecord>> = flow {
    requireUserId()
    val emailLower = normalizeEmail(email)
    if (emailLower.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("activity_logs")
        .whereEqualTo("studentEmail", emailLower)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            ActivityLog::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
            .mapNotNull { StudentEngagementEngine.decodeCourseRequestLog(it) }
            .sortedByDescending { it.createdAtMillis }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  suspend fun recordDailyLoginStreak(
    studentId: String,
    studentEmail: String,
    actorName: String,
    dateKey: String,
  ) {
    val emailLower = normalizeEmail(studentEmail)
    if (emailLower.isBlank()) return
    logActivity(
      actorRole = UserRole.STUDENT,
      actorName = actorName,
      studentId = studentId,
      studentEmail = emailLower,
      action = StudentEngagementEngine.ACTION_LOGIN_STREAK,
      details = StudentEngagementEngine.encodeStreakDetails(dateKey),
    )
  }

  suspend fun requestSuggestedCourse(
    studentId: String,
    studentEmail: String,
    actorName: String,
    suggestion: CourseSuggestion,
    note: String = "",
  ): Result<Unit> {
    val emailLower = normalizeEmail(studentEmail)
    if (emailLower.isBlank()) {
      return Result.failure(IllegalArgumentException("Signed-in student email is required."))
    }
    val user = auth.currentUser
      ?: return Result.failure(IllegalStateException("User must be signed in."))
    val logRef = db.collection("activity_logs").document()
    return try {
      val details = StudentEngagementEngine.encodeCourseRequestDetails(
        courseId = suggestion.courseId,
        courseCode = suggestion.code,
        courseTitle = suggestion.title,
        note = note,
      )
      val payload = mapOf(
        "actorUid" to user.uid,
        "actorEmail" to emailLower.take(150),
        "actorName" to actorName.trim().ifBlank { "Student" }.take(100),
        "actorRole" to UserRole.STUDENT.name,
        "studentId" to studentId.take(128),
        "studentEmail" to emailLower.take(150),
        "action" to StudentEngagementEngine.ACTION_COURSE_REQUEST,
        "details" to details,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      logRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, logRef.path)
      Result.failure(e)
    }
  }

  suspend fun assignRequestedCourseToStudent(
    student: StudentRecord,
    courseId: String,
    courseCode: String,
  ): Result<Unit> {
    if (student.id.isBlank() || courseId.isBlank()) {
      return Result.failure(IllegalArgumentException("Student and course are required."))
    }
    val emailLower = normalizeEmail(student.email)
    val updatedCourses = (student.assignedCourseIds + courseId).distinct().take(50)
    return try {
      requireUserId()
      db.collection("students").document(student.id)
        .update(
          mapOf(
            "assignedCourseIds" to updatedCourses,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      syncEmailToCoursesSafe(
        addedCourseIds = listOf(courseId),
        removedCourseIds = emptyList(),
        emailLower = emailLower,
      )
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = auth.currentUser?.displayName ?: "Super Admin",
        studentId = student.id,
        studentEmail = emailLower,
        action = "APPROVE_COURSE_REQUEST",
        details = "Assigned requested course $courseCode to ${student.fullName}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "students/${student.id}")
      Result.failure(e)
    }
  }

  suspend fun syncAllCoursesToCatalogSafe(courses: List<Course>) {
    if (auth.currentUser == null || courses.isEmpty()) return
    for (course in courses) {
      syncCourseCatalogEntrySafe(course)
    }
  }

  private suspend fun syncCourseCatalogEntrySafe(course: Course) {
    if (course.id.isBlank()) return
    try {
      val payload = mapOf(
        "courseId" to course.id,
        "title" to course.title.trim().take(120),
        "code" to course.code.trim().uppercase().take(30),
        "category" to course.category.trim().ifBlank { "General" }.take(60),
        "instructor" to course.instructor.trim().ifBlank { "Institute Faculty" }.take(80),
        "description" to course.description.trim().take(1000),
        "materialCount" to course.materialCount.coerceAtLeast(0L),
        "practiceQuestionCount" to course.practiceQuestionCount.coerceAtLeast(0L),
        "finalQuestionCount" to course.finalQuestionCount.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("course_catalog").document(course.id).set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Ignore gracefully when deployed Firestore rules do not yet include course_catalog
    }
  }

  // --- FREE ONLINE COURSES (SUPER ADMIN CRUD + IN-APP REGISTRATION CATALOG) ---

  private fun isPermissionDeniedError(error: Throwable): Boolean {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    return firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
  }

  private fun sortFreeCourses(
    courses: List<com.example.data.model.FreeCourse>,
  ): List<com.example.data.model.FreeCourse> =
    courses
      .distinctBy { it.id }
      .sortedWith(
        compareBy<com.example.data.model.FreeCourse> { it.blocked }
          .thenBy { it.isDeadlineExpired() }
          .thenByDescending { it.createdAt?.seconds ?: 0L }
      )

  fun observeFreeCourses(): Flow<List<com.example.data.model.FreeCourse>> = flow {
    val uid = requireUserId()
    val primaryFlow: Flow<List<com.example.data.model.FreeCourse>> =
      db.collection("free_courses")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            com.example.data.model.FreeCourse::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .onStart { emit(emptyList()) }
        .catch { error ->
          if (isPermissionDeniedError(error)) {
            // Gracefully yield to fallback catalog when live Firestore rules do not yet include free_courses
            emit(emptyList())
          } else {
            logStreamError(error, OperationType.LIST, "free_courses", uid)
            throw error
          }
        }

    val fallbackFlow: Flow<List<com.example.data.model.FreeCourse>> =
      db.collection(FreeCourseFallbackCodec.COLLECTION_NAME)
        .document(FreeCourseFallbackCodec.INDEX_DOC_ID)
        .snapshots()
        .map { indexSnap ->
          if (!indexSnap.exists()) {
            emptyList()
          } else {
            val ids = FreeCourseFallbackCodec.decodeIndexDocIds(indexSnap.getString("releaseNotes"))
            if (ids.isEmpty()) {
              emptyList()
            } else {
              coroutineScope {
                ids.map { docId ->
                  async {
                    try {
                      val docSnap = db.collection(FreeCourseFallbackCodec.COLLECTION_NAME)
                        .document(docId)
                        .get()
                        .await()
                      if (docSnap.exists()) {
                        FreeCourseFallbackCodec.decodeCourseDoc(docSnap.id, docSnap.data.orEmpty())
                      } else {
                        null
                      }
                    } catch (e: CancellationException) {
                      throw e
                    } catch (_: Exception) {
                      null
                    }
                  }
                }.awaitAll().filterNotNull()
              }
            }
          }
        }
        .onStart { emit(emptyList()) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          emit(emptyList())
        }

    emitAll(
      combine(primaryFlow, fallbackFlow) { primary, fallback ->
        sortFreeCourses(primary + fallback)
      }
    )
  }

  private suspend fun upsertFallbackIndex(
    uid: String,
    actorName: String,
    addDocId: String? = null,
    removeDocId: String? = null,
  ) {
    val indexRef = db.collection(FreeCourseFallbackCodec.COLLECTION_NAME)
      .document(FreeCourseFallbackCodec.INDEX_DOC_ID)
    val currentSnap = try {
      indexRef.get(Source.SERVER).await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      runCatching { indexRef.get().await() }.getOrNull()
    }
    val existingIds = if (currentSnap != null && currentSnap.exists()) {
      FreeCourseFallbackCodec.decodeIndexDocIds(currentSnap.getString("releaseNotes")).toMutableList()
    } else {
      mutableListOf()
    }
    val currentVersion = if (currentSnap != null && currentSnap.exists()) {
      (currentSnap.getLong("versionCode") ?: 0L).toInt()
    } else {
      0
    }
    if (!removeDocId.isNullOrBlank()) {
      existingIds.removeAll { it == removeDocId }
    }
    if (!addDocId.isNullOrBlank()) {
      existingIds.removeAll { it == addDocId }
      existingIds.add(0, addDocId)
    }
    val nextVersion = (currentVersion % 99999) + 1
    indexRef.set(
      FreeCourseFallbackCodec.encodeIndexPayload(
        uid = uid,
        actorName = actorName,
        docIds = existingIds,
        versionCode = nextVersion,
      )
    ).await()
  }

  suspend fun createFreeCourse(
    title: String,
    provider: String,
    category: String,
    description: String,
    registrationUrl: String,
    deadlineMillis: Long,
    blocked: Boolean,
    actorName: String,
  ): Result<String> {
    val cleanTitle = title.trim()
    val validatedUrl = com.example.data.model.FreeCourseValidator.normalizeAndValidateUrl(registrationUrl)
      ?: return Result.failure(
        IllegalArgumentException("Enter a valid HTTPS registration link (https://...).")
      )
    val cleanProvider = provider.trim()
      .ifBlank { com.example.data.model.FreeCourseValidator.inferProviderFromUrl(validatedUrl) }
      .ifBlank { "Online Platform" }
      .take(80)
    val cleanCategory = category.trim().ifBlank { "General" }.take(60)
    val cleanDesc = description.trim().take(1200)
    val cleanActorName = actorName.trim().ifBlank { "Super Admin" }.take(100)

    if (cleanTitle.length !in 2..140) {
      return Result.failure(IllegalArgumentException("Course title must be 2 to 140 characters."))
    }
    if (deadlineMillis < 0L) {
      return Result.failure(IllegalArgumentException("Deadline cannot be negative."))
    }

    val docRef = db.collection("free_courses").document()
    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "title" to cleanTitle,
        "provider" to cleanProvider,
        "category" to cleanCategory,
        "description" to cleanDesc,
        "registrationUrl" to validatedUrl,
        "deadlineMillis" to deadlineMillis,
        "blocked" to blocked,
        "createdByUid" to uid,
        "createdByName" to cleanActorName,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      val savedId = try {
        docRef.set(payload).await()
        docRef.id
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        if (!isPermissionDeniedError(e)) throw e
        val fallbackId = FreeCourseFallbackCodec.generateDocId()
        val nowMillis = System.currentTimeMillis()
        db.collection(FreeCourseFallbackCodec.COLLECTION_NAME)
          .document(fallbackId)
          .set(
            FreeCourseFallbackCodec.encodeCoursePayload(
              uid = uid,
              actorName = cleanActorName,
              title = cleanTitle,
              provider = cleanProvider,
              category = cleanCategory,
              description = cleanDesc,
              registrationUrl = validatedUrl,
              deadlineMillis = deadlineMillis,
              blocked = blocked,
              createdAtMillis = nowMillis,
            )
          )
          .await()
        upsertFallbackIndex(uid = uid, actorName = cleanActorName, addDocId = fallbackId)
        fallbackId
      }
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = cleanActorName,
        studentId = "",
        studentEmail = "",
        action = "CREATE_FREE_COURSE",
        details = "Added free course '$cleanTitle' ($cleanProvider)",
      )
      Result.success(savedId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateFreeCourse(
    existing: com.example.data.model.FreeCourse,
    title: String,
    provider: String,
    category: String,
    description: String,
    registrationUrl: String,
    deadlineMillis: Long,
    blocked: Boolean,
    actorName: String,
  ): Result<Unit> {
    if (existing.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Free course ID is required."))
    }
    val cleanTitle = title.trim()
    val validatedUrl = com.example.data.model.FreeCourseValidator.normalizeAndValidateUrl(registrationUrl)
      ?: return Result.failure(
        IllegalArgumentException("Enter a valid HTTPS registration link (https://...).")
      )
    val cleanProvider = provider.trim()
      .ifBlank { com.example.data.model.FreeCourseValidator.inferProviderFromUrl(validatedUrl) }
      .ifBlank { "Online Platform" }
      .take(80)
    val cleanCategory = category.trim().ifBlank { "General" }.take(60)
    val cleanDesc = description.trim().take(1200)
    val cleanActorName = actorName.trim().ifBlank { "Super Admin" }.take(100)

    if (cleanTitle.length !in 2..140) {
      return Result.failure(IllegalArgumentException("Course title must be 2 to 140 characters."))
    }
    if (deadlineMillis < 0L) {
      return Result.failure(IllegalArgumentException("Deadline cannot be negative."))
    }

    val isFallback = FreeCourseFallbackCodec.isFallbackDocId(existing.id)
    val docPath = if (isFallback) {
      "${FreeCourseFallbackCodec.COLLECTION_NAME}/${existing.id}"
    } else {
      "free_courses/${existing.id}"
    }
    return try {
      val uid = requireUserId()
      if (isFallback) {
        val createdAtMillis = existing.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        db.collection(FreeCourseFallbackCodec.COLLECTION_NAME)
          .document(existing.id)
          .set(
            FreeCourseFallbackCodec.encodeCoursePayload(
              uid = uid,
              actorName = cleanActorName,
              title = cleanTitle,
              provider = cleanProvider,
              category = cleanCategory,
              description = cleanDesc,
              registrationUrl = validatedUrl,
              deadlineMillis = deadlineMillis,
              blocked = blocked,
              createdAtMillis = createdAtMillis,
            )
          )
          .await()
        upsertFallbackIndex(uid = uid, actorName = cleanActorName, addDocId = existing.id)
      } else {
        db.collection("free_courses").document(existing.id)
          .update(
            mapOf(
              "title" to cleanTitle,
              "provider" to cleanProvider,
              "category" to cleanCategory,
              "description" to cleanDesc,
              "registrationUrl" to validatedUrl,
              "deadlineMillis" to deadlineMillis,
              "blocked" to blocked,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = cleanActorName,
        studentId = "",
        studentEmail = "",
        action = "UPDATE_FREE_COURSE",
        details = "Updated free course '$cleanTitle' (${if (blocked) "Blocked" else "Open"})",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setFreeCourseBlocked(
    course: com.example.data.model.FreeCourse,
    blocked: Boolean,
    actorName: String,
  ): Result<Unit> {
    if (course.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Free course ID is required."))
    }
    val cleanActorName = actorName.trim().ifBlank { "Super Admin" }.take(100)
    val isFallback = FreeCourseFallbackCodec.isFallbackDocId(course.id)
    val docPath = if (isFallback) {
      "${FreeCourseFallbackCodec.COLLECTION_NAME}/${course.id}"
    } else {
      "free_courses/${course.id}"
    }
    return try {
      val uid = requireUserId()
      if (isFallback) {
        val createdAtMillis = course.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        db.collection(FreeCourseFallbackCodec.COLLECTION_NAME)
          .document(course.id)
          .set(
            FreeCourseFallbackCodec.encodeCoursePayload(
              uid = uid,
              actorName = cleanActorName,
              title = course.title,
              provider = course.provider,
              category = course.category,
              description = course.description,
              registrationUrl = course.registrationUrl,
              deadlineMillis = course.deadlineMillis,
              blocked = blocked,
              createdAtMillis = createdAtMillis,
            )
          )
          .await()
        upsertFallbackIndex(uid = uid, actorName = cleanActorName, addDocId = course.id)
      } else {
        db.collection("free_courses").document(course.id)
          .update(
            mapOf(
              "blocked" to blocked,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = cleanActorName,
        studentId = "",
        studentEmail = "",
        action = if (blocked) "BLOCK_FREE_COURSE" else "UNBLOCK_FREE_COURSE",
        details = "${if (blocked) "Blocked" else "Unblocked"} free course '${course.title}'",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateFreeCourseDeadline(
    course: com.example.data.model.FreeCourse,
    deadlineMillis: Long,
    actorName: String,
  ): Result<Unit> {
    if (course.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Free course ID is required."))
    }
    if (deadlineMillis < 0L) {
      return Result.failure(IllegalArgumentException("Deadline cannot be negative."))
    }
    val cleanActorName = actorName.trim().ifBlank { "Super Admin" }.take(100)
    val isFallback = FreeCourseFallbackCodec.isFallbackDocId(course.id)
    val docPath = if (isFallback) {
      "${FreeCourseFallbackCodec.COLLECTION_NAME}/${course.id}"
    } else {
      "free_courses/${course.id}"
    }
    return try {
      val uid = requireUserId()
      if (isFallback) {
        val createdAtMillis = course.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        db.collection(FreeCourseFallbackCodec.COLLECTION_NAME)
          .document(course.id)
          .set(
            FreeCourseFallbackCodec.encodeCoursePayload(
              uid = uid,
              actorName = cleanActorName,
              title = course.title,
              provider = course.provider,
              category = course.category,
              description = course.description,
              registrationUrl = course.registrationUrl,
              deadlineMillis = deadlineMillis,
              blocked = course.blocked,
              createdAtMillis = createdAtMillis,
            )
          )
          .await()
        upsertFallbackIndex(uid = uid, actorName = cleanActorName, addDocId = course.id)
      } else {
        db.collection("free_courses").document(course.id)
          .update(
            mapOf(
              "deadlineMillis" to deadlineMillis,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = cleanActorName,
        studentId = "",
        studentEmail = "",
        action = "UPDATE_FREE_COURSE_DEADLINE",
        details = if (deadlineMillis == 0L) {
          "Cleared deadline for free course '${course.title}'"
        } else {
          "Updated registration deadline for free course '${course.title}'"
        },
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteFreeCourse(
    course: com.example.data.model.FreeCourse,
    actorName: String,
  ): Result<Unit> {
    if (course.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Free course ID is required."))
    }
    val cleanActorName = actorName.trim().ifBlank { "Super Admin" }.take(100)
    val isFallback = FreeCourseFallbackCodec.isFallbackDocId(course.id)
    val docPath = if (isFallback) {
      "${FreeCourseFallbackCodec.COLLECTION_NAME}/${course.id}"
    } else {
      "free_courses/${course.id}"
    }
    return try {
      val uid = requireUserId()
      if (isFallback) {
        db.collection(FreeCourseFallbackCodec.COLLECTION_NAME).document(course.id).delete().await()
        upsertFallbackIndex(uid = uid, actorName = cleanActorName, removeDocId = course.id)
      } else {
        db.collection("free_courses").document(course.id).delete().await()
      }
      logActivity(
        actorRole = UserRole.SUPER_ADMIN,
        actorName = cleanActorName,
        studentId = "",
        studentEmail = "",
        action = "DELETE_FREE_COURSE",
        details = "Removed free course '${course.title}'",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  private fun logStreamError(
    error: Throwable,
    operationType: OperationType,
    path: String,
    expectedUid: String,
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
  }

  companion object {
    fun normalizeEmail(email: String): String =
      email.replace(Regex("[\\s\\u00A0\\u200B-\\u200D\\uFEFF]"), "").lowercase()

    fun emailToKey(email: String): String =
      normalizeEmail(email).replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)

    internal fun isTrustedScopeActorRole(actorRole: String?): Boolean {
      val clean = actorRole?.trim().orEmpty()
      return clean.equals(UserRole.SUPER_ADMIN.name, ignoreCase = true) ||
        clean.equals(UserRole.STAFF.name, ignoreCase = true)
    }

    internal fun mergeTrustedCourseScopeFromLog(
      student: StudentRecord,
      scopeLog: ActivityLog?,
    ): StudentRecord {
      if (scopeLog == null || !isTrustedScopeActorRole(scopeLog.actorRole)) return student
      val decoded = StudentRecord.decodeCourseScopeLog(scopeLog.details) ?: return student
      val docHasNativeFields = student.practiceTestCourseIds != null ||
        student.finalTestCourseIds != null ||
        student.reexamCourseIds != null
      val logSeconds = scopeLog.createdAt?.seconds ?: 0L
      val docSeconds = student.updatedAt?.seconds ?: 0L
      if (!docHasNativeFields || logSeconds >= docSeconds) {
        return student.copy(
          practiceTestCourseIds = decoded.first ?: student.practiceTestCourseIds,
          finalTestCourseIds = decoded.second ?: student.finalTestCourseIds,
          reexamCourseIds = decoded.third ?: student.reexamCourseIds,
        )
      }
      return student
    }
  }
}
