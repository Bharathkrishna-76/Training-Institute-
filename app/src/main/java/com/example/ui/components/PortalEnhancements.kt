package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.example.BuildConfig
import com.example.data.model.AppUpdateRelease
import com.example.data.repository.GitHubReleaseConfigStore
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.ExamAutoValidationReport
import com.example.data.model.StudentRecord
import com.example.data.model.TestQuestion
import com.example.data.model.TestResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

/**
 * Utility helpers for sharing Official Exam Report Cards and Exporting Filtered MCQ Question Banks to CSV.
 */
object PortalExportHelper {

  fun shareTestResultReportCard(context: Context, result: TestResult): Boolean {
    val statusText = if (result.passed) "PASSED" else "NEEDS IMPROVEMENT"
    val mins = result.durationSeconds / 60L
    val secs = result.durationSeconds % 60L
    val dateLabel = if (result.submittedAtMillis > 0L) {
      PortalFormatters.formatDate(result.submittedAtMillis)
    } else {
      "Recent"
    }
    val reportText = buildString {
      appendLine("INSTITUTE LEARNING PORTAL — EXAM REPORT CARD")
      appendLine("============================================")
      appendLine("Student Name   : ${result.studentName}")
      appendLine("Enrollment No  : ${result.enrollmentNumber.ifBlank { "N/A" }}")
      appendLine("Course         : ${result.courseCode} — ${result.courseTitle}")
      appendLine("Assessment     : ${result.parsedMode.label}")
      appendLine("Date           : $dateLabel")
      appendLine("--------------------------------------------")
      appendLine("Score          : ${result.scorePercent}% (Pass Mark: ${result.passingScorePercent}%)")
      appendLine("Result Status  : $statusText")
      appendLine("Correct        : ${result.correctAnswers} / ${result.totalQuestions}")
      appendLine("Wrong          : ${result.wrongAnswers}")
      appendLine("Unanswered     : ${result.unansweredCount}")
      appendLine("Time Taken     : ${String.format(Locale.US, "%02d:%02d", mins, secs)}")
      appendLine("============================================")
    }
    return sharePlainText(context, "Exam Report Card - ${result.studentName}", reportText)
  }

  fun sharePracticeReportSummary(
    context: Context,
    courseTitle: String,
    attemptNumber: Int,
    report: ExamAutoValidationReport,
  ): Boolean {
    val statusText = if (report.passed) "PASSED" else "KEEP PRACTICING"
    val reportText = buildString {
      appendLine("INSTITUTE LEARNING PORTAL — PRACTICE REVIEW")
      appendLine("============================================")
      appendLine("Course         : $courseTitle")
      appendLine("Attempt        : #$attemptNumber")
      appendLine("Score          : ${report.scorePercent}% (Pass Mark: ${report.passingScorePercent}%)")
      appendLine("Status         : $statusText")
      appendLine("Correct        : ${report.correctAnswers} / ${report.totalQuestions}")
      appendLine("Wrong          : ${report.wrongAnswers}")
      appendLine("Unanswered     : ${report.unansweredCount}")
      appendLine("============================================")
    }
    return sharePlainText(context, "Practice Score - $courseTitle", reportText)
  }

