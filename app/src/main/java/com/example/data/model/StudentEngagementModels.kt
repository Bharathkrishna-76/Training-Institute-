package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Non-PII public course catalog entry readable by signed-in students for course discovery & suggestions.
 * Does NOT include enrolledEmails or any student PII.
 */
@IgnoreExtraProperties
data class CourseCatalogEntry(
  @DocumentId val id: String = "",
  val courseId: String = "",
  val title: String = "",
  val code: String = "",
  val category: String = "",
  val instructor: String = "",
  val description: String = "",
  val materialCount: Long = 0L,
  val practiceQuestionCount: Long = 0L,
  val finalQuestionCount: Long = 0L,
  val updatedAt: Timestamp? = null,
) {
  fun effectiveCourseId(): String = courseId.ifBlank { id }
}

data class DailyActivitySlot(
  val dateKey: String,
  val dayShortLabel: String,
  val isActive: Boolean,
  val isToday: Boolean,
)

enum class BadgeIconType {
  SPARK,
  STREAK,
  TROPHY,
  TIMER,
  EXPLORER,
  CROWN,
}

data class StreakBadge(
  val id: String,
  val title: String,
  val subtitle: String,
  val iconType: BadgeIconType,
  val targetValue: Int,
  val currentValue: Int,
  val unitLabel: String,
  val unlocked: Boolean,
) {
  val progressFraction: Float
    get() = if (targetValue <= 0) 1f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)

  val progressLabel: String
    get() = if (unlocked) {
      "Unlocked"
    } else {
      "${currentValue.coerceAtMost(targetValue)}/$targetValue $unitLabel"
    }
}

enum class ImprovementActionType {
  DAILY_CHECK_IN,
  FOCUS_TIMER,
  TAKE_PRACTICE,
  EXPLORE_COURSES,
}

data class ImprovementTip(
  val id: String,
  val title: String,
  val description: String,
  val actionLabel: String,
  val actionType: ImprovementActionType,
)

data class StudentStreakSummary(
  val currentStreak: Int,
  val bestStreak: Int,
  val totalActiveDays: Int,
  val loggedInToday: Boolean,
  val streakLevelLabel: String,
  val recentWeekSlots: List<DailyActivitySlot>,
  val badges: List<StreakBadge>,
  val nextBadge: StreakBadge?,
  val improvementTips: List<ImprovementTip>,
) {
  val activeBadgesCount: Int
    get() = badges.count { it.unlocked }
}

data class CourseSuggestion(
  val courseId: String,
  val title: String,
  val code: String,
  val category: String,
  val instructor: String,
  val description: String,
  val reasonTag: String,
  val materialCount: Long,
  val questionCount: Long,
  val isCatalogCourse: Boolean,
  val alreadyRequested: Boolean = false,
  val score: Int = 0,
)

data class CourseRequestRecord(
  val id: String,
  val studentId: String,
  val studentEmail: String,
  val studentName: String,
  val courseId: String,
  val courseCode: String,
  val courseTitle: String,
  val note: String,
  val createdAtMillis: Long,
)

object StudentEngagementEngine {

  const val ACTION_LOGIN_STREAK = "LOGIN_STREAK"
  const val ACTION_COURSE_REQUEST = "COURSE_REQUEST"
  private const val STREAK_DETAILS_PREFIX = "STREAK_DAY:"
  private const val COURSE_REQ_PREFIX = "COURSE_REQ:"

  private val dateKeyRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")

  fun formatDateKey(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return formatter.format(Date(millis))
  }

  fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String = formatDateKey(nowMillis)

  fun shiftDateKey(dateKey: String, deltaDays: Int): String? {
    val parsed = parseDateKeyToCalendar(dateKey) ?: return null
    parsed.add(Calendar.DAY_OF_YEAR, deltaDays)
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return formatter.format(parsed.time)
  }

  fun dayShortLabel(dateKey: String): String {
    val cal = parseDateKeyToCalendar(dateKey) ?: return "--"
    return SimpleDateFormat("EEE", Locale.US).format(cal.time).take(3)
  }

