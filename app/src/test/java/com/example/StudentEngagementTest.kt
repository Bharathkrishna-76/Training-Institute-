package com.example

import com.example.data.model.ActivityLog
import com.example.data.model.Course
import com.example.data.model.CourseCatalogEntry
import com.example.data.model.CourseSuggestion
import com.example.data.model.ImprovementActionType
import com.example.data.model.StudentEngagementEngine
import com.example.data.model.StudentRecord
import com.example.ui.components.PortalExportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentEngagementTest {

  @Test
  fun `computeStreakSummary counts consecutive login days anchored today and unlocks 3-day badge`() {
    val summary = StudentEngagementEngine.computeStreakSummary(
      loginDateKeys = setOf("2026-12-01", "2026-11-30", "2026-11-29", "2026-11-25"),
      savedBestStreak = 2,
      focusSessionsCompleted = 3,
      focusMinutesCompleted = 60,
      enrolledCoursesCount = 2,
      requestedCoursesCount = 0,
      studentRecord = StudentRecord(id = "s1", practiceTestEnabled = true, practiceAttemptsUsed = 0),
      todayKey = "2026-12-01",
    )

    assertEquals(3, summary.currentStreak)
    assertEquals(3, summary.bestStreak)
    assertEquals(4, summary.totalActiveDays)
    assertTrue(summary.loggedInToday)
    assertEquals("Rising Streak", summary.streakLevelLabel)
    assertEquals(7, summary.recentWeekSlots.size)
    assertTrue(summary.recentWeekSlots.last().isToday)
    assertTrue(summary.recentWeekSlots.last().isActive)

    val badgeMap = summary.badges.associateBy { it.id }
    assertTrue(badgeMap["first_spark"]!!.unlocked)
    assertTrue(badgeMap["strike_3"]!!.unlocked)
    assertTrue(badgeMap["focus_builder"]!!.unlocked)
    assertTrue(badgeMap["course_explorer"]!!.unlocked)
    assertFalse(badgeMap["week_warrior"]!!.unlocked)
    assertEquals("week_warrior", summary.nextBadge?.id)
  }

  @Test
  fun `computeStreakSummary keeps yesterday streak alive and suggests daily check-in`() {
    val summary = StudentEngagementEngine.computeStreakSummary(
      loginDateKeys = setOf("2026-11-30", "2026-11-29"),
      savedBestStreak = 4,
      focusSessionsCompleted = 1,
      focusMinutesCompleted = 20,
      enrolledCoursesCount = 1,
      requestedCoursesCount = 0,
      studentRecord = null,
      todayKey = "2026-12-01",
    )

    assertEquals(2, summary.currentStreak)
    assertEquals(4, summary.bestStreak)
    assertFalse(summary.loggedInToday)
    assertTrue(summary.improvementTips.any { it.actionType == ImprovementActionType.DAILY_CHECK_IN })
    assertTrue(summary.improvementTips.any { it.actionType == ImprovementActionType.FOCUS_TIMER })
    assertTrue(summary.improvementTips.any { it.actionType == ImprovementActionType.EXPLORE_COURSES })
  }

  @Test
  fun `computeStreakSummary resets current streak to zero when broken more than a day`() {
    val summary = StudentEngagementEngine.computeStreakSummary(
      loginDateKeys = setOf("2026-11-27", "2026-11-28"),
      savedBestStreak = 2,
      focusSessionsCompleted = 0,
      focusMinutesCompleted = 0,
      enrolledCoursesCount = 0,
      requestedCoursesCount = 0,
      studentRecord = null,
      todayKey = "2026-12-01",
    )

    assertEquals(0, summary.currentStreak)
    assertEquals(2, summary.bestStreak)
    assertEquals("Start Today", summary.streakLevelLabel)
  }

  @Test
  fun `buildCourseSuggestions prioritizes matching category excludes enrolled and marks requested`() {
    val enrolled = listOf(
      Course(id = "c1", code = "MOB-101", title = "Kotlin Basics", category = "Mobile"),
    )
    val catalog = listOf(
      CourseCatalogEntry(
        id = "c1",
        courseId = "c1",
        title = "Kotlin Basics",
        code = "MOB-101",
        category = "Mobile",
        materialCount = 10,
      ),
      CourseCatalogEntry(
        id = "c2",
        courseId = "c2",
        title = "Compose Architecture",
        code = "MOB-202",
        category = "Mobile",
        materialCount = 4,
        practiceQuestionCount = 15,
      ),
      CourseCatalogEntry(
        id = "c3",
        courseId = "c3",
        title = "Cloud DevOps",
        code = "CLD-101",
        category = "Cloud",
        materialCount = 2,
        practiceQuestionCount = 5,
      ),
      CourseCatalogEntry(
        id = "c4",
        courseId = "c4",
        title = "SQL Bootcamp",
        code = "DB-101",
        category = "Database",
        materialCount = 1,
      ),
    )

    val suggestions = StudentEngagementEngine.buildCourseSuggestions(
      catalogEntries = catalog,
      enrolledCourses = enrolled,
      requestedCourseIds = setOf("c3"),
    )

    assertFalse(suggestions.any { it.courseId == "c1" })
    assertEquals("c2", suggestions.first().courseId)
    assertEquals("Matches Your Track", suggestions.first().reasonTag)
    assertFalse(suggestions.first().alreadyRequested)
    assertTrue(suggestions.first { it.courseId == "c3" }.alreadyRequested)
  }

  @Test
  fun `buildCourseSuggestions shows only existing admin catalog courses without fake tracks`() {
    val emptySuggestions = StudentEngagementEngine.buildCourseSuggestions(
      catalogEntries = emptyList(),
      enrolledCourses = emptyList(),
      requestedCourseIds = emptySet(),
    )
    assertTrue(emptySuggestions.isEmpty())

    val singleCatalog = listOf(
      CourseCatalogEntry(
        id = "c_real_1",
        courseId = "c_real_1",
        title = "Admin Added Python",
        code = "PY-101",
        category = "Programming",
      ),
    )
    val onlyReal = StudentEngagementEngine.buildCourseSuggestions(
      catalogEntries = singleCatalog,
      enrolledCourses = emptyList(),
      requestedCourseIds = setOf("c_real_1"),
    )
    assertEquals(1, onlyReal.size)
    assertEquals("c_real_1", onlyReal.first().courseId)
    assertTrue(onlyReal.all { it.isCatalogCourse })
    assertTrue(onlyReal.first().alreadyRequested)

    val allEnrolled = StudentEngagementEngine.buildCourseSuggestions(
      catalogEntries = singleCatalog,
      enrolledCourses = listOf(Course(id = "c_real_1", code = "PY-101", title = "Admin Added Python")),
      requestedCourseIds = emptySet(),
    )
    assertTrue(allEnrolled.isEmpty())
  }

  @Test
  fun `course request encode and decode round trip preserves fields`() {
    val encoded = StudentEngagementEngine.encodeCourseRequestDetails(
      courseId = "course_42",
      courseCode = "AND-402",
      courseTitle = "Jetpack Compose Pro",
      note = "Weekend batch preferred",
    )
    val log = ActivityLog(
      id = "log_1",
      actorName = "Aarav Verma",
      studentId = "stu_9",
      studentEmail = "Aarav@Gmail.com",
      action = StudentEngagementEngine.ACTION_COURSE_REQUEST,
      details = encoded,
    )

    val decoded = StudentEngagementEngine.decodeCourseRequestLog(log)
    assertNotNull(decoded)
    assertEquals("course_42", decoded?.courseId)
    assertEquals("AND-402", decoded?.courseCode)
    assertEquals("Jetpack Compose Pro", decoded?.courseTitle)
    assertEquals("Weekend batch preferred", decoded?.note)
    assertEquals("aarav@gmail.com", decoded?.studentEmail)
  }

  @Test
  fun `buildAppInviteMessage includes version and direct download url`() {
    val message = PortalExportHelper.buildAppInviteMessage(
      appName = "Institute Learning Portal",
      versionName = "6.3",
      downloadUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/latest/download/app.apk",
    )

    assertTrue(message.contains("v6.3"))
    assertTrue(message.contains("https://github.com/Bharathkrishna-76/Training-Institute-/releases/latest/download/app.apk"))
    assertTrue(message.contains("Direct APK Download Link:"))
  }
}
