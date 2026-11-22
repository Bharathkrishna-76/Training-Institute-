package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
  SUPER_ADMIN,
  STAFF,
  STUDENT;

  val displayLabel: String
    get() = when (this) {
      SUPER_ADMIN -> "Super Admin"
      STAFF -> "Staff"
      STUDENT -> "Student"
    }

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT
  }
}

enum class MaterialFileType(val extension: String, val defaultMimeType: String) {
  PDF("pdf", "application/pdf"),
  PPT(
    "pptx",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
  ),
  DOCX(
    "docx",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  );

  companion object {
    fun fromRaw(raw: String?): MaterialFileType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PDF

    fun fromMimeOrName(mimeType: String?, fileName: String): MaterialFileType {
      val lowerName = fileName.lowercase()
      val lowerMime = mimeType?.lowercase().orEmpty()
      return when {
        lowerName.endsWith(".ppt") || lowerName.endsWith(".pptx") ||
          lowerMime.contains("powerpoint") || lowerMime.contains("presentation") -> PPT
        lowerName.endsWith(".doc") || lowerName.endsWith(".docx") ||
          lowerMime.contains("word") || lowerMime.contains("msword") -> DOCX
        else -> PDF
      }
    }
  }
}

enum class ThemePreference(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark");

  companion object {
    fun fromRaw(raw: String?): ThemePreference =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
  }
}

enum class TestMode(val label: String) {
  PRACTICE("Practice Test"),
  FINAL("Final Completion Exam"),
  REEXAM("Reexamination");