  fun encodeStreakDetails(dateKey: String): String = "${STREAK_DETAILS_PREFIX}$dateKey"

  fun extractDateKeysFromLogs(logs: List<ActivityLog>): Set<String> {
    val out = linkedSetOf<String>()
    for (log in logs) {
      val details = log.details.trim()
      if (details.startsWith(STREAK_DETAILS_PREFIX)) {
        val candidate = details.removePrefix(STREAK_DETAILS_PREFIX).trim().take(10)
        if (dateKeyRegex.matches(candidate)) {
          out.add(candidate)
          continue
        }
      }
      if (log.action == "LOGIN" || log.action == ACTION_LOGIN_STREAK || log.action == "START_TEST") {
        val tsMillis = (log.createdAt?.seconds ?: 0L) * 1000L
        if (tsMillis > 0L) {
          out.add(formatDateKey(tsMillis))
        }
      }
    }
    return out
  }

  fun encodeCourseRequestDetails(
    courseId: String,
    courseCode: String,
    courseTitle: String,
    note: String,
  ): String {
    val cleanId = courseId.replace("|", "_").trim().take(60)
    val cleanCode = courseCode.replace("|", "_").trim().take(30)
    val cleanTitle = courseTitle.replace("|", " ").trim().take(100)
    val cleanNote = note.replace("|", " ").replace("\n", " ").trim().take(90)
    return "$COURSE_REQ_PREFIX$cleanId|$cleanCode|$cleanTitle|$cleanNote".take(300)
  }

  fun decodeCourseRequestLog(log: ActivityLog): CourseRequestRecord? {
    if (log.action != ACTION_COURSE_REQUEST) return null
    val raw = log.details.trim()
    if (!raw.startsWith(COURSE_REQ_PREFIX)) return null
    val parts = raw.removePrefix(COURSE_REQ_PREFIX).split("|")
    val courseId = parts.getOrNull(0)?.trim().orEmpty()
    val courseCode = parts.getOrNull(1)?.trim().orEmpty()
    val courseTitle = parts.getOrNull(2)?.trim().orEmpty()
    val note = parts.getOrNull(3)?.trim().orEmpty()
    if (courseId.isBlank() && courseTitle.isBlank()) return null
    return CourseRequestRecord(
      id = log.id,
      studentId = log.studentId,
      studentEmail = log.studentEmail.trim().lowercase(),
      studentName = log.actorName.ifBlank { log.studentEmail },
      courseId = courseId,
      courseCode = courseCode,
      courseTitle = courseTitle.ifBlank { courseCode.ifBlank { courseId } },
      note = note,
      createdAtMillis = (log.createdAt?.seconds ?: 0L) * 1000L,
    )
  }

