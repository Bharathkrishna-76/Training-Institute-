package com.example.ui.components

import com.example.R

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.UserRole
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.MaterialFileType
import com.example.data.model.StudentRecord
import com.example.data.model.ThemePreference
import com.example.ui.theme.CategoryAmber
import com.example.ui.theme.CategoryBlue
import com.example.ui.theme.CategoryCyan
import com.example.ui.theme.CategoryEmerald
import com.example.ui.theme.CategoryRose
import com.example.ui.theme.CategoryViolet
import com.example.ui.theme.DarkCategoryAmber
import com.example.ui.theme.DarkCategoryBlue
import com.example.ui.theme.DarkCategoryCyan
import com.example.ui.theme.DarkCategoryEmerald
import com.example.ui.theme.DarkCategoryRose
import com.example.ui.theme.DarkCategoryViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalDesignConfig
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.ReaderComfortMode
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object PortalFormatters {
  private val dateFormat = ThreadLocal.withInitial {
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
  }

  fun formatDate(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Not set"
    return dateFormat.get()?.format(Date(epochMillis)) ?: "Not set"
  }

  fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Google Drive File"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
  }

  fun initialsFor(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
      parts.isEmpty() -> "ST"
      parts.size == 1 -> parts[0].take(2).uppercase()
      else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
  }
}

fun Modifier.bounceClick(enabled: Boolean = true): Modifier = composed {
  var isPressed by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.97f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "bounce_click_scale",
  )
  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .pointerInput(enabled) {
      if (!enabled) return@pointerInput
      awaitPointerEventScope {
        while (true) {
          val event = awaitPointerEvent(PointerEventPass.Initial)
          when (event.type) {
            PointerEventType.Press -> isPressed = true
            PointerEventType.Release, PointerEventType.Exit -> isPressed = false
          }
        }
      }
    }
}

@Composable
fun AuroraBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = com.example.ui.theme.LocalPortalDesignConfig.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .drawBehind {
        when (designConfig.backgroundStyle) {
          com.example.ui.theme.PortalBackgroundStyle.SOLID -> {
            drawRect(color = tokens.auroraStart)
          }
          com.example.ui.theme.PortalBackgroundStyle.SOFT_TINT -> {
            drawRect(
              brush = Brush.verticalGradient(
                colors = listOf(tokens.auroraStart, tokens.auroraMid, tokens.auroraEnd),
              )
            )
          }
          com.example.ui.theme.PortalBackgroundStyle.GRADIENT_MESH -> {
            drawRect(
              brush = Brush.verticalGradient(
                colors = listOf(tokens.auroraStart, tokens.auroraMid, tokens.auroraEnd),
              )
            )
            if (tokens.orbPrimary != Color.Transparent) {
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(tokens.orbPrimary, Color.Transparent),
                  center = Offset(size.width * 0.12f, size.height * 0.08f),
                  radius = size.maxDimension * 0.48f,
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(size.width * 0.12f, size.height * 0.08f),
              )
            }
            if (tokens.orbSecondary != Color.Transparent) {
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(tokens.orbSecondary, Color.Transparent),
                  center = Offset(size.width * 0.90f, size.height * 0.28f),
                  radius = size.maxDimension * 0.42f,
                ),
                radius = size.maxDimension * 0.42f,
                center = Offset(size.width * 0.90f, size.height * 0.28f),
              )
            }
            if (tokens.orbTertiary != Color.Transparent) {
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(tokens.orbTertiary, Color.Transparent),
                  center = Offset(size.width * 0.22f, size.height * 0.88f),
                  radius = size.maxDimension * 0.40f,
                ),
                radius = size.maxDimension * 0.40f,
                center = Offset(size.width * 0.22f, size.height * 0.88f),
              )
            }
          }
        }
      },
  ) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
      content()
    }
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  shape: Shape = MaterialTheme.shapes.medium,
  accentColor: Color? = null,
  elevated: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val baseColor = if (elevated) tokens.glassSurfaceElevated else tokens.glassSurface
  val borderColor = tokens.glassBorder

  val interactiveModifier = if (onClick != null) {
    modifier
      .clip(shape)
      .clickable(enabled = enabled, onClick = onClick)
  } else {
    modifier
  }

  Surface(
    modifier = interactiveModifier,
    shape = shape,
    color = baseColor,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, borderColor),
    shadowElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      content = content,
    )
  }
}

@Composable
fun ThemeToggleButton(
  themePreference: ThemePreference,
  onCycleTheme: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val icon = when (themePreference) {
    ThemePreference.SYSTEM -> Icons.Filled.BrightnessAuto
    ThemePreference.LIGHT -> Icons.Filled.LightMode
    ThemePreference.DARK -> Icons.Filled.DarkMode
  }
  Surface(
    onClick = onCycleTheme,
    shape = CircleShape,
    color = if (tokens.isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, tokens.glassBorder),
    shadowElevation = 0.dp,
    modifier = modifier
      .size(40.dp)
      .minimumInteractiveComponentSize()
      .testTag("theme_toggle_button"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = "Theme: ${themePreference.label}. Tap to switch.",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(19.dp),
      )
    }
  }
}

fun categoryAccentFor(category: String, isDark: Boolean = false): Color {
  val lower = category.trim().lowercase()
  return when {
    lower.contains("mobile") || lower.contains("android") || lower.contains("kotlin") -> if (isDark) DarkCategoryCyan else CategoryCyan
    lower.contains("program") || lower.contains("java") || lower.contains("python") -> if (isDark) DarkCategoryBlue else CategoryBlue
    lower.contains("design") || lower.contains("ui") || lower.contains("ux") -> if (isDark) DarkCategoryRose else CategoryRose
    lower.contains("data") || lower.contains("ai") || lower.contains("ml") -> if (isDark) DarkCategoryViolet else CategoryViolet
    lower.contains("web") || lower.contains("cloud") || lower.contains("devops") -> if (isDark) DarkCategoryEmerald else CategoryEmerald
    lower.contains("security") || lower.contains("account") || lower.contains("office") -> if (isDark) DarkCategoryAmber else CategoryAmber
    else -> {
      val palette = if (isDark) {
        listOf(
          DarkCategoryBlue,
          DarkCategoryViolet,
          DarkCategoryCyan,
          DarkCategoryEmerald,
          DarkCategoryAmber,
          DarkCategoryRose,
        )
      } else {
        listOf(
          CategoryBlue,
          CategoryViolet,
          CategoryCyan,
          CategoryEmerald,
          CategoryAmber,
          CategoryRose,
        )
      }
      palette[abs(lower.hashCode()) % palette.size]
    }
  }
}

@Composable
fun CategorySectionHeader(
  category: String,
  count: Int,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val accent = remember(category, tokens.isDark) { categoryAccentFor(category, tokens.isDark) }
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = 6.dp, bottom = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier = Modifier
        .size(10.dp)
        .clip(CircleShape)
        .background(accent),
    )
    Text(
      text = category.ifBlank { "General" },
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.weight(1f),
    )
    Surface(
      color = accent.copy(alpha = if (tokens.isDark) 0.24f else 0.14f),
      shape = RoundedCornerShape(50),
    ) {
      Text(
        text = "$count",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = accent,
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
      )
    }
  }
}

