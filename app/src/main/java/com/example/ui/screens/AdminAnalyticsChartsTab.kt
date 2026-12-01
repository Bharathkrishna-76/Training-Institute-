package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.Course
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestResult
import com.example.data.model.UiState
import com.example.ui.components.DashboardMetricsSkeleton
import com.example.ui.components.OutlinedEditorialCard
import com.example.ui.components.RingBreakdownSlice
import com.example.ui.components.SegmentedRadialRingChart
import com.example.ui.components.currentPortalLayoutMetrics
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private enum class AnalyticsRange(val key: String, val label: String, val days: Long?, val tag: String) {
  WEEK("7d", "7 Days", 7L, "analytics_range_7d"),
  MONTH("30d", "30 Days", 30L, "analytics_range_30d"),
  ALL("all", "All Time", null, "analytics_range_all"),
}

private data class DailyActivityBucket(
  val dayLabel: String,
  val examMinutes: Float,
  val eventCount: Int,
) {
  val activityScore: Float
    get() = examMinutes + (eventCount * 2f)
}

private data class CourseChartMetric(
  val code: String,
  val title: String,
  val attempts: Int,
  val avgScore: Int,
  val passed: Int,
)

private data class ActivityCategoryMetric(
  val label: String,
  val count: Int,
  val color: Color,
  val icon: ImageVector,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAnalyticsChartsTab(
  isSuperAdmin: Boolean,
  students: List<StudentRecord>,
  courses: List<Course>,
  testResultsState: UiState<List<TestResult>>,
  activityLogsState: UiState<List<ActivityLog>>,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  var selectedRangeKey by rememberSaveable { mutableStateOf(AnalyticsRange.ALL.key) }
  val selectedRange = AnalyticsRange.entries.firstOrNull { it.key == selectedRangeKey } ?: AnalyticsRange.ALL

  val now = System.currentTimeMillis()
  val cutoffMillis = selectedRange.days?.let { now - it * 86_400_000L } ?: 0L

  val allResults = (testResultsState as? UiState.Success)?.data.orEmpty()
  val allLogs = (activityLogsState as? UiState.Success)?.data.orEmpty()

  val filteredResults = remember(allResults, cutoffMillis) {
    if (cutoffMillis <= 0L) allResults
    else allResults.filter { res ->
      val ts = res.submittedAtMillis.takeIf { it > 0L } ?: res.createdAt?.toDate()?.time ?: 0L
      ts == 0L || ts >= cutoffMillis
    }
  }
  val filteredLogs = remember(allLogs, cutoffMillis) {
    if (cutoffMillis <= 0L) allLogs
    else allLogs.filter { log ->
      val ts = log.createdAt?.toDate()?.time ?: 0L
      ts == 0L || ts >= cutoffMillis
    }
  }

  val totalExamSeconds = remember(filteredResults) { filteredResults.sumOf { it.durationSeconds.coerceAtLeast(0L) } }
  val avgSessionSeconds = remember(filteredResults, totalExamSeconds) {
    if (filteredResults.isEmpty()) 0L else totalExamSeconds / filteredResults.size
  }
  val avgScore = remember(filteredResults) {
    if (filteredResults.isEmpty()) 0 else filteredResults.sumOf { it.scorePercent } / filteredResults.size
  }
  val passedCount = remember(filteredResults) { filteredResults.count { it.passed } }
  val failedCount = remember(filteredResults, passedCount) { (filteredResults.size - passedCount).coerceAtLeast(0) }
  val passRate = remember(filteredResults, passedCount) {
    if (filteredResults.isEmpty()) 0 else (passedCount * 100) / filteredResults.size
  }
  val practiceCount = remember(filteredResults) { filteredResults.count { it.parsedMode == TestMode.PRACTICE } }
  val finalReexamCount = remember(filteredResults) {
    filteredResults.count { it.parsedMode == TestMode.FINAL || it.parsedMode == TestMode.REEXAM }
  }
  val uniqueActiveLearners = remember(filteredResults, filteredLogs) {
    val ids = mutableSetOf<String>()
    filteredResults.forEach { if (it.studentId.isNotBlank()) ids.add(it.studentId) else if (it.studentName.isNotBlank()) ids.add(it.studentName) }
    filteredLogs.forEach { if (it.actorEmail.isNotBlank()) ids.add(it.actorEmail) }
    ids.size
  }

  // Last 7 days daily active time & portal event buckets
  val dailyBuckets = remember(allResults, allLogs, now) {
    buildLast7DayBuckets(allResults, allLogs, now)
  }

  // Chronological score trend points (up to last 12 attempts)
  val scorePoints = remember(filteredResults) {
    filteredResults
      .sortedBy { it.submittedAtMillis.takeIf { ts -> ts > 0L } ?: it.createdAt?.toDate()?.time ?: 0L }
      .takeLast(12)
      .map { it.scorePercent.coerceIn(0, 100) }
  }

  // Course-wise performance breakdown
  val courseMetrics = remember(filteredResults, courses) {
    filteredResults
      .groupBy { it.courseCode.ifBlank { it.courseId } }
      .entries
      .map { (code, list) ->
        val avg = if (list.isEmpty()) 0 else list.sumOf { it.scorePercent } / list.size
        val passed = list.count { it.passed }
        val title = list.firstOrNull()?.courseTitle?.takeIf { it.isNotBlank() }
          ?: courses.firstOrNull { it.code == code || it.id == code }?.title.orEmpty()
        CourseChartMetric(
          code = code.ifBlank { "CRS" },
          title = title,
          attempts = list.size,
          avgScore = avg,
          passed = passed,
        )
      }
      .sortedByDescending { it.avgScore }
  }

  // Student license health breakdown
  val activeHealthyCount = remember(students, now) {
    students.count { it.active && !it.isLicenseExpired(now) && it.daysRemaining(now) > 14L }
  }
  val expiringSoonCount = remember(students, now) {
    students.count { it.active && !it.isLicenseExpired(now) && it.daysRemaining(now) <= 14L }
  }
  val expiredOrInactiveCount = remember(students, now) {
    students.count { !it.active || it.isLicenseExpired(now) }
  }

  // Activity breakdown from real ActivityLogs
  val activityCategories = remember(filteredLogs, tokens) {
    val logins = filteredLogs.count { it.action.contains("LOGIN", ignoreCase = true) || it.action.contains("SIGN", ignoreCase = true) }
    val materialOpens = filteredLogs.count {
      it.action.contains("MATERIAL", ignoreCase = true) ||
        it.action.contains("NOTE", ignoreCase = true) ||
        it.action.contains("OPEN", ignoreCase = true) ||
        it.action.contains("VIEW", ignoreCase = true)
    }
    val exams = filteredLogs.count {
      it.action.contains("EXAM", ignoreCase = true) ||
        it.action.contains("TEST", ignoreCase = true) ||
        it.action.contains("MCQ", ignoreCase = true) ||
        it.action.contains("REEXAM", ignoreCase = true)
    }
    val management = (filteredLogs.size - logins - materialOpens - exams).coerceAtLeast(0)
    listOf(
      ActivityCategoryMetric("Portal Sign-Ins", logins, tokens.primaryAccent, Icons.Filled.VerifiedUser),
      ActivityCategoryMetric("Notes & PDFs", materialOpens, tokens.tealAccent, Icons.AutoMirrored.Filled.MenuBook),
      ActivityCategoryMetric("Exams & MCQs", exams, tokens.roseAccent, Icons.Filled.Quiz),
      ActivityCategoryMetric("Admin & Sync", management, tokens.amberAccent, Icons.Filled.Bolt),
    )
  }

  val vibrantPalette = listOf(
    tokens.primaryAccent,
    tokens.tealAccent,
    tokens.roseAccent,
    tokens.amberAccent,
    tokens.cyanAccent,
    tokens.successText,
    tokens.fuchsiaAccent,
  )

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_analytics_charts_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Editorial Analytics Header Banner (distinct serif + mono styling)
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (tokens.isDark) 0.16f else 0.24f)),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(
            Brush.linearGradient(
              colors = if (tokens.isDark) {
                listOf(Color(0xFF143D59), Color(0xFF3E1F75), Color(0xFF7D1B58))
              } else {
                listOf(Color(0xFF0284C7), Color(0xFF6346F2), Color(0xFFE11D68))
              },
            )
          )
          .testTag("analytics_studio_header"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (metrics.isVeryCompactWidth) 14.dp else 18.dp, vertical = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color.White.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Analytics,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = if (isSuperAdmin) "Analytics Studio" else "Faculty Insights",
              style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairDisplayFontFamily),
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${students.size} learners • ${courses.size} courses • ${filteredResults.size} exams",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = Color.White.copy(alpha = 0.88f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // 2. Colorful Timeframe Pill Switcher (7D / 30D / All Time)
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (tokens.isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, tokens.glassBorder),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("analytics_timeframe_selector"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AnalyticsRange.entries.forEachIndexed { idx, range ->
            val selected = range == selectedRange
            val pillAccent = when (idx) {
              0 -> tokens.primaryAccent
              1 -> tokens.tealAccent
              else -> tokens.roseAccent
            }
            val bgColor by animateColorAsState(
              targetValue = if (selected) pillAccent else Color.Transparent,
              animationSpec = tween(180),
              label = "range_bg_${range.key}",
            )
            val textColor by animateColorAsState(
              targetValue = if (selected) {
                if (tokens.isDark) Color(0xFF0E1019) else Color.White
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              animationSpec = tween(180),
              label = "range_fg_${range.key}",
            )
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = bgColor,
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { selectedRangeKey = range.key }
                .testTag(range.tag),
            ) {
              Box(
                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = range.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = textColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    if (testResultsState is UiState.Loading || activityLogsState is UiState.Loading) {
      item { DashboardMetricsSkeleton() }
    }

    // 3. 4 Vibrant Pastel/Jewel Highlight Stat Tiles
    item {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AnalyticsHighlightTile(
            label = "Active Time",
            value = formatDurationCompact(totalExamSeconds),
            badge = if (avgSessionSeconds > 0L) "${formatDurationCompact(avgSessionSeconds)}/avg" else "${uniqueActiveLearners} active",
            icon = Icons.Filled.Schedule,
            accentColor = tokens.primaryAccent,
            modifier = Modifier.weight(1f).testTag("analytics_kpi_active_time"),
          )
          AnalyticsHighlightTile(
            label = "Activity Events",
            value = "${filteredLogs.size + filteredResults.size}",
            badge = "${uniqueActiveLearners} users",
            icon = Icons.Filled.Bolt,
            accentColor = tokens.tealAccent,
            modifier = Modifier.weight(1f).testTag("analytics_kpi_events"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AnalyticsHighlightTile(
            label = "Avg Score",
            value = "${avgScore}%",
            badge = "${filteredResults.size} exams",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            accentColor = tokens.roseAccent,
            modifier = Modifier.weight(1f).testTag("analytics_kpi_avg_score"),
          )
          AnalyticsHighlightTile(
            label = "Pass Rate",
            value = "${passRate}%",
            badge = "$passedCount passed",
            icon = Icons.Filled.Verified,
            accentColor = tokens.amberAccent,
            modifier = Modifier.weight(1f).testTag("analytics_kpi_pass_rate"),
          )
        }
      }
    }

    // 4. Chart 1: 7-Day Active Time & Portal Activity Vertical Bar Chart
    item {
      val peakBucket = dailyBuckets.maxByOrNull { it.activityScore }
      val maxScoreVal = max(1f, dailyBuckets.maxOfOrNull { it.activityScore } ?: 1f)
      val hasAnyDailyActivity = dailyBuckets.any { it.examMinutes > 0f || it.eventCount > 0 }
      val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (tokens.isDark) 0.45f else 0.7f)

      OutlinedEditorialCard(
        accentColor = tokens.primaryAccent,
        modifier = Modifier.testTag("analytics_active_time_chart"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(metrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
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
                  .background(tokens.cyanBg),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.QueryStats,
                  contentDescription = null,
                  tint = tokens.cyanAccent,
                  modifier = Modifier.size(19.dp),
                )
              }
              Column {
                Text(
                  text = "Active Time & Activity (7D)",
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Daily exam duration & portal sessions",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (hasAnyDailyActivity && peakBucket != null) {
              Surface(
                color = tokens.primaryAccentBg,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = "Peak ${peakBucket.dayLabel}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  fontWeight = FontWeight.Bold,
                  color = tokens.primaryAccent,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
              }
            }
          }

          if (!hasAnyDailyActivity) {
            AnalyticsChartEmptyState(
              message = "Active time bars populate automatically as students open materials and submit timed exams.",
              accentColor = tokens.cyanAccent,
            )
          } else {
            Canvas(
              modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            ) {
              val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
              val topPad = 12.dp.toPx()
              val bottomPad = 8.dp.toPx()
              val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

              // Horizontal dashed gridlines
              for (step in 0..3) {
                val y = topPad + (chartH * step / 3f)
                drawLine(
                  color = gridColor,
                  start = Offset(0f, y),
                  end = Offset(size.width, y),
                  strokeWidth = 1.dp.toPx(),
                  pathEffect = dashEffect,
                )
              }

              val slotW = size.width / dailyBuckets.size.coerceAtLeast(1)
              val barW = (slotW * 0.46f).coerceIn(10.dp.toPx(), 28.dp.toPx())
              val radius = CornerRadius(8.dp.toPx(), 8.dp.toPx())

              dailyBuckets.forEachIndexed { index, bucket ->
                val barAccent = vibrantPalette[index % vibrantPalette.size]
                val fraction = (bucket.activityScore / maxScoreVal).coerceIn(0f, 1f)
                val barH = if (bucket.activityScore > 0f) max(10.dp.toPx(), chartH * fraction) else 4.dp.toPx()
                val left = (slotW * index) + (slotW - barW) / 2f
                val top = topPad + (chartH - barH)

                // Soft track behind each bar
                drawRoundRect(
                  color = barAccent.copy(alpha = if (tokens.isDark) 0.12f else 0.08f),
                  topLeft = Offset(left, topPad),
                  size = Size(barW, chartH),
                  cornerRadius = radius,
                )

                // Vibrant gradient vertical bar
                drawRoundRect(
                  brush = Brush.verticalGradient(
                    colors = listOf(barAccent, barAccent.copy(alpha = 0.55f)),
                    startY = top,
                    endY = top + barH,
                  ),
                  topLeft = Offset(left, top),
                  size = Size(barW, barH),
                  cornerRadius = radius,
                )
              }
            }

            // Day labels row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              dailyBuckets.forEachIndexed { idx, bucket ->
                val labelColor = if (bucket == peakBucket) vibrantPalette[idx % vibrantPalette.size] else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = bucket.dayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
                    fontWeight = if (bucket == peakBucket) FontWeight.Bold else FontWeight.Medium,
                    color = labelColor,
                    maxLines = 1,
                  )
                  Text(
                    text = if (bucket.examMinutes >= 1f) "${bucket.examMinutes.roundToInt()}m" else "${bucket.eventCount}e",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = labelColor.copy(alpha = 0.85f),
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 5. Chart 2: Exam Score Trend Smooth Line & Area Chart
    item {
      val minScore = scorePoints.minOrNull() ?: 0
      val peakScore = scorePoints.maxOrNull() ?: 0
      val lineStartColor = tokens.roseAccent
      val lineMidColor = tokens.primaryAccent
      val lineEndColor = tokens.tealAccent
      val passLineColor = tokens.successText
      val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (tokens.isDark) 0.4f else 0.65f)

      OutlinedEditorialCard(
        accentColor = tokens.roseAccent,
        modifier = Modifier.testTag("analytics_score_trend_chart"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(metrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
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
                  .background(tokens.roseBg),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ShowChart,
                  contentDescription = null,
                  tint = tokens.roseAccent,
                  modifier = Modifier.size(19.dp),
                )
              }
              Column {
                Text(
                  text = "Score Trend Curve",
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Recent exam accuracy vs 60% pass line",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          if (scorePoints.isEmpty()) {
            AnalyticsChartEmptyState(
              message = "Score trend curves appear once students submit Practice, Final, or Reexamination tests.",
              accentColor = tokens.roseAccent,
            )
          } else {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ChartMetricChip("Peak", "$peakScore%", tokens.successText, tokens.successBg)
              ChartMetricChip("Average", "$avgScore%", tokens.primaryAccent, tokens.primaryAccentBg)
              ChartMetricChip("Lowest", "$minScore%", tokens.roseAccent, tokens.roseBg)
            }

            Canvas(
              modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
            ) {
              val padH = 10.dp.toPx()
              val padV = 14.dp.toPx()
              val drawW = (size.width - padH * 2).coerceAtLeast(1f)
              val drawH = (size.height - padV * 2).coerceAtLeast(1f)
              val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

              // Reference lines at 0%, 50%, 100%
              listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padV + drawH * (1f - frac)
                drawLine(
                  color = gridColor,
                  start = Offset(padH, y),
                  end = Offset(size.width - padH, y),
                  strokeWidth = 1.dp.toPx(),
                )
              }

              // 60% Passing Threshold Dashed Line
              val passY = padV + drawH * (1f - 0.60f)
              drawLine(
                color = passLineColor.copy(alpha = 0.72f),
                start = Offset(padH, passY),
                end = Offset(size.width - padH, passY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dash,
              )

              val points = scorePoints.mapIndexed { idx, pct ->
                val x = if (scorePoints.size == 1) {
                  size.width / 2f
                } else {
                  padH + (drawW * idx / (scorePoints.size - 1).toFloat())
                }
                val y = padV + drawH * (1f - (pct / 100f))
                Offset(x, y)
              }

              if (points.size >= 2) {
                val curvePath = Path().apply {
                  moveTo(points.first().x, points.first().y)
                  for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                  }
                }
                val fillPath = Path().apply {
                  addPath(curvePath)
                  lineTo(points.last().x, padV + drawH)
                  lineTo(points.first().x, padV + drawH)
                  close()
                }
                drawPath(
                  path = fillPath,
                  brush = Brush.verticalGradient(
                    colors = listOf(
                      lineMidColor.copy(alpha = if (tokens.isDark) 0.34f else 0.24f),
                      Color.Transparent,
                    ),
                    startY = padV,
                    endY = padV + drawH,
                  ),
                )
                drawPath(
                  path = curvePath,
                  brush = Brush.horizontalGradient(listOf(lineStartColor, lineMidColor, lineEndColor)),
                  style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                  ),
                )
              }

              // Glowing circular data nodes
              points.forEachIndexed { idx, pt ->
                val dotColor = if (scorePoints[idx] >= 60) tokens.tealAccent else tokens.roseAccent
                drawCircle(
                  color = dotColor.copy(alpha = 0.25f),
                  radius = 7.dp.toPx(),
                  center = pt,
                )
                drawCircle(
                  color = dotColor,
                  radius = 4.dp.toPx(),
                  center = pt,
                )
              }
            }
          }
        }
      }
    }

    // 6. Chart 3: Multi-Color Exam & Portal Breakdown Donut Ring
    item {
      val ringSlices = if (filteredResults.isNotEmpty()) {
        listOf(
          RingBreakdownSlice("Passed", "$passedCount", passedCount.toFloat(), tokens.successText),
          RingBreakdownSlice("Practice", "$practiceCount", practiceCount.toFloat(), tokens.tealAccent),
          RingBreakdownSlice("Final", "$finalReexamCount", finalReexamCount.toFloat(), tokens.roseAccent),
        )
      } else {
        listOf(
          RingBreakdownSlice("Active", "$activeHealthyCount", activeHealthyCount.toFloat(), tokens.successText),
          RingBreakdownSlice("Courses", "${courses.size}", courses.size.toFloat(), tokens.tealAccent),
          RingBreakdownSlice("Notes", "${courses.sumOf { it.materialCount }}", courses.sumOf { it.materialCount }.toFloat(), tokens.amberAccent),
        )
      }

      OutlinedEditorialCard(
        accentColor = tokens.tealAccent,
        modifier = Modifier.testTag("analytics_donut_chart"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(metrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.tealBg),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.DonutLarge,
                contentDescription = null,
                tint = tokens.tealAccent,
                modifier = Modifier.size(19.dp),
              )
            }
            Column {
              Text(
                text = if (filteredResults.isNotEmpty()) "Exam Mix Breakdown" else "Portal Content Mix",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (filteredResults.isNotEmpty()) "$failedCount retake opportunities" else "Active learners, courses & files",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          SegmentedRadialRingChart(
            slices = ringSlices,
            centerValue = if (filteredResults.isNotEmpty()) "${avgScore}%" else "${students.size}",
            centerCaption = if (filteredResults.isNotEmpty()) "Avg Score" else "Learners",
          )
        }
      }
    }

    // 7. Chart 4: Course Performance Horizontal Bar Chart
    item {
      OutlinedEditorialCard(
        accentColor = tokens.amberAccent,
        modifier = Modifier.testTag("analytics_course_bars_chart"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(metrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.amberBg),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = tokens.amberAccent,
                modifier = Modifier.size(19.dp),
              )
            }
            Column {
              Text(
                text = "Course Performance",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Average score & pass ratio per subject",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (courseMetrics.isEmpty()) {
            AnalyticsChartEmptyState(
              message = "Course comparison bars will appear as soon as exam results are recorded.",
              accentColor = tokens.amberAccent,
            )
          } else {
            courseMetrics.forEachIndexed { idx, courseMetric ->
              val barColor = vibrantPalette[idx % vibrantPalette.size]
              val fraction = (courseMetric.avgScore / 100f).coerceIn(0.03f, 1f)
              Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Surface(
                      color = barColor.copy(alpha = if (tokens.isDark) 0.24f else 0.14f),
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = courseMetric.code,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = barColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                    if (courseMetric.title.isNotBlank()) {
                      Text(
                        text = courseMetric.title,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = NunitoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "${courseMetric.avgScore}% • ${courseMetric.passed}/${courseMetric.attempts}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = barColor,
                  )
                }
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor.copy(alpha = if (tokens.isDark) 0.16f else 0.12f)),
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth(fraction)
                      .fillMaxHeight()
                      .clip(RoundedCornerShape(50))
                      .background(
                        Brush.horizontalGradient(
                          colors = listOf(barColor, barColor.copy(alpha = 0.72f)),
                        )
                      ),
                  )
                }
              }
            }
          }
        }
      }
    }

    // 8. Chart 5: Student License Health Stacked Bar & Activity Mix
    item {
      val totalStudents = students.size.coerceAtLeast(1)
      val maxActivity = (activityCategories.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

      OutlinedEditorialCard(
        accentColor = tokens.fuchsiaAccent,
        modifier = Modifier.testTag("analytics_license_and_activity_card"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(metrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.fuchsiaBg),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Groups,
                contentDescription = null,
                tint = tokens.fuchsiaAccent,
                modifier = Modifier.size(19.dp),
              )
            }
            Column {
              Text(
                text = "License Health & Activity Mix",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Enrollment status & portal usage distribution",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          // Proportional Stacked License Health Bar
          if (students.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant),
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              if (activeHealthyCount > 0) {
                Box(
                  modifier = Modifier
                    .weight(activeHealthyCount.toFloat() / totalStudents)
                    .fillMaxHeight()
                    .background(tokens.successText),
                )
              }
              if (expiringSoonCount > 0) {
                Box(
                  modifier = Modifier
                    .weight(expiringSoonCount.toFloat() / totalStudents)
                    .fillMaxHeight()
                    .background(tokens.amberAccent),
                )
              }
              if (expiredOrInactiveCount > 0) {
                Box(
                  modifier = Modifier
                    .weight(expiredOrInactiveCount.toFloat() / totalStudents)
                    .fillMaxHeight()
                    .background(tokens.roseAccent),
                )
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ChartMetricChip("Active", "$activeHealthyCount", tokens.successText, tokens.successBg)
              ChartMetricChip("Expiring ≤14d", "$expiringSoonCount", tokens.amberAccent, tokens.amberBg)
              ChartMetricChip("Inactive", "$expiredOrInactiveCount", tokens.roseAccent, tokens.roseBg)
            }
          } else {
            AnalyticsChartEmptyState(
              message = "Enroll students to monitor active, expiring, and inactive license health.",
              accentColor = tokens.fuchsiaAccent,
            )
          }

          // Portal Activity Breakdown Bars
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Portal Activity Breakdown",
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            activityCategories.forEach { cat ->
              val barFraction = if (cat.count > 0) (cat.count.toFloat() / maxActivity).coerceIn(0.06f, 1f) else 0f
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(cat.color.copy(alpha = if (tokens.isDark) 0.22f else 0.13f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = cat.icon,
                    contentDescription = null,
                    tint = cat.color,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = cat.label,
                      style = MaterialTheme.typography.bodySmall.copy(fontFamily = NunitoFontFamily),
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${cat.count}",
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                      fontWeight = FontWeight.Bold,
                      color = cat.color,
                    )
                  }
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(7.dp)
                      .clip(RoundedCornerShape(50))
                      .background(cat.color.copy(alpha = if (tokens.isDark) 0.14f else 0.10f)),
                  ) {
                    if (barFraction > 0f) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth(barFraction)
                          .fillMaxHeight()
                          .clip(RoundedCornerShape(50))
                          .background(cat.color),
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
}

@Composable
private fun AnalyticsHighlightTile(
  label: String,
  value: String,
  badge: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val tileBg = if (tokens.isDark) {
    lerp(MaterialTheme.colorScheme.surfaceContainerHigh, accentColor, 0.18f)
  } else {
    lerp(Color.White, accentColor, 0.10f)
  }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    color = tileBg,
    border = BorderStroke(1.dp, accentColor.copy(alpha = if (tokens.isDark) 0.36f else 0.24f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(if (metrics.isVeryCompactWidth) 11.dp else 13.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = if (tokens.isDark) 0.24f else 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(17.dp),
          )
        }
        Surface(
          color = accentColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = value,
          style = (if (metrics.isVeryCompactWidth) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
            .copy(fontFamily = JetBrainsMonoFontFamily),
          fontWeight = FontWeight.ExtraBold,
          color = accentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun ChartMetricChip(
  label: String,
  value: String,
  accentColor: Color,
  containerColor: Color,
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(accentColor),
      )
      Text(
        text = "$label:",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
        color = accentColor.copy(alpha = 0.85f),
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
        fontWeight = FontWeight.Bold,
        color = accentColor,
      )
    }
  }
}

@Composable
private fun AnalyticsChartEmptyState(
  message: String,
  accentColor: Color,
) {
  val tokens = LocalPortalGlassTokens.current
  Surface(
    color = accentColor.copy(alpha = if (tokens.isDark) 0.12f else 0.07f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(14.dp),
    )
  }
}

private fun formatDurationCompact(totalSeconds: Long): String {
  if (totalSeconds <= 0L) return "0m"
  val totalMinutes = totalSeconds / 60L
  val hours = totalMinutes / 60L
  val mins = totalMinutes % 60L
  val secs = totalSeconds % 60L
  return when {
    hours > 0L -> "${hours}h ${mins}m"
    mins > 0L -> "${mins}m"
    else -> "${secs}s"
  }
}

private fun buildLast7DayBuckets(
  results: List<TestResult>,
  logs: List<ActivityLog>,
  nowMillis: Long,
): List<DailyActivityBucket> {
  val dayFormatter = SimpleDateFormat("EEE", Locale.getDefault())
  val cal = Calendar.getInstance().apply {
    timeInMillis = nowMillis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  val startOfToday = cal.timeInMillis
  return (6 downTo 0).map { daysAgo ->
    val dayStart = startOfToday - daysAgo * 86_400_000L
    val dayEnd = dayStart + 86_400_000L
    val label = dayFormatter.format(Date(dayStart))

    val dayResults = results.filter { res ->
      val ts = res.submittedAtMillis.takeIf { it > 0L } ?: res.createdAt?.toDate()?.time ?: 0L
      ts in dayStart until dayEnd
    }
    val dayLogs = logs.filter { log ->
      val ts = log.createdAt?.toDate()?.time ?: 0L
      ts in dayStart until dayEnd
    }
    val examMins = dayResults.sumOf { it.durationSeconds.coerceAtLeast(0L) } / 60f
    DailyActivityBucket(
      dayLabel = label,
      examMinutes = examMins,
      eventCount = dayLogs.size + dayResults.size,
    )
  }
}