  fun computeStreakSummary(
    loginDateKeys: Set<String>,
    savedBestStreak: Int,
    focusSessionsCompleted: Int,
    focusMinutesCompleted: Int,
    enrolledCoursesCount: Int,
    requestedCoursesCount: Int,
    studentRecord: StudentRecord?,
    todayKey: String = todayDateKey(),
  ): StudentStreakSummary {
    val validKeys = loginDateKeys.filter { dateKeyRegex.matches(it) && it <= todayKey }.toSet()
    val loggedInToday = todayKey in validKeys
    val yesterdayKey = shiftDateKey(todayKey, -1)

    val anchorKey = when {
      loggedInToday -> todayKey
      yesterdayKey != null && yesterdayKey in validKeys -> yesterdayKey
      else -> null
    }

    var currentStreak = 0
    var cursor = anchorKey
    while (cursor != null && cursor in validKeys) {
      currentStreak++
      cursor = shiftDateKey(cursor, -1)
    }

    val historicalLongest = computeLongestRun(validKeys)
    val bestStreak = maxOf(savedBestStreak, historicalLongest, currentStreak)

    val recentWeekSlots = (6 downTo 0).map { offset ->
      val key = shiftDateKey(todayKey, -offset) ?: todayKey
      DailyActivitySlot(
        dateKey = key,
        dayShortLabel = dayShortLabel(key),
        isActive = key in validKeys,
        isToday = key == todayKey,
      )
    }

    val streakLevelLabel = when {
      currentStreak >= 30 -> "Legendary Scholar"
      currentStreak >= 14 -> "Momentum Champion"
      currentStreak >= 7 -> "Week Warrior"
      currentStreak >= 3 -> "Rising Streak"
      currentStreak >= 1 -> "Active Starter"
      else -> "Start Today"
    }

    val courseInterestCount = enrolledCoursesCount + requestedCoursesCount
    val badges = listOf(
      StreakBadge(
        id = "first_spark",
        title = "First Spark",
        subtitle = "Start your daily portal login strike",
        iconType = BadgeIconType.SPARK,
        targetValue = 1,
        currentValue = bestStreak,
        unitLabel = "day",
        unlocked = bestStreak >= 1,
      ),
      StreakBadge(
        id = "strike_3",
        title = "3-Day Strike",
        subtitle = "Check in 3 days in a row",
        iconType = BadgeIconType.STREAK,
        targetValue = 3,
        currentValue = currentStreak.coerceAtLeast(if (bestStreak >= 3) 3 else currentStreak),
        unitLabel = "days",
        unlocked = bestStreak >= 3,
      ),
      StreakBadge(
        id = "week_warrior",
        title = "Week Warrior",
        subtitle = "Maintain a 7-day learning streak",
        iconType = BadgeIconType.TROPHY,
        targetValue = 7,
        currentValue = if (bestStreak >= 7) 7 else currentStreak,
        unitLabel = "days",
        unlocked = bestStreak >= 7,
      ),
      StreakBadge(
        id = "focus_builder",
        title = "Focus Builder",
        subtitle = "Finish 3 Focus Timer study blocks",
        iconType = BadgeIconType.TIMER,
        targetValue = 3,
        currentValue = focusSessionsCompleted,
        unitLabel = "sessions",
        unlocked = focusSessionsCompleted >= 3 || focusMinutesCompleted >= 45,
      ),
      StreakBadge(
        id = "fortnight_pro",
        title = "14-Day Champion",
        subtitle = "Sustain two weeks of daily logins",
        iconType = BadgeIconType.STREAK,
        targetValue = 14,
        currentValue = if (bestStreak >= 14) 14 else currentStreak,
        unitLabel = "days",
        unlocked = bestStreak >= 14,
      ),
      StreakBadge(
        id = "course_explorer",
        title = "Course Explorer",
        subtitle = "Enroll in or choose 2+ skill courses",
        iconType = BadgeIconType.EXPLORER,
        targetValue = 2,
        currentValue = courseInterestCount,
        unitLabel = "courses",
        unlocked = courseInterestCount >= 2,
      ),
      StreakBadge(
        id = "monthly_legend",
        title = "30-Day Legend",
        subtitle = "Reach an elite 30-day login strike",
        iconType = BadgeIconType.CROWN,
        targetValue = 30,
        currentValue = if (bestStreak >= 30) 30 else currentStreak,
        unitLabel = "days",
        unlocked = bestStreak >= 30,
      ),
    )

    val nextBadge = badges.firstOrNull { !it.unlocked }

    val tips = buildList {
      if (!loggedInToday) {
        add(
          ImprovementTip(
            id = "tip_checkin",
            title = "Lock In Today's Check-In",
            description = "Record today's study login so your streak keeps climbing.",
            actionLabel = "Check In",
            actionType = ImprovementActionType.DAILY_CHECK_IN,
          )
        )
      }
      if (currentStreak < 3) {
        val rem = (3 - currentStreak).coerceAtLeast(1)
        add(
          ImprovementTip(
            id = "tip_strike3",
            title = "Unlock 3-Day Strike Badge",
            description = "Sign in $rem more consecutive day(s) to build your core study rhythm.",
            actionLabel = "Daily Goal",
            actionType = ImprovementActionType.DAILY_CHECK_IN,
          )
        )
      } else if (currentStreak < 7) {
        val rem = 7 - currentStreak
        add(
          ImprovementTip(
            id = "tip_week",
            title = "Push for Week Warrior (7 Days)",
            description = "Only $rem day(s) left to reach a full 7-day learning streak.",
            actionLabel = "Focus Study",
            actionType = ImprovementActionType.FOCUS_TIMER,
          )
        )
      }
      if (focusSessionsCompleted < 3) {
        val remSessions = 3 - focusSessionsCompleted
        add(
          ImprovementTip(
            id = "tip_focus",
            title = "Complete Focus Timer Blocks",
            description = "Run $remSessions more Pomodoro focus session(s) to earn the Focus Builder badge.",
            actionLabel = "Start Timer",
            actionType = ImprovementActionType.FOCUS_TIMER,
          )
        )
      }
      if (studentRecord?.canTakePracticeExam() == true && studentRecord.practiceAttemptsUsed == 0) {
        add(
          ImprovementTip(
            id = "tip_practice",
            title = "Test Yourself With Practice MCQs",
            description = "Practice reveals the answer after every question to close weak concepts fast.",
            actionLabel = "Open Exams",
            actionType = ImprovementActionType.TAKE_PRACTICE,
          )
        )
      }
      if (enrolledCoursesCount <= 1 && requestedCoursesCount == 0) {
        add(
          ImprovementTip(
            id = "tip_courses",
            title = "Choose a Recommended Course",
            description = "Pick a suggested course below to request enrollment and broaden your skills.",
            actionLabel = "Browse",
            actionType = ImprovementActionType.EXPLORE_COURSES,
          )
        )
      }
    }.take(4)

    return StudentStreakSummary(
      currentStreak = currentStreak,
      bestStreak = bestStreak,
      totalActiveDays = validKeys.size,
      loggedInToday = loggedInToday,
      streakLevelLabel = streakLevelLabel,
      recentWeekSlots = recentWeekSlots,
      badges = badges,
      nextBadge = nextBadge,
      improvementTips = tips,
    )
  }

