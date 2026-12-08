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
  val practiceTestCourseIds: List<String>? = null,
  val finalTestCourseIds: List<String>? = null,
  val reexamCourseIds: List<String>? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  /**
   * Returns the course IDs explicitly allowed for [mode].
   * For legacy records where the per-mode course list is null, defaults to [assignedCourseIds].
   */
  fun allowedCourseIdsFor(mode: TestMode): List<String> {
    if (!active) return emptyList()
    val assignedSet = assignedCourseIds.toSet()
    return when (mode) {
      TestMode.PRACTICE -> {
        if (!practiceTestEnabled) emptyList()
        else (practiceTestCourseIds ?: assignedCourseIds).filter { it in assignedSet }.distinct()
      }
      TestMode.FINAL -> {
        if (!finalTestEnabled) emptyList()
        else (finalTestCourseIds ?: assignedCourseIds).filter { it in assignedSet }.distinct()
      }
      TestMode.REEXAM -> {
        if (!reexamEnabled) emptyList()
        else (reexamCourseIds ?: assignedCourseIds).filter { it in assignedSet }.distinct()
      }
    }
  }

  fun isCourseAllowedForTest(courseId: String, mode: TestMode): Boolean =
    courseId in allowedCourseIdsFor(mode)

  fun hasAnyTestPermission(): Boolean {
    if (!active) return false
    val hasCourses = assignedCourseIds.isNotEmpty()
    val practiceOk = practiceTestEnabled && (!hasCourses || allowedCourseIdsFor(TestMode.PRACTICE).isNotEmpty())
    val finalOk = finalTestEnabled && (!hasCourses || allowedCourseIdsFor(TestMode.FINAL).isNotEmpty())
    val reexamOk = reexamEnabled && (!hasCourses || allowedCourseIdsFor(TestMode.REEXAM).isNotEmpty())
    return practiceOk || finalOk || reexamOk
  }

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

  companion object {
    const val COURSE_SCOPE_LOG_ACTION = "SET_TEST_COURSE_SCOPE"

    fun encodeCourseScopeLog(
      practiceIds: List<String>?,
      finalIds: List<String>?,
      reexamIds: List<String>?,
    ): String {
      fun enc(list: List<String>?): String =
        if (list == null) "*" else list.map { it.trim().replace("|", "").replace(",", "") }
          .filter { it.isNotBlank() }
          .distinct()
          .joinToString(",")
      val raw = "P:${enc(practiceIds)}|F:${enc(finalIds)}|R:${enc(reexamIds)}"
      return raw.take(295)
    }

    fun decodeCourseScopeLog(details: String): Triple<List<String>?, List<String>?, List<String>?>? {
      if (!details.startsWith("P:")) return null
      val parts = details.split("|")
      var p: List<String>? = null
      var f: List<String>? = null
      var r: List<String>? = null
      var matched = false
      for (part in parts) {
        when {
          part.startsWith("P:") -> {
            matched = true
            val body = part.removePrefix("P:")
            p = if (body == "*") null else body.split(",").filter { it.isNotBlank() }
          }
          part.startsWith("F:") -> {
            matched = true
            val body = part.removePrefix("F:")
            f = if (body == "*") null else body.split(",").filter { it.isNotBlank() }
          }
          part.startsWith("R:") -> {
            matched = true
            val body = part.removePrefix("R:")
            r = if (body == "*") null else body.split(",").filter { it.isNotBlank() }
          }
        }
      }
      return if (matched) Triple(p, f, r) else null
    }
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

  fun isAdminPreRelease(): Boolean =
    id == ADMIN_PRERELEASE_DOC_ID || id.startsWith(GITHUB_PRERELEASE_ID_PREFIX)

  companion object {
    const val LATEST_DOC_ID = "latest"
    const val ADMIN_PRERELEASE_DOC_ID = "admin_prerelease"
    const val GITHUB_PRERELEASE_ID_PREFIX = "github_prerelease_"
  }
}

@Keep
@IgnoreExtraProperties
data class FreeCourse(
  @DocumentId val id: String = "",
  val title: String = "",
  val provider: String = "",
  val category: String = "",
  val description: String = "",
  val registrationUrl: String = "",
  val deadlineMillis: Long = 0L,
  val blocked: Boolean = false,
  val createdByUid: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun isDeadlineSet(): Boolean = deadlineMillis > 0L

  fun isDeadlineExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
    FreeCourseValidator.isDeadlineExpired(deadlineMillis, nowMillis)

  fun status(nowMillis: Long = System.currentTimeMillis()): FreeCourseStatus = when {
    blocked -> FreeCourseStatus.BLOCKED
    isDeadlineExpired(nowMillis) -> FreeCourseStatus.EXPIRED
    else -> FreeCourseStatus.ACTIVE
  }

  fun canRegister(nowMillis: Long = System.currentTimeMillis()): Boolean =
    FreeCourseValidator.canRegister(this, nowMillis)

  fun displayHost(): String = FreeCourseValidator.extractDisplayHost(registrationUrl)
}

enum class FreeCourseStatus(val label: String) {
  ACTIVE("Open"),
  BLOCKED("Blocked"),
  EXPIRED("Deadline Ended"),
}

object FreeCourseValidator {
  private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://")
  private val PRIVATE_IPV4_REGEX = Regex(
    "^(127\\.|10\\.|192\\.168\\.|169\\.254\\.|0\\.|172\\.(1[6-9]|2[0-9]|3[0-1])\\.)"
  )

