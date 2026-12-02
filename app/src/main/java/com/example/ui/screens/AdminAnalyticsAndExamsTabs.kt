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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.ActivityLog
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.StaffMember
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.TestResult
import com.example.data.model.UiState
import com.example.data.repository.GitHubReleaseFetchState
import com.example.data.repository.GitHubReleaseInfo
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.SecondaryScrollableTabRow
import com.example.ui.components.AccentRailCard
import com.example.ui.components.ActivityLogSkeleton
import com.example.ui.components.AdaptiveActionPair
import com.example.ui.components.AppUpdateLinkNormalizer
import com.example.ui.components.BentoMetricCard
import com.example.ui.components.CategorizedOptionItem
import com.example.ui.components.CategorizedOptionsSection
import com.example.ui.components.DesignerSymbolButton
import com.example.ui.components.GlassCard
import com.example.ui.components.IconBadgeStyle
import com.example.ui.components.InitialsMonogram
import com.example.ui.components.McqQuestionListSkeleton
import com.example.ui.components.McqStudentPreviewDialog
import com.example.ui.components.OutlinedEditorialCard
import com.example.ui.components.PortalActionIconPill
import com.example.ui.components.PortalCategoryTabItem
import com.example.ui.components.PortalCategoryTabStrip
import com.example.ui.components.PortalExportHelper
import com.example.ui.components.PortalFormatters
import com.example.ui.components.PortalOutlinedActionButton
import com.example.ui.components.PortalPrimaryButton
import com.example.ui.components.PortalSoftActionButton
import com.example.ui.components.RingBreakdownSlice
import com.example.ui.components.RoleDirectoryBanner
import com.example.ui.components.SegmentedRadialRingChart
import com.example.ui.components.StaffListSkeleton
import com.example.ui.components.StudentListSkeleton
import com.example.ui.components.StylishIconBadge
import com.example.ui.components.TonalInsetCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import com.example.ui.components.WelcomeAchievementBanner
import com.example.ui.components.bounceClick
import com.example.ui.components.currentPortalLayoutMetrics
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAnalyticsAndResultsTab(
  isSuperAdmin: Boolean,
  actorName: String,
  students: List<StudentRecord>,
  courses: List<Course>,
  testResultsState: UiState<List<TestResult>>,
  activityLogsState: UiState<List<ActivityLog>> = UiState.Success(emptyList()),
  onGrantReexamForStudent: (StudentRecord) -> Unit,
  onNavigateToTab: (Int) -> Unit = {},
  onOpenCreateCourse: () -> Unit = {},
  onOpenAddStudent: () -> Unit = {},
  onOpenAddQuestion: () -> Unit = {},
  onOpenBulkUploadMcqs: () -> Unit = {},
  onOpenLaunchUpdate: () -> Unit = {},
) {
  val tokens = LocalPortalGlassTokens.current
  val now = System.currentTimeMillis()
  val activeStudentsCount = students.count { it.active && !it.isLicenseExpired(now) }
  val expiredOrInactiveCount = students.count { !it.active || it.isLicenseExpired(now) }
  val totalMaterialsCount = courses.sumOf { it.materialCount }

  val results = (testResultsState as? UiState.Success)?.data.orEmpty()
  val logs = (activityLogsState as? UiState.Success)?.data.orEmpty()
  val avgScore = if (results.isEmpty()) 0 else (results.sumOf { it.scorePercent } / results.size)
  val passedCount = results.count { it.passed }
  val passRate = if (results.isEmpty()) 0 else ((passedCount * 100) / results.size)
  val totalActiveMinutes = results.sumOf { it.durationSeconds.coerceAtLeast(0L) } / 60L
  val activeTimeLabel = when {
    totalActiveMinutes >= 60L -> "${totalActiveMinutes / 60L}h ${totalActiveMinutes % 60L}m"
    totalActiveMinutes > 0L -> "${totalActiveMinutes}m"
    else -> "${logs.size} logs"
  }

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

  val layoutMetrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_analytics_lazy_list"),
    contentPadding = layoutMetrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Vibrant Role-Coded Greeting Hero (Playfair Display)
    item {
      WelcomeAchievementBanner(
        userName = actorName,
        roleLabel = if (isSuperAdmin) "Super Admin" else "Staff Faculty",
      )
    }

    // 2. Clean Dashboard Section Header + 1-Tap Analytics Studio Shortcut
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (isSuperAdmin) "Dashboard" else "Staff Dashboard",
          style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Surface(
          onClick = { onNavigateToTab(5) },
          shape = RoundedCornerShape(50),
          color = tokens.roseBg,
          border = BorderStroke(1.dp, tokens.roseAccent.copy(alpha = 0.30f)),
          modifier = Modifier.testTag("open_analytics_tab_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Analytics,
              contentDescription = null,
              tint = tokens.roseAccent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Analytics",
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
              color = tokens.roseAccent,
              maxLines = 1,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = "Open Analytics & Charts",
              tint = tokens.roseAccent,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }
    }

    // 3. 4 Vibrant Multi-Color Bento KPI Cards (Violet, Emerald, Rose, Amber)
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
            title = "Students",
            value = students.size.toString(),
            icon = Icons.Filled.School,
            accentColor = tokens.primaryAccent,
            modifier = Modifier.weight(1f),
          )
          AnalyticsStatCard(
            title = "Active Licenses",
            value = activeStudentsCount.toString(),
            icon = Icons.Filled.CheckCircle,
            accentColor = tokens.successText,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AnalyticsStatCard(
            title = "Inactive",
            value = expiredOrInactiveCount.toString(),
            icon = Icons.Filled.WarningAmber,
            accentColor = tokens.roseAccent,
            modifier = Modifier.weight(1f),
          )
          AnalyticsStatCard(
            title = "Avg Score",
            value = "${avgScore}%",
            icon = Icons.Filled.Assessment,
            accentColor = tokens.amberAccent,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 4. Compact Colorful Live Pulse Card -> Opens Full Analytics Studio (Tab 5)
    item {
      val pulseBg = if (tokens.isDark) {
        lerp(MaterialTheme.colorScheme.surfaceContainer, tokens.tealAccent, 0.08f)
      } else {
        lerp(Color.White, tokens.tealAccent, 0.05f)
      }
      Surface(
        onClick = { onNavigateToTab(5) },
        shape = RoundedCornerShape(18.dp),
        color = pulseBg,
        border = BorderStroke(1.dp, tokens.tealAccent.copy(alpha = if (tokens.isDark) 0.32f else 0.22f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("dashboard_analytics_banner_card"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(layoutMetrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(tokens.tealBg),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Bolt,
                  contentDescription = null,
                  tint = tokens.tealAccent,
                  modifier = Modifier.size(18.dp),
                )
              }
              Text(
                text = "Live Activity & Charts",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "View All →",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
              color = tokens.tealAccent,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DashboardMiniMetric(
              label = "Active Time",
              value = activeTimeLabel,
              accentColor = tokens.cyanAccent,
              containerColor = tokens.cyanBg,
              modifier = Modifier.weight(1f),
            )
            DashboardMiniMetric(
              label = "Pass Rate",
              value = "$passRate%",
              accentColor = tokens.successText,
              containerColor = tokens.successBg,
              modifier = Modifier.weight(1f),
            )
            DashboardMiniMetric(
              label = "Library",
              value = "$totalMaterialsCount files",
              accentColor = tokens.fuchsiaAccent,
              containerColor = tokens.fuchsiaBg,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // 5. Recent Exam Results (Search + Filter Chips + Colorful Split-Rail Result Cards)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Recent Exam Results",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Surface(
            color = tokens.amberBg,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = "${filteredResults.size}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              fontWeight = FontWeight.Bold,
              color = tokens.amberAccent,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            )
          }
        }
        OutlinedTextField(
          value = resultSearch,
          onValueChange = { resultSearch = it },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = tokens.tealAccent,
            )
          },
          label = { Text("Search student, roll no, or course") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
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
              label = {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium.copy(fontFamily = NunitoFontFamily),
                )
              },
            )
          }
        }
      }
    }

    when (testResultsState) {
      UiState.Loading -> {
        item {
          StudentListSkeleton(count = 2)
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(testResultsState.message) }
      }
      is UiState.Success -> {
        if (filteredResults.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No test submissions matching this filter.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
  }
}

@Composable
private fun DashboardMiniMetric(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
  Surface(
    modifier = modifier,
    color = containerColor,
    contentColor = accentColor,
    shape = RoundedCornerShape(12.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
        fontWeight = FontWeight.ExtraBold,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
        color = accentColor.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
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
  val context = LocalContext.current
  val tokens = LocalPortalGlassTokens.current
  val statusBg = if (result.passed) tokens.successBg else tokens.dangerBg
  val statusFg = if (result.passed) tokens.successText else tokens.dangerText
  val minutes = result.durationSeconds / 60L
  val secs = result.durationSeconds % 60L
  val durationText = if (minutes > 0L) "${minutes}m ${secs}s" else "${secs}s"
  val reviews = remember(result.questionReviews) { result.parsedReviews() }
  var expandedBreakdown by remember(result.id) { mutableStateOf(false) }

  val metrics = currentPortalLayoutMetrics()
  AccentRailCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("test_result_${result.id}"),
    accentColor = statusFg,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(metrics.cardPadding),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val scorePill: @Composable () -> Unit = {
        Surface(color = statusBg, shape = RoundedCornerShape(50)) {
          Text(
            text = "${result.scorePercent}% • ${if (result.passed) "PASSED" else "LOW SCORE"}",
            color = statusFg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
      if (metrics.preferWrappedHeaders) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = result.studentName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${result.enrollmentNumber} • ${result.courseCode} (${result.courseTitle})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          scorePill()
        }
      } else {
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
          scorePill()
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
            color = tokens.primaryAccentBg,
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
                tint = tokens.primaryAccent,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "Auto-Validated",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primaryAccent,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
        if (result.timedOut) {
          Surface(
            color = tokens.warningBg,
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
                tint = tokens.warningText,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "Timed Out",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.warningText,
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

      // Actions: Symbol-driven Share Report Card + Reexamination trigger
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DesignerSymbolButton(
          icon = Icons.Filled.Share,
          contentDescription = "Share report card for ${result.studentName}",
          onClick = { PortalExportHelper.shareTestResultReportCard(context, result) },
          accentColor = tokens.primaryAccent,
          modifier = Modifier.testTag("share_result_${result.id}"),
        )

        if (!result.passed && matchedStudent != null && matchedStudent.active) {
          if (matchedStudent.reexamEnabled) {
            Surface(
              color = tokens.successBg,
              shape = RoundedCornerShape(12.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = tokens.successText,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Reexam Active",
                  color = tokens.successText,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          } else if (onGrantReexam != null) {
            DesignerSymbolButton(
              icon = Icons.Filled.Replay,
              contentDescription = "Conduct reexamination for ${result.studentName}",
              onClick = onGrantReexam,
              accentColor = tokens.dangerText,
              filled = true,
              modifier = Modifier.testTag("grant_reexam_result_${result.id}"),
            )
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
                "OK" -> Triple(tokens.successBg, tokens.successText, Icons.Filled.CheckCircle)
                "WRONG" -> Triple(tokens.dangerBg, tokens.dangerText, Icons.Filled.Cancel)
                else -> Triple(tokens.warningBg, tokens.warningText, Icons.Filled.WarningAmber)
              }
              Surface(
                color = bg,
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
  BentoMetricCard(
    title = title,
    value = value,
    icon = icon,
    accentColor = accentColor,
    modifier = modifier,
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityLogCard(log: ActivityLog) {
  val tokens = LocalPortalGlassTokens.current
  val actionUpper = log.action.uppercase()
  val logAccent = when {
    actionUpper.contains("DELETE") || actionUpper.contains("DEACTIVATE") -> tokens.dangerText
    actionUpper.contains("UPDATE") || actionUpper.contains("SYNC") -> tokens.successText
    actionUpper.contains("TEST") || actionUpper.contains("MCQ") || actionUpper.contains("EXAM") -> tokens.warningText
    else -> tokens.primaryAccent
  }
  TonalInsetCard(
    modifier = Modifier.fillMaxWidth(),
    accentColor = logAccent,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      StylishIconBadge(
        icon = Icons.Filled.History,
        contentDescription = null,
        accentColor = logAccent,
        style = IconBadgeStyle.OUTLINED_GEM,
        size = 36.dp,
        iconSize = 18.dp,
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(
            color = logAccent.copy(alpha = if (tokens.isDark) 0.22f else 0.12f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = log.action,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = logAccent,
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
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminActivityLogsTab(
  activityLogsState: UiState<List<ActivityLog>>,
) {
  val tokens = LocalPortalGlassTokens.current
  var logSearch by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableIntStateOf(0) } // 0=All, 1=Exams & MCQs, 2=Students, 3=Courses, 4=Sync & Updates

  val allLogs = (activityLogsState as? UiState.Success)?.data.orEmpty()
  val filteredLogs = remember(allLogs, logSearch, selectedCategory) {
    val q = logSearch.trim().lowercase()
    allLogs.filter { log ->
      val actionUpper = log.action.uppercase()
      val catMatch = when (selectedCategory) {
        1 -> actionUpper.contains("TEST") || actionUpper.contains("MCQ") || actionUpper.contains("QUESTION") || actionUpper.contains("EXAM")
        2 -> actionUpper.contains("STUDENT") || actionUpper.contains("LICENSE")
        3 -> actionUpper.contains("COURSE") || actionUpper.contains("MATERIAL")
        4 -> actionUpper.contains("UPDATE") || actionUpper.contains("SHEET") || actionUpper.contains("SYNC") || actionUpper.contains("STAFF")
        else -> true
      }
      val queryMatch = q.isBlank() ||
        log.action.lowercase().contains(q) ||
        log.details.lowercase().contains(q) ||
        log.actorName.lowercase().contains(q) ||
        log.actorEmail.lowercase().contains(q)
      catMatch && queryMatch
    }
  }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_activity_logs_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StylishIconBadge(
            icon = Icons.Filled.History,
            contentDescription = null,
            accentColor = tokens.primaryAccent,
            size = 36.dp,
            iconSize = 18.dp,
          )
          Text(
            text = "Activity Logs",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = tokens.primaryAccentBg,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "${filteredLogs.size}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tokens.primaryAccent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = logSearch,
          onValueChange = { logSearch = it },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          label = { Text("Search logs by user, action, or details") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_logs_search_input"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("All", "Exams & MCQs", "Students", "Courses", "Sync & Updates").forEachIndexed { idx, label ->
            FilterChip(
              selected = selectedCategory == idx,
              onClick = { selectedCategory = idx },
              label = { Text(label) },
              modifier = Modifier.testTag("log_filter_chip_$idx"),
            )
          }
        }
      }
    }

    when (activityLogsState) {
      UiState.Loading -> {
        item {
          ActivityLogSkeleton(count = 4)
        }
      }
      is UiState.Error -> {
        item { ErrorBannerCard(activityLogsState.message) }
      }
      is UiState.Success -> {
        if (filteredLogs.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = if (allLogs.isEmpty()) {
                  "No activity recorded yet."
                } else {
                  "No activity logs matching your current filter."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(filteredLogs, key = { it.id }) { log ->
            ActivityLogCard(log = log)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLogsAndSyncHubTab(
  isSuperAdmin: Boolean,
  activityLogsState: UiState<List<ActivityLog>>,
  syncedSheetUrl: String?,
  syncedSheetAtMillis: Long?,
  onSyncGoogleSheet: () -> Unit,
  onExportCsvSheet: () -> Unit,
  onOpenGoogleSheet: (String) -> Unit,
  appUpdateRelease: AppUpdateRelease? = null,
  currentVersionCode: Int = BuildConfig.VERSION_CODE,
  currentVersionName: String = BuildConfig.VERSION_NAME,
  onLaunchAppUpdateClick: () -> Unit = {},
  onToggleAppUpdateActive: (Boolean) -> Unit = {},
  onInstallAppUpdate: (String) -> Unit = {},
  onCheckAppUpdates: () -> Unit = {},
  onPreviewUpdateAlert: () -> Unit = {},
  githubRepoSlug: String = "",
  githubReleaseState: GitHubReleaseFetchState = GitHubReleaseFetchState.Idle,
  onSyncGitHubRepo: (String) -> Unit = {},
  onBroadcastGitHubRelease: (GitHubReleaseInfo) -> Unit = {},
  onInstallGitHubRelease: (GitHubReleaseInfo) -> Unit = {},
  onWorkflowCommandCopied: (String) -> Unit = {},
  initialSubTab: Int = 0,
) {
  var selectedSubTab by remember { mutableIntStateOf(initialSubTab.coerceIn(0, 1)) }
  val tokens = LocalPortalGlassTokens.current

  val metrics = currentPortalLayoutMetrics()
  val hubTabs = remember {
    listOf(
      PortalCategoryTabItem("0", "Logs", Icons.Filled.History, testTag = "admin_subtab_activity_logs"),
      PortalCategoryTabItem("1", "Sheets", Icons.Filled.TableChart, testTag = "admin_subtab_sheet_updates"),
    )
  }
  Column(modifier = Modifier.fillMaxSize()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
    ) {
      PortalCategoryTabStrip(
        tabs = hubTabs,
        selectedKey = selectedSubTab.toString(),
        onSelect = { selectedSubTab = (it.toIntOrNull() ?: 0).coerceIn(0, 1) },
      )
    }

    when (selectedSubTab) {
      0 -> AdminActivityLogsTab(activityLogsState = activityLogsState)
      else -> AdminGoogleSheetTab(
        isSuperAdmin = isSuperAdmin,
        syncedSheetUrl = syncedSheetUrl,
        syncedSheetAtMillis = syncedSheetAtMillis,
        onSyncGoogleSheet = onSyncGoogleSheet,
        onExportCsvSheet = onExportCsvSheet,
        onOpenGoogleSheet = onOpenGoogleSheet,
        appUpdateRelease = appUpdateRelease,
        currentVersionCode = currentVersionCode,
        currentVersionName = currentVersionName,
        onLaunchAppUpdateClick = onLaunchAppUpdateClick,
        onToggleAppUpdateActive = onToggleAppUpdateActive,
        onInstallAppUpdate = onInstallAppUpdate,
        onCheckAppUpdates = onCheckAppUpdates,
        onPreviewUpdateAlert = onPreviewUpdateAlert,
        showUpdateSection = false,
        showSheetSection = true,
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
  onEditQuestion: (TestQuestion) -> Unit = {},
  onDuplicateQuestion: (TestQuestion) -> Unit = {},
  onExportMcqBank: (List<TestQuestion>, String) -> Unit = { _, _ -> },
) {
  val tokens = LocalPortalGlassTokens.current
  var selectedSectionCategory by remember { mutableStateOf("all") }
  var selectedCourseFilter by remember { mutableStateOf("ALL") }
  var selectedModeFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Practice, 2=Final, 3=Reexam
  var questionSearch by remember { mutableStateOf("") }
  var previewingQuestion by remember { mutableStateOf<Pair<Int, TestQuestion>?>(null) }

  val allQuestions = (testQuestionsState as? UiState.Success)?.data.orEmpty()
  val staffCount = (staffState as? UiState.Success)?.data?.size ?: 0
  val liveTotalQuestions = allQuestions.size
  val livePracticeQuestions = allQuestions.count { it.isIncludedInPractice() }
  val liveFinalQuestions = allQuestions.count { it.isIncludedInFinal() }
  val liveCountsByCourse = remember(allQuestions) {
    allQuestions.groupBy { it.courseId }.mapValues { (_, list) ->
      Triple(list.size, list.count { it.isIncludedInPractice() }, list.count { it.isIncludedInFinal() })
    }
  }

  val sectionCategoryTabs = remember(isSuperAdmin, liveTotalQuestions, staffCount) {
    if (isSuperAdmin) {
      listOf(
        PortalCategoryTabItem("all", "All", Icons.Filled.Dashboard, testTag = "exams_cat_all"),
        PortalCategoryTabItem("mcqs", "MCQs", Icons.Filled.Quiz, badgeCount = liveTotalQuestions, testTag = "exams_cat_mcqs"),
        PortalCategoryTabItem("staff", "Staff", Icons.Filled.Badge, badgeCount = staffCount, testTag = "exams_cat_staff"),
      )
    } else {
      emptyList()
    }
  }

  val searchLower = questionSearch.trim().lowercase()
  val filteredQuestions = remember(allQuestions, selectedCourseFilter, selectedModeFilter, searchLower) {
    allQuestions.filter { q ->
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
  }

  previewingQuestion?.let { (qNum, q) ->
    McqStudentPreviewDialog(
      questionNumber = qNum,
      question = q,
      onDismiss = { previewingQuestion = null },
    )
  }

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_exams_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = courses.isNotEmpty()),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (sectionCategoryTabs.isNotEmpty()) {
      item {
        PortalCategoryTabStrip(
          tabs = sectionCategoryTabs,
          selectedKey = selectedSectionCategory,
          onSelect = { selectedSectionCategory = it },
          modifier = Modifier.testTag("admin_exams_category_tabs"),
        )
      }
    }

    if (isSuperAdmin && (selectedSectionCategory == "all" || selectedSectionCategory == "staff")) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StylishIconBadge(
              icon = Icons.Filled.Badge,
              contentDescription = null,
              accentColor = tokens.primaryAccent,
              style = IconBadgeStyle.GRADIENT_SQUIRCLE,
              size = 36.dp,
              iconSize = 19.dp,
            )
            Text(
              text = "Institute Staff",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          PortalPrimaryButton(
            onClick = onAddStaffClick,
            modifier = Modifier.testTag("add_staff_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Staff", fontWeight = FontWeight.Bold)
          }
        }
      }

      when (staffState) {
        UiState.Loading -> {
          item {
            StaffListSkeleton(count = 2)
          }
        }
        is UiState.Error -> {
          item { ErrorBannerCard(staffState.message) }
        }
        is UiState.Success -> {
          val staffList = staffState.data
          if (staffList.isEmpty()) {
            item {
              TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "No staff accounts created yet. Tap 'Add Staff' to authorize faculty members via their Google email.",
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          } else {
            items(staffList, key = { "staff_${it.id}" }) { member ->
              OutlinedEditorialCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (member.active) tokens.successText else tokens.dangerText,
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(metrics.cardPadding),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  InitialsMonogram(name = member.fullName, size = 44.dp)
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = member.fullName,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${member.designation} • ${member.department}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = member.email,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Switch(
                    checked = member.active,
                    onCheckedChange = { onToggleStaffActive(member, it) },
                  )
                  Spacer(Modifier.width(4.dp))
                  PortalActionIconPill(
                    icon = Icons.Filled.DeleteOutline,
                    contentDescription = "Remove staff ${member.fullName}",
                    onClick = { onDeleteStaff(member) },
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(6.dp)) }
    }

    if (selectedSectionCategory == "all" || selectedSectionCategory == "mcqs") {

    // MCQ Question Bank Section (Available to both Super Admin & Staff)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StylishIconBadge(
              icon = Icons.Filled.Quiz,
              contentDescription = null,
              accentColor = tokens.primaryAccent,
              size = 36.dp,
              iconSize = 19.dp,
            )
            Text(
              text = "MCQ Question Bank",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Surface(
            color = tokens.primaryAccentBg,
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("mcq_bank_count_summary"),
          ) {
            Text(
              text = "$liveTotalQuestions Qs • P:$livePracticeQuestions / F:$liveFinalQuestions",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = tokens.primaryAccent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        if (courses.isEmpty()) {
          Surface(
            color = tokens.warningBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Create at least one course in the Courses tab first to add or bulk upload MCQs.",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = tokens.warningText,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DesignerSymbolButton(
            icon = Icons.Filled.Add,
            contentDescription = "Add manual MCQ question",
            onClick = onAddQuestionClick,
            enabled = courses.isNotEmpty(),
            accentColor = tokens.primaryAccent,
            filled = true,
            modifier = Modifier.testTag("add_question_button"),
          )
          DesignerSymbolButton(
            icon = Icons.Filled.UploadFile,
            contentDescription = "Bulk upload MCQ questions",
            onClick = onBulkUploadQuestionsClick,
            enabled = courses.isNotEmpty(),
            accentColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.testTag("bulk_upload_questions_button"),
          )
          DesignerSymbolButton(
            icon = Icons.Filled.Checklist,
            contentDescription = "Select Final exam questions",
            onClick = onSelectFinalQuestionsClick,
            enabled = courses.isNotEmpty(),
            accentColor = tokens.successText,
            modifier = Modifier.testTag("select_final_questions_button"),
          )
          if (filteredQuestions.isNotEmpty()) {
            DesignerSymbolButton(
              icon = Icons.Filled.CloudDownload,
              contentDescription = "Export ${filteredQuestions.size} MCQs to CSV",
              onClick = {
                val courseLabel = courses.firstOrNull { it.id == selectedCourseFilter }?.code ?: "All_Courses"
                onExportMcqBank(filteredQuestions, courseLabel)
              },
              accentColor = tokens.primaryAccent,
              badgeText = "${filteredQuestions.size}",
              modifier = Modifier.testTag("export_mcq_bank_button"),
            )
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
              label = { Text("All Courses ($liveTotalQuestions Qs)") },
            )
            courses.forEach { course ->
              val live = liveCountsByCourse[course.id]
              val pCount = live?.second?.toLong() ?: course.practiceQuestionCount
              val fCount = live?.third?.toLong() ?: course.finalQuestionCount
              val tCount = live?.first ?: maxOf(pCount, fCount).toInt()
              FilterChip(
                selected = selectedCourseFilter == course.id,
                onClick = { selectedCourseFilter = course.id },
                label = { Text("${course.code} • $tCount Qs (P:$pCount / F:$fCount)") },
              )
            }
          }
        }
      }
    }

      when (testQuestionsState) {
        UiState.Loading -> {
          item {
            McqQuestionListSkeleton(count = 3)
          }
        }
        is UiState.Error -> {
          item { ErrorBannerCard(testQuestionsState.message) }
        }
        is UiState.Success -> {
          if (filteredQuestions.isEmpty()) {
            item {
              TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = if (courses.isEmpty()) {
                    "Create a course first before adding Practice or Final MCQ questions."
                  } else {
                    "No MCQ questions matching this filter. Tap '+ Add Manual MCQ' or 'Bulk Upload MCQs' to build Practice, Final & Reexam exams."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          } else {
            item {
              Text(
                text = "Showing ${filteredQuestions.size} of $liveTotalQuestions Question(s)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("filtered_question_count_label"),
              )
            }
            itemsIndexed(filteredQuestions, key = { _, q -> "q_${q.id}" }) { index, q ->
              val questionNum = index + 1
              TestQuestionAdminCard(
                questionNumber = questionNum,
                question = q,
                onToggleFinal = { checked -> onToggleQuestionFinal(q, checked) },
                onPreview = { previewingQuestion = questionNum to q },
                onEdit = { onEditQuestion(q) },
                onDuplicate = { onDuplicateQuestion(q) },
                onDelete = { onDeleteQuestion(q) },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestQuestionAdminCard(
  questionNumber: Int,
  question: TestQuestion,
  onToggleFinal: (Boolean) -> Unit,
  onPreview: () -> Unit,
  onEdit: () -> Unit,
  onDuplicate: () -> Unit,
  onDelete: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val inPractice = question.isIncludedInPractice()
  val inFinal = question.isIncludedInFinal()
  val optionLabels = listOf("A", "B", "C", "D")

  val metrics = currentPortalLayoutMetrics()
  OutlinedEditorialCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("question_card_${question.id}"),
    accentColor = if (inFinal) tokens.primaryAccent else tokens.warningText,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(metrics.cardPadding),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Full-width badge strip so badges never crush against action icons on 320dp/large font
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        // Prominent Question Number Badge (Q1, Q2, Q3...)
        Surface(
          color = tokens.primaryButtonBg,
          contentColor = Color.White,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.testTag("question_number_badge_$questionNumber"),
        ) {
          Text(
            text = "Q$questionNumber",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        if (inPractice) {
          Surface(color = tokens.warningBg, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = "Practice",
              color = tokens.warningText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        if (inFinal) {
          Surface(color = tokens.primaryAccentBg, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = "Final Exam",
              color = tokens.primaryAccent,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        if (question.parsedMode == TestMode.REEXAM) {
          Surface(color = tokens.dangerBg, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = "Reexam",
              color = tokens.dangerText,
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

      Text(
        text = "Q$questionNumber. ${question.questionText}",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        question.options.forEachIndexed { idx, opt ->
          val isCorrect = idx == question.correctOptionIndex
          Surface(
            color = if (isCorrect) tokens.successBg else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (isCorrect) tokens.successText else MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "${optionLabels.getOrElse(idx) { "${idx + 1}" }}. $opt" + if (isCorrect) "  ✓ Correct" else "",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
              color = if (isCorrect) tokens.successText else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
          }
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Stylish icon action pills (48dp touch targets, never cramped)
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PortalActionIconPill(
            icon = Icons.Filled.Visibility,
            contentDescription = "Preview question Q$questionNumber",
            onClick = onPreview,
            tint = tokens.primaryAccent,
            modifier = Modifier.testTag("preview_question_${question.id}"),
          )
          PortalActionIconPill(
            icon = Icons.Filled.Edit,
            contentDescription = "Edit question Q$questionNumber",
            onClick = onEdit,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("edit_question_${question.id}"),
          )
          PortalActionIconPill(
            icon = Icons.Filled.ContentCopy,
            contentDescription = "Duplicate question Q$questionNumber",
            onClick = onDuplicate,
            tint = tokens.warningText,
            modifier = Modifier.testTag("duplicate_question_${question.id}"),
          )
          PortalActionIconPill(
            icon = Icons.Filled.DeleteOutline,
            contentDescription = "Delete question Q$questionNumber",
            onClick = onDelete,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("delete_question_${question.id}"),
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Include in Final",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tokens.primaryAccent,
          )
          Switch(
            checked = inFinal,
            onCheckedChange = onToggleFinal,
            modifier = Modifier.testTag("question_final_switch_${question.id}"),
          )
        }
      }
      Text(
        text = "Added by ${question.createdByName}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun AdminGoogleSheetTab(
  isSuperAdmin: Boolean,
  syncedSheetUrl: String?,
  syncedSheetAtMillis: Long?,
  onSyncGoogleSheet: () -> Unit,
  onExportCsvSheet: () -> Unit,
  onOpenGoogleSheet: (String) -> Unit,
  appUpdateRelease: AppUpdateRelease? = null,
  currentVersionCode: Int = BuildConfig.VERSION_CODE,
  currentVersionName: String = BuildConfig.VERSION_NAME,
  onLaunchAppUpdateClick: () -> Unit = {},
  onToggleAppUpdateActive: (Boolean) -> Unit = {},
  onInstallAppUpdate: (String) -> Unit = {},
  onCheckAppUpdates: () -> Unit = {},
  onPreviewUpdateAlert: () -> Unit = {},
  githubRepoSlug: String = "",
  githubReleaseState: GitHubReleaseFetchState = GitHubReleaseFetchState.Idle,
  onSyncGitHubRepo: (String) -> Unit = {},
  onBroadcastGitHubRelease: (GitHubReleaseInfo) -> Unit = {},
  onInstallGitHubRelease: (GitHubReleaseInfo) -> Unit = {},
  onWorkflowCommandCopied: (String) -> Unit = {},
  showUpdateSection: Boolean = true,
  showSheetSection: Boolean = true,
) {
  val tokens = LocalPortalGlassTokens.current
  val isNewerAvailable = appUpdateRelease?.isUpdateAvailable(currentVersionCode) == true

  val metrics = currentPortalLayoutMetrics()
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_googlesheet_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Text(
        text = when {
          showUpdateSection && !showSheetSection -> "App Updates"
          showSheetSection && !showUpdateSection -> "Google Sheets & CSV"
          else -> "App Updates & Sync"
        },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )
    }

    if (showUpdateSection) {
      // In-App Update Manager / Status Card
      item {
      OutlinedEditorialCard(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("app_update_manager_card"),
        accentColor = if (isNewerAvailable) tokens.successText else tokens.primaryAccent,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(
              horizontal = metrics.cardPadding,
              vertical = if (metrics.isVeryCompactWidth) 10.dp else 14.dp,
            ),
          verticalArrangement = Arrangement.spacedBy(if (metrics.isVeryCompactWidth) 8.dp else 12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StylishIconBadge(
                icon = if (isSuperAdmin) Icons.Filled.RocketLaunch else Icons.Filled.SystemUpdate,
                contentDescription = null,
                accentColor = if (isNewerAvailable) tokens.successText else tokens.primaryAccent,
                style = IconBadgeStyle.GRADIENT_SQUIRCLE,
                size = 40.dp,
                iconSize = 20.dp,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isSuperAdmin) "In-App Update Launcher" else "App Version & Updates",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Installed: v$currentVersionName (Build $currentVersionCode)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            val badgeBg = when {
              appUpdateRelease != null && appUpdateRelease.active -> tokens.successBg
              appUpdateRelease != null && !appUpdateRelease.active -> tokens.warningBg
              else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val badgeFg = when {
              appUpdateRelease != null && appUpdateRelease.active -> tokens.successText
              appUpdateRelease != null && !appUpdateRelease.active -> tokens.warningText
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val badgeText = when {
              appUpdateRelease == null -> "No Release"
              appUpdateRelease.active -> "Live v${appUpdateRelease.versionName}"
              else -> "Paused"
            }
            Surface(color = badgeBg, shape = RoundedCornerShape(12.dp)) {
              Text(
                text = badgeText,
                color = badgeFg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          if (appUpdateRelease != null) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurface,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(if (metrics.isVeryCompactWidth) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = appUpdateRelease.releaseTitle.ifBlank { "Version ${appUpdateRelease.versionName}" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                  )
                  Surface(
                    color = if (appUpdateRelease.mandatory) tokens.dangerBg else tokens.primaryAccentBg,
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      text = if (appUpdateRelease.mandatory) "Mandatory" else "Optional",
                      color = if (appUpdateRelease.mandatory) tokens.dangerText else tokens.primaryAccent,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = "Target Build: v${appUpdateRelease.versionName} (Code ${appUpdateRelease.versionCode}) • ${AppUpdateLinkNormalizer.detectSourceLabel(appUpdateRelease.downloadUrl)}" +
                    if (appUpdateRelease.publishedAtMillis > 0L) " • ${PortalFormatters.formatDate(appUpdateRelease.publishedAtMillis)}" else "",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (appUpdateRelease.releaseNotes.isNotBlank()) {
                  Text(
                    text = appUpdateRelease.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          } else {
            Text(
              text = if (isSuperAdmin) {
                "No app update published yet. Sync from GitHub Releases or launch a new HTTPS/Drive APK build."
              } else {
                "Your app is up to date on v$currentVersionName."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (isNewerAvailable && appUpdateRelease != null) {
            Button(
              onClick = { onInstallAppUpdate(appUpdateRelease.downloadUrl) },
              modifier = Modifier
                .fillMaxWidth()
                .bounceClick()
                .testTag("staff_install_update_button"),
              colors = ButtonDefaults.buttonColors(containerColor = tokens.successButtonBg, contentColor = Color.White),
            ) {
              Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Download & Install v${appUpdateRelease.versionName}")
            }
          } else if (appUpdateRelease != null && appUpdateRelease.active) {
            Surface(
              color = tokens.primaryAccentBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Broadcast active for devices below Build ${appUpdateRelease.versionCode}. This device is on Build $currentVersionCode (v$currentVersionName).",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primaryAccent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          if (isSuperAdmin) {
            if (appUpdateRelease != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Broadcast Update Alert",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Show live update banner, notification & install prompt",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = appUpdateRelease.active,
                  onCheckedChange = onToggleAppUpdateActive,
                  modifier = Modifier.testTag("toggle_app_update_active_switch"),
                )
              }
            }

            val hasValidLink = appUpdateRelease != null && appUpdateRelease.downloadUrl.startsWith("https://", ignoreCase = true)
            if (hasValidLink) {
              AdaptiveActionPair(
                spacing = 10.dp,
                primary = { actionModifier ->
                  PortalPrimaryButton(
                    onClick = onLaunchAppUpdateClick,
                    accentColor = tokens.primaryButtonBg,
                    modifier = actionModifier.testTag("launch_app_update_button"),
                  ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Publish New Build", fontWeight = FontWeight.Bold)
                  }
                },
                secondary = { actionModifier ->
                  PortalOutlinedActionButton(
                    onClick = { onInstallAppUpdate(appUpdateRelease!!.downloadUrl) },
                    accentColor = tokens.primaryAccent,
                    modifier = actionModifier.testTag("preview_update_link_button"),
                  ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test Link")
                  }
                },
              )
            } else {
              PortalPrimaryButton(
                onClick = onLaunchAppUpdateClick,
                accentColor = tokens.primaryButtonBg,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("launch_app_update_button"),
              ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (appUpdateRelease == null) "Launch New Version" else "Publish New Build", fontWeight = FontWeight.Bold)
              }
            }

            if (appUpdateRelease != null) {
              AdaptiveActionPair(
                spacing = 10.dp,
                primary = { actionModifier ->
                  PortalOutlinedActionButton(
                    onClick = onCheckAppUpdates,
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = actionModifier.testTag("check_app_update_button"),
                  ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Check Now")
                  }
                },
                secondary = { actionModifier ->
                  PortalSoftActionButton(
                    onClick = onPreviewUpdateAlert,
                    accentColor = tokens.warningText,
                    modifier = actionModifier.testTag("preview_update_alert_button"),
                  ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Alert")
                  }
                },
              )
            } else {
              PortalOutlinedActionButton(
                onClick = onCheckAppUpdates,
                accentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("check_app_update_button"),
              ) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Check Now")
              }
            }
          } else {
            PortalOutlinedActionButton(
              onClick = onCheckAppUpdates,
              accentColor = tokens.primaryAccent,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("check_app_update_button"),
            ) {
              Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Check for Updates Now")
            }
          }

          val apkInviteContext = androidx.compose.ui.platform.LocalContext.current
          val resolvedInviteUrl = remember(appUpdateRelease?.downloadUrl) {
            com.example.ui.components.PortalExportHelper.resolveApkInviteUrl(
              context = apkInviteContext,
              appUpdateRelease = appUpdateRelease,
            )
          }
          var inviteCopied by remember(resolvedInviteUrl) { mutableStateOf(false) }
          if (resolvedInviteUrl.isNotBlank()) {
            val inviteVersion = appUpdateRelease?.versionName?.takeIf { it.isNotBlank() } ?: currentVersionName
            com.example.ui.components.AdaptiveActionPair(
              spacing = 8.dp,
              primary = { actionModifier ->
                PortalOutlinedActionButton(
                  onClick = {
                    com.example.ui.components.PortalExportHelper.shareAppInviteLink(
                      context = apkInviteContext,
                      versionName = inviteVersion,
                      downloadUrl = resolvedInviteUrl,
                    )
                  },
                  accentColor = tokens.tealAccent,
                  modifier = actionModifier.testTag("admin_share_apk_invite_button"),
                ) {
                  Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Invite Share Link", fontWeight = FontWeight.SemiBold)
                }
              },
              secondary = { actionModifier ->
                PortalSoftActionButton(
                  onClick = {
                    if (com.example.ui.components.PortalExportHelper.copyAppInviteLink(apkInviteContext, resolvedInviteUrl)) {
                      inviteCopied = true
                    }
                  },
                  accentColor = if (inviteCopied) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = actionModifier.testTag("admin_copy_apk_invite_button"),
                ) {
                  Icon(
                    imageVector = if (inviteCopied) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (inviteCopied) "Copied!" else "Copy APK Link")
                }
              },
            )
          }
        }
      }
      }
    }

    if (showSheetSection) {
      // Master Google Sheet Sync Card
      item {
      OutlinedEditorialCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = tokens.primaryAccent,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(metrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StylishIconBadge(
                icon = Icons.Filled.TableChart,
                contentDescription = null,
                accentColor = tokens.primaryAccent,
                style = IconBadgeStyle.GRADIENT_SQUIRCLE,
                size = 40.dp,
                iconSize = 20.dp,
              )
              Text(
                text = "Master Google Sheet Roster",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              color = if (!syncedSheetUrl.isNullOrBlank()) tokens.successBg else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(12.dp),
            ) {
              Text(
                text = if (!syncedSheetUrl.isNullOrBlank()) "Synced" else "Not Synced",
                color = if (!syncedSheetUrl.isNullOrBlank()) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          Text(
            text = if (!syncedSheetUrl.isNullOrBlank()) {
              val formattedTime = syncedSheetAtMillis?.let { PortalFormatters.formatDate(it) } ?: "Recently"
              "Last synced at $formattedTime. Tap below to view online or re-sync latest grades."
            } else {
              "No Google Sheet synced yet for this session. Tap sync to push current students, courses, and exam scores."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (!syncedSheetUrl.isNullOrBlank()) {
            PortalSoftActionButton(
              onClick = { onOpenGoogleSheet(syncedSheetUrl) },
              accentColor = tokens.successText,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("open_google_sheet_button"),
            ) {
              Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Open Sheet in Browser")
            }
          }

          AdaptiveActionPair(
            spacing = 10.dp,
            primary = { actionModifier ->
              PortalPrimaryButton(
                onClick = onSyncGoogleSheet,
                accentColor = tokens.primaryButtonBg,
                modifier = actionModifier.testTag("sync_google_sheet_button"),
              ) {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sync Sheet", fontWeight = FontWeight.Bold)
              }
            },
            secondary = { actionModifier ->
              PortalOutlinedActionButton(
                onClick = onExportCsvSheet,
                accentColor = tokens.primaryAccent,
                modifier = actionModifier.testTag("export_csv_sheet_button"),
              ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export CSV")
              }
            },
          )
        }
      }
      }
    }
  }
}