  fun buildCourseSuggestions(
    catalogEntries: List<CourseCatalogEntry>,
    enrolledCourses: List<Course>,
    requestedCourseIds: Set<String>,
    requestedCourseTitles: Set<String> = emptySet(),
  ): List<CourseSuggestion> {
    val enrolledIds = enrolledCourses.map { it.id }.toSet()
    val enrolledCodes = enrolledCourses.map { it.code.trim().lowercase() }.toSet()
    val enrolledCategories = enrolledCourses.map { it.category.trim().lowercase() }.filter { it.isNotBlank() }.toSet()

    val catalogSuggestions = catalogEntries
      .filter { entry ->
        val cid = entry.effectiveCourseId()
        cid.isNotBlank() &&
          cid !in enrolledIds &&
          entry.code.trim().lowercase() !in enrolledCodes
      }
      .map { entry ->
        val cid = entry.effectiveCourseId()
        val catLower = entry.category.trim().lowercase()
        val matchesCategory = catLower.isNotBlank() && catLower in enrolledCategories
        val totalQuestions = entry.practiceQuestionCount + entry.finalQuestionCount
        val reasonTag = when {
          matchesCategory -> "Matches Your Track"
          totalQuestions > 0L && entry.materialCount > 0L -> "Notes + Practice Ready"
          totalQuestions > 0L -> "Practice MCQs Ready"
          entry.materialCount > 0L -> "Study PDFs Ready"
          else -> "Institute Course"
        }
        val score = (if (matchesCategory) 30 else 10) +
          (entry.materialCount.coerceAtMost(10L).toInt() * 2) +
          (totalQuestions.coerceAtMost(20L).toInt())

        CourseSuggestion(
          courseId = cid,
          title = entry.title,
          code = entry.code,
          category = entry.category.ifBlank { "General" },
          instructor = entry.instructor.ifBlank { "Institute Faculty" },
          description = entry.description.ifBlank {
            "Explore ${entry.title} notes, curated resources, and assessments."
          },
          reasonTag = reasonTag,
          materialCount = entry.materialCount,
          questionCount = totalQuestions,
          isCatalogCourse = true,
          alreadyRequested = cid in requestedCourseIds ||
            entry.title.trim().lowercase() in requestedCourseTitles,
          score = score,
        )
      }
      .sortedByDescending { it.score }

    if (catalogSuggestions.size >= 3) {
      return catalogSuggestions.take(8)
    }

    val enrolledTitlesLower = enrolledCourses.map { it.title.trim().lowercase() }.toSet()
    val catalogTitlesLower = catalogSuggestions.map { it.title.trim().lowercase() }.toSet()
    val curatedTracks = curatedRecommendedTracks().filter { track ->
      val tLower = track.title.trim().lowercase()
      track.courseId !in enrolledIds &&
        tLower !in enrolledTitlesLower &&
        tLower !in catalogTitlesLower
    }.map { track ->
      track.copy(
        alreadyRequested = track.courseId in requestedCourseIds ||
          track.title.trim().lowercase() in requestedCourseTitles
      )
    }

    return (catalogSuggestions + curatedTracks).take(6)
  }