  fun exportMcqBankCsvAndShare(
    context: Context,
    questions: List<TestQuestion>,
    label: String = "MCQ_Bank",
  ): Result<File> {
    return runCatching {
      val safeLabel = label.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "MCQ_Bank" }
      val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(outDir, "${safeLabel}_${System.currentTimeMillis()}.csv")
      val csv = buildString {
        appendLine("QuestionNo,CourseCode,Question,OptionA,OptionB,OptionC,OptionD,CorrectOption,Practice,Final,Mode")
        val letters = listOf("A", "B", "C", "D")
        questions.forEachIndexed { idx, q ->
          val opts = (0..3).map { i -> csvCell(q.options.getOrElse(i) { "" }) }
          val correctLetter = letters.getOrElse(q.correctOptionIndex) { "A" }
          appendLine(
            listOf(
              (idx + 1).toString(),
              csvCell(q.courseCode),
              csvCell(q.questionText),
              opts[0],
              opts[1],
              opts[2],
              opts[3],
              correctLetter,
              if (q.isIncludedInPractice()) "Yes" else "No",
              if (q.isIncludedInFinal()) "Yes" else "No",
              csvCell(q.parsedMode.label),
            ).joinToString(",")
          )
        }
      }
      file.writeText(csv, Charsets.UTF_8)

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "MCQ Question Bank Export ($safeLabel - ${questions.size} Questions)")
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(intent, "Share / Save MCQ Bank CSV"))
      file
    }
  }

  fun resolveApkInviteUrl(
    context: Context,
    appUpdateRelease: AppUpdateRelease? = null,
    explicitUrl: String? = null,
  ): String {
    val cleanExplicit = explicitUrl?.trim().orEmpty()
    if (cleanExplicit.startsWith("https://", ignoreCase = true)) {
      return cleanExplicit
    }
    val releaseUrl = appUpdateRelease?.downloadUrl?.trim().orEmpty()
    if (releaseUrl.startsWith("https://", ignoreCase = true)) {
      return releaseUrl
    }
    val repoSlug = GitHubReleaseConfigStore.loadRepoSlug(context)
      .ifBlank { GitHubReleaseConfigStore.defaultRepoSlug() }
    return if (repoSlug.isNotBlank()) {
      "https://github.com/$repoSlug/releases/latest"
    } else {
      ""
    }
  }

  fun buildAppInviteMessage(
    appName: String = "Institute Learning Portal",
    versionName: String = BuildConfig.VERSION_NAME,
    downloadUrl: String,
  ): String = buildString {
    appendLine("You're invited to join $appName (v$versionName)!")
    appendLine()
    if (downloadUrl.isNotBlank()) {
      appendLine("Direct APK Download Link:")
      appendLine(downloadUrl.trim())
      appendLine()
    }
    appendLine("Quick Setup:")
    appendLine("1. Download and install the APK on your Android device.")
    appendLine("2. Open the app and tap Sign in with Google using your registered institute email.")
  }.trim()

  fun shareAppInviteLink(
    context: Context,
    appName: String = "Institute Learning Portal",
    versionName: String = BuildConfig.VERSION_NAME,
    downloadUrl: String,
  ): Boolean {
    if (downloadUrl.isBlank()) return false
    val message = buildAppInviteMessage(
      appName = appName,
      versionName = versionName,
      downloadUrl = downloadUrl,
    )
    return runCatching {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Invite: Download $appName v$versionName APK")
        putExtra(Intent.EXTRA_TEXT, message)
      }
      val chooser = Intent.createChooser(intent, "Share APK Invite Link").apply {
        if (context !is android.app.Activity) {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  fun copyAppInviteLink(
    context: Context,
    downloadUrl: String,
    label: String = "APK Invite Link",
  ): Boolean {
    if (downloadUrl.isBlank()) return false
    return runCatching {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return false
      clipboard.setPrimaryClip(ClipData.newPlainText(label, downloadUrl.trim()))
      true
    }.getOrDefault(false)
  }

  private fun sharePlainText(context: Context, subject: String, body: String): Boolean {
    return runCatching {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
      }
      val chooser = Intent.createChooser(intent, "Share Report Card").apply {
        if (context !is android.app.Activity) {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  internal fun csvCell(raw: String): String {
    val neutralized = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
      "'$raw"
    } else {
      raw
    }
    val clean = neutralized.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
    return "\"$clean\""
  }
}

/**
 * Interactive Student Preview Dialog for Admin & Staff to test how any MCQ appears in an online exam.
 */
@Composable
fun McqStudentPreviewDialog(
  questionNumber: Int,
  question: TestQuestion,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val optionLabels = listOf("A", "B", "C", "D")
  var selectedIndex by remember(question.id) { mutableIntStateOf(-1) }
  var revealAnswer by remember(question.id) { mutableStateOf(false) }

  val metrics = currentPortalLayoutMetrics()
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
  ) {
    SecureDialogWindowFlag()
    GlassCard(
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      accentColor = tokens.primaryAccent,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .testTag("mcq_student_preview_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(if (metrics.isVeryCompactWidth) 14.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(color = tokens.primaryAccentBg, shape = RoundedCornerShape(8.dp)) {
              Text(
                text = "Q$questionNumber",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.primaryAccent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Visibility,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Student View • ${question.courseCode}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(
              Icons.Filled.Close,
              contentDescription = "Close preview",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Text(
          text = question.questionText,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          question.options.forEachIndexed { idx, opt ->
            val isSelected = selectedIndex == idx
            val isCorrect = idx == question.correctOptionIndex
            val bgColor = when {
              revealAnswer && isCorrect -> tokens.successBg
              revealAnswer && isSelected && !isCorrect -> tokens.dangerBg
              isSelected -> tokens.primaryAccentBg
              else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val fgColor = when {
              revealAnswer && isCorrect -> tokens.successText
              revealAnswer && isSelected && !isCorrect -> tokens.dangerText
              isSelected -> tokens.primaryAccent
              else -> MaterialTheme.colorScheme.onSurface
            }
            Surface(
              color = bgColor,
              contentColor = fgColor,
              shape = RoundedCornerShape(12.dp),
              border = if (isSelected || (revealAnswer && isCorrect)) {
                BorderStroke(1.5.dp, fgColor)
              } else {
                BorderStroke(1.dp, tokens.glassBorder)
              },
              modifier = Modifier
                .fillMaxWidth()
                .clickable { selectedIndex = idx },
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${optionLabels.getOrElse(idx) { "${idx + 1}" }}. $opt",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (isSelected || (revealAnswer && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                  color = fgColor,
                  modifier = Modifier.weight(1f),
                )
                if (revealAnswer && isCorrect) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Correct option",
                    tint = tokens.successText,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }

        if (revealAnswer) {
          val isRight = selectedIndex == question.correctOptionIndex
          val bannerBg = if (selectedIndex < 0) tokens.primaryAccentBg else if (isRight) tokens.successBg else tokens.dangerBg
          val bannerFg = if (selectedIndex < 0) tokens.primaryAccent else if (isRight) tokens.successText else tokens.dangerText
          Surface(color = bannerBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
              text = when {
                selectedIndex < 0 -> "Correct Answer: Option ${optionLabels.getOrElse(question.correctOptionIndex) { "A" }}"
                isRight -> "Correct! Option ${optionLabels.getOrElse(question.correctOptionIndex) { "A" }} is right."
                else -> "Incorrect. Correct Answer is Option ${optionLabels.getOrElse(question.correctOptionIndex) { "A" }}."
              },
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = bannerFg,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        AdaptiveActionPair(
          spacing = 10.dp,
          primary = { actionModifier ->
            OutlinedButton(
              onClick = { revealAnswer = !revealAnswer },
              modifier = actionModifier.testTag("preview_check_answer_button"),
            ) {
              Text(
                text = if (revealAnswer) "Hide Answer" else "Check Answer",
                textAlign = TextAlign.Center,
              )
            }
          },
          secondary = { actionModifier ->
            Button(
              onClick = onDismiss,
              colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
              ),
              modifier = actionModifier,
            ) {
              Text("Done")
            }
          },
        )
      }
    }
  }
}

/**
 * Compact Student Study Hub card: shows Focus Timer launch, Saved Bookmarks count, and Focus Sessions completed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentStudyHubCard(
  studentRecord: StudentRecord?,
  enrolledCount: Int,
  bookmarkedCount: Int,
  focusSessionsCompleted: Int,
  focusMinutesCompleted: Int,
  onOpenFocusTimer: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  OutlinedEditorialCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("student_study_hub_card"),
    accentColor = tokens.tealAccent,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (metrics.isVeryCompactWidth) 10.dp else 14.dp,
          vertical = if (metrics.isVeryCompactWidth) 8.dp else 11.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(if (metrics.isVeryCompactWidth) 6.dp else 8.dp),
    ) {
      val headerTitleBlock: @Composable (Modifier) -> Unit = { blockModifier ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = blockModifier,
        ) {
          StylishIconBadge(
            icon = Icons.Filled.SelfImprovement,
            contentDescription = null,
            accentColor = tokens.tealAccent,
            style = IconBadgeStyle.RINGED_CIRCLE,
            size = if (metrics.isVeryCompactWidth) 34.dp else 38.dp,
            iconSize = 19.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Study Focus & Readiness Hub",
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$focusSessionsCompleted sessions • ${focusMinutesCompleted}m • $bookmarkedCount saved",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = tokens.tealAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      val focusButtonBlock: @Composable (Modifier) -> Unit = { btnModifier ->
        DesignerSymbolButton(
          icon = Icons.Filled.Timer,
          contentDescription = "Open Study Focus Timer",
          onClick = onOpenFocusTimer,
          accentColor = tokens.roseAccent,
          filled = true,
          modifier = btnModifier.testTag("open_focus_timer_button"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        headerTitleBlock(Modifier.weight(1f))
        focusButtonBlock(Modifier)
      }

      if (!(metrics.isVeryCompactWidth && metrics.isCompactHeight)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(color = tokens.tealBg, shape = RoundedCornerShape(8.dp)) {
            Text(
              text = "$enrolledCount Course(s)",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              fontWeight = FontWeight.Bold,
              color = tokens.tealAccent,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          if (bookmarkedCount > 0) {
            Surface(color = tokens.amberBg, shape = RoundedCornerShape(8.dp)) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  Icons.Filled.Bookmark,
                  contentDescription = null,
                  tint = tokens.amberAccent,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = "$bookmarkedCount Saved",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  fontWeight = FontWeight.Bold,
                  color = tokens.amberAccent,
                )
              }
            }
          }
          if (studentRecord != null) {
            val examStatus = when {
              studentRecord.reexamEnabled -> "Reexam Open"
              studentRecord.finalTestEnabled -> "Final Exam Ready"
              studentRecord.practiceTestEnabled -> "Practice Ready"
              else -> "Notes Only"
            }
            val statusBg = if (studentRecord.reexamEnabled) tokens.roseBg else tokens.successBg
            val statusFg = if (studentRecord.reexamEnabled) tokens.roseAccent else tokens.successText
            Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
              Text(
                text = examStatus,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = statusFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Interactive Pomodoro Focus Study Timer Dialog (25m Deep Study / 15m Quick Sprint / 5m Break).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyFocusTimerDialog(
  completedSessions: Int,
  completedMinutes: Int,
  onSessionCompleted: (durationMinutes: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val presets = listOf(
    Triple("25m Deep Study", 25, tokens.primaryAccent),
    Triple("15m Quick Sprint", 15, tokens.successText),
    Triple("5m Break", 5, tokens.warningText),
  )
  var selectedPresetIdx by remember { mutableIntStateOf(0) }
  val totalSeconds = presets[selectedPresetIdx].second * 60
  var remainingSeconds by remember(selectedPresetIdx) { mutableIntStateOf(totalSeconds) }
  var isRunning by remember { mutableStateOf(false) }
  var justFinished by remember { mutableStateOf(false) }

  LaunchedEffect(isRunning, remainingSeconds) {
    if (isRunning && remainingSeconds > 0) {
      delay(1000L)
      remainingSeconds -= 1
      if (remainingSeconds == 0) {
        isRunning = false
        justFinished = true
        onSessionCompleted(presets[selectedPresetIdx].second)
      }
    }
  }

  val fraction = (remainingSeconds.toFloat() / totalSeconds.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
  val animatedFraction by animateFloatAsState(
    targetValue = fraction,
    animationSpec = tween(400, easing = FastOutSlowInEasing),
    label = "focus_timer_ring",
  )
  val accentColor = presets[selectedPresetIdx].third
  val mins = remainingSeconds / 60
  val secs = remainingSeconds % 60
  val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

  val metrics = currentPortalLayoutMetrics()
  val ringSize = if (metrics.isCompactHeight || metrics.isVeryCompactWidth) 136.dp else 164.dp

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
  ) {
    SecureDialogWindowFlag()
    GlassCard(
      shape = RoundedCornerShape(26.dp),
      elevated = true,
      accentColor = accentColor,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 460.dp)
        .testTag("study_focus_timer_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(if (metrics.isVeryCompactWidth) 14.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.Timer, contentDescription = null, tint = accentColor)
            Text(
              text = "Study Focus Timer",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(
              Icons.Filled.Close,
              contentDescription = "Close study focus timer",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          presets.forEachIndexed { idx, (label, _, _) ->
            FilterChip(
              selected = selectedPresetIdx == idx,
              onClick = {
                selectedPresetIdx = idx
                isRunning = false
                justFinished = false
              },
              label = { Text(label) },
              modifier = Modifier.testTag("focus_preset_$idx"),
            )
          }
        }

        Box(
          modifier = Modifier.size(ringSize),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 11.dp.toPx()
            drawArc(
              color = accentColor.copy(alpha = 0.20f),
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
              color = accentColor,
              startAngle = -90f,
              sweepAngle = 360f * animatedFraction,
              useCenter = false,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
          }
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            Text(
              text = formatted,
              style = if (metrics.isExtraLargeFontScale || metrics.isVeryCompactWidth) {
                MaterialTheme.typography.headlineMedium
              } else {
                MaterialTheme.typography.displaySmall
              },
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.testTag("focus_timer_display"),
            )
            Text(
              text = when {
                justFinished -> "Session Complete!"
                isRunning -> "Stay Focused"
                else -> "Ready"
              },
              style = MaterialTheme.typography.labelMedium,
              color = accentColor,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )
          }
        }

        Surface(
          color = tokens.primaryAccentBg,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Completed: $completedSessions session(s) • $completedMinutes focused minute(s)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.primaryAccent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }

        AdaptiveActionPair(
          spacing = 10.dp,
          primary = { actionModifier ->
            OutlinedButton(
              onClick = {
                isRunning = false
                justFinished = false
                remainingSeconds = totalSeconds
              },
              modifier = actionModifier.testTag("focus_timer_reset_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Reset")
            }
          },
          secondary = { actionModifier ->
            Button(
              onClick = {
                if (remainingSeconds == 0) {
                  remainingSeconds = totalSeconds
                  justFinished = false
                }
                isRunning = !isRunning
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
              ),
              modifier = actionModifier
                .bounceClick()
                .testTag("focus_timer_toggle_button"),
            ) {
              Icon(
                imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(if (isRunning) "Pause" else "Start Focus")
            }
          },
        )
      }
    }
  }
}