@Composable
fun InitialsMonogram(
  name: String,
  modifier: Modifier = Modifier,
  size: Dp = 48.dp,
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
  val tokens = LocalPortalGlassTokens.current
  val ringColor = MaterialTheme.colorScheme.primary
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(
        Brush.linearGradient(
          colors = listOf(
            containerColor,
            ringColor.copy(alpha = if (tokens.isDark) 0.42f else 0.22f),
          )
        )
      )
      .padding(2.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(CircleShape)
        .background(containerColor),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = PortalFormatters.initialsFor(name),
        style = if (size >= 64.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = contentColor,
      )
    }
  }
}

@Composable
fun LicenseStatusBadge(
  student: StudentRecord,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val now = System.currentTimeMillis()
  val expired = student.isLicenseExpired(now)
  val daysLeft = student.daysRemaining(now)

  val (bg, fg, label) = when {
    !student.active -> Triple(tokens.dangerBg, tokens.dangerText, "Inactive")
    expired -> Triple(tokens.dangerBg, tokens.dangerText, "Expired")
    daysLeft <= 14 -> Triple(tokens.warningBg, tokens.warningText, "${daysLeft}d left")
    else -> Triple(tokens.successBg, tokens.successText, "Active • ${daysLeft}d")
  }

  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(50),
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun MaterialTypeBadge(
  fileType: MaterialFileType,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val (bg, fg, icon) = when (fileType) {
    MaterialFileType.PDF -> Triple(tokens.dangerBg, tokens.dangerText, Icons.Filled.PictureAsPdf)
    MaterialFileType.PPT -> Triple(tokens.warningBg, tokens.warningText, Icons.Filled.Slideshow)
    MaterialFileType.DOCX -> Triple(tokens.primaryAccentBg, tokens.primaryAccent, Icons.Filled.Description)
  }

  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(10.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = "${fileType.name} document",
        tint = fg,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = fileType.name,
        color = fg,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseSummaryCard(
  course: Course,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  trailingContent: @Composable (() -> Unit)? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val accent = remember(course.category, tokens.isDark) { categoryAccentFor(course.category, tokens.isDark) }

  val cardBg = if (tokens.isDark) {
    MaterialTheme.colorScheme.surfaceContainerHigh
  } else {
    MaterialTheme.colorScheme.surfaceContainerLowest
  }
  val headerTint = accent.copy(alpha = if (tokens.isDark) 0.16f else 0.08f)

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = cardBg,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, accent.copy(alpha = if (tokens.isDark) 0.34f else 0.22f)),
    shadowElevation = 0.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Vibrant category color ribbon header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(headerTint)
          .padding(horizontal = metrics.cardPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            color = accent,
            shape = RoundedCornerShape(7.dp),
          ) {
            Text(
              text = course.code,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              fontWeight = FontWeight.Bold,
              color = if (tokens.isDark) Color(0xFF0E1019) else Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Surface(
            color = accent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
            shape = RoundedCornerShape(7.dp),
          ) {
            Text(
              text = course.category.ifBlank { "General" },
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.SemiBold,
              color = accent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        if (trailingContent != null) {
          Spacer(Modifier.width(6.dp))
          trailingContent()
        } else {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open ${course.title}",
            tint = accent,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      // Main magazine body with Nunito title & colorful metadata chips
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = metrics.cardPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StylishIconBadge(
          icon = Icons.Filled.Book,
          contentDescription = course.title,
          accentColor = accent,
          style = IconBadgeStyle.RINGED_CIRCLE,
          size = if (metrics.isVeryCompactWidth) 38.dp else 44.dp,
          iconSize = 20.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Text(
            text = course.title,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = NunitoFontFamily),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = tokens.fuchsiaAccent,
              )
              Text(
                text = course.instructor,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              color = tokens.tealBg,
              shape = RoundedCornerShape(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Folder,
                  contentDescription = null,
                  modifier = Modifier.size(12.dp),
                  tint = tokens.tealAccent,
                )
                Text(
                  text = "${course.materialCount} files",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  color = tokens.tealAccent,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            if (course.practiceQuestionCount > 0L || course.finalQuestionCount > 0L) {
              Surface(
                color = tokens.amberBg,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "P:${course.practiceQuestionCount} · F:${course.finalQuestionCount}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  color = tokens.amberAccent,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun MaterialItemCard(
  material: CourseMaterial,
  isLocked: Boolean,
  onOpenClick: () -> Unit,
  modifier: Modifier = Modifier,
  onMoveClick: (() -> Unit)? = null,
  onDeleteClick: (() -> Unit)? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  val accent = when (material.parsedType) {
    MaterialFileType.PDF -> tokens.dangerText
    MaterialFileType.PPT -> tokens.warningText
    MaterialFileType.DOCX -> tokens.primaryAccent
  }
  val hasFolder = material.mainFolderName.isNotBlank() || material.subFolderName.isNotBlank()

  TonalInsetCard(
    onClick = onOpenClick,
    enabled = !isLocked,
    accentColor = accent,
    modifier = modifier
      .fillMaxWidth()
      .testTag("material_card_${material.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MaterialTypeBadge(fileType = material.parsedType)
      Spacer(Modifier.width(12.dp))
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = material.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${material.fileName} • ${PortalFormatters.formatFileSize(material.fileSizeBytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (hasFolder) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Folder,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = material.folderPathLabel(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Spacer(Modifier.width(6.dp))
      if (isLocked) {
        StylishIconBadge(
          icon = Icons.Filled.Lock,
          contentDescription = "Locked due to expired license",
          accentColor = tokens.dangerText,
          style = IconBadgeStyle.OUTLINED_GEM,
          size = 36.dp,
          iconSize = 18.dp,
        )
      } else {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PortalActionIconPill(
            icon = Icons.Filled.Visibility,
            contentDescription = "View ${material.title}",
            onClick = onOpenClick,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("open_material_${material.id}"),
          )
          if (onMoveClick != null) {
            PortalActionIconPill(
              icon = Icons.AutoMirrored.Filled.DriveFileMove,
              contentDescription = "Move ${material.title} to folder",
              onClick = onMoveClick,
              tint = tokens.tealAccent,
              modifier = Modifier.testTag("move_material_${material.id}"),
            )
          }
          if (onDeleteClick != null) {
            PortalActionIconPill(
              icon = Icons.Filled.DeleteOutline,
              contentDescription = "Delete material",
              onClick = onDeleteClick,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("delete_material_${material.id}"),
            )
          }
        }
      }
    }
  }
}

fun isAndroidEmulator(): Boolean {
  val fingerprint = Build.FINGERPRINT.lowercase()
  val model = Build.MODEL.lowercase()
  val manufacturer = Build.MANUFACTURER.lowercase()
  val brand = Build.BRAND.lowercase()
  val device = Build.DEVICE.lowercase()
  val product = Build.PRODUCT.lowercase()
  val hardware = Build.HARDWARE.lowercase()
  return fingerprint.startsWith("generic") ||
    fingerprint.startsWith("unknown") ||
    fingerprint.contains("emulator") ||
    model.contains("google_sdk") ||
    model.contains("emulator") ||
    model.contains("android sdk built for") ||
    model.contains("sdk_gphone") ||
    manufacturer.contains("genymotion") ||
    (brand.startsWith("generic") && device.startsWith("generic")) ||
    product.contains("sdk") ||
    product.contains("emulator") ||
    product.contains("simulator") ||
    product.contains("vbox86p") ||
    hardware.contains("goldfish") ||
    hardware.contains("ranchu") ||
    hardware.contains("vsoc")
}

/**
 * Fail-closed screenshot & screen-recording permission local:
 * `false` everywhere (Launch, Login, Staff, Students, Exams, Document Viewers)
 * and `true` ONLY for an authenticated Super Admin session.
 */
val LocalScreenshotsAllowed = staticCompositionLocalOf { false }

fun isScreenshotsAllowedForRole(role: UserRole?): Boolean =
  role == UserRole.SUPER_ADMIN

@Composable
fun currentDialogSecurePolicy(): SecureFlagPolicy =
  if (LocalScreenshotsAllowed.current) SecureFlagPolicy.SecureOff else SecureFlagPolicy.SecureOn

fun applyWindowScreenshotPolicy(
  window: android.view.Window?,
  allowScreenshots: Boolean,
) {
  if (window == null) return
  if (allowScreenshots) {
    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
  } else {
    window.setFlags(
      WindowManager.LayoutParams.FLAG_SECURE,
      WindowManager.LayoutParams.FLAG_SECURE,
    )
  }
  runCatching {
    val decorView = window.peekDecorView()
    if (decorView != null && decorView.isAttachedToWindow) {
      window.windowManager?.updateViewLayout(decorView, window.attributes)
    }
  }
}

fun applyActivityScreenshotPolicy(
  activity: android.app.Activity,
  allowScreenshots: Boolean,
) {
  applyWindowScreenshotPolicy(activity.window, allowScreenshots)
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    runCatching {
      activity.setRecentsScreenshotEnabled(allowScreenshots)
    }
  }
}

@Composable
fun SecureDialogWindowFlag() {
  val view = LocalView.current
  val allowScreenshots = LocalScreenshotsAllowed.current
  DisposableEffect(view, allowScreenshots) {
    var dialogWindow: android.view.Window? = null
    var parent: android.view.ViewParent? = view.parent
    while (parent != null) {
      if (parent is DialogWindowProvider) {
        dialogWindow = parent.window
        break
      }
      parent = parent.parent
    }
    applyWindowScreenshotPolicy(dialogWindow, allowScreenshots)
    onDispose {}
  }
}

private fun comfortColorFilterFor(mode: ReaderComfortMode): ColorFilter? = when (mode) {
  ReaderComfortMode.DAYLIGHT -> null
  ReaderComfortMode.WARM_SEPIA -> ColorFilter.colorMatrix(
    ColorMatrix(
      floatArrayOf(
        0.96f, 0.04f, 0.00f, 0f, 10f,
        0.02f, 0.90f, 0.02f, 0f, 4f,
        0.00f, 0.04f, 0.74f, 0f, -8f,
        0.00f, 0.00f, 0.00f, 1f, 0f,
      )
    )
  )
  ReaderComfortMode.NIGHT_EYECARE -> ColorFilter.colorMatrix(
    ColorMatrix(
      floatArrayOf(
        -0.88f, 0f, 0f, 0f, 232f,
        0f, -0.88f, 0f, 0f, 228f,
        0f, 0f, -0.82f, 0f, 214f,
        0f, 0f, 0f, 1f, 0f,
      )
    )
  )
}

@Composable
fun PdfViewerDialog(
  material: CourseMaterial,
  pdfFile: File,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val designConfig = LocalPortalDesignConfig.current
  val coroutineScope = rememberCoroutineScope()
  val bookmarkKey = remember(material.id, material.driveFileId, material.fileName) {
    material.id.ifBlank { material.driveFileId.ifBlank { material.fileName } }
  }

  var pageCount by remember(pdfFile) { mutableIntStateOf(0) }
  var renderError by remember(pdfFile) { mutableStateOf<String?>(null) }
  var zoomScale by remember(pdfFile) { mutableFloatStateOf(1f) }
  var chromeVisible by remember(pdfFile) { mutableStateOf(!designConfig.readerAutoHideChrome) }
  var comfortMode by remember(pdfFile) { mutableStateOf(designConfig.readerComfortMode) }
  var bookmarkedPage by remember(bookmarkKey) {
    mutableIntStateOf(ThemePreferences.loadDocumentBookmarkPage(context, bookmarkKey))
  }
  val renderMutex = remember(pdfFile) { Mutex() }
  val lazyListState = rememberLazyListState()

  val animatedZoomDisplay by animateFloatAsState(
    targetValue = zoomScale,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = if (designConfig.animationsEnabled) Spring.StiffnessMediumLow else Spring.StiffnessHigh,
    ),
    label = "pdf_zoom_spring",
  )

  val currentPageIndex by remember {
    derivedStateOf { lazyListState.firstVisibleItemIndex }
  }
  val readingProgress by remember(pageCount) {
    derivedStateOf {
      if (pageCount <= 0) 0f
      else ((lazyListState.firstVisibleItemIndex + 1).toFloat() / pageCount.toFloat()).coerceIn(0f, 1f)
    }
  }
  val animatedProgress by animateFloatAsState(
    targetValue = readingProgress,
    animationSpec = tween(durationMillis = if (designConfig.animationsEnabled) 220 else 0),
    label = "pdf_reading_progress",
  )

  val renderTier = when {
    zoomScale <= 1.25f -> 1
    zoomScale <= 2.25f -> 2
    else -> 3
  }
  val pageCache = remember(pdfFile, renderTier) {
    LruCache<Int, Bitmap>(8)
  }

  val rendererHolder = remember(pdfFile) {
    var fd: ParcelFileDescriptor? = null
    try {
      fd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
      val renderer = PdfRenderer(fd)
      pageCount = renderer.pageCount
      Pair(fd, renderer)
    } catch (e: Throwable) {
      try {
        fd?.close()
      } catch (_: Exception) {
      }
      renderError = e.localizedMessage ?: "Unable to render PDF"
      null
    }
  }

  DisposableEffect(rendererHolder) {
    onDispose {
      try {
        rendererHolder?.second?.close()
        rendererHolder?.first?.close()
      } catch (_: Exception) {
      }
    }
  }

  val readerBackdropColor = when (comfortMode) {
    ReaderComfortMode.DAYLIGHT -> Color(0xFF111827)
    ReaderComfortMode.WARM_SEPIA -> Color(0xFF2B2118)
    ReaderComfortMode.NIGHT_EYECARE -> Color(0xFF090D16)
  }
  val comfortFilter = remember(comfortMode) { comfortColorFilterFor(comfortMode) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      securePolicy = currentDialogSecurePolicy(),
    ),
  ) {
    SecureDialogWindowFlag()
    val tokens = LocalPortalGlassTokens.current
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = readerBackdropColor,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        // Collapsible Full-Screen Header with smooth animation
        AnimatedVisibility(
          visible = chromeVisible,
          enter = expandVertically(tween(if (designConfig.animationsEnabled) 220 else 0)) + fadeIn(),
          exit = shrinkVertically(tween(if (designConfig.animationsEnabled) 180 else 0)) + fadeOut(),
        ) {
          Surface(
            color = tokens.glassSurfaceElevated,
            border = BorderStroke(1.dp, tokens.glassBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  onClick = onDismiss,
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bounceClick()
                    .testTag("pdf_close_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Close PDF viewer",
                      tint = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "Close",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = material.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val screenshotsAllowed = LocalScreenshotsAllowed.current
                  val protectionSuffix = if (screenshotsAllowed) {
                    "View-Only (Super Admin)"
                  } else {
                    "Protected (No Share/Screenshot)"
                  }
                  Text(
                    text = if (pageCount > 0) {
                      "Pg ${currentPageIndex + 1}/$pageCount • $protectionSuffix"
                    } else {
                      "${material.fileName} • $protectionSuffix"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                // Bookmark current page button
                IconButton(
                  onClick = {
                    if (bookmarkedPage == currentPageIndex) {
                      ThemePreferences.clearDocumentBookmark(context, bookmarkKey)
                      bookmarkedPage = -1
                    } else {
                      ThemePreferences.saveDocumentBookmarkPage(context, bookmarkKey, currentPageIndex)
                      bookmarkedPage = currentPageIndex
                    }
                  },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bounceClick()
                    .testTag("pdf_bookmark_button"),
                ) {
                  Icon(
                    imageVector = if (bookmarkedPage == currentPageIndex) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (bookmarkedPage == currentPageIndex) "Remove bookmark on page ${currentPageIndex + 1}" else "Bookmark page ${currentPageIndex + 1}",
                    tint = if (bookmarkedPage == currentPageIndex) tokens.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                // Eye-Care Comfort Mode cycler
                Surface(
                  onClick = {
                    comfortMode = when (comfortMode) {
                      ReaderComfortMode.DAYLIGHT -> ReaderComfortMode.WARM_SEPIA
                      ReaderComfortMode.WARM_SEPIA -> ReaderComfortMode.NIGHT_EYECARE
                      ReaderComfortMode.NIGHT_EYECARE -> ReaderComfortMode.DAYLIGHT
                    }
                  },
                  shape = RoundedCornerShape(designConfig.corners.smallDp),
                  color = tokens.primaryAccentBg,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bounceClick()
                    .testTag("pdf_comfort_mode_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = when (comfortMode) {
                        ReaderComfortMode.DAYLIGHT -> Icons.Filled.LightMode
                        ReaderComfortMode.WARM_SEPIA -> Icons.Filled.MenuBook
                        ReaderComfortMode.NIGHT_EYECARE -> Icons.Filled.DarkMode
                      },
                      contentDescription = "Reading mode: ${comfortMode.label}",
                      tint = tokens.primaryAccent,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = comfortMode.shortLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = tokens.primaryAccent,
                    )
                  }
                }
              }

              // Zoom Bar + Resume Bookmark Chip
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (bookmarkedPage in 0 until pageCount && bookmarkedPage != currentPageIndex) {
                  Surface(
                    onClick = {
                      coroutineScope.launch {
                        lazyListState.animateScrollToItem(bookmarkedPage)
                      }
                    },
                    shape = RoundedCornerShape(50),
                    color = tokens.amberBg,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bounceClick()
                      .testTag("pdf_resume_bookmark_chip"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = tokens.amberAccent,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = "Jump Pg ${bookmarkedPage + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.amberAccent,
                        maxLines = 1,
                      )
                    }
                  }
                  Spacer(Modifier.weight(1f))
                } else {
                  Text(
                    text = "Tap page to hide bars • Double-tap to zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    onClick = { zoomScale = (zoomScale - 0.25f).coerceIn(0.75f, 3.5f) },
                    enabled = zoomScale > 0.75f,
                    shape = RoundedCornerShape(designConfig.corners.smallDp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bounceClick(enabled = zoomScale > 0.75f)
                      .testTag("pdf_zoom_out_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Remove,
                      contentDescription = "Zoom out PDF",
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                  }
                  Surface(
                    onClick = { zoomScale = 1f },
                    shape = RoundedCornerShape(designConfig.corners.smallDp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bounceClick()
                      .testTag("pdf_zoom_reset_button"),
                  ) {
                    AnimatedContent(
                      targetState = "${(zoomScale * 100).roundToInt()}%",
                      transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                      label = "pdf_zoom_readout",
                    ) { label ->
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                      )
                    }
                  }
                  Surface(
                    onClick = { zoomScale = (zoomScale + 0.25f).coerceIn(0.75f, 3.5f) },
                    enabled = zoomScale < 3.5f,
                    shape = RoundedCornerShape(designConfig.corners.smallDp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bounceClick(enabled = zoomScale < 3.5f)
                      .testTag("pdf_zoom_in_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Add,
                      contentDescription = "Zoom in PDF",
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // Always-visible sleek reading progress indicator
        if (pageCount > 0) {
          LinearProgressIndicator(
            progress = { animatedProgress },
            color = tokens.primaryAccent,
            trackColor = Color.White.copy(alpha = 0.16f),
            modifier = Modifier
              .fillMaxWidth()
              .height(3.dp)
              .testTag("pdf_reading_progress_bar"),
          )
        }

        BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(readerBackdropColor)
            .pointerInput(Unit) {
              detectTapGestures(
                onTap = { chromeVisible = !chromeVisible },
                onDoubleTap = {
                  zoomScale = when {
                    zoomScale < 1.5f -> 1.75f
                    zoomScale < 2.25f -> 2.5f
                    else -> 1f
                  }
                },
              )
            }
            .pointerInput(Unit) {
              awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                  val event = awaitPointerEvent()
                  val pressedCount = event.changes.count { it.pressed }
                  if (pressedCount >= 2) {
                    val zoomChange = event.calculateZoom()
                    if (zoomChange != 1f) {
                      zoomScale = (zoomScale * zoomChange).coerceIn(0.75f, 3.5f)
                      event.changes.forEach { it.consume() }
                    }
                  }
                } while (event.changes.any { it.pressed })
              }
            },
        ) {
          val viewportWidth = maxWidth
          when {
            renderError != null -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                  text = renderError!!,
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                  modifier = Modifier.padding(24.dp),
                )
              }
            }
            rendererHolder == null || pageCount <= 0 -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
              }
            }
            else -> {
              val horizontalScroll = rememberScrollState()
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .horizontalScroll(horizontalScroll, enabled = zoomScale > 1.02f),
              ) {
                val targetWidth = (viewportWidth * animatedZoomDisplay).coerceAtLeast(viewportWidth)
                LazyColumn(
                  state = lazyListState,
                  modifier = Modifier
                    .width(targetWidth)
                    .testTag("pdf_scroll_pages_list"),
                  contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(
                    count = pageCount,
                    key = { idx -> "pdf_page_${idx}_tier_${renderTier}" },
                  ) { pageIndex ->
                    PdfScrollPageCard(
                      pageIndex = pageIndex,
                      pageCount = pageCount,
                      renderer = rendererHolder.second,
                      renderMutex = renderMutex,
                      pageCache = pageCache,
                      renderTier = renderTier,
                      colorFilter = comfortFilter,
                      isBookmarked = bookmarkedPage == pageIndex,
                    )
                  }
                }
              }

              // Floating restore-controls pill when in Focus Reading Mode
              if (!chromeVisible) {
                Surface(
                  onClick = { chromeVisible = true },
                  color = tokens.glassSurfaceElevated.copy(alpha = 0.92f),
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(1.dp, tokens.glassBorder),
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .minimumInteractiveComponentSize()
                    .bounceClick()
                    .testTag("pdf_restore_controls_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      Icons.Filled.FullscreenExit,
                      contentDescription = "Show reader controls",
                      tint = tokens.primaryAccent,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = "${currentPageIndex + 1}/$pageCount",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }
        }

        // Animated Bottom Page Navigator & Scrubber Bar
        AnimatedVisibility(
          visible = chromeVisible && pageCount > 1,
          enter = expandVertically(tween(if (designConfig.animationsEnabled) 200 else 0)) + fadeIn(),
          exit = shrinkVertically(tween(if (designConfig.animationsEnabled) 180 else 0)) + fadeOut(),
        ) {
          Surface(
            color = tokens.glassSurfaceElevated,
            border = BorderStroke(1.dp, tokens.glassBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("pdf_page_navigator_bar"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              IconButton(
                onClick = {
                  if (currentPageIndex > 0) {
                    coroutineScope.launch { lazyListState.animateScrollToItem(currentPageIndex - 1) }
                  }
                },
                enabled = currentPageIndex > 0,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("pdf_prev_page_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  contentDescription = "Previous page",
                )
              }
              Slider(
                value = currentPageIndex.toFloat(),
                onValueChange = { target ->
                  val idx = target.roundToInt().coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                  coroutineScope.launch { lazyListState.scrollToItem(idx) }
                },
                valueRange = 0f..(pageCount - 1).coerceAtLeast(1).toFloat(),
                modifier = Modifier
                  .weight(1f)
                  .testTag("pdf_page_slider"),
              )
              IconButton(
                onClick = {
                  if (currentPageIndex < pageCount - 1) {
                    coroutineScope.launch { lazyListState.animateScrollToItem(currentPageIndex + 1) }
                  }
                },
                enabled = currentPageIndex < pageCount - 1,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("pdf_next_page_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = "Next page",
                )
              }
              AnimatedContent(
                targetState = "${currentPageIndex + 1}/$pageCount",
                transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(100)) },
                label = "pdf_footer_page_count",
              ) { text ->
                Text(
                  text = text,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = tokens.primaryAccent,
                  modifier = Modifier.padding(end = 4.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PdfScrollPageCard(
  pageIndex: Int,
  pageCount: Int,
  renderer: PdfRenderer,
  renderMutex: Mutex,
  pageCache: LruCache<Int, Bitmap>,
  renderTier: Int,
  colorFilter: ColorFilter? = null,
  isBookmarked: Boolean = false,
) {
  var bitmap by remember(pageIndex, renderTier) {
    mutableStateOf(pageCache.get(pageIndex))
  }

  LaunchedEffect(pageIndex, renderTier, renderer) {
    if (bitmap != null) return@LaunchedEffect
    val rendered = withContext(Dispatchers.IO) {
      renderMutex.withLock {
        pageCache.get(pageIndex)?.let { return@withLock it }
        if (pageIndex !in 0 until renderer.pageCount) return@withLock null
        val page = renderer.openPage(pageIndex)
        try {
          val targetWidth = when (renderTier) {
            1 -> (page.width * 2).coerceIn(720, 1600)
            2 -> (page.width * 3).coerceIn(1080, 2200)
            else -> (page.width * 4).coerceIn(1440, 2800)
          }
          val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
          val targetHeight = (targetWidth * aspect).roundToInt().coerceIn(400, 3800)
          val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
          bmp.eraseColor(android.graphics.Color.WHITE)
          page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
          pageCache.put(pageIndex, bmp)
          bmp
        } finally {
          page.close()
        }
      }
    }
    bitmap = rendered
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = Color.White,
      shadowElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      val currentBmp = bitmap
      if (currentBmp == null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(28.dp))
        }
      } else {
        Image(
          bitmap = currentBmp.asImageBitmap(),
          contentDescription = "PDF page ${pageIndex + 1}",
          colorFilter = colorFilter,
          modifier = Modifier.fillMaxWidth(),
          contentScale = ContentScale.FillWidth,
        )
      }
    }
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (isBookmarked) {
        Icon(
          imageVector = Icons.Filled.Bookmark,
          contentDescription = "Bookmarked page",
          tint = Color(0xFFFBBF24),
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = if (isBookmarked) "Page ${pageIndex + 1} of $pageCount • Bookmarked" else "Page ${pageIndex + 1} of $pageCount",
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.80f),
      )
    }
  }
}

internal fun normalizeInAppPreviewUrl(rawUrl: String): String? {
  val trimmed = rawUrl.trim()
  if (trimmed.isBlank()) return null
  val parsed = runCatching { android.net.Uri.parse(trimmed) }.getOrNull() ?: return null
  if (!parsed.scheme.equals("https", ignoreCase = true)) return null
  val host = parsed.host?.lowercase(Locale.US).orEmpty()
  if (host != "drive.google.com" && host != "docs.google.com") return null
  val fileIdMatch = Regex("/d/([a-zA-Z0-9_\\-]+)").find(parsed.path.orEmpty())
  if (fileIdMatch != null && host == "drive.google.com") {
    return "https://drive.google.com/file/d/${fileIdMatch.groupValues[1]}/preview"
  }
  val queryId = parsed.getQueryParameter("id")?.trim().orEmpty()
  if (queryId.isNotBlank() && host == "drive.google.com") {
    return "https://drive.google.com/file/d/$queryId/preview"
  }
  return trimmed.replace(Regex("/view(\\?.*)?$"), "/preview")
}

internal fun isAllowedInAppPreviewNavigationUrl(rawUrl: String): Boolean {
  val trimmed = rawUrl.trim()
  if (trimmed.isBlank()) return false
  val parsed = runCatching { android.net.Uri.parse(trimmed) }.getOrNull() ?: return false
  if (!parsed.scheme.equals("https", ignoreCase = true)) return false
  val host = parsed.host?.lowercase(Locale.US).orEmpty()
  if (host != "drive.google.com" && host != "docs.google.com") return false
  val pathLower = parsed.path?.lowercase(Locale.US).orEmpty()
  val queryLower = parsed.query?.lowercase(Locale.US).orEmpty()
  if (
    queryLower.contains("export=download") ||
    queryLower.contains("usp=sharing") ||
    pathLower.startsWith("/uc") ||
    pathLower.contains("/view")
  ) {
    return false
  }
  return true
}

@Composable
fun InAppDocumentPreviewDialog(
  material: CourseMaterial,
  previewUrl: String,
  onDismiss: () -> Unit,
) {
  val designConfig = LocalPortalDesignConfig.current
  var isLoading by remember { mutableStateOf(true) }
  var zoomPercent by remember { mutableIntStateOf(100) }
  var chromeVisible by remember { mutableStateOf(!designConfig.readerAutoHideChrome) }
  var comfortMode by remember { mutableStateOf(designConfig.readerComfortMode) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      securePolicy = currentDialogSecurePolicy(),
    ),
  ) {
    SecureDialogWindowFlag()
    val tokens = LocalPortalGlassTokens.current
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        AnimatedVisibility(
          visible = chromeVisible,
          enter = expandVertically(tween(if (designConfig.animationsEnabled) 220 else 0)) + fadeIn(),
          exit = shrinkVertically(tween(if (designConfig.animationsEnabled) 180 else 0)) + fadeOut(),
        ) {
          Surface(
            color = tokens.glassSurfaceElevated,
            border = BorderStroke(1.dp, tokens.glassBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  onClick = onDismiss,
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bounceClick()
                    .testTag("doc_close_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Close document viewer",
                      tint = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "Close",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = material.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val screenshotsAllowed = LocalScreenshotsAllowed.current
                  Text(
                    text = if (screenshotsAllowed) {
                      "${material.fileType} View-Only (Super Admin)"
                    } else {
                      "${material.fileType} Protected (No Share/Download/Screenshot)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                IconButton(
                  onClick = {
                    isLoading = true
                    webViewRef?.reload()
                  },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("doc_refresh_button"),
                ) {
                  Icon(Icons.Filled.Refresh, contentDescription = "Reload document")
                }

                IconButton(
                  onClick = { chromeVisible = false },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("doc_focus_mode_button"),
                ) {
                  Icon(Icons.Filled.Fullscreen, contentDescription = "Hide viewer controls")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  onClick = {
                    comfortMode = when (comfortMode) {
                      ReaderComfortMode.DAYLIGHT -> ReaderComfortMode.WARM_SEPIA
                      ReaderComfortMode.WARM_SEPIA -> ReaderComfortMode.NIGHT_EYECARE
                      ReaderComfortMode.NIGHT_EYECARE -> ReaderComfortMode.DAYLIGHT
                    }
                  },
                  shape = RoundedCornerShape(designConfig.corners.smallDp),
                  color = tokens.primaryAccentBg,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bounceClick()
                    .testTag("doc_comfort_mode_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = when (comfortMode) {
                        ReaderComfortMode.DAYLIGHT -> Icons.Filled.LightMode
                        ReaderComfortMode.WARM_SEPIA -> Icons.Filled.MenuBook
                        ReaderComfortMode.NIGHT_EYECARE -> Icons.Filled.DarkMode
                      },
                      contentDescription = "Reading mode: ${comfortMode.label}",
                      tint = tokens.primaryAccent,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = comfortMode.shortLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = tokens.primaryAccent,
                    )
                  }
                }

                Spacer(Modifier.weight(1f))

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    onClick = {
                      zoomPercent = (zoomPercent - 25).coerceIn(75, 250)
                      webViewRef?.zoomOut()
                      webViewRef?.settings?.textZoom = zoomPercent
                    },
                    enabled = zoomPercent > 75,
                    shape = RoundedCornerShape(designConfig.corners.smallDp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bounceClick(enabled = zoomPercent > 75)
                      .testTag("doc_zoom_out_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Remove,
                      contentDescription = "Zoom out document",
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                  }
                  Surface(
                    onClick = {
                      zoomPercent = 100
                      webViewRef?.setInitialScale(100)
                      webViewRef?.settings?.textZoom = 100
                    },
                    shape = RoundedCornerShape(designConfig.corners.smallDp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bounceClick()
                      .testTag("doc_zoom_reset_button"),
                  ) {
                    AnimatedContent(
                      targetState = "$zoomPercent%",
                      transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                      label = "doc_zoom_readout",
                    ) { label ->
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                      )
                    }
                  }
                  Surface(
                    onClick = {
                      zoomPercent = (zoomPercent + 25).coerceIn(75, 250)
                      webViewRef?.zoomIn()
                      webViewRef?.settings?.textZoom = zoomPercent
                    },
                    enabled = zoomPercent < 250,
                    shape = RoundedCornerShape(designConfig.corners.smallDp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bounceClick(enabled = zoomPercent < 250)
                      .testTag("doc_zoom_in_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Add,
                      contentDescription = "Zoom in document",
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }

        if (isLoading) {
          LinearProgressIndicator(
            color = tokens.primaryAccent,
            modifier = Modifier.fillMaxWidth().height(3.dp),
          )
        }

        val safePreviewUrl = remember(previewUrl) {
          normalizeInAppPreviewUrl(previewUrl)?.takeIf { isAllowedInAppPreviewNavigationUrl(it) }
        }

        DisposableEffect(Unit) {
          onDispose {
            webViewRef?.let { wv ->
              runCatching {
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.clearHistory()
                wv.removeAllViews()
                wv.destroy()
              }
            }
            webViewRef = null
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          if (safePreviewUrl == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Text(
                text = "Blocked untrusted or downloadable URL. Only View-Only HTTPS Drive previews are permitted.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
              )
            }
          } else {
            AndroidView(
              factory = { ctx ->
                WebView(ctx).apply {
                  settings.javaScriptEnabled = true
                  settings.javaScriptCanOpenWindowsAutomatically = false
                  settings.setSupportMultipleWindows(true)
                  settings.allowFileAccess = false
                  settings.allowContentAccess = false
                  @Suppress("DEPRECATION")
                  settings.allowFileAccessFromFileURLs = false
                  @Suppress("DEPRECATION")
                  settings.allowUniversalAccessFromFileURLs = false
                  settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                  settings.domStorageEnabled = false
                  settings.setSupportZoom(true)
                  settings.builtInZoomControls = true
                  settings.displayZoomControls = false
                  settings.loadWithOverviewMode = true
                  settings.useWideViewPort = true
                  isLongClickable = false
                  isHapticFeedbackEnabled = false
                  setOnLongClickListener { true }
                  setDownloadListener { _, _, _, _, _ -> }
                  webChromeClient = object : WebChromeClient() {
                    override fun onCreateWindow(
                      view: WebView?,
                      isDialog: Boolean,
                      isUserGesture: Boolean,
                      resultMsg: android.os.Message?,
                    ): Boolean = false
                  }
                  webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                      view: WebView?,
                      request: WebResourceRequest?,
                    ): Boolean {
                      val candidate = request?.url?.toString().orEmpty()
                      return !isAllowedInAppPreviewNavigationUrl(candidate)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                      isLoading = false
                      view?.evaluateJavascript(
                        "(function(){try{var s=document.createElement('style');s.innerHTML='*{-webkit-user-select:none!important;user-select:none!important;-webkit-touch-callout:none!important;}[aria-label*=\"Pop-out\"],[aria-label*=\"Download\"],[aria-label*=\"Share\"],[aria-label*=\"Print\"],[data-tooltip*=\"Pop-out\"],[data-tooltip*=\"Download\"],[data-tooltip*=\"Share\"],[data-tooltip*=\"Print\"],.ndfHFb-c4YZDc-Wrql6b{display:none!important;pointer-events:none!important;}';(document.head||document.documentElement).appendChild(s);document.addEventListener('contextmenu',function(e){e.preventDefault();},true);document.addEventListener('copy',function(e){e.preventDefault();},true);}catch(e){}})();",
                        null,
                      )
                    }
                  }
                  webViewRef = this
                  loadUrl(safePreviewUrl)
                }
              },
              update = { view ->
                view.settings.textZoom = zoomPercent
              },
              modifier = Modifier.fillMaxSize(),
            )
            // Non-blocking eye-care tint overlay (passes touches directly to WebView)
            val tintOverlay = when (comfortMode) {
              ReaderComfortMode.DAYLIGHT -> Color.Transparent
              ReaderComfortMode.WARM_SEPIA -> Color(0x28D97706)
              ReaderComfortMode.NIGHT_EYECARE -> Color(0x380F172A)
            }
            if (tintOverlay != Color.Transparent) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(tintOverlay),
              )
            }
            if (!chromeVisible) {
              Surface(
                onClick = { chromeVisible = true },
                color = tokens.glassSurfaceElevated.copy(alpha = 0.92f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, tokens.glassBorder),
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(14.dp)
                  .minimumInteractiveComponentSize()
                  .bounceClick()
                  .testTag("doc_restore_controls_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    Icons.Filled.FullscreenExit,
                    contentDescription = "Show document controls",
                    tint = tokens.primaryAccent,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Controls",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
            if (isLoading) {
              CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
          }
        }
      }
    }
  }
}

@Composable
fun AnimatedExamTimer(
  displaySeconds: Long,
  totalLimitSeconds: Long,
  isCountdown: Boolean,
  modifier: Modifier = Modifier,
) {
  val fraction = if (isCountdown && totalLimitSeconds > 0L) {
    (displaySeconds.toFloat() / totalLimitSeconds.toFloat()).coerceIn(0f, 1f)
  } else {
    1f
  }
  val isLowTime = isCountdown && displaySeconds <= 60L
  val isMidWarning = isCountdown && !isLowTime && fraction <= 0.35f

  val animatedFraction by animateFloatAsState(
    targetValue = fraction,
    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
    label = "exam_timer_ring_fraction",
  )

  val tokens = LocalPortalGlassTokens.current
  val targetAccentColor = when {
    isLowTime -> tokens.dangerText
    isMidWarning -> tokens.warningText
    else -> tokens.primaryAccent
  }
  val targetBgColor = when {
    isLowTime -> tokens.dangerBg
    isMidWarning -> tokens.warningBg
    else -> tokens.primaryAccentBg
  }

  val accentColor by animateColorAsState(
    targetValue = targetAccentColor,
    animationSpec = tween(durationMillis = 450),
    label = "exam_timer_accent",
  )
  val bgColor by animateColorAsState(
    targetValue = targetBgColor,
    animationSpec = tween(durationMillis = 450),
    label = "exam_timer_bg",
  )

  val infiniteTransition = rememberInfiniteTransition(label = "exam_timer_infinite")
  val lowTimePulseScale by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = if (isLowTime) 1.06f else 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 550, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "exam_timer_pulse",
  )
  val untimedRotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 4000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "exam_timer_sweep",
  )

  val mins = displaySeconds / 60L
  val secs = displaySeconds % 60L
  val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)

  Surface(
    modifier = modifier
      .graphicsLayer {
        scaleX = lowTimePulseScale
        scaleY = lowTimePulseScale
      }
      .testTag("animated_exam_timer"),
    color = bgColor,
    shape = RoundedCornerShape(50),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val strokePx = 3.dp.toPx()
          drawArc(
            color = accentColor.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
          )
          if (isCountdown) {
            drawArc(
              color = accentColor,
              startAngle = -90f,
              sweepAngle = 360f * animatedFraction,
              useCenter = false,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
          } else {
            drawArc(
              color = accentColor,
              startAngle = untimedRotation - 90f,
              sweepAngle = 110f,
              useCenter = false,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
          }
        }
      }

      AnimatedContent(
        targetState = formattedTime,
        transitionSpec = {
          (slideInVertically { -it / 2 } + fadeIn(tween(180)))
            .togetherWith(slideOutVertically { it / 2 } + fadeOut(tween(180)))
        },
        label = "exam_timer_text_tick",
      ) { timeText ->
        Text(
          text = if (isCountdown) timeText else "Elapsed $timeText",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = accentColor,
        )
      }
    }
  }
}

object PortalWishesCatalog {
  private val todayFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
  }

  private val generalWishes = listOf(
    "Wishing you a focused, productive, and joyful day of learning and growth.",
    "Small consistent steps every day build extraordinary mastery. Have a wonderful day ahead!",
    "May today bring clarity to your studies, confidence to your exams, and pride in your progress.",
    "Every new concept you master today opens a brighter door for tomorrow. Keep shining!",
    "Wishing you calm focus, sharp thinking, and rewarding moments throughout the day.",
    "Great achievements begin with curiosity and steady effort. Make today count!",
  )

  private val facultyWishes = listOf(
    "Thank you for guiding and inspiring learners every day. Wishing you a smooth, rewarding session!",
    "Your mentorship shapes confident futures. Wishing you an energized and impactful day ahead.",
    "Wishing you clarity, efficiency, and proud milestones across every batch and assessment today.",
    "Every question crafted and lesson shared empowers a student's journey. Have a wonderful day!",
  )

  fun timeOfDayGreeting(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
    return when {
      hourOfDay < 12 -> "🌅 Good Morning"
      hourOfDay < 17 -> "☀️ Good Afternoon"
      hourOfDay < 21 -> "🌆 Good Evening"
      else -> "🌙 Good Night"
    }
  }

  fun formattedToday(): String = todayFormatter.get()?.format(Date()).orEmpty()

  fun dailyWish(roleLabel: String? = null, offset: Int = 0): String {
    val isFaculty = roleLabel?.lowercase()?.let {
      it.contains("admin") || it.contains("staff") || it.contains("faculty")
    } == true
    val pool = if (isFaculty) facultyWishes else generalWishes
    val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val index = abs(daySeed + offset) % pool.size
    return pool[index]
  }

  fun examBestWishesGreeting(studentName: String = ""): String {
    val clean = studentName.trim()
    return if (clean.isNotBlank()) {
      "🍀 All the Best, $clean! Stay calm, focus well, and shine in your exam."
    } else {
      "🍀 All the Best! Stay calm, focus well, and shine in your exam."
    }
  }
}

@Composable
fun PortalWelcomeDialog(
  userName: String?,
  roleLabel: String?,
  achievementTags: List<String> = emptyList(),
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val greeting = PortalWishesCatalog.timeOfDayGreeting()
  val displayTitle = if (!userName.isNullOrBlank()) "$greeting, $userName!" else "$greeting!"
  var wishOffset by remember { mutableIntStateOf(0) }
  val wishMessage = remember(roleLabel, wishOffset) {
    PortalWishesCatalog.dailyWish(roleLabel = roleLabel, offset = wishOffset)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
  ) {
    SecureDialogWindowFlag()
    GlassCard(
      shape = RoundedCornerShape(26.dp),
      elevated = true,
      accentColor = tokens.primaryAccent,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 460.dp)
        .testTag("app_welcome_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(if (metrics.isVeryCompactWidth) 14.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(
            color = tokens.primaryAccentBg,
            shape = RoundedCornerShape(50),
            modifier = Modifier.weight(1f, fill = false),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = roleLabel ?: "Institute Portal",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primaryAccent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(
              Icons.Filled.Close,
              contentDescription = "Close welcome greeting",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = PortalWishesCatalog.formattedToday(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Warm Neumorphic Daily Wishes Card (no achievement tags)
        Surface(
          color = if (tokens.isDark) tokens.primaryAccentBg.copy(alpha = 0.55f) else tokens.primaryAccentBg.copy(alpha = 0.50f),
          contentColor = MaterialTheme.colorScheme.onSurface,
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, tokens.primaryAccent.copy(alpha = if (tokens.isDark) 0.45f else 0.25f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("welcome_wishes_card"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              color = tokens.primaryAccent.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
              shape = CircleShape,
              modifier = Modifier.size(34.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.FormatQuote,
                  contentDescription = null,
                  tint = tokens.primaryAccent,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "Today's Warm Wish",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.primaryAccent,
              )
              Text(
                text = wishMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        if (metrics.preferStackedActions) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onDismiss,
              colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .bounceClick()
                .testTag("continue_portal_button"),
            ) {
              Text("Let's Go")
            }
            TextButton(
              onClick = { wishOffset += 1 },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("refresh_wish_button"),
            ) {
              Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("New Wish", color = tokens.primaryAccent, fontWeight = FontWeight.SemiBold)
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = { wishOffset += 1 },
              modifier = Modifier.testTag("refresh_wish_button"),
            ) {
              Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("New Wish", color = tokens.primaryAccent, fontWeight = FontWeight.SemiBold)
            }
            Button(
              onClick = onDismiss,
              colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primaryButtonBg,
                contentColor = Color.White,
              ),
              modifier = Modifier
                .bounceClick()
                .testTag("continue_portal_button"),
            ) {
              Text("Let's Go")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeAchievementBanner(
  userName: String,
  roleLabel: String,
  achievementTags: List<String> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  var wishOffset by remember { mutableIntStateOf(0) }
  val wishMessage = remember(roleLabel, wishOffset) {
    PortalWishesCatalog.dailyWish(roleLabel = roleLabel, offset = wishOffset)
  }

  // Distinct role-themed vibrant multi-stop gradient hero
  val gradientStops = remember(roleLabel, tokens.isDark) {
    when {
      roleLabel.contains("Admin", ignoreCase = true) -> {
        if (tokens.isDark) listOf(Color(0xFF3B1F7A), Color(0xFF7B217D), Color(0xFF9F1D5C))
        else listOf(Color(0xFF5B3CE6), Color(0xFF9333EA), Color(0xFFDB2777))
      }
      roleLabel.contains("Staff", ignoreCase = true) -> {
        if (tokens.isDark) listOf(Color(0xFF114B5F), Color(0xFF0F6B5E), Color(0xFF3E348C))
        else listOf(Color(0xFF0F766E), Color(0xFF0D9488), Color(0xFF4F46E5))
      }
      else -> {
        if (tokens.isDark) listOf(Color(0xFF2E2274), Color(0xFF832265), Color(0xFFB45309))
        else listOf(Color(0xFF4F46E5), Color(0xFFBE185D), Color(0xFFD97706))
      }
    }
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color.Transparent,
    contentColor = Color.White,
    border = BorderStroke(1.dp, Color.White.copy(alpha = if (tokens.isDark) 0.18f else 0.25f)),
    shadowElevation = 0.dp,
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(Brush.linearGradient(colors = gradientStops))
      .testTag("daily_wishes_banner_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (metrics.isVeryCompactWidth) 14.dp else 18.dp,
          vertical = if (metrics.isVeryCompactWidth) 12.dp else 16.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(if (metrics.isVeryCompactWidth) 6.dp else 8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Surface(
              color = Color.White.copy(alpha = 0.22f),
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
              )
            }
            Text(
              text = PortalWishesCatalog.formattedToday(),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = Color.White.copy(alpha = 0.88f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
          // Editorial Serif greeting using Playfair Display
          Text(
            text = "${PortalWishesCatalog.timeOfDayGreeting()}, $userName!",
            style = (if (metrics.isVeryCompactWidth) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
              .copy(fontFamily = PlayfairDisplayFontFamily),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = CircleShape,
        ) {
          IconButton(
            onClick = { wishOffset += 1 },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("banner_refresh_wish_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Refresh daily wish",
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Text(
        text = wishMessage,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.90f),
        maxLines = if (metrics.isVeryCompactWidth) 1 else 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun AnimatedSplashScreen(
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "splash_infinite")
  val scale by infiniteTransition.animateFloat(
    initialValue = 0.92f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "splash_scale",
  )
  val alpha by infiniteTransition.animateFloat(
    initialValue = 0.7f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "splash_alpha",
  )

  AuroraBackground {
    Box(
      modifier = modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("animated_splash_screen"),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(24.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(32.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha),
          modifier = Modifier
            .size(110.dp)
            .scale(scale),
          shadowElevation = 8.dp,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Image(
              painter = painterResource(id = R.drawable.ic_launcher_art),
              contentDescription = "App Logo",
              modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(24.dp)),
            )
          }
        }

        Spacer(Modifier.height(8.dp))

        Text(
          text = "Institute Learning Portal",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        Text(
          text = "Loading Secure Portal & Cloud Sync...",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(12.dp))

        CircularProgressIndicator(
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(36.dp),
          strokeWidth = 3.dp,
        )
      }
    }
  }
}