  private fun curatedRecommendedTracks(): List<CourseSuggestion> = listOf(
    CourseSuggestion(
      courseId = "track_kotlin_compose",
      title = "Android & Jetpack Compose Mastery",
      code = "MOB-201",
      category = "Mobile Development",
      instructor = "Portal Curriculum",
      description = "Build modern responsive Material 3 Android apps with state management and Coroutines.",
      reasonTag = "High Demand Skill",
      materialCount = 0L,
      questionCount = 0L,
      isCatalogCourse = false,
      score = 20,
    ),
    CourseSuggestion(
      courseId = "track_cloud_firebase",
      title = "Cloud Architecture & Firebase",
      code = "CLD-204",
      category = "Cloud & Backend",
      instructor = "Portal Curriculum",
      description = "Master zero-trust security rules, real-time Firestore modeling, and cloud deployment.",
      reasonTag = "Career Booster",
      materialCount = 0L,
      questionCount = 0L,
      isCatalogCourse = false,
      score = 18,
    ),
    CourseSuggestion(
      courseId = "track_dsa_interview",
      title = "Data Structures & Problem Solving",
      code = "DSA-301",
      category = "Computer Science",
      instructor = "Portal Curriculum",
      description = "Sharpen algorithmic thinking with trees, graphs, dynamic programming, and MCQ drills.",
      reasonTag = "Exam Essential",
      materialCount = 0L,
      questionCount = 0L,
      isCatalogCourse = false,
      score = 16,
    ),
    CourseSuggestion(
      courseId = "track_sql_analytics",
      title = "SQL & Data Analytics Foundations",
      code = "DAT-105",
      category = "Data & Analytics",
      instructor = "Portal Curriculum",
      description = "Write fast relational queries, design schemas, and interpret practical business metrics.",
      reasonTag = "Popular Elective",
      materialCount = 0L,
      questionCount = 0L,
      isCatalogCourse = false,
      score = 14,
    ),
  )

  private fun computeLongestRun(keys: Set<String>): Int {
    if (keys.isEmpty()) return 0
    val sorted = keys.sorted()
    var best = 1
    var run = 1
    for (i in 1 until sorted.size) {
      val expectedNext = shiftDateKey(sorted[i - 1], 1)
      if (sorted[i] == expectedNext) {
        run++
        if (run > best) best = run
      } else {
        run = 1
      }
    }
    return best
  }

  private fun parseDateKeyToCalendar(dateKey: String): Calendar? {
    if (!dateKeyRegex.matches(dateKey)) return null
    val parts = dateKey.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return null
    val day = parts.getOrNull(2)?.toIntOrNull() ?: return null
    return Calendar.getInstance().apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
    }
  }
}
