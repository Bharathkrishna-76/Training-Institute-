package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FreeCourse
import com.example.data.model.FreeCourseStatus
import com.example.data.model.FreeCourseValidator
import com.example.data.model.UiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeCourseCard(
  course: FreeCourse,
  isSuperAdmin: Boolean,
  onRegisterInApp: (FreeCourse) -> Unit,
  modifier: Modifier = Modifier,
  onToggleBlocked: ((FreeCourse, Boolean) -> Unit)? = null,
  onEditDeadline: ((FreeCourse) -> Unit)? = null,
  onEditCourse: ((FreeCourse) -> Unit)? = null,
  onDeleteCourse: ((FreeCourse) -> Unit)? = null,
  nowMillis: Long = System.currentTimeMillis(),
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val status = course.status(nowMillis)
  val isUrgent = !course.blocked && FreeCourseValidator.isDeadlineUrgent(course.deadlineMillis, nowMillis)
  val canRegister = course.canRegister(nowMillis)
  val deadlineText = FreeCourseValidator.formatDeadlineRemaining(course.deadlineMillis, nowMillis)

  val accentColor = when (status) {
    FreeCourseStatus.BLOCKED -> tokens.dangerText
    FreeCourseStatus.EXPIRED -> tokens.warningText
    FreeCourseStatus.ACTIVE -> if (isUrgent) tokens.amberAccent else tokens.tealAccent
  }
  val statusBg = when (status) {
    FreeCourseStatus.BLOCKED -> tokens.dangerBg
    FreeCourseStatus.EXPIRED -> tokens.warningBg
    FreeCourseStatus.ACTIVE -> if (isUrgent) tokens.warningBg else tokens.successBg
  }
  val statusTextColor = when (status) {
    FreeCourseStatus.BLOCKED -> tokens.dangerText
    FreeCourseStatus.EXPIRED -> tokens.warningText
    FreeCourseStatus.ACTIVE -> if (isUrgent) tokens.warningText else tokens.successText
  }

  AccentRailCard(
    accentColor = accentColor,
    modifier = modifier
      .fillMaxWidth()
      .testTag("free_course_card_${course.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(metrics.cardPadding),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Top Badges Row: FREE + Provider + Category + Status
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Surface(
          color = Color.Transparent,
          shape = RoundedCornerShape(50),
          modifier = Modifier.background(
            brush = Brush.horizontalGradient(
              colors = listOf(tokens.tealAccent, tokens.primaryAccent),
            ),
            shape = RoundedCornerShape(50),
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = "FREE ONLINE",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }

        Surface(
          color = tokens.primaryAccentBg,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = course.provider.ifBlank { "Online Platform" },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tokens.primaryAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }

        if (course.category.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = course.category,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            )
          }
        }

        Surface(
          color = statusBg,
          shape = RoundedCornerShape(50),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = when (status) {
                FreeCourseStatus.BLOCKED -> Icons.Filled.Block
                FreeCourseStatus.EXPIRED -> Icons.Filled.EventBusy
                FreeCourseStatus.ACTIVE -> Icons.Filled.CheckCircle
              },
              contentDescription = null,
              tint = statusTextColor,
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = status.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = statusTextColor,
            )
          }
        }
      }

      // Title + Description
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = course.title,
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (course.description.isNotBlank()) {
          Text(
            text = course.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Domain + Deadline Meta Strip
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tokens.glassBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = tokens.successText,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = course.displayHost().ifBlank { course.registrationUrl },
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Schedule,
              contentDescription = null,
              tint = when {
                status == FreeCourseStatus.EXPIRED -> tokens.dangerText
                isUrgent -> tokens.warningText
                else -> tokens.primaryAccent
              },
              modifier = Modifier.size(14.dp),
            )
            val deadlineLabel = if (course.isDeadlineSet()) {
              "$deadlineText • ${PortalFormatters.formatDate(course.deadlineMillis)}"
            } else {
              deadlineText
            }
            Text(
              text = deadlineLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (isUrgent || status == FreeCourseStatus.EXPIRED) FontWeight.Bold else FontWeight.Medium,
              color = when {
                status == FreeCourseStatus.EXPIRED -> tokens.dangerText
                isUrgent -> tokens.warningText
                else -> MaterialTheme.colorScheme.onSurface
              },
            )
          }
        }
      }

      // Primary In-App Registration Button
      val buttonEnabled = if (isSuperAdmin) {
        FreeCourseValidator.isSafeInAppWebUrl(course.registrationUrl)
      } else {
        canRegister
      }
      Button(
        onClick = { onRegisterInApp(course) },
        enabled = buttonEnabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (canRegister) tokens.primaryButtonBg else MaterialTheme.colorScheme.surfaceContainerHighest,
          contentColor = if (canRegister) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("free_course_register_${course.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.OpenInBrowser,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = when {
            isSuperAdmin && !canRegister -> "Preview Registration Page (Admin)"
            status == FreeCourseStatus.BLOCKED -> "Blocked by Admin"
            status == FreeCourseStatus.EXPIRED -> "Registration Deadline Closed"
            else -> "Register Inside App"
          },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      // Super Admin Management Bar (Block/Unblock, Deadline, Edit, Delete)
      if (isSuperAdmin) {
        HorizontalDivider(color = tokens.glassBorder)
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (onToggleBlocked != null) {
            val nextBlocked = !course.blocked
            Surface(
              onClick = { onToggleBlocked(course, nextBlocked) },
              color = if (course.blocked) tokens.successBg else tokens.dangerBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("free_course_toggle_block_${course.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = if (course.blocked) Icons.Filled.LockOpen else Icons.Filled.Block,
                  contentDescription = if (course.blocked) "Unblock free course" else "Block free course",
                  tint = if (course.blocked) tokens.successText else tokens.dangerText,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = if (course.blocked) "Unblock" else "Block",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (course.blocked) tokens.successText else tokens.dangerText,
                )
              }
            }
          }

          if (onEditDeadline != null) {
            Surface(
              onClick = { onEditDeadline(course) },
              color = tokens.warningBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("free_course_deadline_btn_${course.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Schedule,
                  contentDescription = "Set registration deadline",
                  tint = tokens.warningText,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = "Deadline",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = tokens.warningText,
                )
              }
            }
          }

          if (onEditCourse != null) {
            Surface(
              onClick = { onEditCourse(course) },
              color = tokens.primaryAccentBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("free_course_edit_btn_${course.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = "Edit free course",
                  tint = tokens.primaryAccent,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = "Edit",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = tokens.primaryAccent,
                )
              }
            }
          }

          if (onDeleteCourse != null) {
            PortalActionIconPill(
              icon = Icons.Filled.DeleteOutline,
              contentDescription = "Delete free course ${course.title}",
              onClick = { onDeleteCourse(course) },
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("free_course_delete_btn_${course.id}"),
            )
          }
        }
      }
    }
  }
}

