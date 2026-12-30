package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.FreeCourse
import com.example.data.model.FreeCourseValidator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.OutfitFontFamily
import java.util.Calendar
import java.util.TimeZone

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

private val FREE_COURSE_CATEGORY_SUGGESTIONS = listOf(
  "Programming",
  "AI & Data",
  "Cloud",
  "Web Dev",
  "Cybersecurity",
  "Design",
  "Career",
)

internal fun endOfLocalDayMillis(utcMidnightMillis: Long): Long {
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = utcMidnightMillis
  }
  val localCal = Calendar.getInstance().apply {
    set(
      utcCal.get(Calendar.YEAR),
      utcCal.get(Calendar.MONTH),
      utcCal.get(Calendar.DAY_OF_MONTH),
      23,
      59,
      59,
    )
    set(Calendar.MILLISECOND, 999)
  }
  return localCal.timeInMillis
}

internal fun deadlineDaysFromNow(days: Int): Long {
  val cal = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, days)
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
  }
  return cal.timeInMillis
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FreeCourseWebRegistrationDialog(
  course: FreeCourse,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val safeInitialUrl = remember(course.registrationUrl) {
    FreeCourseValidator.normalizeAndValidateUrl(course.registrationUrl)
  }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var loadProgress by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(true) }
  var canGoBack by remember { mutableStateOf(false) }
  var canGoForward by remember { mutableStateOf(false) }
  var currentHost by remember(course.registrationUrl) {
    mutableStateOf(FreeCourseValidator.extractDisplayHost(course.registrationUrl))
  }
  var blockedNavigationNotice by remember { mutableStateOf<String?>(null) }
  var pageError by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      securePolicy = currentDialogSecurePolicy(),
    ),
  ) {
    SecureDialogWindowFlag()
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .testTag("free_course_webview_dialog"),
      color = MaterialTheme.colorScheme.background,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        // Polished In-App Browser Header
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
                  .testTag("free_course_web_close_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close in-app registration",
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
                  text = course.title,
                  style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Secure HTTPS page",
                    tint = tokens.successText,
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = currentHost.ifBlank { course.provider.ifBlank { "In-App Registration" } },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            // Browser Controls Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                IconButton(
                  onClick = { webViewRef?.goBack() },
                  enabled = canGoBack,
                  modifier = Modifier.testTag("free_course_web_back"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Previous page",
                  )
                }
                IconButton(
                  onClick = { webViewRef?.goForward() },
                  enabled = canGoForward,
                  modifier = Modifier.testTag("free_course_web_forward"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Next page",
                  )
                }
                IconButton(
                  onClick = {
                    pageError = null
                    blockedNavigationNotice = null
                    webViewRef?.reload()
                  },
                  modifier = Modifier.testTag("free_course_web_reload"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Reload registration page",
                  )
                }
              }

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
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = tokens.primaryAccent,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "In-App Registration",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.primaryAccent,
                  )
                }
              }
            }
          }
        }

        AnimatedVisibility(visible = isLoading && loadProgress in 1..99) {
          LinearProgressIndicator(
            progress = { (loadProgress / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
              .fillMaxWidth()
              .height(3.dp),
            color = tokens.primaryAccent,
          )
        }

        if (blockedNavigationNotice != null) {
          Surface(
            color = tokens.warningBg,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = blockedNavigationNotice.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.warningText,
                modifier = Modifier.weight(1f),
              )
              TextButton(onClick = { blockedNavigationNotice = null }) {
                Text("Dismiss", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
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
          if (safeInitialUrl == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Text(
                text = "This course link is not a valid secure HTTPS URL and cannot be opened in-app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
              )
            }
          } else if (pageError != null) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              StylishIconBadge(
                icon = Icons.Filled.Language,
                contentDescription = null,
                accentColor = MaterialTheme.colorScheme.error,
                size = 56.dp,
                iconSize = 28.dp,
              )
              Spacer(Modifier.height(12.dp))
              Text(
                text = "Could not load registration page",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = pageError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(16.dp))
              Button(
                onClick = {
                  pageError = null
                  isLoading = true
                  webViewRef?.loadUrl(safeInitialUrl)
                },
                colors = ButtonDefaults.buttonColors(
                  containerColor = tokens.primaryButtonBg,
                  contentColor = Color.White,
                ),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Try Again")
              }
            }
          } else {
            AndroidView(
              factory = { ctx ->
                WebView(ctx).apply {
                  settings.javaScriptEnabled = true
                  settings.domStorageEnabled = true
                  settings.databaseEnabled = false
                  settings.allowFileAccess = false
                  settings.allowContentAccess = false
                  @Suppress("DEPRECATION")
                  settings.allowFileAccessFromFileURLs = false
                  @Suppress("DEPRECATION")
                  settings.allowUniversalAccessFromFileURLs = false
                  settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                  settings.javaScriptCanOpenWindowsAutomatically = false
                  settings.setSupportMultipleWindows(false)
                  settings.loadWithOverviewMode = true
                  settings.useWideViewPort = true
                  settings.setSupportZoom(true)
                  settings.builtInZoomControls = true
                  settings.displayZoomControls = false
                  setDownloadListener { _, _, _, _, _ ->
                    blockedNavigationNotice = "Direct file downloads are disabled inside in-app registration."
                  }
                  webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                      loadProgress = newProgress
                      isLoading = newProgress < 100
                    }
                  }
                  webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                      view: WebView?,
                      request: WebResourceRequest?,
                    ): Boolean {
                      val candidate = request?.url?.toString().orEmpty()
                      if (FreeCourseValidator.isSafeInAppWebUrl(candidate)) {
                        return false
                      }
                      blockedNavigationNotice = "Blocked non-HTTPS or unsupported redirect for your safety."
                      return true
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                      isLoading = true
                      pageError = null
                      val host = url?.let { FreeCourseValidator.extractDisplayHost(it) }.orEmpty()
                      if (host.isNotBlank()) currentHost = host
                      canGoBack = view?.canGoBack() == true
                      canGoForward = view?.canGoForward() == true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                      isLoading = false
                      loadProgress = 100
                      val host = url?.let { FreeCourseValidator.extractDisplayHost(it) }.orEmpty()
                      if (host.isNotBlank()) currentHost = host
                      canGoBack = view?.canGoBack() == true
                      canGoForward = view?.canGoForward() == true
                    }

                    override fun onReceivedError(
                      view: WebView?,
                      request: WebResourceRequest?,
                      error: WebResourceError?,
                    ) {
                      if (request?.isForMainFrame == true) {
                        isLoading = false
                        pageError = error?.description?.toString()?.ifBlank {
                          "Please check your internet connection and retry."
                        } ?: "Please check your internet connection and retry."
                      }
                    }
                  }
                  webViewRef = this
                  loadUrl(safeInitialUrl)
                }
              },
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FreeCourseEditorDialog(
  existingCourse: FreeCourse?,
  onConfirm: (
    title: String,
    provider: String,
    category: String,
    description: String,
    registrationUrl: String,
    deadlineMillis: Long,
    blocked: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val tokens = LocalPortalGlassTokens.current
  val isEditing = existingCourse != null

  var registrationUrl by remember(existingCourse?.id) {
    mutableStateOf(existingCourse?.registrationUrl.orEmpty())
  }
  var title by remember(existingCourse?.id) {
    mutableStateOf(existingCourse?.title.orEmpty())
  }
  var provider by remember(existingCourse?.id) {
    mutableStateOf(existingCourse?.provider.orEmpty())
  }
  var category by remember(existingCourse?.id) {
    mutableStateOf(existingCourse?.category?.ifBlank { "Programming" } ?: "Programming")
  }
  var description by remember(existingCourse?.id) {
    mutableStateOf(existingCourse?.description.orEmpty())
  }
  var deadlineMillis by remember(existingCourse?.id) {
    mutableLongStateOf(existingCourse?.deadlineMillis ?: 0L)
  }
  var blocked by remember(existingCourse?.id) {
    mutableStateOf(existingCourse?.blocked ?: false)
  }
  var pasteFeedback by remember { mutableStateOf<String?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }

  val validatedUrlPreview = remember(registrationUrl) {
    FreeCourseValidator.normalizeAndValidateUrl(registrationUrl)
  }
  val detectedProvider = remember(validatedUrlPreview) {
    validatedUrlPreview?.let { FreeCourseValidator.inferProviderFromUrl(it) }.orEmpty()
  }

  if (showDatePicker) {
    val initialPickerMillis = if (deadlineMillis > 0L) deadlineMillis else System.currentTimeMillis() + 7L * DAY_MILLIS
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialPickerMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val selected = datePickerState.selectedDateMillis
            if (selected != null) {
              deadlineMillis = endOfLocalDayMillis(selected)
            }
            showDatePicker = false
          },
          modifier = Modifier.testTag("free_course_date_picker_confirm"),
        ) {
          Text("Set Deadline")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      SecureDialogWindowFlag()
      DatePicker(state = datePickerState)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    SecureDialogWindowFlag()
    GlassCard(
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      accentColor = tokens.primaryAccent,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 20.dp)
        .widthIn(max = 540.dp)
        .testTag("free_course_editor_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StylishIconBadge(
            icon = Icons.Filled.Language,
            contentDescription = null,
            accentColor = tokens.tealAccent,
            size = 44.dp,
            iconSize = 22.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isEditing) "Edit Free Online Course" else "Add Free Online Course",
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Paste an HTTPS link so Students & Staff can register right inside the app.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close dialog")
          }
        }

        HorizontalDivider(color = tokens.glassBorder)

        // Registration URL + One-tap Paste from Clipboard
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Registration Link (HTTPS)",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
            Surface(
              onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val rawClip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                if (rawClip.isBlank()) {
                  pasteFeedback = "Clipboard is empty. Copy a course link first."
                } else {
                  registrationUrl = rawClip
                  validationError = null
                  val valid = FreeCourseValidator.normalizeAndValidateUrl(rawClip)
                  if (valid != null) {
                    registrationUrl = valid
                    if (provider.isBlank()) {
                      provider = FreeCourseValidator.inferProviderFromUrl(valid)
                    }
                    pasteFeedback = "Link pasted & verified (${FreeCourseValidator.extractDisplayHost(valid)})"
                  } else {
                    pasteFeedback = "Pasted text is not a valid HTTPS link. Please check it."
                  }
                }
              },
              color = tokens.primaryAccentBg,
              shape = RoundedCornerShape(50),
              modifier = Modifier.testTag("free_course_paste_link_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentPaste,
                  contentDescription = "Paste registration link from clipboard",
                  tint = tokens.primaryAccent,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = "Paste Link",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = tokens.primaryAccent,
                )
              }
            }
          }

          OutlinedTextField(
            value = registrationUrl,
            onValueChange = { next ->
              registrationUrl = next
              validationError = null
              pasteFeedback = null
              val valid = FreeCourseValidator.normalizeAndValidateUrl(next)
              if (valid != null && provider.isBlank()) {
                provider = FreeCourseValidator.inferProviderFromUrl(valid)
              }
            },
            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
            placeholder = { Text("https://www.coursera.org/learn/...") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("free_course_url_input"),
          )

          if (pasteFeedback != null) {
            Text(
              text = pasteFeedback.orEmpty(),
              style = MaterialTheme.typography.labelSmall,
              color = if (validatedUrlPreview != null) tokens.successText else tokens.warningText,
            )
          } else if (validatedUrlPreview != null && detectedProvider.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = tokens.successText,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Verified HTTPS • Platform detected: $detectedProvider",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.successText,
              )
            }
          }
        }

        // Course Title
        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            validationError = null
          },
          label = { Text("Course Title *") },
          placeholder = { Text("e.g., Python for Everybody Free Certificate") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("free_course_title_input"),
        )

        // Provider / Platform
        OutlinedTextField(
          value = provider,
          onValueChange = { provider = it },
          label = { Text("Platform / Provider") },
          placeholder = { Text(detectedProvider.ifBlank { "e.g., Coursera, Google, NPTEL, freeCodeCamp" }) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("free_course_provider_input"),
        )

        // Category Selection
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Category",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FREE_COURSE_CATEGORY_SUGGESTIONS.forEach { cat ->
              FilterChip(
                selected = category.equals(cat, ignoreCase = true),
                onClick = { category = cat },
                label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Custom Category") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("free_course_category_input"),
          )
        }

        // Description
        OutlinedTextField(
          value = description,
          onValueChange = { description = it.take(1200) },
          label = { Text("Short Overview & Benefits") },
          placeholder = { Text("Certificate details, prerequisites, or why students should join...") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("free_course_description_input"),
        )

        // Registration Deadline Control
        TonalInsetCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(14.dp),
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
                Icon(
                  imageVector = Icons.Filled.Schedule,
                  contentDescription = null,
                  tint = tokens.amberAccent,
                  modifier = Modifier.size(18.dp),
                )
                Column {
                  Text(
                    text = "Registration Deadline",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = if (deadlineMillis > 0L) {
                      "Closes ${PortalFormatters.formatDate(deadlineMillis)} (${FreeCourseValidator.formatDeadlineRemaining(deadlineMillis)})"
                    } else {
                      "No deadline — stays open until you close or block it"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = deadlineMillis == 0L,
                onClick = { deadlineMillis = 0L },
                label = { Text("No Deadline", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("free_course_deadline_none"),
              )
              listOf(3, 7, 15, 30).forEach { days ->
                FilterChip(
                  selected = false,
                  onClick = { deadlineMillis = deadlineDaysFromNow(days) },
                  label = { Text("+${days}d", style = MaterialTheme.typography.labelSmall) },
                  modifier = Modifier.testTag("free_course_deadline_${days}d"),
                )
              }
              FilterChip(
                selected = deadlineMillis > 0L,
                onClick = { showDatePicker = true },
                leadingIcon = {
                  Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                label = { Text("Pick Date", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("free_course_deadline_pick_date"),
              )
            }
          }
        }

        // Block Access Toggle
        Surface(
          color = if (blocked) tokens.dangerBg else MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(
            1.dp,
            if (blocked) tokens.dangerText.copy(alpha = 0.35f) else tokens.glassBorder,
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = null,
                tint = if (blocked) tokens.dangerText else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = if (blocked) "Course Blocked" else "Course Open to Students & Staff",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = if (blocked) tokens.dangerText else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (blocked) {
                    "Hidden from students and locked against registration."
                  } else {
                    "Visible in Student Courses and Staff Free Courses."
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = blocked,
              onCheckedChange = { blocked = it },
              modifier = Modifier.testTag("free_course_block_switch"),
            )
          }
        }

        if (validationError != null) {
          Surface(
            color = tokens.dangerBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = validationError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = tokens.dangerText,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        // Action Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("free_course_cancel_button"),
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              val cleanTitle = title.trim()
              val validUrl = FreeCourseValidator.normalizeAndValidateUrl(registrationUrl)
              when {
                cleanTitle.length !in 2..140 -> {
                  validationError = "Please enter a course title (2 to 140 characters)."
                }
                validUrl == null -> {
                  validationError = "Please paste or enter a valid HTTPS course URL (https://...)."
                }
                else -> {
                  val cleanProvider = provider.trim()
                    .ifBlank { FreeCourseValidator.inferProviderFromUrl(validUrl) }
                    .ifBlank { "Online Platform" }
                  val cleanCategory = category.trim().ifBlank { "General" }
                  onConfirm(
                    cleanTitle,
                    cleanProvider,
                    cleanCategory,
                    description.trim(),
                    validUrl,
                    deadlineMillis,
                    blocked,
                  )
                }
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = tokens.primaryButtonBg,
              contentColor = Color.White,
            ),
            modifier = Modifier.testTag("free_course_save_button"),
          ) {
            Text(if (isEditing) "Save Changes" else "Publish Free Course")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FreeCourseDeadlineDialog(
  course: FreeCourse,
  onConfirm: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  var selectedDeadline by remember(course.id) { mutableLongStateOf(course.deadlineMillis) }
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    val initialMillis = if (selectedDeadline > 0L) selectedDeadline else System.currentTimeMillis() + 7L * DAY_MILLIS
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { selectedDeadline = endOfLocalDayMillis(it) }
            showDatePicker = false
          },
        ) { Text("Select") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      SecureDialogWindowFlag()
      DatePicker(state = datePickerState)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      SecureDialogWindowFlag()
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Schedule, contentDescription = null, tint = tokens.amberAccent)
        Text("Course Deadline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = course.title,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Surface(
          color = tokens.primaryAccentBg,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = if (selectedDeadline > 0L) {
              "Deadline: ${PortalFormatters.formatDate(selectedDeadline)} • ${FreeCourseValidator.formatDeadlineRemaining(selectedDeadline)}"
            } else {
              "No deadline set (Open indefinitely)"
            },
            style = MaterialTheme.typography.labelMedium,
            color = tokens.primaryAccent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(12.dp),
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = selectedDeadline == 0L,
            onClick = { selectedDeadline = 0L },
            leadingIcon = { Icon(Icons.Filled.EventBusy, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("Remove Deadline") },
          )
          listOf(1, 3, 7, 15, 30).forEach { days ->
            FilterChip(
              selected = false,
              onClick = { selectedDeadline = deadlineDaysFromNow(days) },
              label = { Text("+${days}d") },
            )
          }
          FilterChip(
            selected = selectedDeadline > 0L,
            onClick = { showDatePicker = true },
            leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("Custom Date") },
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedDeadline) },
        colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryButtonBg, contentColor = Color.White),
        modifier = Modifier.testTag("free_course_deadline_save_button"),
      ) {
        Text("Save Deadline")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
