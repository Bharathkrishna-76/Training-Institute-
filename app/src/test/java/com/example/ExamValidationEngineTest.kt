package com.example

import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamValidationEngine
import com.example.data.model.RandomizedMcqQuestion
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.ThemePreference
import com.example.data.repository.GoogleDriveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamValidationEngineTest {

  @Test
  fun validateNewQuestion_rejectsDuplicateOptionsAndAcceptsValidMcq() {
    val dupError = ExamValidationEngine.validateNewQuestion(
      questionText = "What is the time complexity of binary search?",
      options = listOf("O(log n)", "o(log n)", "O(n)", "O(1)"),
      correctOptionIndex = 0,
    )
    assertNotNull(dupError)
    assertTrue(dupError!!.contains("unique", ignoreCase = true))

    val blankError = ExamValidationEngine.validateNewQuestion(
      questionText = "Valid question?",
      options = listOf("A", "", "C", "D"),
      correctOptionIndex = 0,
    )
    assertNotNull(blankError)

    val invalidIndexError = ExamValidationEngine.validateNewQuestion(
      questionText = "Valid question?",
      options = listOf("A", "B", "C", "D"),
      correctOptionIndex = 5,
    )
    assertNotNull(invalidIndexError)

    val valid = ExamValidationEngine.validateNewQuestion(
      questionText = "What is the time complexity of binary search?",
      options = listOf("O(n)", "O(log n)", "O(n^2)", "O(1)"),
      correctOptionIndex = 1,
    )
    assertNull(valid)
  }

  @Test
  fun validateTestAssignment_enforcesBankSizeQtyTimeAndPassThreshold() {
    // Practice enabled with 0 questions in bank -> error
    assertNotNull(
      ExamValidationEngine.validateTestAssignment(
        practiceEnabled = true,
        finalEnabled = false,
        practiceQty = 5,
        practiceTimeMin = 15,
        finalQty = 0,
        finalTimeMin = 0,
        passingScorePercent = 60,
        maxPracticeBank = 0,
        maxFinalBank = 10,
      )
    )

    // Practice maxQty exceeds bank -> error
    assertNotNull(
      ExamValidationEngine.validateTestAssignment(
        practiceEnabled = true,
        finalEnabled = false,
        practiceQty = 12,
        practiceTimeMin = 15,
        finalQty = 0,
        finalTimeMin = 0,
        passingScorePercent = 60,
        maxPracticeBank = 10,
        maxFinalBank = 10,
      )
    )

    // Invalid passing percentage -> error
    assertNotNull(
      ExamValidationEngine.validateTestAssignment(
        practiceEnabled = true,
        finalEnabled = true,
        practiceQty = 5,
        practiceTimeMin = 15,
        finalQty = 10,
        finalTimeMin = 30,
        passingScorePercent = 5,
        maxPracticeBank = 10,
        maxFinalBank = 20,
      )
    )

    // Valid assignment -> null
    assertNull(
      ExamValidationEngine.validateTestAssignment(
        practiceEnabled = true,
        finalEnabled = true,
        practiceQty = 5,
        practiceTimeMin = 15,
        finalQty = 10,
        finalTimeMin = 30,
        passingScorePercent = 75,
        maxPracticeBank = 10,
        maxFinalBank = 20,
      )
    )
  }

  @Test
  fun validateExamStart_checksActiveLicenseCourseAndPermission() {
    val future = System.currentTimeMillis() + 86_400_000L
    val course = Course(id = "c1", code = "CS-101", title = "Algorithms")
    val validStudent = StudentRecord(
      id = "s1",
      active = true,
      licenseExpiryMillis = future,
      assignedCourseIds = listOf("c1"),
      practiceTestEnabled = true,
      finalTestEnabled = false,
    )

    assertNull(ExamValidationEngine.validateExamStart(validStudent, course, TestMode.PRACTICE))
    assertNotNull(ExamValidationEngine.validateExamStart(validStudent, course, TestMode.FINAL))
    assertNotNull(
      ExamValidationEngine.validateExamStart(
        validStudent.copy(active = false),
        course,
        TestMode.PRACTICE,
      )
    )
    assertNotNull(
      ExamValidationEngine.validateExamStart(
        validStudent.copy(licenseExpiryMillis = 1000L),
        course,
        TestMode.PRACTICE,
      )
    )
    assertNotNull(
      ExamValidationEngine.validateExamStart(
        validStudent.copy(assignedCourseIds = listOf("other")),
        course,
        TestMode.PRACTICE,
      )
    )

    // Practice 1-time lock vs Multiple Times toggle
    val usedOneTime = validStudent.copy(practiceAllowMultiple = false, practiceAttemptsUsed = 1)
    assertNotNull(ExamValidationEngine.validateExamStart(usedOneTime, course, TestMode.PRACTICE))
    val multiTime = validStudent.copy(practiceAllowMultiple = true, practiceAttemptsUsed = 3)
    assertNull(ExamValidationEngine.validateExamStart(multiTime, course, TestMode.PRACTICE))

    // Final Completion Exam 1-attempt lock & Reexamination unlock
    val finalUsed = validStudent.copy(finalTestEnabled = true, finalAttemptsUsed = 1, reexamEnabled = false)
    assertNotNull(ExamValidationEngine.validateExamStart(finalUsed, course, TestMode.FINAL))
    assertNotNull(ExamValidationEngine.validateExamStart(finalUsed, course, TestMode.REEXAM))

    val reexamGranted = finalUsed.copy(reexamEnabled = true)
    assertNull(ExamValidationEngine.validateExamStart(reexamGranted, course, TestMode.REEXAM))
  }

  @Test
  fun buildRandomizedExam_samplesUpToMaxQtyAndPreservesCorrectOptionMapping() {
    val bank = (1..10).map { i ->
      TestQuestion(
        id = "q$i",
        questionText = "Question $i?",
        options = listOf("Correct-$i", "WrongA-$i", "WrongB-$i", "WrongC-$i"),
        correctOptionIndex = 0,
      )
    }

    val sampled = ExamValidationEngine.buildRandomizedExam(bank, maxQty = 4, seed = 42L)
    assertEquals(4, sampled.size)
    sampled.forEach { item ->
      assertEquals(4, item.shuffledOptions.size)
      val expectedCorrect = item.shuffledOptions[item.correctShuffledIndex]
      assertTrue(expectedCorrect.startsWith("Correct-"))
    }

    // maxQty = 0 returns all questions in bank
    val all = ExamValidationEngine.buildRandomizedExam(bank, maxQty = 0, seed = 99L)
    assertEquals(10, all.size)
  }

  @Test
  fun gradeExamAttempt_computesCorrectWrongSkippedPassThresholdAndTimedOut() {
    val questions = listOf(
      RandomizedMcqQuestion("q1", "Q1?", listOf("A1", "B1", "C1", "D1"), correctShuffledIndex = 1),
      RandomizedMcqQuestion("q2", "Q2?", listOf("A2", "B2", "C2", "D2"), correctShuffledIndex = 2),
      RandomizedMcqQuestion("q3", "Q3?", listOf("A3", "B3", "C3", "D3"), correctShuffledIndex = 0),
      RandomizedMcqQuestion("q4", "Q4?", listOf("A4", "B4", "C4", "D4"), correctShuffledIndex = 3),
    )

    // 2 correct (Q1, Q3), 1 wrong (Q2), 1 skipped (Q4) => 50%
    val report50 = ExamValidationEngine.gradeExamAttempt(
      questions = questions,
      selectedAnswers = mapOf(0 to 1, 1 to 0, 2 to 0),
      passingScorePercent = 60,
      timedOut = true,
    )
    assertEquals(4, report50.totalQuestions)
    assertEquals(2, report50.correctAnswers)
    assertEquals(1, report50.wrongAnswers)
    assertEquals(1, report50.unansweredCount)
    assertEquals(50, report50.scorePercent)
    assertEquals(60, report50.passingScorePercent)
    assertFalse(report50.passed)
    assertTrue(report50.timedOut)
    assertEquals(4, report50.reviewLines.size)
    assertTrue(report50.reviewLines[0].startsWith("OK|Q1?|B1|B1"))
    assertTrue(report50.reviewLines[1].startsWith("WRONG|Q2?|A2|C2"))
    assertTrue(report50.reviewLines[2].startsWith("OK|Q3?|A3|A3"))
    assertTrue(report50.reviewLines[3].startsWith("SKIP|Q4?|Not Answered|D4"))

    // Same score passes if threshold is 50%
    val reportPass = ExamValidationEngine.gradeExamAttempt(
      questions = questions,
      selectedAnswers = mapOf(0 to 1, 1 to 0, 2 to 0),
      passingScorePercent = 50,
      timedOut = false,
    )
    assertTrue(reportPass.passed)
    assertFalse(reportPass.timedOut)
  }

  @Test
  fun testQuestion_appliesToSharedAndLegacyModes() {
    val shared = TestQuestion(
      id = "q_shared",
      testMode = TestMode.PRACTICE.name,
      includeInPractice = true,
      includeInFinal = true,
    )
    assertTrue(shared.appliesTo(TestMode.PRACTICE))
    assertTrue(shared.appliesTo(TestMode.FINAL))
    assertTrue(shared.appliesTo(TestMode.REEXAM))
    assertTrue(shared.isSharedExamQuestion())

    val legacyPractice = TestQuestion(
      id = "q_legacy_p",
      testMode = TestMode.PRACTICE.name,
      includeInPractice = null,
      includeInFinal = null,
    )
    assertTrue(legacyPractice.appliesTo(TestMode.PRACTICE))
    assertFalse(legacyPractice.appliesTo(TestMode.FINAL))

    val legacyFinal = TestQuestion(
      id = "q_legacy_f",
      testMode = TestMode.FINAL.name,
      includeInPractice = null,
      includeInFinal = null,
    )
    assertFalse(legacyFinal.appliesTo(TestMode.PRACTICE))
    assertTrue(legacyFinal.appliesTo(TestMode.FINAL))
    assertTrue(legacyFinal.appliesTo(TestMode.REEXAM))
  }

  @Test
  fun courseMaterial_folderPathLabelAndMaxUploadLimit_matchSpec() {
    assertEquals(250L * 1024L * 1024L, GoogleDriveRepository.MAX_UPLOAD_BYTES)

    val withSub = CourseMaterial(mainFolderName = "CS-101", subFolderName = "Unit 1")
    assertEquals("CS-101 / Unit 1", withSub.folderPathLabel())

    val mainOnly = CourseMaterial(mainFolderName = "Lecture Notes", subFolderName = "")
    assertEquals("Lecture Notes", mainOnly.folderPathLabel())

    val emptyFolders = CourseMaterial(mainFolderName = "", subFolderName = "")
    assertEquals("General Notes", emptyFolders.folderPathLabel())

    assertEquals(ThemePreference.DARK, ThemePreference.fromRaw("dark"))
    assertEquals(ThemePreference.LIGHT, ThemePreference.fromRaw("LIGHT"))
    assertEquals(ThemePreference.SYSTEM, ThemePreference.fromRaw("unknown"))
  }
}
