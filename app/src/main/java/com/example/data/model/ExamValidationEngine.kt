package com.example.data.model

import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.Collections
import kotlin.random.Random

data class RandomizedMcqQuestion(
  val questionId: String,
  val questionText: String,
  val shuffledOptions: List<String>,
  val correctShuffledIndex: Int,
)

data class ExamAutoValidationReport(
  val totalQuestions: Int,
  val correctAnswers: Int,
  val wrongAnswers: Int,
  val unansweredCount: Int,
  val scorePercent: Int,
  val passingScorePercent: Int,
  val passed: Boolean,
  val timedOut: Boolean,
  val reviewLines: List<String>,
)

object ExamValidationEngine {

  private val secureRandom = SecureRandom()

  /**
   * Auto-validates a newly authored MCQ question:
   * - Question text 3..500 chars
   * - Exactly 4 non-blank options (1..200 chars each)
   * - All 4 options must be distinct (case-insensitive)
   * - Correct index in 0..3
   */
  fun validateNewQuestion(
    questionText: String,
    options: List<String>,
    correctOptionIndex: Int,
  ): String? {
    val cleanQ = questionText.trim()
    if (cleanQ.length !in 3..500) {
      return "Question must be 3 to 500 characters."
    }
    if (options.size != 4 || options.any { it.trim().isBlank() || it.trim().length > 200 }) {
      return "All 4 answer options (A, B, C, D) must be 1 to 200 characters."
    }
    val distinctLower = options.map { it.trim().lowercase() }.toSet()
    if (distinctLower.size < 4) {
      return "All 4 answer options must be unique (duplicate options found)."
    }
    if (correctOptionIndex !in 0..3) {
      return "Select a valid correct option (A–D)."
    }
    return null
  }

  /**
   * Auto-validates Staff/Admin test assignment settings against created bank sizes
   * and ensures at least one course is selected when a test mode is enabled.
   */
  fun validateTestAssignment(
    practiceEnabled: Boolean,
    finalEnabled: Boolean,
    practiceQty: Int,
    practiceTimeMin: Int,
    finalQty: Int,
    finalTimeMin: Int,
    passingScorePercent: Int,
    maxPracticeBank: Int,
    maxFinalBank: Int,
    assignedCourseCount: Int = 0,
    selectedPracticeCourseCount: Int = assignedCourseCount.coerceAtLeast(1),
    selectedFinalCourseCount: Int = assignedCourseCount.coerceAtLeast(1),
    reexamEnabled: Boolean = false,
    selectedReexamCourseCount: Int = assignedCourseCount.coerceAtLeast(1),
    maxReexamBank: Int = maxFinalBank,
  ): String? {
    if (practiceQty !in 0..500 || finalQty !in 0..500) {
      return "Max question quantity must be between 0 and 500."
    }
    if (practiceTimeMin !in 0..300 || finalTimeMin !in 0..300) {
      return "Time limit must be between 0 and 300 minutes."
    }
    if (passingScorePercent !in 10..100) {
      return "Passing score threshold must be between 10% and 100%."
    }
    if (practiceEnabled && assignedCourseCount > 0 && selectedPracticeCourseCount <= 0) {
      return "Select at least 1 course for Practice Test."
    }
    if (finalEnabled && assignedCourseCount > 0 && selectedFinalCourseCount <= 0) {
      return "Select at least 1 course for Final Completion Exam."
    }
    if (reexamEnabled && assignedCourseCount > 0 && selectedReexamCourseCount <= 0) {
      return "Select at least 1 course for Reexamination."
    }
    if (practiceEnabled && maxPracticeBank <= 0) {
      return "Add at least 1 Practice question to the selected course(s) before enabling Practice Test."
    }
    if (finalEnabled && maxFinalBank <= 0) {
      return "Add at least 1 Final Exam question to the selected course(s) before enabling Final Exam."
    }
    if (reexamEnabled && maxReexamBank <= 0) {
      return "Add at least 1 Final Exam question to the selected Reexamination course(s)."
    }
    if (practiceEnabled && maxPracticeBank > 0 && practiceQty > maxPracticeBank) {
      return "Practice max Qty ($practiceQty) exceeds created bank ($maxPracticeBank Qs)."
    }
    if (finalEnabled && maxFinalBank > 0 && finalQty > maxFinalBank) {
      return "Final Exam max Qty ($finalQty) exceeds created bank ($maxFinalBank Qs)."
    }
    return null
  }

  /**
   * Auto-validates student eligibility before starting or submitting an exam.
   */
  fun validateExamStart(
    student: StudentRecord,
    course: Course,
    testMode: TestMode,
    nowMillis: Long = System.currentTimeMillis(),
  ): String? {
    if (!student.active) {
      return "Your account is inactive. Contact your institute administrator."
    }
    if (student.isLicenseExpired(nowMillis)) {
      return "Your subscription license has expired. Renew your license to take online exams."
    }
    if (course.id !in student.assignedCourseIds) {
      return "You are not enrolled in ${course.code}."
    }
    when (testMode) {
      TestMode.PRACTICE -> {
        if (!student.practiceTestEnabled) {
          return "Permission required from Staff or Super Admin to start Practice Test."
        }
        if (!student.isCourseAllowedForTest(course.id, TestMode.PRACTICE)) {
          return "Practice Test is not enabled for ${course.code}. Ask Staff or Super Admin to select this course."
        }
        if (!student.practiceAllowMultiple && student.practiceAttemptsUsed >= 1) {
          return "Practice Test allows 1 time only and your attempt is already used. Ask Staff or Admin to allow multiple attempts."
        }
      }
      TestMode.FINAL -> {
        if (!student.finalTestEnabled) {
          return "Permission required from Staff or Super Admin to start Final Completion Exam."
        }
        if (!student.isCourseAllowedForTest(course.id, TestMode.FINAL)) {
          return "Final Completion Exam is not enabled for ${course.code}. Ask Staff or Super Admin to select this course."
        }
        if (student.finalAttemptsUsed >= 1 && !student.reexamEnabled) {
          return "Final Completion Exam already completed. Ask Staff or Super Admin to grant Reexamination access."
        }
      }
      TestMode.REEXAM -> {
        if (!student.reexamEnabled) {
          return "Reexamination access must be granted by Staff or Super Admin."
        }
        if (!student.isCourseAllowedForTest(course.id, TestMode.REEXAM)) {
          return "Reexamination is not enabled for ${course.code}. Ask Staff or Super Admin to select this course."
        }
      }
    }
    return null
  }