@Composable
fun AdminFreeCoursesTab(
  isSuperAdmin: Boolean,
  freeCoursesState: UiState<List<FreeCourse>>,
  onAddFreeCourse: () -> Unit,
  onRegisterInApp: (FreeCourse) -> Unit,
  onToggleBlocked: (FreeCourse, Boolean) -> Unit,
  onEditDeadline: (FreeCourse) -> Unit,
  onEditCourse: (FreeCourse) -> Unit,
  onDeleteCourse: (FreeCourse) -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  var selectedFilter by remember { mutableStateOf("all") }
  var searchQuery by remember { mutableStateOf("") }

  val allCourses = (freeCoursesState as? UiState.Success)?.data.orEmpty()
  val visibleForRole = remember(allCourses, isSuperAdmin) {
    if (isSuperAdmin) allCourses else allCourses.filterNot { it.blocked }
  }
  val openCount = remember(visibleForRole) { visibleForRole.count { it.status() == FreeCourseStatus.ACTIVE } }
  val blockedCount = remember(allCourses) { allCourses.count { it.blocked } }
  val expiredCount = remember(visibleForRole) { visibleForRole.count { it.status() == FreeCourseStatus.EXPIRED } }

  val filterTabs = remember(isSuperAdmin, visibleForRole.size, openCount, blockedCount, expiredCount) {
    buildList {
      add(PortalCategoryTabItem("all", "All", Icons.Filled.Dashboard, badgeCount = visibleForRole.size, testTag = "fc_filter_all"))
      add(PortalCategoryTabItem("open", "Open", Icons.Filled.CheckCircle, badgeCount = openCount, testTag = "fc_filter_open"))
      if (isSuperAdmin) {
        add(PortalCategoryTabItem("blocked", "Blocked", Icons.Filled.Block, badgeCount = blockedCount, testTag = "fc_filter_blocked"))
      }
      add(PortalCategoryTabItem("expired", "Expired", Icons.Filled.EventBusy, badgeCount = expiredCount, testTag = "fc_filter_expired"))
    }
  }

  val q = searchQuery.trim().lowercase()
  val filtered = remember(visibleForRole, selectedFilter, q) {
    visibleForRole.filter { course ->
      val matchesStatus = when (selectedFilter) {
        "open" -> course.status() == FreeCourseStatus.ACTIVE
        "blocked" -> course.blocked
        "expired" -> course.status() == FreeCourseStatus.EXPIRED
        else -> true
      }
      val matchesQuery = q.isBlank() ||
        course.title.lowercase().contains(q) ||
        course.provider.lowercase().contains(q) ||
        course.category.lowercase().contains(q) ||
        course.description.lowercase().contains(q)
      matchesStatus && matchesQuery
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_free_courses_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Hero Banner Card
    item {
      GradientHeroBannerCard(
        accentColor = tokens.tealAccent,
        modifier = Modifier.testTag("free_courses_hero_banner"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              color = Color.White.copy(alpha = 0.20f),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.size(46.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Language,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Free Online Courses Hub",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text = if (isSuperAdmin) {
                  "Paste external course links so Students & Staff register directly inside the app."
                } else {
                  "Curated free online courses by your Institute Admin. Register right inside the app."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.90f),
              )
            }
          }

          // Quick Metrics Strip
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HeroStatChip(label = "Open", value = "$openCount", modifier = Modifier.weight(1f))
            if (isSuperAdmin) {
              HeroStatChip(label = "Blocked", value = "$blockedCount", modifier = Modifier.weight(1f))
            }
            HeroStatChip(label = "Expired", value = "$expiredCount", modifier = Modifier.weight(1f))
          }

          if (isSuperAdmin) {
            Surface(
              onClick = onAddFreeCourse,
              shape = RoundedCornerShape(12.dp),
              color = Color.White,
              contentColor = tokens.tealAccent,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_add_free_course_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "Paste Link & Add Free Course",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    if (visibleForRole.isNotEmpty()) {
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          label = { Text("Search free courses by title, platform, or topic") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("free_course_search_input"),
        )
      }

      item {
        PortalCategoryTabStrip(
          tabs = filterTabs,
          selectedKey = selectedFilter,
          onSelect = { selectedFilter = it },
          modifier = Modifier.testTag("free_course_filter_strip"),
        )
      }
    }

    when (freeCoursesState) {
      UiState.Loading -> {
        item { CourseListSkeleton(count = 3) }
      }
      is UiState.Error -> {
        item {
          Surface(
            color = tokens.dangerBg,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = freeCoursesState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = tokens.dangerText,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      }
      is UiState.Success -> {
        if (visibleForRole.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                StylishIconBadge(
                  icon = Icons.Filled.Language,
                  contentDescription = null,
                  accentColor = tokens.tealAccent,
                  size = 52.dp,
                  iconSize = 26.dp,
                )
                Text(
                  text = if (isSuperAdmin) "No Free Courses Added Yet" else "No Free Courses Available Yet",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = if (isSuperAdmin) {
                    "Found a great free course online? Copy its link, tap 'Paste Link & Add Free Course', set an optional deadline, and publish it straight to Student & Staff portals."
                  } else {
                    "When your Super Admin shares free online courses, they will appear here for instant in-app registration."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else if (filtered.isEmpty()) {
          item {
            TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "No free courses match your current filter.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          items(filtered, key = { it.id }) { course ->
            FreeCourseCard(
              course = course,
              isSuperAdmin = isSuperAdmin,
              onRegisterInApp = onRegisterInApp,
              onToggleBlocked = if (isSuperAdmin) onToggleBlocked else null,
              onEditDeadline = if (isSuperAdmin) onEditDeadline else null,
              onEditCourse = if (isSuperAdmin) onEditCourse else null,
              onDeleteCourse = if (isSuperAdmin) onDeleteCourse else null,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroStatChip(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color.White.copy(alpha = 0.16f),
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.88f),
      )
    }
  }
}

@Composable
fun FreeCoursesQuickEntryCard(
  isSuperAdmin: Boolean,
  totalCount: Int,
  openCount: Int,
  onOpenFreeCourses: () -> Unit,
  onQuickAdd: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  AccentRailCard(
    accentColor = tokens.tealAccent,
    onClick = onOpenFreeCourses,
    modifier = modifier.testTag("courses_free_courses_entry_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      StylishIconBadge(
        icon = Icons.Filled.Language,
        contentDescription = null,
        accentColor = tokens.tealAccent,
        size = 42.dp,
        iconSize = 22.dp,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Free Online Courses",
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = if (isSuperAdmin) {
            "$openCount open • $totalCount total • Paste link, set deadline & block control"
          } else {
            "$openCount open course(s) • Register directly inside the app"
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (isSuperAdmin && onQuickAdd != null) {
        Surface(
          onClick = onQuickAdd,
          color = tokens.tealAccent,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("courses_quick_add_free_course"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Add free course", tint = Color.White, modifier = Modifier.size(16.dp))
            Text("Add", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
fun StudentFreeCoursesSectionHeader(
  openCount: Int,
  totalCount: Int,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = 4.dp)
      .testTag("student_free_courses_section_header"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StylishIconBadge(
        icon = Icons.Filled.Language,
        contentDescription = null,
        accentColor = tokens.tealAccent,
        size = 34.dp,
        iconSize = 18.dp,
      )
      Column {
        Text(
          text = "Free Online Courses",
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Curated by your Institute • Register right inside the app",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Surface(
      color = tokens.successBg,
      shape = RoundedCornerShape(50),
    ) {
      Text(
        text = "$openCount/$totalCount Open",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = tokens.successText,
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      )
    }
  }
}
