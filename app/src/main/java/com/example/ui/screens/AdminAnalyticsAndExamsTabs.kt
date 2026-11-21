package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.Course
import com.example.data.model.StaffMember
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.TestResult
import com.example.data.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.InitialsMonogram
import com.example.ui.components.PortalFormatters
import com.example.ui.components.WelcomeAchievementBanner
import com.example.ui.components.bounceClick
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.StatusActiveBg
import com.example.ui.theme.StatusActiveEmerald
import com.example.ui.theme.StatusExpiredBg
import com.example.ui.theme.StatusExpiredCrimson
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAnalyticsAndResultsTab(
  isSuperAdmin: Boolean,
  actorName: String,
  students: List<StudentRecord>,
  courses: List<Course>,
  testResultsState: UiState<List<TestResult>>,
  activityLogsState: UiState<List<ActivityLog>>,
  syncedSheetUrl: String?,
  syncedSheetAtMillis: Long?,
  onSyncGoogleSheet: () -> Unit,
  onExportCsvSheet: () -> Unit,
  onOpenGoogleSheet: (String) -> Unit,
  onGrantReexamForStudent: (StudentRecord) -> Unit,
) {
  val now = System.currentTimeMillis()
  val activeStudentsCount = students.count { it.active && !it.isLicenseExpired(now) }
  val expiredOrInactiveCount = students.count { !it.active || it.isLicenseExpired(now) }
  val totalMaterialsCount = courses.sumOf { it.materialCount }

  val results = (testResultsState as? UiState.Success)?.data.orEmpty()
  val avgScore = if (results.isEmpty()) 0 else (results.sumOf { it.scorePercent } / results.size)
  val passedCount = results.count { it.passed }
  val passRate = if (results.isEmpty()) 0 else ((passedCount * 100) / results.size)
  val practiceCount = results.count { it.parsedMode == TestMode.PRACTICE }
  val finalCount = results.count { it.parsedMode == TestMode.FINAL || it.parsedMode == TestMode.REEXAM }

  val studentsById = remember(students) { students.associateBy { it.id } }

  var resultSearch by remember { mutableStateOf("") }
  var modeFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Practice, 2=Final, 3=Reexam, 4=Passed, 5=Low Score

  val filteredResults = remember(results, resultSearch, modeFilter) {
    val q = resultSearch.trim().lowercase()
    results.filter { item ->
      val matchesQuery = q.isBlank() ||
        item.studentName.lowercase().contains(q) ||
        item.enrollmentNumber.lowercase().contains(q) ||
        item.courseCode.lowercase().contains(q) ||
        item.courseTitle.lowercase().contains(q)
      val matchesFilter = when (modeFilter) {
        1 -> item.parsedMode == TestMode.PRACTICE
        2 -> item.parsedMode == TestMode.FINAL
        3 -> item.parsedMode == TestMode.REEXAM
        4 -> item.passed
        5 -> !item.passed
        else -> true
      }
      matchesQuery && matchesFilter
    }
  }

  val courseBreakdown = remember(results) {
    results.groupBy { it.courseCode.ifBlank { it.courseId } }.entries.map { (code, items) ->
      val avg = if (items.isEmpty()) 0 else items.sumOf { it.scorePercent } / items.size
      val passed = items.count { it.passed }
      Triple(code, items.firstOrNull()?.courseTitle.orEmpty(), Triple(items.size, avg, passed))
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("admin_analytics_lazy_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      val achievementTags = remember(isSuperAdmin, students.size, results.size, passedCount) {
        buildList {
          add(if (isSuperAdmin) "Super Admin Leader" else "Faculty Mentor")
          add("${students.size} Enrolled")
          if (results.isNotEmpty()) add("${results.size} Exams Graded")
          if (passedCount > 0) add("$passedCount Passed")
          add("Free Plan • Zero API Key")
        }
      }
      WelcomeAchievementBanner(
        userName = actorName,
        roleLabel = if (isSuperAdmin) "Super Admin" else "Staff",
        achievementTags = achievementTags,
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (isSuperAdmin) "Analytics & Exam Results Dashboard" else "Staff Analytics & Exam Results",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Restricted to Super Admin & Staff. Track performance across Practice, Final & Reexamination, grant reexams for low scores, and maintain your free Google Sheet.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Free Google Sheet Maintenance Card
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = StatusActiveEmerald,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.TableChart, contentDescription = null, tint = StatusActiveEmerald)
            Text(
              text = "Google Sheet Maintenance (Drive Sync)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = syncedSheetAtMillis?.let {
              "Last synced: ${PortalFormatters.formatDate(it)} • ${students.size} students & ${results.size} exam results"
            } ?: "Create or update your live Google Sheet with Student Roster, Exam Access & Auto-Validated Results (free via Google Drive).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Button(
              onClick = onSyncGoogleSheet,
              modifier = Modifier
                .bounceClick()
                .testTag("sync_google_sheet_button"),
            ) {
              Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Sync Google Sheet")
            }
            OutlinedButton(
              onClick = onExportCsvSheet,
              modifier = Modifier
                .bounceClick()
                .testTag("export_csv_sheet_button"),
            ) {
              Text("Export CSV")
            }
            if (!syncedSheetUrl.isNullOrBlank()) {
              OutlinedButton(
                onClick = { onOpenGoogleSheet(syncedSheetUrl) },
                modifier = Modifier
                  .bounceClick()
                  .testTag("open_google_sheet_button"),
              ) {
                Text("Open Sheet")
              }
            }
          }
        }
      }
    }

    item {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AnalyticsStatCard(
            title = "Total Students",
            value = students.size.toString(),
            icon = Icons.Filled.School,
            accentColor = CobaltPrimary,
            modifier = Modifier.weight(1f),
          )
          AnalyticsStatCard(
            title = "Active Licenses",
            value = activeStudentsCount.toString(),
            icon = Icons.Filled.CheckCircle,
            accentColor = StatusActiveEmerald,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AnalyticsStatCard(
            title = "Expired / Inactive",
            value = expiredOrInactiveCount.toString(),
            icon = Icons.Filled.WarningAmber,
            accentColor = StatusExpiredCrimson,
            modifier = Modifier.weight(1f),
          )
          AnalyticsStatCard(
            title = "Attempts • Avg Score",
            value = "${results.size} • ${avgScore}%",
            icon = Icons.Filled.Assessment,
            accentColor = StatusWarningAmber,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Exam Results Overview Card (Practice vs Final & Pass Rate)
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = CobaltPrimary,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(
                text = "Test Performance Summary",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = "${totalMaterialsCount} files",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DashboardMiniMetric(
              label = "Pass Rate",
              value = "$passRate%",
              modifier = Modifier.weight(1f),
            )
            DashboardMiniMetric(
              label = "Practice Tests",
              value = practiceCount.toString(),
              modifier = Modifier.weight(1f),
            )
            DashboardMiniMetric(
              label = "Final Exams",
              value = finalCount.toString(),
              modifier = Modifier.weight(1f),
            )
          }

          if (courseBreakdown.isNotEmpty()) {
            Text(
              text = "Course-wise Average Scores",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            courseBreakdown.forEach { (code, title, metrics) ->
              val (attempts, avg, passed) = metrics
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = if (title.isBlank()) code else "$code • $title",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "$avg% avg ($passed/$attempts passed)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                LinearProgressIndicator(
                  progress = { (avg / 100f).coerceIn(0f, 1f) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                )
              }
            }
          }
        }
      }
    }

    // Student Test Results Ledger Header + Filters
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Student Test Results (${filteredResults.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
          value = resultSearch,
          onValueChange = { resultSearch = it },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          label = { Text("Search results by student, roll no, or course") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("results_search_input"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("All", "Practice", "Final", "Reexam", "Passed", "Low Score").forEachIndexed { idx, label ->
            FilterChip(
              selected = modeFilter == idx,
              onClick = { modeFilter = idx },
              label = { Text(label) },
            )
          }
        }
      }
    }

    when (testResultsState) {
      UiState.Loading -> {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(testResultsState.message) }
      }
      is UiState.Success -> {
        if (filteredResults.isEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No test submissions matching this filter.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(filteredResults, key = { it.id }) { res ->
            val matchedStudent = studentsById[res.studentId]
            TestResultCard(
              result = res,
              matchedStudent = matchedStudent,
              onGrantReexam = matchedStudent?.let { st ->
                { onGrantReexamForStudent(st) }
              },
            )
          }
        }
      }
    }

    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.History,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Recent Portal & Student Activity Logs",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    when (activityLogsState) {
      UiState.Loading -> {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(activityLogsState.message) }
      }
      is UiState.Success -> {
        val logs = activityLogsState.data
        if (logs.isEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No activity recorded yet.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(logs, key = { it.id }) { log ->
            ActivityLogCard(log = log)
          }
        }
      }
    }
  }
}