  /**
   * Randomly shuffles the full question sequence and each question's A–D option order per student & attempt
   * (used for Practice Test, Final Completion Exam, and Reexamination).
   *
   * When [seed] is null (default production path), uses a fresh cryptographically strong [SecureRandom]
   * mixed with [studentEntropyKey] and system nanotime so every student gets an independent random sequence.
   * Passing an explicit [seed] yields deterministic ordering for unit tests.
   */
  fun buildRandomizedExam(
    rawQuestions: List<TestQuestion>,
    maxQty: Int,
    seed: Long? = null,
    studentEntropyKey: String = "",
  ): List<RandomizedMcqQuestion> {
    if (rawQuestions.isEmpty()) return emptyList()

    if (seed != null) {
      val rng = Random(seed)
      val sampled = rawQuestions.shuffled(rng).let { list ->
        if (maxQty > 0) list.take(maxQty) else list
      }
      return sampled.map { q ->
        val indexed = q.options.mapIndexed { idx, text -> idx to text }.shuffled(rng)
        val newCorrectIdx = indexed.indexOfFirst { it.first == q.correctOptionIndex }.coerceAtLeast(0)
        RandomizedMcqQuestion(
          questionId = q.id,
          questionText = q.questionText,
          shuffledOptions = indexed.map { it.second },
          correctShuffledIndex = newCorrectIdx,
        )
      }
    }

    val entropyBytes = ByteBuffer.allocate(24).apply {
      putLong(secureRandom.nextLong())
      putLong(System.nanoTime())
      putLong(studentEntropyKey.hashCode().toLong() * 31L + secureRandom.nextLong())
    }.array()
    val perAttemptRandom = SecureRandom().apply { setSeed(entropyBytes) }

    val questionPool = ArrayList(rawQuestions)
    Collections.shuffle(questionPool, perAttemptRandom)
    // Second Fisher-Yates pass with shared CSPRNG to further eliminate any ordering bias
    Collections.shuffle(questionPool, secureRandom)

    val sampled = if (maxQty > 0) questionPool.take(maxQty) else questionPool
    return sampled.map { q ->
      val indexed = ArrayList(q.options.mapIndexed { idx, text -> idx to text })
      Collections.shuffle(indexed, perAttemptRandom)
      val newCorrectIdx = indexed.indexOfFirst { it.first == q.correctOptionIndex }.coerceAtLeast(0)
      RandomizedMcqQuestion(
        questionId = q.id,
        questionText = q.questionText,
        shuffledOptions = indexed.map { it.second },
        correctShuffledIndex = newCorrectIdx,
      )
    }
  }

  /**
   * Automatically grades and generates per-question validation audit lines on submission/timeout.
   */
  fun gradeExamAttempt(
    questions: List<RandomizedMcqQuestion>,
    selectedAnswers: Map<Int, Int>,
    passingScorePercent: Int,
    timedOut: Boolean,
  ): ExamAutoValidationReport {
    val total = questions.size.coerceAtLeast(1)
    var correct = 0
    var wrong = 0
    var unanswered = 0
    val reviewLines = ArrayList<String>(questions.size)

    questions.forEachIndexed { idx, q ->
      val chosenIdx = selectedAnswers[idx]
      val correctText = sanitizePipe(q.shuffledOptions.getOrNull(q.correctShuffledIndex).orEmpty())
      val qText = sanitizePipe(q.questionText).take(90)
      when {
        chosenIdx == null || chosenIdx !in q.shuffledOptions.indices -> {
          unanswered++
          reviewLines.add("SKIP|$qText|Not Answered|$correctText")
        }
        chosenIdx == q.correctShuffledIndex -> {
          correct++
          val chosenText = sanitizePipe(q.shuffledOptions[chosenIdx])
          reviewLines.add("OK|$qText|$chosenText|$correctText")
        }
        else -> {
          wrong++
          val chosenText = sanitizePipe(q.shuffledOptions[chosenIdx])
          reviewLines.add("WRONG|$qText|$chosenText|$correctText")
        }
      }
    }

    val safePassThreshold = passingScorePercent.coerceIn(10, 100)
    val scorePercent = ((correct.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    val passed = scorePercent >= safePassThreshold

    return ExamAutoValidationReport(
      totalQuestions = total,
      correctAnswers = correct,
      wrongAnswers = wrong,
      unansweredCount = unanswered,
      scorePercent = scorePercent,
      passingScorePercent = safePassThreshold,
      passed = passed,
      timedOut = timedOut,
      reviewLines = reviewLines,
    )
  }

  private fun sanitizePipe(raw: String): String =
    raw.replace("|", "/").replace("\n", " ").trim().take(120)
}