  /**
   * Normalizes and strictly validates a Free Course registration URL.
   * Accepts `https://...` (or bare `www.domain.tld/...` normalized to `https://`),
   * and rejects insecure `http://`, `javascript:`, `file:`, `content:`, `data:`, `intent:`,
   * whitespace, credentials-in-URL, or private/loopback hosts.
   */
  fun normalizeAndValidateUrl(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank() || trimmed.length > 2000) return null
    if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null

    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") ||
      lower.startsWith("file:") ||
      lower.startsWith("content:") ||
      lower.startsWith("data:") ||
      lower.startsWith("intent:") ||
      lower.startsWith("blob:") ||
      lower.startsWith("http://")
    ) {
      return null
    }

    val normalized = when {
      lower.startsWith("https://") -> "https://" + trimmed.substring(8)
      !SCHEME_REGEX.containsMatchIn(trimmed) &&
        !trimmed.contains(":") &&
        trimmed.contains(".") &&
        !trimmed.startsWith(".") -> "https://$trimmed"
      else -> return null
    }

    if (normalized.length !in 10..2000) return null
    val uri = try {
      java.net.URI(normalized)
    } catch (_: Exception) {
      return null
    }
    if (!"https".equals(uri.scheme, ignoreCase = true)) return null
    if (!uri.userInfo.isNullOrBlank()) return null

    val host = uri.host?.trim()?.lowercase()?.trimEnd('.') ?: return null
    if (host.isBlank() || !host.contains(".") || host.startsWith(".")) return null
    if (isForbiddenHost(host)) return null

    return normalized
  }

  fun isSafeInAppWebUrl(rawUrl: String?): Boolean {
    if (rawUrl.isNullOrBlank()) return false
    return normalizeAndValidateUrl(rawUrl) != null
  }

  private fun isForbiddenHost(host: String): Boolean {
    if (host == "localhost" ||
      host.endsWith(".localhost") ||
      host.endsWith(".local") ||
      host.endsWith(".internal") ||
      host == "::1" ||
      host == "[::1]" ||
      host.startsWith("fc") ||
      host.startsWith("fd") ||
      host.startsWith("fe80:")
    ) {
      return true
    }
    return PRIVATE_IPV4_REGEX.containsMatchIn(host)
  }

  fun extractDisplayHost(url: String): String {
    val normalized = normalizeAndValidateUrl(url) ?: return ""
    val host = try {
      java.net.URI(normalized).host.orEmpty()
    } catch (_: Exception) {
      ""
    }
    return host.removePrefix("www.")
  }

  fun inferProviderFromUrl(url: String): String {
    val host = extractDisplayHost(url).lowercase()
    if (host.isBlank()) return ""
    return when {
      "coursera" in host -> "Coursera"
      "udemy" in host -> "Udemy"
      "edx.org" in host -> "edX"
      "nptel" in host || "swayam" in host -> "NPTEL / SWAYAM"
      "freecodecamp" in host -> "freeCodeCamp"
      "khanacademy" in host -> "Khan Academy"
      "skillshop" in host || "cloudskillsboost" in host || "grow.google" in host || "developers.google" in host -> "Google"
      "learn.microsoft" in host -> "Microsoft Learn"
      "aws.training" in host || "skillbuilder.aws" in host -> "AWS Skill Builder"
      "ibm.com" in host || "skillsbuild.org" in host -> "IBM SkillsBuild"
      "cisco" in host || "skillsforall" in host || "netacad" in host -> "Cisco Networking Academy"
      "kaggle.com" in host -> "Kaggle"
      "greatlearning" in host -> "Great Learning"
      "simplilearn" in host -> "Simplilearn"
      "linkedin.com" in host -> "LinkedIn Learning"
      "youtube.com" in host || "youtu.be" in host -> "YouTube"
      "harvard" in host || "cs50" in host -> "Harvard CS50"
      "mit.edu" in host -> "MIT OpenCourseWare"
      "stanford" in host -> "Stanford Online"
      "github.com" in host -> "GitHub"
      "infosys" in host -> "Infosys Springboard"
      else -> {
        val core = host.substringBefore(".")
        core.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
          .take(40)
      }
    }
  }

  fun isDeadlineExpired(deadlineMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean =
    deadlineMillis > 0L && nowMillis > deadlineMillis

  fun isDeadlineUrgent(deadlineMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (deadlineMillis <= 0L) return false
    val diff = deadlineMillis - nowMillis
    return diff in 1L..(3L * 24L * 60L * 60L * 1000L)
  }

  fun formatDeadlineRemaining(deadlineMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (deadlineMillis <= 0L) return "Open • No deadline"
    val diff = deadlineMillis - nowMillis
    if (diff <= 0L) return "Deadline ended"
    val totalMinutes = (diff / 60_000L).coerceAtLeast(1L)
    val totalHours = diff / (60L * 60_000L)
    val days = totalHours / 24L
    val remHours = totalHours % 24L
    return when {
      days >= 2L -> "Ends in ${days}d ${remHours}h"
      days == 1L -> "Ends in 1d ${remHours}h"
      totalHours >= 1L -> "Ends in ${totalHours}h"
      else -> "Ends in ${totalMinutes}m"
    }
  }

  fun canRegister(course: FreeCourse, nowMillis: Long = System.currentTimeMillis()): Boolean =
    !course.blocked &&
      !isDeadlineExpired(course.deadlineMillis, nowMillis) &&
      normalizeAndValidateUrl(course.registrationUrl) != null
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
