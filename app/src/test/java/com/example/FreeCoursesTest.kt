package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.Course
import com.example.data.model.FreeCourse
import com.example.data.model.FreeCourseStatus
import com.example.data.model.FreeCourseValidator
import com.example.data.model.StudentRecord
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.AdminFreeCoursesTab
import com.example.ui.components.FreeCourseEditorDialog
import com.example.ui.components.ProvidePortalLayoutMetrics
import com.example.ui.screens.StudentCoursesTab
import com.example.ui.theme.LearningPortalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FreeCoursesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun validator_acceptsHttpsAndBlocksDangerousOrPrivateUrls() {
    assertEquals(
      "https://www.coursera.org/learn/python",
      FreeCourseValidator.normalizeAndValidateUrl("https://www.coursera.org/learn/python"),
    )
    assertEquals(
      "https://www.freecodecamp.org/learn",
      FreeCourseValidator.normalizeAndValidateUrl("www.freecodecamp.org/learn"),
    )
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("http://insecure.example.com/course"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("javascript:alert(1)"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("file:///etc/passwd"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("content://com.example/secret"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("data:text/html,<h1>x</h1>"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("intent://evil/#Intent;end"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("https://localhost/admin"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("https://127.0.0.1/internal"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("https://192.168.1.10/router"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("https://10.0.0.5/secret"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("https://user:pass@coursera.org/learn"))
    assertNull(FreeCourseValidator.normalizeAndValidateUrl("https://coursera.org/has space"))
  }

  @Test
  fun validator_infersKnownProvidersAndEvaluatesDeadlines() {
    assertEquals("Coursera", FreeCourseValidator.inferProviderFromUrl("https://www.coursera.org/learn/ai"))
    assertEquals("Google", FreeCourseValidator.inferProviderFromUrl("https://www.cloudskillsboost.google/paths/1"))
    assertEquals("NPTEL / SWAYAM", FreeCourseValidator.inferProviderFromUrl("https://onlinecourses.nptel.ac.in/noc25"))
    assertEquals("freeCodeCamp", FreeCourseValidator.inferProviderFromUrl("https://www.freecodecamp.org/learn"))

    val now = 1_750_000_000_000L
    val openCourse = FreeCourse(
      id = "fc_open",
      title = "Google Cloud Free Course",
      provider = "Google",
      registrationUrl = "https://www.cloudskillsboost.google/course_templates/60",
      deadlineMillis = now + 2L * 24L * 60L * 60L * 1000L,
      blocked = false,
    )
    val blockedCourse = openCourse.copy(id = "fc_blocked", blocked = true)
    val expiredCourse = openCourse.copy(id = "fc_expired", deadlineMillis = now - 60_000L)

    assertEquals(FreeCourseStatus.ACTIVE, openCourse.status(now))
    assertTrue(openCourse.canRegister(now))
    assertTrue(FreeCourseValidator.isDeadlineUrgent(openCourse.deadlineMillis, now))
    assertTrue(FreeCourseValidator.formatDeadlineRemaining(openCourse.deadlineMillis, now).startsWith("Ends in 2d"))

    assertEquals(FreeCourseStatus.BLOCKED, blockedCourse.status(now))
    assertFalse(blockedCourse.canRegister(now))

    assertEquals(FreeCourseStatus.EXPIRED, expiredCourse.status(now))
    assertFalse(expiredCourse.canRegister(now))
    assertEquals("Deadline ended", FreeCourseValidator.formatDeadlineRemaining(expiredCourse.deadlineMillis, now))
    assertEquals("Open • No deadline", FreeCourseValidator.formatDeadlineRemaining(0L, now))
  }

  @Test
  fun adminFreeCoursesTab_superAdminControlsAndStaffRegistrationWork() {
    val now = System.currentTimeMillis()
    val activeCourse = FreeCourse(
      id = "fc_1",
      title = "CS50 Python Free",
      provider = "Harvard CS50",
      category = "Programming",
      description = "Free introductory Python programming course.",
      registrationUrl = "https://cs50.harvard.edu/python/",
      deadlineMillis = now + 5L * 24L * 60L * 60L * 1000L,
      blocked = false,
    )
    val blockedCourse = activeCourse.copy(
      id = "fc_2",
      title = "Blocked Cloud Bootcamp",
      blocked = true,
    )

    var addedClicked = false
    var toggledTarget: Pair<String, Boolean>? = null
    var deadlineTargetId: String? = null
    var registerTargetId: String? = null

    composeRule.setContent {
      LearningPortalTheme {
        ProvidePortalLayoutMetrics {
          AdminFreeCoursesTab(
            isSuperAdmin = true,
            freeCoursesState = UiState.Success(listOf(activeCourse, blockedCourse)),
            onAddFreeCourse = { addedClicked = true },
            onRegisterInApp = { registerTargetId = it.id },
            onToggleBlocked = { c, b -> toggledTarget = c.id to b },
            onEditDeadline = { deadlineTargetId = it.id },
            onEditCourse = {},
            onDeleteCourse = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("admin_add_free_course_button").performClick()
    assertTrue(addedClicked)

    composeRule.onNodeWithTag("admin_free_courses_lazy_list")
      .performScrollToNode(hasTestTag("free_course_card_fc_1"))
    composeRule.onNodeWithTag("free_course_register_fc_1").performClick()
    assertEquals("fc_1", registerTargetId)

    composeRule.onNodeWithTag("free_course_toggle_block_fc_1").performClick()
    assertEquals("fc_1" to true, toggledTarget)

    composeRule.onNodeWithTag("free_course_deadline_btn_fc_1").performClick()
    assertEquals("fc_1", deadlineTargetId)

    // Blocked course is visible to Super Admin so it can be unblocked
    composeRule.onNodeWithTag("admin_free_courses_lazy_list")
      .performScrollToNode(hasTestTag("free_course_card_fc_2"))
    composeRule.onNodeWithTag("free_course_toggle_block_fc_2").assertIsDisplayed()
  }

  @Test
  fun staffFreeCoursesTab_hidesBlockedCoursesAndAdminButtons() {
    val now = System.currentTimeMillis()
    val activeCourse = FreeCourse(
      id = "fc_open",
      title = "Google AI Essentials",
      provider = "Google",
      category = "AI & Data",
      registrationUrl = "https://grow.google/ai-essentials/",
      deadlineMillis = now + 10L * 24L * 60L * 60L * 1000L,
      blocked = false,
    )
    val blockedCourse = activeCourse.copy(id = "fc_hidden", title = "Secret Blocked Course", blocked = true)
    var openedId: String? = null

    composeRule.setContent {
      LearningPortalTheme {
        ProvidePortalLayoutMetrics {
          AdminFreeCoursesTab(
            isSuperAdmin = false,
            freeCoursesState = UiState.Success(listOf(activeCourse, blockedCourse)),
            onAddFreeCourse = {},
            onRegisterInApp = { openedId = it.id },
            onToggleBlocked = { _, _ -> },
            onEditDeadline = {},
            onEditCourse = {},
            onDeleteCourse = {},
          )
        }
      }
    }

    assertEquals(0, composeRule.onAllNodesWithTag("admin_add_free_course_button").fetchSemanticsNodes().size)
    assertEquals(0, composeRule.onAllNodesWithTag("free_course_card_fc_hidden").fetchSemanticsNodes().size)
    composeRule.onNodeWithTag("admin_free_courses_lazy_list")
      .performScrollToNode(hasTestTag("free_course_card_fc_open"))
    composeRule.onNodeWithTag("free_course_register_fc_open").assertIsEnabled().performClick()
    assertEquals("fc_open", openedId)
  }

  @Test
  fun studentCoursesTab_displaysAdminAddedFreeCoursesAndRespectsBlockAndDeadline() {
    val now = System.currentTimeMillis()
    val openFree = FreeCourse(
      id = "fc_s1",
      title = "freeCodeCamp Web Development",
      provider = "freeCodeCamp",
      category = "Web Dev",
      description = "Full responsive web design certification.",
      registrationUrl = "https://www.freecodecamp.org/learn",
      deadlineMillis = now + 7L * 24L * 60L * 60L * 1000L,
      blocked = false,
    )
    val expiredFree = openFree.copy(
      id = "fc_s2",
      title = "Expired Scholarship Workshop",
      deadlineMillis = now - 60_000L,
    )
    val blockedFree = openFree.copy(
      id = "fc_s3",
      title = "Blocked Admin Draft",
      blocked = true,
    )

    var registeredCourse: FreeCourse? = null
    val studentProfile = UserProfile(
      uid = "stu_uid_1",
      displayName = "Alice Student",
      email = "alice@institute.edu",
      role = UserRole.STUDENT.name,
    )
    val studentRecord = StudentRecord(
      id = "stu_1",
      fullName = "Alice Student",
      email = "alice@institute.edu",
      enrollmentNumber = "CI-101",
      assignedCourseIds = listOf("course_1"),
      licenseExpiryMillis = now + 30L * 24L * 60L * 60L * 1000L,
      active = true,
      profileCompleted = true,
    )
    val assignedCourse = Course(
      id = "course_1",
      title = "Kotlin Fundamentals",
      code = "KT-101",
      category = "Mobile",
      instructor = "Prof. Rao",
    )

    composeRule.setContent {
      LearningPortalTheme {
        ProvidePortalLayoutMetrics {
          StudentCoursesTab(
            profile = studentProfile,
            studentRecordState = UiState.Success(studentRecord),
            coursesState = UiState.Success(listOf(assignedCourse)),
            onCourseClick = {},
            freeCourses = listOf(openFree, expiredFree, blockedFree),
            onRegisterFreeCourse = { registeredCourse = it },
          )
        }
      }
    }

    // Open & expired unblocked free courses appear directly in Student Courses Overview
    composeRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("free_course_card_fc_s1"))
    composeRule.onNodeWithText("freeCodeCamp Web Development").assertIsDisplayed()
    composeRule.onNodeWithTag("free_course_register_fc_s1").assertIsEnabled().performClick()
    assertNotNull(registeredCourse)
    assertEquals("fc_s1", registeredCourse?.id)

    // Expired course button is disabled
    composeRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("free_course_card_fc_s2"))
    composeRule.onNodeWithTag("free_course_register_fc_s2").assertIsNotEnabled()

    // Blocked course is completely hidden from students
    assertEquals(0, composeRule.onAllNodesWithTag("free_course_card_fc_s3").fetchSemanticsNodes().size)
  }

  @Test
  fun freeCourseEditorDialog_validatesAndPublishesHttpsCourse() {
    var savedTitle = ""
    var savedUrl = ""
    var savedProvider = ""

    composeRule.setContent {
      LearningPortalTheme {
        ProvidePortalLayoutMetrics {
          FreeCourseEditorDialog(
            existingCourse = null,
            onConfirm = { title, provider, _, _, url, _, _ ->
              savedTitle = title
              savedProvider = provider
              savedUrl = url
            },
            onDismiss = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("free_course_url_input").performTextInput("https://www.coursera.org/learn/machine-learning")
    composeRule.onNodeWithTag("free_course_title_input").performTextInput("Machine Learning Free Audit")
    composeRule.onNodeWithTag("free_course_save_button").performScrollTo().performClick()

    assertEquals("Machine Learning Free Audit", savedTitle)
    assertEquals("Coursera", savedProvider)
    assertEquals("https://www.coursera.org/learn/machine-learning", savedUrl)
  }
}