  companion object {
    fun fromRaw(raw: String?): TestMode =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PRACTICE
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val displayName: String = "",
  val email: String = "",
  val role: String = UserRole.STUDENT.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedRole: UserRole
    get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
  @DocumentId val id: String = "",
  val fullName: String = "",
  val email: String = "",
  val department: String = "",
  val designation: String = "",
  val active: Boolean = true,
  val createdBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentRecord(
  @DocumentId val id: String = "",
  val fullName: String = "",
  val email: String = "",
  val phone: String = "",
  val batchName: String = "",
  val enrollmentNumber: String = "",
  val assignedCourseIds: List<String> = emptyList(),
  val licenseExpiryMillis: Long = 0L,
  val active: Boolean = true,
  val profileCompleted: Boolean = false,
  val practiceTestEnabled: Boolean = false,
  val finalTestEnabled: Boolean = false,
  val practiceQuestionLimit: Int = 0,
  val practiceTimeLimitMinutes: Int = 0,
  val finalQuestionLimit: Int = 0,
  val finalTimeLimitMinutes: Int = 0,
  val passingScorePercent: Int = 60,
  val practiceAllowMultiple: Boolean = false,
  val practiceAttemptsUsed: Int = 0,
  val finalAttemptsUsed: Int = 0,
  val reexamEnabled: Boolean = false,
  val reexamAttemptsUsed: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun hasAnyTestPermission(): Boolean = active && (practiceTestEnabled || finalTestEnabled || reexamEnabled)

  fun canTakePracticeExam(): Boolean =
    active && practiceTestEnabled && (practiceAllowMultiple || practiceAttemptsUsed < 1)

  fun canTakeFinalExam(): Boolean =
    active && finalTestEnabled && finalAttemptsUsed < 1

  fun canTakeReexam(): Boolean =
    active && reexamEnabled

  fun questionLimitFor(mode: TestMode): Int =
    if (mode == TestMode.PRACTICE) practiceQuestionLimit else finalQuestionLimit

  fun effectiveQuestionCount(availableBankCount: Long, mode: TestMode): Long {
    val limit = questionLimitFor(mode)
    return if (limit > 0) minOf(availableBankCount, limit.toLong()) else availableBankCount
  }

  fun timeLimitMinutesFor(mode: TestMode): Int =
    if (mode == TestMode.PRACTICE) practiceTimeLimitMinutes else finalTimeLimitMinutes

  fun isLicenseExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
    !active || licenseExpiryMillis < nowMillis

  fun daysRemaining(nowMillis: Long = System.currentTimeMillis()): Long {
    val diff = licenseExpiryMillis - nowMillis
    return if (diff <= 0L) 0L else (diff / 86_400_000L) + 1L
  }
}

@Keep
@IgnoreExtraProperties
data class Course(
  @DocumentId val id: String = "",
  val title: String = "",
  val code: String = "",
  val category: String = "",
  val instructor: String = "",
  val description: String = "",
  val enrolledEmails: List<String> = emptyList(),
  val materialCount: Long = 0L,
  val practiceQuestionCount: Long = 0L,
  val finalQuestionCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CourseMaterial(
  @DocumentId val id: String = "",
  val courseId: String = "",
  val title: String = "",
  val fileName: String = "",
  val fileType: String = MaterialFileType.PDF.name,
  val mimeType: String = MaterialFileType.PDF.defaultMimeType,
  val fileSizeBytes: Long = 0L,
  val driveFileId: String = "",
  val downloadUrl: String = "",
  val mainFolderName: String = "",
  val subFolderName: String = "",
  val enrolledEmails: List<String> = emptyList(),
  val uploadedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: MaterialFileType
    get() = MaterialFileType.fromRaw(fileType)

  fun folderPathLabel(): String {
    val main = mainFolderName.trim()
    val sub = subFolderName.trim()
    return when {
      main.isNotBlank() && sub.isNotBlank() -> "$main / $sub"
      main.isNotBlank() -> main
      sub.isNotBlank() -> sub
      else -> "General Notes"
    }
  }
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
  @DocumentId val id: String = "",
  val actorUid: String = "",
  val actorEmail: String = "",
  val actorName: String = "",
  val actorRole: String = UserRole.STUDENT.name,
  val studentId: String = "",
  val studentEmail: String = "",
  val action: String = "",
  val details: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TestQuestion(
  @DocumentId val id: String = "",
  val courseId: String = "",
  val courseCode: String = "",
  val testMode: String = TestMode.PRACTICE.name,
  val includeInPractice: Boolean? = null,
  val includeInFinal: Boolean? = null,
  val questionText: String = "",
  val options: List<String> = emptyList(),
  val correctOptionIndex: Int = 0,
  val enrolledEmails: List<String> = emptyList(),
  val createdByUid: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedMode: TestMode
    get() = TestMode.fromRaw(testMode)

  fun isIncludedInPractice(): Boolean =
    includeInPractice ?: (parsedMode == TestMode.PRACTICE)

  fun isIncludedInFinal(): Boolean =
    includeInFinal ?: (parsedMode == TestMode.FINAL || parsedMode == TestMode.REEXAM)

  fun isSharedExamQuestion(): Boolean =
    isIncludedInPractice() && isIncludedInFinal()

  fun appliesTo(mode: TestMode): Boolean = when (mode) {
    TestMode.PRACTICE -> isIncludedInPractice()
    TestMode.FINAL -> isIncludedInFinal()
    TestMode.REEXAM -> isIncludedInFinal() || parsedMode == TestMode.REEXAM
  }
}

@Keep
@IgnoreExtraProperties
data class TestResult(
  @DocumentId val id: String = "",
  val studentId: String = "",
  val studentUid: String = "",
  val studentName: String = "",
  val studentEmail: String = "",
  val enrollmentNumber: String = "",
  val courseId: String = "",
  val courseCode: String = "",
  val courseTitle: String = "",
  val testMode: String = TestMode.PRACTICE.name,
  val totalQuestions: Int = 0,
  val correctAnswers: Int = 0,
  val wrongAnswers: Int = 0,
  val unansweredCount: Int = 0,
  val scorePercent: Int = 0,
  val passingScorePercent: Int = 60,
  val passed: Boolean = false,
  val timedOut: Boolean = false,
  val autoValidated: Boolean = true,
  val questionReviews: List<String> = emptyList(),
  val durationSeconds: Long = 0L,
  val submittedAtMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  val parsedMode: TestMode
    get() = TestMode.fromRaw(testMode)

  fun parsedReviews(): List<ParsedQuestionReview> =
    questionReviews.mapNotNull { line ->
      val parts = line.split("|")
      if (parts.size >= 4) {
        ParsedQuestionReview(
          status = parts[0],
          questionText = parts[1],
          selectedAnswer = parts[2],
          correctAnswer = parts[3],
        )
      } else {
        null
      }
    }
}

data class ParsedQuestionReview(
  val status: String,
  val questionText: String,
  val selectedAnswer: String,
  val correctAnswer: String,
)

@Keep
@IgnoreExtraProperties
data class AppUpdateRelease(
  @DocumentId val id: String = "latest",
  val versionCode: Int = 1,
  val versionName: String = "1.0",
  val releaseTitle: String = "",
  val releaseNotes: String = "",
  val downloadUrl: String = "",
  val mandatory: Boolean = false,
  val active: Boolean = true,
  val publishedByUid: String = "",
  val publishedByName: String = "",
  val publishedAtMillis: Long = 0L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun isUpdateAvailable(currentVersionCode: Int): Boolean =
    active && versionCode > currentVersionCode && downloadUrl.trim().startsWith("https://", ignoreCase = true)
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