@Composable
private fun DashboardMiniMetric(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    shape = MaterialTheme.shapes.small,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestResultCard(
  result: TestResult,
  matchedStudent: StudentRecord?,
  onGrantReexam: (() -> Unit)?,
) {
  val statusBg = if (result.passed) StatusActiveBg else StatusExpiredBg
  val statusFg = if (result.passed) StatusActiveEmerald else StatusExpiredCrimson
  val minutes = result.durationSeconds / 60L
  val secs = result.durationSeconds % 60L
  val durationText = if (minutes > 0L) "${minutes}m ${secs}s" else "${secs}s"
  val reviews = remember(result.questionReviews) { result.parsedReviews() }
  var expandedBreakdown by remember(result.id) { mutableStateOf(false) }

  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("test_result_${result.id}"),
    accentColor = statusFg,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = result.studentName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${result.enrollmentNumber} • ${result.courseCode} (${result.courseTitle})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(8.dp))
        Surface(color = statusBg, shape = RoundedCornerShape(50)) {
          Text(
            text = "${result.scorePercent}% • ${if (result.passed) "PASSED" else "LOW SCORE"}",
            color = statusFg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = result.parsedMode.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        if (result.autoValidated) {
          Surface(
            color = CobaltContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = null,
                tint = CobaltPrimary,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "Auto-Validated",
                style = MaterialTheme.typography.labelSmall,
                color = CobaltPrimary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
        if (result.timedOut) {
          Surface(
            color = StatusWarningBg,
            shape = RoundedCornerShape(6.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = StatusWarningAmber,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "Timed Out",
                style = MaterialTheme.typography.labelSmall,
                color = StatusWarningAmber,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      Text(
        text = "Correct: ${result.correctAnswers} • Wrong: ${result.wrongAnswers} • Skipped: ${result.unansweredCount} (Pass >= ${result.passingScorePercent}%)",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = "Duration: $durationText • ${PortalFormatters.formatDate(result.submittedAtMillis)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Conduct Reexamination action for low-score attempts
      if (!result.passed && matchedStudent != null && matchedStudent.active) {
        if (matchedStudent.reexamEnabled) {
          Surface(
            color = StatusActiveBg,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = "Reexamination Enabled for ${matchedStudent.fullName}",
              color = StatusActiveEmerald,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        } else if (onGrantReexam != null) {
          OutlinedButton(
            onClick = onGrantReexam,
            modifier = Modifier
              .bounceClick()
              .testTag("grant_reexam_result_${result.id}"),
          ) {
            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Conduct Reexamination")
          }
        }
      }

      if (reviews.isNotEmpty()) {
        TextButton(
          onClick = { expandedBreakdown = !expandedBreakdown },
          contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
          modifier = Modifier.testTag("toggle_breakdown_${result.id}"),
        ) {
          Text(
            text = if (expandedBreakdown) {
              "Hide Auto-Validation Breakdown (${reviews.size})"
            } else {
              "View Auto-Validation Breakdown (${reviews.size})"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = if (expandedBreakdown) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }

        AnimatedVisibility(visible = expandedBreakdown) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            reviews.forEachIndexed { idx, review ->
              val (bg, fg, icon) = when (review.status) {
                "OK" -> Triple(StatusActiveBg, StatusActiveEmerald, Icons.Filled.CheckCircle)
                "WRONG" -> Triple(StatusExpiredBg, StatusExpiredCrimson, Icons.Filled.Cancel)
                else -> Triple(StatusWarningBg, StatusWarningAmber, Icons.Filled.WarningAmber)
              }
              Surface(
                color = bg.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.Top,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = review.status,
                    tint = fg,
                    modifier = Modifier
                      .padding(top = 2.dp)
                      .size(16.dp),
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "Q${idx + 1}. ${review.questionText}",
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = if (review.status == "OK") {
                        "Chosen: ${review.selectedAnswer} (Correct)"
                      } else {
                        "Chosen: ${review.selectedAnswer} | Correct: ${review.correctAnswer}"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = fg,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AnalyticsStatCard(
  title: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  GlassCard(
    modifier = modifier,
    accentColor = accentColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accentColor,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = accentColor,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ActivityLogCard(log: ActivityLog) {
  GlassCard(
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = log.action.replace('_', ' '),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
        Text(
          text = log.createdAt?.toDate()?.time?.let { PortalFormatters.formatDate(it) } ?: "Just now",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = log.details,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = "${log.actorName} (${log.actorRole}) • ${log.actorEmail}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminExamsAndStaffTab(
  isSuperAdmin: Boolean,
  courses: List<Course>,
  staffState: UiState<List<StaffMember>>,
  testQuestionsState: UiState<List<TestQuestion>>,
  onAddStaffClick: () -> Unit,
  onToggleStaffActive: (StaffMember, Boolean) -> Unit,
  onDeleteStaff: (StaffMember) -> Unit,
  onAddQuestionClick: () -> Unit,
  onDeleteQuestion: (TestQuestion) -> Unit,
  onSelectFinalQuestionsClick: () -> Unit = {},
  onToggleQuestionFinal: (TestQuestion, Boolean) -> Unit = { _, _ -> },
  onBulkUploadQuestionsClick: () -> Unit = {},
) {
  var selectedCourseFilter by remember { mutableStateOf("ALL") }
  var selectedModeFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Practice, 2=Final, 3=Reexam
  var questionSearch by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("admin_exams_lazy_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (isSuperAdmin) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "Institute Staff",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Button(
            onClick = onAddStaffClick,
            modifier = Modifier
              .bounceClick()
              .testTag("add_staff_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Staff")
          }
        }
      }

      when (staffState) {
        UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
          }
        }
        is UiState.Error -> {
          item { ErrorBannerCard(staffState.message) }
        }
        is UiState.Success -> {
          val staffList = staffState.data
          if (staffList.isEmpty()) {
            item {
              GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "No staff accounts created yet. Tap 'Add Staff' to authorize faculty members via their Google email.",
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          } else {
            items(staffList, key = { "staff_${it.id}" }) { member ->
              GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (member.active) StatusActiveEmerald else StatusExpiredCrimson,
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  InitialsMonogram(name = member.fullName, size = 44.dp)
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(member.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      text = "${member.designation} • ${member.department}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = member.email,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Switch(
                    checked = member.active,
                    onCheckedChange = { onToggleStaffActive(member, it) },
                  )
                  IconButton(onClick = { onDeleteStaff(member) }) {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = "Remove staff ${member.fullName}",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(6.dp)) }
    }

    // MCQ Question Bank Section (Available to both Super Admin & Staff)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Filled.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "MCQ Exam Question Bank",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onAddQuestionClick,
            enabled = courses.isNotEmpty(),
            modifier = Modifier
              .bounceClick(courses.isNotEmpty())
              .testTag("add_question_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Question")
          }
          FilledTonalButton(
            onClick = onBulkUploadQuestionsClick,
            enabled = courses.isNotEmpty(),
            modifier = Modifier
              .bounceClick(courses.isNotEmpty())
              .testTag("bulk_upload_questions_button"),
          ) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Bulk Upload MCQs")
          }
          OutlinedButton(
            onClick = onSelectFinalQuestionsClick,
            enabled = courses.isNotEmpty(),
            modifier = Modifier
              .bounceClick(courses.isNotEmpty())
              .testTag("select_final_questions_button"),
          ) {
            Icon(Icons.Filled.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Select Final Questions")
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = questionSearch,
          onValueChange = { questionSearch = it },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          label = { Text("Search MCQ bank by question or course code") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("question_search_input"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("All Modes", "Practice Test", "Final Exam", "Reexam").forEachIndexed { idx, label ->
            FilterChip(
              selected = selectedModeFilter == idx,
              onClick = { selectedModeFilter = idx },
              label = { Text(label) },
            )
          }
        }
        if (courses.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = selectedCourseFilter == "ALL",
              onClick = { selectedCourseFilter = "ALL" },
              label = { Text("All Courses") },
            )
            courses.forEach { course ->
              FilterChip(
                selected = selectedCourseFilter == course.id,
                onClick = { selectedCourseFilter = course.id },
                label = { Text("${course.code} (P:${course.practiceQuestionCount} / F:${course.finalQuestionCount})") },
              )
            }
          }
        }
      }
    }

    when (testQuestionsState) {
      UiState.Loading -> {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(testQuestionsState.message) }
      }
      is UiState.Success -> {
        val searchLower = questionSearch.trim().lowercase()
        val filteredQuestions = testQuestionsState.data.filter { q ->
          val courseMatch = selectedCourseFilter == "ALL" || q.courseId == selectedCourseFilter
          val modeMatch = when (selectedModeFilter) {
            1 -> q.isIncludedInPractice()
            2 -> q.isIncludedInFinal()
            3 -> q.parsedMode == TestMode.REEXAM
            else -> true
          }
          val textMatch = searchLower.isBlank() ||
            q.questionText.lowercase().contains(searchLower) ||
            q.courseCode.lowercase().contains(searchLower)
          courseMatch && modeMatch && textMatch
        }

        if (filteredQuestions.isEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = if (courses.isEmpty()) {
                  "Create a course first before adding Practice or Final MCQ questions."
                } else {
                  "No MCQ questions matching this filter. Tap '+ Add Question' to build Practice, Final & Reexam exams."
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(filteredQuestions, key = { "q_${it.id}" }) { q ->
            TestQuestionAdminCard(
              question = q,
              onToggleFinal = { checked -> onToggleQuestionFinal(q, checked) },
              onDelete = { onDeleteQuestion(q) },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestQuestionAdminCard(
  question: TestQuestion,
  onToggleFinal: (Boolean) -> Unit,
  onDelete: () -> Unit,
) {
  val inPractice = question.isIncludedInPractice()
  val inFinal = question.isIncludedInFinal()
  val optionLabels = listOf("A", "B", "C", "D")

  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("question_card_${question.id}"),
    accentColor = if (inFinal) CobaltPrimary else StatusWarningAmber,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        FlowRow(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (inPractice) {
            Surface(color = StatusWarningBg, shape = RoundedCornerShape(6.dp)) {
              Text(
                text = "Practice",
                color = StatusWarningAmber,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          if (inFinal) {
            Surface(color = CobaltContainer, shape = RoundedCornerShape(6.dp)) {
              Text(
                text = "Final Exam",
                color = CobaltPrimary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          if (question.parsedMode == TestMode.REEXAM) {
            Surface(color = StatusExpiredBg, shape = RoundedCornerShape(6.dp)) {
              Text(
                text = "Reexam",
                color = StatusExpiredCrimson,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = question.courseCode,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_question_${question.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete question",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }

      Text(
        text = question.questionText,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        question.options.forEachIndexed { idx, opt ->
          val isCorrect = idx == question.correctOptionIndex
          Surface(
            color = if (isCorrect) StatusActiveBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "${optionLabels.getOrElse(idx) { "${idx + 1}" }}. $opt" + if (isCorrect) "  ✓ Correct" else "",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
              color = if (isCorrect) StatusActiveEmerald else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Added by ${question.createdByName}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Include in Final",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = CobaltPrimary,
          )
          Switch(
            checked = inFinal,
            onCheckedChange = onToggleFinal,
            modifier = Modifier.testTag("question_final_switch_${question.id}"),
          )
        }
      }
    }
  }
}
