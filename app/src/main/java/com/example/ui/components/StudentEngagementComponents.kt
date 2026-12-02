package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BadgeIconType
import com.example.data.model.CourseRequestRecord
import com.example.data.model.CourseSuggestion
import com.example.data.model.ImprovementActionType
import com.example.data.model.StreakBadge
import com.example.data.model.StudentRecord
import com.example.data.model.StudentStreakSummary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentLoginStreakCard(
  summary: StudentStreakSummary,
  onCheckInNow: () -> Unit,
  onImprovementAction: (ImprovementActionType) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val accentColor = if (summary.currentStreak >= 3) tokens.amberAccent else tokens.primaryAccent

  OutlinedEditorialCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("student_login_streak_card"),
    accentColor = accentColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (metrics.isVeryCompactWidth) 12.dp else 16.dp,
          vertical = if (metrics.isVeryCompactWidth) 12.dp else 14.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StylishIconBadge(
          icon = Icons.Filled.LocalFireDepartment,
          contentDescription = "Login strike streak",
          accentColor = accentColor,
          style = IconBadgeStyle.GRADIENT_SQUIRCLE,
          size = 44.dp,
          iconSize = 24.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Login Strike & Badges",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${summary.streakLevelLabel} • Best ${summary.bestStreak}d • ${summary.totalActiveDays} active day(s)",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = if (summary.loggedInToday) tokens.amberBg else tokens.primaryAccentBg,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier
              .padding(horizontal = 10.dp, vertical = 5.dp)
              .semantics(mergeDescendants = true) {}
              .testTag("student_streak_counter_pill"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = if (summary.loggedInToday) tokens.amberAccent else tokens.primaryAccent,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "${summary.currentStreak}d Strike",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
              fontWeight = FontWeight.ExtraBold,
              color = if (summary.loggedInToday) tokens.amberAccent else tokens.primaryAccent,
            )
          }
        }
      }

      // 7-Day Activity Strip
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          summary.recentWeekSlots.forEach { slot ->
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(if (metrics.isVeryCompactWidth) 28.dp else 32.dp)
                  .clip(CircleShape)
                  .background(
                    when {
                      slot.isActive -> accentColor
                      slot.isToday -> accentColor.copy(alpha = 0.16f)
                      else -> MaterialTheme.colorScheme.surface
                    }
                  )
                  .border(
                    width = if (slot.isToday) 1.5.dp else 1.dp,
                    color = if (slot.isToday || slot.isActive) accentColor else tokens.glassBorder,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (slot.isActive) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "${slot.dayShortLabel} checked in",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "${slot.dayShortLabel} pending",
                    tint = if (slot.isToday) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(13.dp),
                  )
                }
              }
              Text(
                text = if (slot.isToday) "Today" else slot.dayShortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Medium,
                color = if (slot.isToday) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (!summary.loggedInToday) {
        PortalPrimaryButton(
          onClick = onCheckInNow,
          accentColor = accentColor,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_daily_checkin_button"),
        ) {
          Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Record Today's Check-In", fontWeight = FontWeight.Bold)
        }
      }

      // Active Badges Strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Active Badges (${summary.activeBadgesCount}/${summary.badges.size})",
          style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        summary.nextBadge?.let { next ->
          Text(
            text = "Next: ${next.title} (${next.progressLabel})",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("student_active_badges_row"),
      ) {
        items(summary.badges, key = { it.id }) { badge ->
          StreakBadgeTile(badge = badge)
        }
      }

      // To Improve Section
      if (summary.improvementTips.isNotEmpty()) {
        HorizontalDivider(color = tokens.glassBorder)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Lightbulb,
            contentDescription = null,
            tint = tokens.tealAccent,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "To Improve Your Score & Strike",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_improvement_tips_section"),
        ) {
          summary.improvementTips.forEach { tip ->
            Surface(
              color = tokens.tealBg.copy(alpha = if (tokens.isDark) 0.16f else 0.52f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, tokens.tealAccent.copy(alpha = 0.25f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("improvement_tip_${tip.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = tip.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = NunitoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = tip.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                TextButton(
                  onClick = { onImprovementAction(tip.actionType) },
                  modifier = Modifier.testTag("improvement_action_${tip.id}"),
                ) {
                  Text(
                    text = tip.actionLabel,
                    fontWeight = FontWeight.Bold,
                    color = tokens.tealAccent,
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

@Composable
private fun StreakBadgeTile(
  badge: StreakBadge,
) {
  val tokens = LocalPortalGlassTokens.current
  val badgeAccent = when {
    badge.unlocked -> when (badge.iconType) {
      BadgeIconType.SPARK, BadgeIconType.STREAK -> tokens.amberAccent
      BadgeIconType.TROPHY, BadgeIconType.CROWN -> tokens.roseAccent
      BadgeIconType.TIMER -> tokens.tealAccent
      BadgeIconType.EXPLORER -> tokens.primaryAccent
    }
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val bgColor = if (badge.unlocked) {
    badgeAccent.copy(alpha = if (tokens.isDark) 0.18f else 0.10f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
  }

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(
      width = if (badge.unlocked) 1.5.dp else 1.dp,
      color = if (badge.unlocked) badgeAccent.copy(alpha = 0.55f) else tokens.glassBorder,
    ),
    modifier = Modifier
      .width(150.dp)
      .testTag("streak_badge_${badge.id}"),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(badgeAccent.copy(alpha = if (badge.unlocked) 0.20f else 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = badgeIconFor(badge.iconType, badge.unlocked),
            contentDescription = badge.title,
            tint = badgeAccent,
            modifier = Modifier.size(16.dp),
          )
        }
        Surface(
          color = if (badge.unlocked) tokens.successBg else MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = if (badge.unlocked) "Active" else badge.progressLabel,
            color = if (badge.unlocked) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }

      Text(
        text = badge.title,
        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = badge.subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      LinearProgressIndicator(
        progress = { badge.progressFraction },
        color = if (badge.unlocked) tokens.successText else tokens.primaryAccent,
        trackColor = MaterialTheme.colorScheme.surface,
        strokeCap = StrokeCap.Round,
        modifier = Modifier
          .fillMaxWidth()
          .height(5.dp)
          .clip(RoundedCornerShape(999.dp)),
      )
    }
  }
}

private fun badgeIconFor(type: BadgeIconType, unlocked: Boolean): ImageVector {
  if (!unlocked) return Icons.Filled.Lock
  return when (type) {
    BadgeIconType.SPARK -> Icons.Filled.Bolt
    BadgeIconType.STREAK -> Icons.Filled.LocalFireDepartment
    BadgeIconType.TROPHY -> Icons.Filled.EmojiEvents
    BadgeIconType.TIMER -> Icons.Filled.Timer
    BadgeIconType.EXPLORER -> Icons.Filled.Explore
    BadgeIconType.CROWN -> Icons.Filled.WorkspacePremium
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestedCoursesSection(
  suggestions: List<CourseSuggestion>,
  onChooseCourse: (CourseSuggestion) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()

  if (suggestions.isEmpty()) return

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("suggested_courses_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StylishIconBadge(
        icon = Icons.Filled.AutoAwesome,
        contentDescription = null,
        accentColor = tokens.primaryAccent,
        style = IconBadgeStyle.DUOTONE_PILL,
        size = 34.dp,
        iconSize = 18.dp,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Suggested Courses to Choose",
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Pick your next skill track and send an enrollment choice to Admin",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    suggestions.forEach { item ->
      OutlinedEditorialCard(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("suggested_course_card_${item.courseId}"),
        accentColor = if (item.alreadyRequested) tokens.successText else tokens.primaryAccent,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(metrics.cardPadding),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FlowRow(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Surface(color = tokens.primaryAccentBg, shape = RoundedCornerShape(6.dp)) {
                Text(
                  text = item.code,
                  color = tokens.primaryAccent,
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
              }
              Surface(color = tokens.tealBg, shape = RoundedCornerShape(6.dp)) {
                Text(
                  text = item.reasonTag,
                  color = tokens.tealAccent,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = item.category,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }

          Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = item.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (item.materialCount > 0L) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "${item.materialCount} notes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              if (item.questionCount > 0L) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Quiz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "${item.questionCount} MCQs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              if (item.materialCount == 0L && item.questionCount == 0L) {
                Text(
                  text = item.instructor,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (item.alreadyRequested) {
              Surface(
                color = tokens.successBg,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("suggested_course_requested_${item.courseId}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Requested",
                    tint = tokens.successText,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text = "Chosen • Pending",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.successText,
                  )
                }
              }
            } else {
              PortalSoftActionButton(
                onClick = { onChooseCourse(item) },
                accentColor = tokens.primaryAccent,
                modifier = Modifier.testTag("suggest_course_choose_${item.courseId}"),
              ) {
                Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Choose Course", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ChooseCourseRequestDialog(
  suggestion: CourseSuggestion,
  isSubmitting: Boolean = false,
  onConfirm: (note: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  var note by remember(suggestion.courseId) { mutableStateOf("") }

  Dialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    properties = DialogProperties(
      dismissOnBackPress = !isSubmitting,
      dismissOnClickOutside = !isSubmitting,
      usePlatformDefaultWidth = false,
    ),
  ) {
    SecureDialogWindowFlag()
    GlassCard(
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      accentColor = tokens.primaryAccent,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .widthIn(max = 460.dp)
        .testTag("choose_course_request_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StylishIconBadge(
            icon = Icons.Filled.School,
            contentDescription = "Choose course",
            accentColor = tokens.primaryAccent,
            style = IconBadgeStyle.RINGED_CIRCLE,
            size = 44.dp,
            iconSize = 22.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Choose ${suggestion.code}?",
              style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = suggestion.category,
              style = MaterialTheme.typography.labelSmall,
              color = tokens.primaryAccent,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Text(
          text = "Send an enrollment choice for '${suggestion.title}' to your institute administrator.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = note,
          onValueChange = { if (it.length <= 90) note = it },
          label = { Text("Goal or preferred batch (optional)") },
          placeholder = { Text("e.g. Weekend batch / Exam prep") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("choose_course_note_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onDismiss,
            enabled = !isSubmitting,
          ) {
            Text("Cancel")
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = { onConfirm(note.trim()) },
            enabled = !isSubmitting,
            colors = ButtonDefaults.buttonColors(
              containerColor = tokens.primaryButtonBg,
              contentColor = Color.White,
            ),
            modifier = Modifier.testTag("confirm_choose_course_button"),
          ) {
            Text(if (isSubmitting) "Sending..." else "Confirm Choice")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentCourseRequestsAdminCard(
  requests: List<CourseRequestRecord>,
  students: List<StudentRecord>,
  isSuperAdmin: Boolean,
  catalogCourseIds: Set<String>,
  onApproveAssign: (StudentRecord, CourseRequestRecord) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (requests.isEmpty()) return
  val tokens = LocalPortalGlassTokens.current
  val studentsByEmail = remember(students) {
    students.associateBy { it.email.trim().lowercase() }
  }

  OutlinedEditorialCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("admin_course_requests_card"),
    accentColor = tokens.amberAccent,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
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
        ) {
          StylishIconBadge(
            icon = Icons.Filled.AutoAwesome,
            contentDescription = null,
            accentColor = tokens.amberAccent,
            size = 34.dp,
            iconSize = 18.dp,
          )
          Text(
            text = "Student Course Choices",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
            fontWeight = FontWeight.Bold,
          )
        }
        Surface(color = tokens.amberBg, shape = RoundedCornerShape(999.dp)) {
          Text(
            text = "${requests.size} Pending",
            color = tokens.amberAccent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      requests.take(6).forEach { req ->
        val matchedStudent = studentsByEmail[req.studentEmail.trim().lowercase()]
        val isRealCatalogCourse = req.courseId in catalogCourseIds
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "${req.studentName} → ${req.courseCode}: ${req.courseTitle}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = buildString {
                  append(req.studentEmail)
                  if (req.note.isNotBlank()) append(" • \"${req.note}\"")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (isSuperAdmin && matchedStudent != null && isRealCatalogCourse) {
              PortalSoftActionButton(
                onClick = { onApproveAssign(matchedStudent, req) },
                accentColor = tokens.successText,
                modifier = Modifier.testTag("approve_course_request_${req.id}"),
              ) {
                Text("Assign", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}
