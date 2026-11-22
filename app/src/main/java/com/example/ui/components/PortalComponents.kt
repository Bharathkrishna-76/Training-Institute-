package com.example.ui.components

import com.example.R

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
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
import com.example.ui.theme.LocalPortalGlassTokens
import kotlinx.coroutines.Dispatchers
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
  private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

  fun formatDate(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Not set"
    return dateFormat.format(Date(epochMillis))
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
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(tokens.auroraStart, tokens.auroraMid, tokens.auroraEnd)
        )
      ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val minDim = size.minDimension.coerceAtLeast(1f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(tokens.orbPrimary, Color.Transparent),
          center = Offset(size.width * 0.16f, size.height * 0.12f),
          radius = minDim * 0.72f,
        ),
        center = Offset(size.width * 0.16f, size.height * 0.12f),
        radius = minDim * 0.72f,
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(tokens.orbSecondary, Color.Transparent),
          center = Offset(size.width * 0.88f, size.height * 0.28f),
          radius = minDim * 0.65f,
        ),
        center = Offset(size.width * 0.88f, size.height * 0.28f),
        radius = minDim * 0.65f,
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(tokens.orbTertiary, Color.Transparent),
          center = Offset(size.width * 0.42f, size.height * 0.86f),
          radius = minDim * 0.78f,
        ),
        center = Offset(size.width * 0.42f, size.height * 0.86f),
        radius = minDim * 0.78f,
      )
    }
    content()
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
  val borderBrush = if (accentColor != null) {
    Brush.linearGradient(
      colors = listOf(
        accentColor.copy(alpha = if (tokens.isDark) 0.65f else 0.42f),
        tokens.neuBevelTop.copy(alpha = if (tokens.isDark) 0.55f else 0.90f),
        tokens.neuBevelBottom.copy(alpha = if (tokens.isDark) 0.80f else 0.70f),
      )
    )
  } else {
    Brush.linearGradient(
      colors = listOf(
        tokens.neuBevelTop.copy(alpha = if (tokens.isDark) 0.65f else 0.95f),
        tokens.neuBevelBottom.copy(alpha = if (tokens.isDark) 0.85f else 0.75f),
      )
    )
  }

  // Tactile Neumorphic dual-directional soft shadow (top-left highlight + bottom-right depth)
  val neuShadowModifier = Modifier.drawBehind {
    val radius = 20.dp.toPx()
    val corner = CornerRadius(radius, radius)
    val lift = if (elevated) 5.dp.toPx() else 3.5.dp.toPx()
    val spread = if (elevated) 2.5.dp.toPx() else 1.5.dp.toPx()

    // Outer ambient dark shadow (bottom-right)
    drawRoundRect(
      color = tokens.neuDarkShadow.copy(alpha = if (tokens.isDark) 0.42f else 0.24f),
      topLeft = Offset(lift * 1.45f, lift * 1.45f),
      size = Size(size.width + spread, size.height + spread),
      cornerRadius = corner,
    )
    // Inner crisp dark shadow (bottom-right)
    drawRoundRect(
      color = tokens.neuDarkShadow.copy(alpha = if (tokens.isDark) 0.68f else 0.38f),
      topLeft = Offset(lift, lift),
      size = size,
      cornerRadius = corner,
    )
    // Outer soft light specular glow (top-left)
    drawRoundRect(
      color = tokens.neuLightShadow.copy(alpha = if (tokens.isDark) 0.22f else 0.55f),
      topLeft = Offset(-lift * 1.25f, -lift * 1.25f),
      size = size,
      cornerRadius = corner,
    )
    // Inner light specular highlight (top-left)
    drawRoundRect(
      color = tokens.neuLightShadow.copy(alpha = if (tokens.isDark) 0.44f else 0.88f),
      topLeft = Offset(-lift * 0.75f, -lift * 0.75f),
      size = size,
      cornerRadius = corner,
    )
  }

  val interactiveModifier = if (onClick != null) {
    modifier
      .then(neuShadowModifier)
      .bounceClick(enabled = enabled)
      .clip(shape)
      .clickable(enabled = enabled, onClick = onClick)
  } else {
    modifier.then(neuShadowModifier)
  }

  Surface(
    modifier = interactiveModifier,
    shape = shape,
    color = baseColor,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.2.dp, borderBrush),
    shadowElevation = 0.dp,
  ) {
    val surfaceSheen = Brush.linearGradient(
      colors = listOf(
        tokens.neuLightShadow.copy(alpha = if (tokens.isDark) 0.14f else 0.45f),
        Color.Transparent,
        tokens.neuDarkShadow.copy(alpha = if (tokens.isDark) 0.18f else 0.08f),
      )
    )
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(surfaceSheen)
        .then(
          if (accentColor != null) {
            Modifier.background(
              Brush.horizontalGradient(
                colors = listOf(
                  accentColor.copy(alpha = if (tokens.isDark) 0.16f else 0.09f),
                  Color.Transparent,
                )
              )
            )
          } else {
            Modifier
          }
        ),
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
  val (icon, shortLabel) = when (themePreference) {
    ThemePreference.SYSTEM -> Icons.Filled.BrightnessAuto to "Auto"
    ThemePreference.LIGHT -> Icons.Filled.LightMode to "Light"
    ThemePreference.DARK -> Icons.Filled.DarkMode to "Dark"
  }
  Surface(
    onClick = onCycleTheme,
    shape = RoundedCornerShape(50),
    color = tokens.glassSurfaceElevated,
    border = BorderStroke(1.dp, tokens.glassBorder),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .bounceClick()
      .testTag("theme_toggle_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = "Theme: ${themePreference.label}. Tap to switch.",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = shortLabel,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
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
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(containerColor),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = PortalFormatters.initialsFor(name),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = contentColor,
    )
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

@Composable
fun CourseSummaryCard(
  course: Course,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  trailingContent: @Composable (() -> Unit)? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  val accent = remember(course.category, tokens.isDark) { categoryAccentFor(course.category, tokens.isDark) }

  GlassCard(
    onClick = onClick,
    accentColor = accent,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (tokens.isDark) 0.25f else 0.14f),
        modifier = Modifier.size(50.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.Book,
            contentDescription = course.title,
            tint = accent,
          )
        }
      }
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = accent.copy(alpha = if (tokens.isDark) 0.28f else 0.14f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = course.code,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = accent,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Text(
            text = course.category,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = course.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Person,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = course.instructor,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = "• ${course.materialCount} files",
            style = MaterialTheme.typography.bodySmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
      if (trailingContent != null) {
        Spacer(Modifier.width(8.dp))
        trailingContent()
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
  onDeleteClick: (() -> Unit)? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  val accent = when (material.parsedType) {
    MaterialFileType.PDF -> tokens.dangerText
    MaterialFileType.PPT -> tokens.warningText
    MaterialFileType.DOCX -> tokens.primaryAccent
  }
  val hasFolder = material.mainFolderName.isNotBlank() || material.subFolderName.isNotBlank()

  GlassCard(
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
      if (isLocked) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "Locked due to expired license",
          tint = tokens.dangerText,
          modifier = Modifier.padding(8.dp),
        )
      } else {
        IconButton(
          onClick = onOpenClick,
          modifier = Modifier.testTag("open_material_${material.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Visibility,
            contentDescription = "View ${material.title}",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        if (onDeleteClick != null) {
          IconButton(
            onClick = onDeleteClick,
            modifier = Modifier.testTag("delete_material_${material.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Delete material",
              tint = MaterialTheme.colorScheme.error,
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

@Composable
fun SecureDialogWindowFlag() {
  val view = LocalView.current
  val allowSecureFlag = remember { !isAndroidEmulator() }
  DisposableEffect(view, allowSecureFlag) {
    if (allowSecureFlag) {
      val dialogWindow = (view.parent as? DialogWindowProvider)?.window
      dialogWindow?.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE,
      )
    }
    onDispose {}
  }
}

@Composable
fun PdfViewerDialog(
  material: CourseMaterial,
  pdfFile: File,
  onDismiss: () -> Unit,
) {
  var pageCount by remember(pdfFile) { mutableIntStateOf(0) }
  var renderError by remember(pdfFile) { mutableStateOf<String?>(null) }
  var zoomScale by remember(pdfFile) { mutableFloatStateOf(1f) }
  val renderMutex = remember(pdfFile) { Mutex() }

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

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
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
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars),
      ) {
        // Full-Screen Close Tab & Zoom Control Header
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
              horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                Text(
                  text = if (pageCount > 0) {
                    "$pageCount pages • Scroll vertically & zoom"
                  } else {
                    "${material.fileName} • Protected View"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            // Zoom Bar
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Pinch or tap +/- to zoom",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  onClick = { zoomScale = (zoomScale - 0.25f).coerceIn(0.75f, 3.5f) },
                  enabled = zoomScale > 0.75f,
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  modifier = Modifier.testTag("pdf_zoom_out_button"),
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
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.testTag("pdf_zoom_reset_button"),
                ) {
                  Text(
                    text = "${(zoomScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
                Surface(
                  onClick = { zoomScale = (zoomScale + 0.25f).coerceIn(0.75f, 3.5f) },
                  enabled = zoomScale < 3.5f,
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  modifier = Modifier.testTag("pdf_zoom_in_button"),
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

        BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(Color(0xFF111827))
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
                val targetWidth = (viewportWidth * zoomScale).coerceAtLeast(viewportWidth)
                LazyColumn(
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
private fun PdfScrollPageCard(
  pageIndex: Int,
  pageCount: Int,
  renderer: PdfRenderer,
  renderMutex: Mutex,
  pageCache: LruCache<Int, Bitmap>,
  renderTier: Int,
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
          modifier = Modifier.fillMaxWidth(),
          contentScale = ContentScale.FillWidth,
        )
      }
    }
    Text(
      text = "Page ${pageIndex + 1} of $pageCount",
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.78f),
    )
  }
}

@Composable
fun InAppDocumentPreviewDialog(
  material: CourseMaterial,
  previewUrl: String,
  onDismiss: () -> Unit,
) {
  var isLoading by remember { mutableStateOf(true) }
  var zoomPercent by remember { mutableIntStateOf(100) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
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
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars),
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
              horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                Text(
                  text = "${material.fileType} Full-Screen Protected Preview",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Pinch or tap +/- to zoom",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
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
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  modifier = Modifier.testTag("doc_zoom_out_button"),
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
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.testTag("doc_zoom_reset_button"),
                ) {
                  Text(
                    text = "$zoomPercent%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
                Surface(
                  onClick = {
                    zoomPercent = (zoomPercent + 25).coerceIn(75, 250)
                    webViewRef?.zoomIn()
                    webViewRef?.settings?.textZoom = zoomPercent
                  },
                  enabled = zoomPercent < 250,
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  modifier = Modifier.testTag("doc_zoom_in_button"),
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

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          AndroidView(
            factory = { ctx ->
              WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                isLongClickable = false
                setOnLongClickListener { true }
                setDownloadListener { _, _, _, _, _ -> }
                webViewClient = object : WebViewClient() {
                  override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): Boolean {
                    val host = request?.url?.host?.lowercase().orEmpty()
                    val isAllowed = request?.url?.scheme == "https" &&
                      (host == "drive.google.com" || host == "docs.google.com")
                    return !isAllowed
                  }

                  override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                  }
                }
                webViewRef = this
                loadUrl(previewUrl)
              }
            },
            update = { view ->
              view.settings.textZoom = zoomPercent
            },
            modifier = Modifier.fillMaxSize(),
          )
          if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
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
  fun timeOfDayGreeting(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
    return when {
      hourOfDay < 12 -> "🌅 Good Morning"
      hourOfDay < 17 -> "☀️ Good Afternoon"
      hourOfDay < 21 -> "🌆 Good Evening"
      else -> "🌙 Good Night"
    }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortalWelcomeDialog(
  userName: String?,
  roleLabel: String?,
  achievementTags: List<String>,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val greeting = PortalWishesCatalog.timeOfDayGreeting()
  val displayTitle = if (!userName.isNullOrBlank()) "$greeting, $userName!" else "$greeting!"

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
  ) {
    GlassCard(
      shape = RoundedCornerShape(26.dp),
      elevated = true,
      accentColor = tokens.primaryAccent,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("app_welcome_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(
            color = tokens.primaryAccentBg,
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close welcome greeting")
          }
        }

        Text(
          text = displayTitle,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        if (achievementTags.isNotEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = tokens.warningText,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Achievements & Activity Tags",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            achievementTags.forEach { tag ->
              Surface(
                color = tokens.successBg,
                shape = RoundedCornerShape(50),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = tokens.successText,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.successText,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          Button(
            onClick = onDismiss,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeAchievementBanner(
  userName: String,
  roleLabel: String,
  achievementTags: List<String>,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  GlassCard(
    modifier = modifier.fillMaxWidth(),
    accentColor = tokens.primaryAccent,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "${PortalWishesCatalog.timeOfDayGreeting()}, $userName!",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = tokens.primaryAccent,
        )
        Text(
          text = roleLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (achievementTags.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          achievementTags.forEach { tag ->
            Surface(
              color = tokens.primaryAccentBg,
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.EmojiEvents,
                  contentDescription = null,
                  tint = tokens.warningText,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = tag,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = tokens.primaryAccent,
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
        .testTag("animated_splash_screen"),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(24.dp),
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
        )

        Text(
          text = "Loading Secure Portal & Cloud Sync...",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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

