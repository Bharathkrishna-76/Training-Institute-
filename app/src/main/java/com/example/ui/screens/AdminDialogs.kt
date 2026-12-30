package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CourseFolderPath
import com.example.data.local.CourseFolderStore
import com.example.data.model.Course
import com.example.data.model.EmailValidationResult
import com.example.data.model.EmailValidator
import com.example.data.model.ExamValidationEngine
import com.example.data.model.McqBulkParserEngine
import com.example.data.model.ParsedMcq
import com.example.data.model.MaterialFileType
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.repository.GoogleDriveRepository
import com.example.data.repository.PortalRepository
import com.example.ui.components.PortalFormatters
import com.example.ui.components.ResponsiveDialogBody
import com.example.ui.components.SecureDialogWindowFlag
import com.example.ui.theme.LocalPortalGlassTokens
import java.util.Calendar

internal fun addMonthsToMillis(baseMillis: Long, months: Int): Long {
  val calendar = Calendar.getInstance()
  calendar.timeInMillis = baseMillis
  calendar.add(Calendar.MONTH, months)
  return calendar.timeInMillis
}

private val LICENSE_MONTH_PRESETS = listOf(
  Triple(1, "1 Month", "license_preset_1m"),
  Triple(2, "2 Months", "license_preset_2m"),
  Triple(3, "3 Months", "license_preset_3m"),
  Triple(6, "6 Months", "license_preset_6m"),
)

@Composable
fun CreateCourseDialog(
  onConfirm: (title: String, code: String, category: String, instructor: String, description: String) -> Unit,
  onDismiss: () -> Unit,
  onConfirmWithFolders: (
    (title: String, code: String, category: String, instructor: String, description: String, initialFolders: List<String>) -> Unit
  )? = null,
) {
  var title by remember { mutableStateOf("") }
  var code by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Programming") }
  var instructor by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  val initialFolders = remember { mutableStateListOf<String>() }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier
      .fillMaxWidth(0.92f)
      .widthIn(max = 560.dp),
    title = { Text("Create New Course") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it; error = null },
          label = { Text("Course Title") },
          placeholder = { Text("e.g. Full Stack Kotlin & Android") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("course_title_input"),
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it; error = null },
          label = { Text("Course Code") },
          placeholder = { Text("e.g. CS-101") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("course_code_input"),
        )
        OutlinedTextField(
          value = category,
          onValueChange = { category = it; error = null },
          label = { Text("Category") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = instructor,
          onValueChange = { instructor = it; error = null },
          label = { Text("Instructor Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Course Description") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        CourseInitialFolderBuilder(folders = initialFolders)
        if (error != null) {
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            title.trim().length < 2 -> error = "Course title is required"
            code.trim().length < 2 -> error = "Course code is required"
            category.trim().length < 2 -> error = "Category is required"
            instructor.trim().length < 2 -> error = "Instructor name is required"
            else -> {
              val cleanFolders = initialFolders
                .map { CourseFolderStore.sanitizeFolderName(it) }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
              if (onConfirmWithFolders != null) {
                onConfirmWithFolders(title, code, category, instructor, description, cleanFolders)
              } else {
                onConfirm(title, code, category, instructor, description)
              }
            }
          }
        },
        modifier = Modifier.testTag("save_course_button"),
      ) {
        Text("Create Course")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentEditorDialog(
  existingStudent: StudentRecord?,
  availableCourses: List<Course>,
  existingStudentEmails: Set<String> = emptySet(),
  existingStaffEmails: Set<String> = emptySet(),
  onConfirm: (
    fullName: String,
    email: String,
    phone: String,
    batchName: String,
    enrollmentNumber: String,
    assignedCourseIds: List<String>,
    licenseExpiryMillis: Long,
    active: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  var fullName by remember { mutableStateOf(existingStudent?.fullName.orEmpty()) }
  var email by remember { mutableStateOf(existingStudent?.email.orEmpty()) }
  var emailTouched by remember { mutableStateOf(existingStudent != null) }
  var submitAttempted by remember { mutableStateOf(false) }
  var phone by remember { mutableStateOf(existingStudent?.phone.orEmpty()) }
  var batchName by remember { mutableStateOf(existingStudent?.batchName ?: "Morning Batch") }
  var enrollmentNumber by remember {
    mutableStateOf(
      existingStudent?.enrollmentNumber ?: "CI-${(System.currentTimeMillis() % 100000).toString().padStart(5, '0')}"
    )
  }
  var active by remember { mutableStateOf(existingStudent?.active ?: true) }
  val nowMillis = remember { System.currentTimeMillis() }
  var selectedMonthPreset by remember { mutableStateOf<Int?>(if (existingStudent == null) 3 else null) }
  var expiryMillis by remember {
    mutableLongStateOf(
      existingStudent?.licenseExpiryMillis ?: addMonthsToMillis(nowMillis, 3)
    )
  }
  val selectedCourseIds = remember {
    mutableStateListOf<String>().apply {
      addAll(existingStudent?.assignedCourseIds.orEmpty())
    }
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }

  val emailValidation = remember(email, existingStudentEmails, existingStaffEmails) {
    EmailValidator.validate(
      rawInput = email,
      existingEmails = existingStudentEmails,
      duplicateMessage = "This email ID is already enrolled as a student",
      conflictingEmails = existingStaffEmails,
      conflictMessage = "This email ID is already registered as Staff. Student and Staff cannot share the same email.",
      reservedMessage = "Super Admin email cannot be enrolled as a Student",
    )
  }
  val showEmailError = (emailTouched || submitAttempted) &&
    (emailValidation is EmailValidationResult.Invalid || (submitAttempted && emailValidation is EmailValidationResult.Empty))
  val emailErrorText = when (emailValidation) {
    is EmailValidationResult.Invalid -> emailValidation.message
    EmailValidationResult.Empty -> if (submitAttempted) "Student Google email is required" else null
    is EmailValidationResult.Valid -> null
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = expiryMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let {
              expiryMillis = it
              selectedMonthPreset = null
            }
            showDatePicker = false
          }
        ) { Text("Set Date") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      SecureDialogWindowFlag()
      DatePicker(state = pickerState)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existingStudent == null) "Add Student" else "Edit Student") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it; error = null },
          label = { Text("Student Full Name") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_name_input"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = {
            email = it
            emailTouched = true
            error = null
          },
          label = { Text("Student Google Email") },
          placeholder = { Text("student@gmail.com") },
          isError = showEmailError,
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
          ),
          trailingIcon = {
            when {
              emailValidation is EmailValidationResult.Valid -> Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Valid email ID",
                tint = tokens.successText,
                modifier = Modifier.testTag("student_email_valid_icon"),
              )
              showEmailError -> Icon(
                imageVector = Icons.Filled.Error,
                contentDescription = "Invalid email ID",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("student_email_invalid_icon"),
              )
            }
          },
          supportingText = {
            when {
              showEmailError && emailErrorText != null -> Text(
                text = emailErrorText,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("student_email_error_text"),
              )
              emailValidation is EmailValidationResult.Valid -> Text(
                text = "Verified valid email ID",
                color = tokens.successText,
              )
              else -> Text("Must match the exact Google email used to sign in.")
            }
          },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_email_input"),
        )
        val suggestedStudentEmail = (emailValidation as? EmailValidationResult.Invalid)?.suggestedEmail
        if (suggestedStudentEmail != null) {
          AssistChip(
            onClick = {
              email = suggestedStudentEmail
              emailTouched = true
              error = null
            },
            label = { Text("Use $suggestedStudentEmail") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("student_email_typo_suggestion"),
          )
        }
        OutlinedTextField(
          value = enrollmentNumber,
          onValueChange = { enrollmentNumber = it; error = null },
          label = { Text("Enrollment Number") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = batchName,
          onValueChange = { batchName = it },
          label = { Text("Batch Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone Number") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text(
          text = "License Validity Plan",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          LICENSE_MONTH_PRESETS.forEach { (months, label, tag) ->
            FilterChip(
              selected = selectedMonthPreset == months,
              onClick = {
                selectedMonthPreset = months
                expiryMillis = addMonthsToMillis(System.currentTimeMillis(), months)
              },
              label = { Text(label) },
              modifier = Modifier.testTag(tag),
            )
          }
        }
        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("license_custom_date_button"),
        ) {
          Icon(Icons.Filled.CalendarMonth, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Custom Date: ${PortalFormatters.formatDate(expiryMillis)}")
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Account Active",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(checked = active, onCheckedChange = { active = it })
        }

        Text(
          text = "Assign Courses (${selectedCourseIds.size} selected)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        if (availableCourses.isEmpty()) {
          Text(
            text = "Create a course first to assign it to students.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          availableCourses.forEach { course ->
            val checked = course.id in selectedCourseIds
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  if (checked) selectedCourseIds.remove(course.id) else selectedCourseIds.add(course.id)
                }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = { isChecked ->
                  if (isChecked) {
                    if (course.id !in selectedCourseIds) selectedCourseIds.add(course.id)
                  } else {
                    selectedCourseIds.remove(course.id)
                  }
                },
              )
              Spacer(Modifier.width(6.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(course.title, style = MaterialTheme.typography.bodyMedium)
                Text(
                  text = "${course.code} • ${course.category}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        if (error != null) {
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          submitAttempted = true
          emailTouched = true
          when {
            fullName.trim().length < 2 -> error = "Name must be at least 2 characters"
            emailValidation is EmailValidationResult.Empty -> error = "Student Google email is required"
            emailValidation is EmailValidationResult.Invalid -> error = emailValidation.message
            enrollmentNumber.trim().isBlank() -> error = "Enrollment number is required"
            emailValidation is EmailValidationResult.Valid -> onConfirm(
              fullName.trim(),
              emailValidation.normalizedEmail,
              phone.trim(),
              batchName.trim(),
              enrollmentNumber.trim(),
              selectedCourseIds.toList(),
              expiryMillis,
              active,
            )
          }
        },
        modifier = Modifier.testTag("save_student_button"),
      ) {
        Text(if (existingStudent == null) "Add Student" else "Save Changes")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtendLicenseDialog(
  student: StudentRecord,
  onConfirm: (newExpiryMillis: Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val baseMillis = remember(student.id, student.licenseExpiryMillis) {
    maxOf(student.licenseExpiryMillis, System.currentTimeMillis())
  }
  var selectedMonthPreset by remember(student.id) { mutableStateOf<Int?>(1) }
  var selectedExpiry by remember(student.id) {
    mutableLongStateOf(addMonthsToMillis(baseMillis, 1))
  }
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedExpiry)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let {
              selectedExpiry = it
              selectedMonthPreset = null
            }
            showDatePicker = false
          }
        ) { Text("Select") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      SecureDialogWindowFlag()
      DatePicker(state = pickerState)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Extend License • ${student.fullName}") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Current expiry: ${PortalFormatters.formatDate(student.licenseExpiryMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Select Standard Plan or Custom Date",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LICENSE_MONTH_PRESETS.forEach { (months, label, tag) ->
            FilterChip(
              selected = selectedMonthPreset == months,
              onClick = {
                selectedMonthPreset = months
                selectedExpiry = addMonthsToMillis(baseMillis, months)
              },
              label = { Text(label) },
              modifier = Modifier.testTag(tag),
            )
          }
        }
        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("license_custom_date_button"),
        ) {
          Icon(Icons.Filled.CalendarMonth, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Custom Date (${PortalFormatters.formatDate(selectedExpiry)})")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedExpiry) },
        modifier = Modifier.testTag("confirm_extend_license_button"),
      ) {
        Text("Update License")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadMaterialDialog(
  course: Course,
  onUploadFile: (title: String, mainFolderName: String, subFolderName: String, fileUri: Uri) -> Unit,
  onAddDriveLink: (
    title: String,
    mainFolderName: String,
    subFolderName: String,
    fileName: String,
    fileType: MaterialFileType,
    driveUrl: String,
  ) -> Unit,
  onDismiss: () -> Unit,
  existingFolders: List<CourseFolderPath> = emptyList(),
  initialMainFolder: String = course.code,
  initialSubFolder: String = "",
) {
  val context = LocalContext.current
  var useLinkMode by remember { mutableStateOf(false) }
  var title by remember { mutableStateOf("") }
  var mainFolderName by remember(course.id, initialMainFolder) { mutableStateOf(initialMainFolder.ifBlank { course.code }) }
  var subFolderName by remember(course.id, initialSubFolder) { mutableStateOf(initialSubFolder) }
  var selectedUri by remember { mutableStateOf<Uri?>(null) }
  var selectedFileLabel by remember { mutableStateOf<String?>(null) }
  var driveUrl by remember { mutableStateOf("") }
  var linkFileType by remember { mutableStateOf(MaterialFileType.PDF) }
  var error by remember { mutableStateOf<String?>(null) }

  val driveRepo = remember { GoogleDriveRepository() }

  val filePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      val meta = driveRepo.resolveFileMetadata(context, uri)
      if (meta.fileSizeBytes > GoogleDriveRepository.MAX_UPLOAD_BYTES) {
        selectedUri = null
        selectedFileLabel = null
        error = "File size (${PortalFormatters.formatFileSize(meta.fileSizeBytes)}) exceeds 250 MB limit."
      } else {
        selectedUri = uri
        selectedFileLabel = "${meta.fileName} (${PortalFormatters.formatFileSize(meta.fileSizeBytes)})"
        if (title.isBlank()) {
          title = meta.fileName.substringBeforeLast(".")
        }
        error = null
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier
      .fillMaxWidth(0.92f)
      .widthIn(max = 560.dp),
    title = { Text("Upload Material to Google Drive") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Course: ${course.code} — ${course.title}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = !useLinkMode,
            onClick = { useLinkMode = false; error = null },
            label = { Text("Upload File (Max 250 MB)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          )
          FilterChip(
            selected = useLinkMode,
            onClick = { useLinkMode = true; error = null },
            label = { Text("Drive Link", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          )
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it; error = null },
          label = { Text("Material Title", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          placeholder = { Text("e.g. Module 1 Notes", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("material_title_input"),
        )

        // Main Folder & Subfolder Hierarchy Options
        OutlinedTextField(
          value = mainFolderName,
          onValueChange = { mainFolderName = it.take(100); error = null },
          leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null) },
          label = { Text("Main Folder in Drive", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          placeholder = { Text("e.g. ${course.code} or Lecture Notes", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("material_main_folder_input"),
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val mainSuggestions = (existingFolders.map { it.mainFolder } +
            listOf(course.code, "Lecture Notes", "Assignments"))
            .map { CourseFolderStore.sanitizeFolderName(it) }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
          mainSuggestions.forEach { preset ->
            FilterChip(
              selected = mainFolderName.equals(preset, ignoreCase = true),
              onClick = { mainFolderName = preset },
              label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
          }
        }

        OutlinedTextField(
          value = subFolderName,
          onValueChange = { subFolderName = it.take(100); error = null },
          leadingIcon = { Icon(Icons.Filled.CreateNewFolder, contentDescription = null) },
          label = { Text("Subfolder (Optional)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          placeholder = { Text("e.g. Unit 1, PDF Notes", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("material_sub_folder_input"),
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val existingSubs = existingFolders
            .filter { it.mainFolder.equals(mainFolderName.trim(), ignoreCase = true) && it.subFolder.isNotBlank() }
            .map { it.subFolder }
          val subSuggestions = (existingSubs + listOf("Unit 1", "PDF Notes", "PPT Slides", "Lab Manual"))
            .map { CourseFolderStore.sanitizeFolderName(it) }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
          subSuggestions.forEach { subPreset ->
            FilterChip(
              selected = subFolderName.equals(subPreset, ignoreCase = true),
              onClick = {
                subFolderName = if (subFolderName.equals(subPreset, ignoreCase = true)) "" else subPreset
              },
              label = { Text(subPreset, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
          }
        }

        if (!useLinkMode) {
          OutlinedButton(
            onClick = {
              filePicker.launch(
                arrayOf(
                  "application/pdf",
                  "application/vnd.ms-powerpoint",
                  "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                  "application/msword",
                  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                )
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Filled.AttachFile, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(selectedFileLabel ?: "Choose PDF, PPT, or DOCX (Up to 250 MB)")
          }
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Filled.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              val drivePath = buildString {
                append(GoogleDriveRepository.PORTAL_FOLDER_NAME)
                append("/")
                append(mainFolderName.trim().ifBlank { course.code })
                if (subFolderName.isNotBlank()) {
                  append("/")
                  append(subFolderName.trim())
                }
              }
              Text(
                text = "Max 250 MB per file • Saves to Drive folder: $drivePath",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        } else {
          OutlinedTextField(
            value = driveUrl,
            onValueChange = { driveUrl = it; error = null },
            label = { Text("Google Drive Share URL") },
            placeholder = { Text("https://drive.google.com/file/d/...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MaterialFileType.entries.forEach { type ->
              FilterChip(
                selected = linkFileType == type,
                onClick = { linkFileType = type },
                label = { Text(type.name) },
              )
            }
          }
        }

        if (error != null) {
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.trim().length < 2) {
            error = "Material title must be at least 2 characters"
            return@Button
          }
          val cleanMain = mainFolderName.trim().ifBlank { course.code }
          val cleanSub = subFolderName.trim()
          if (!useLinkMode) {
            val uri = selectedUri
            if (uri == null) {
              error = "Select a PDF, PPT, or DOCX file first"
            } else {
              onUploadFile(title.trim(), cleanMain, cleanSub, uri)
            }
          } else {
            if (!driveUrl.trim().startsWith("http")) {
              error = "Enter a valid Google Drive URL"
            } else {
              onAddDriveLink(
                title.trim(),
                cleanMain,
                cleanSub,
                "${title.trim()}.${linkFileType.extension}",
                linkFileType,
                driveUrl.trim(),
              )
            }
          }
        },
        modifier = Modifier.testTag("confirm_upload_material_button"),
      ) {
        Text(if (useLinkMode) "Save Link" else "Upload to Drive")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun AddStaffDialog(
  existingStaffEmails: Set<String> = emptySet(),
  existingStudentEmails: Set<String> = emptySet(),
  onConfirm: (fullName: String, email: String, department: String, designation: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  var fullName by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var emailTouched by remember { mutableStateOf(false) }
  var submitAttempted by remember { mutableStateOf(false) }
  var department by remember { mutableStateOf("Computer Science") }
  var designation by remember { mutableStateOf("Faculty Instructor") }
  var error by remember { mutableStateOf<String?>(null) }

  val emailValidation = remember(email, existingStaffEmails, existingStudentEmails) {
    EmailValidator.validate(
      rawInput = email,
      existingEmails = existingStaffEmails,
      duplicateMessage = "This email ID is already in the Staff roster",
      conflictingEmails = existingStudentEmails,
      conflictMessage = "This email ID is already enrolled as a Student. Staff and Student cannot share the same email.",
      reservedMessage = "Super Admin email cannot be added as Staff",
    )
  }
  val showEmailError = (emailTouched || submitAttempted) &&
    (emailValidation is EmailValidationResult.Invalid || (submitAttempted && emailValidation is EmailValidationResult.Empty))
  val emailErrorText = when (emailValidation) {
    is EmailValidationResult.Invalid -> emailValidation.message
    EmailValidationResult.Empty -> if (submitAttempted) "Staff Google email is required" else null
    is EmailValidationResult.Valid -> null
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Staff Account") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it; error = null },
          label = { Text("Staff Full Name") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_name_input"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = {
            email = it
            emailTouched = true
            error = null
          },
          label = { Text("Staff Google Email") },
          placeholder = { Text("faculty@gmail.com") },
          isError = showEmailError,
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
          ),
          trailingIcon = {
            when {
              emailValidation is EmailValidationResult.Valid -> Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Valid email ID",
                tint = tokens.successText,
                modifier = Modifier.testTag("staff_email_valid_icon"),
              )
              showEmailError -> Icon(
                imageVector = Icons.Filled.Error,
                contentDescription = "Invalid email ID",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("staff_email_invalid_icon"),
              )
            }
          },
          supportingText = {
            when {
              showEmailError && emailErrorText != null -> Text(
                text = emailErrorText,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("staff_email_error_text"),
              )
              emailValidation is EmailValidationResult.Valid -> Text(
                text = "Verified valid email ID",
                color = tokens.successText,
              )
              else -> Text("Must match the exact Google email used to sign in.")
            }
          },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_email_input"),
        )
        val suggestedStaffEmail = (emailValidation as? EmailValidationResult.Invalid)?.suggestedEmail
        if (suggestedStaffEmail != null) {
          AssistChip(
            onClick = {
              email = suggestedStaffEmail
              emailTouched = true
              error = null
            },
            label = { Text("Use $suggestedStaffEmail") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("staff_email_typo_suggestion"),
          )
        }
        OutlinedTextField(
          value = department,
          onValueChange = { department = it; error = null },
          label = { Text("Department") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = designation,
          onValueChange = { designation = it; error = null },
          label = { Text("Designation") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          submitAttempted = true
          emailTouched = true
          when {
            fullName.trim().length < 2 -> error = "Staff name must be at least 2 characters"
            emailValidation is EmailValidationResult.Empty -> error = "Staff Google email is required"
            emailValidation is EmailValidationResult.Invalid -> error = emailValidation.message
            department.trim().isBlank() -> error = "Department is required"
            designation.trim().isBlank() -> error = "Designation is required"
            emailValidation is EmailValidationResult.Valid ->
              onConfirm(fullName.trim(), emailValidation.normalizedEmail, department.trim(), designation.trim())
          }
        },
        modifier = Modifier.testTag("save_staff_button"),
      ) {
        Text("Create Staff")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTestQuestionDialog(
  courses: List<Course>,
  initialCourse: Course? = null,
  existingQuestion: TestQuestion? = null,
  isDuplicateMode: Boolean = false,
  existingCourseQuestionCount: (String) -> Int = { 0 },
  onConfirm: (
    course: Course,
    testMode: TestMode,
    questionText: String,
    options: List<String>,
    correctOptionIndex: Int,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val isEditing = existingQuestion != null && !isDuplicateMode
  var selectedCourseId by remember(courses, initialCourse, existingQuestion) {
    mutableStateOf(
      existingQuestion?.courseId?.takeIf { id -> courses.any { it.id == id } }
        ?: initialCourse?.id
        ?: courses.firstOrNull()?.id.orEmpty()
    )
  }
  LaunchedEffect(courses, initialCourse, existingQuestion) {
    if (selectedCourseId.isBlank() || courses.none { it.id == selectedCourseId }) {
      selectedCourseId = existingQuestion?.courseId?.takeIf { id -> courses.any { it.id == id } }
        ?: initialCourse?.id
        ?: courses.firstOrNull()?.id.orEmpty()
    }
  }
  var shareInBothPracticeAndFinal by remember(existingQuestion) {
    mutableStateOf(
      if (existingQuestion != null) {
        existingQuestion.isIncludedInPractice() && existingQuestion.isIncludedInFinal()
      } else {
        true
      }
    )
  }
  var selectedMode by remember(existingQuestion) {
    mutableStateOf(existingQuestion?.parsedMode ?: TestMode.PRACTICE)
  }
  var questionText by remember(existingQuestion) { mutableStateOf(existingQuestion?.questionText.orEmpty()) }
  var optionA by remember(existingQuestion) { mutableStateOf(existingQuestion?.options?.getOrNull(0).orEmpty()) }
  var optionB by remember(existingQuestion) { mutableStateOf(existingQuestion?.options?.getOrNull(1).orEmpty()) }
  var optionC by remember(existingQuestion) { mutableStateOf(existingQuestion?.options?.getOrNull(2).orEmpty()) }
  var optionD by remember(existingQuestion) { mutableStateOf(existingQuestion?.options?.getOrNull(3).orEmpty()) }
  var correctIndex by remember(existingQuestion) {
    mutableStateOf((existingQuestion?.correctOptionIndex ?: 0).coerceIn(0, 3))
  }
  var error by remember { mutableStateOf<String?>(null) }
  val chosenPreviewCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()
  val nextQuestionNumber = (chosenPreviewCourse?.let { existingCourseQuestionCount(it.id) } ?: 0) + 1

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = when {
            isEditing -> "Edit MCQ Question"
            isDuplicateMode -> "Duplicate MCQ Question"
            else -> "Add Manual MCQ Question"
          },
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (chosenPreviewCourse != null) {
          Surface(
            color = tokens.primaryAccentBg,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = if (isEditing) {
                "Editing • ${chosenPreviewCourse.code}"
              } else {
                "Question #$nextQuestionNumber • ${chosenPreviewCourse.code}"
              },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = tokens.primaryAccent,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }
    },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (error != null) {
          Surface(
            color = tokens.dangerBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = error!!,
              color = tokens.dangerText,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        if (courses.isEmpty()) {
          Text(
            text = "No courses available yet. Ask Super Admin to create a course first.",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        } else {
          Text("Select Course", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            courses.forEach { course ->
              val qCount = existingCourseQuestionCount(course.id)
              FilterChip(
                selected = selectedCourseId == course.id,
                onClick = { selectedCourseId = course.id; error = null },
                label = { Text("${course.code} ($qCount Qs)") },
              )
            }
          }

          // Main Toggle Switch: Use for both Practice Test & Final Exam without recreating separately
          Surface(
            color = tokens.primaryAccentBg,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Use in Both Practice & Final Exam",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = tokens.primaryAccent,
                )
                Text(
                  text = "Main Switch ON = shares question across Practice & Final automatically (no duplicate needed).",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.width(8.dp))
              Switch(
                checked = shareInBothPracticeAndFinal,
                onCheckedChange = { shareInBothPracticeAndFinal = it },
                modifier = Modifier.testTag("question_dual_mode_switch"),
              )
            }
          }

          if (!shareInBothPracticeAndFinal) {
            Text("Single Exam Mode", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TestMode.entries.forEach { mode ->
                FilterChip(
                  selected = selectedMode == mode,
                  onClick = { selectedMode = mode },
                  label = { Text(mode.label) },
                )
              }
            }
          }

          OutlinedTextField(
            value = questionText,
            onValueChange = { questionText = it; error = null },
            label = { Text("Question") },
            placeholder = { Text("Enter the multiple-choice question...") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mcq_question_input"),
          )

          OutlinedTextField(
            value = optionA,
            onValueChange = { optionA = it; error = null },
            label = { Text("Option A") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mcq_option_a_input"),
          )
          OutlinedTextField(
            value = optionB,
            onValueChange = { optionB = it; error = null },
            label = { Text("Option B") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mcq_option_b_input"),
          )
          OutlinedTextField(
            value = optionC,
            onValueChange = { optionC = it; error = null },
            label = { Text("Option C") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mcq_option_c_input"),
          )
          OutlinedTextField(
            value = optionD,
            onValueChange = { optionD = it; error = null },
            label = { Text("Option D") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mcq_option_d_input"),
          )

          Text("Correct Answer", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("A", "B", "C", "D").forEachIndexed { idx, label ->
              FilterChip(
                selected = correctIndex == idx,
                onClick = { correctIndex = idx; error = null },
                label = { Text("Option $label") },
                modifier = Modifier.testTag("mcq_correct_chip_$idx"),
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = courses.isNotEmpty(),
        onClick = {
          val chosenCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()
          val opts = listOf(optionA.trim(), optionB.trim(), optionC.trim(), optionD.trim())
          val validationError = ExamValidationEngine.validateNewQuestion(questionText, opts, correctIndex)
          when {
            chosenCourse == null -> error = "Select a course first"
            validationError != null -> error = validationError
            else -> {
              val incPractice = if (shareInBothPracticeAndFinal) true else selectedMode == TestMode.PRACTICE
              val incFinal = if (shareInBothPracticeAndFinal) true else selectedMode != TestMode.PRACTICE
              val primaryMode = if (shareInBothPracticeAndFinal) TestMode.PRACTICE else selectedMode
              onConfirm(
                chosenCourse,
                primaryMode,
                questionText.trim(),
                opts,
                correctIndex,
                incPractice,
                incFinal,
              )
            }
          }
        },
        modifier = Modifier.testTag("save_mcq_question_button"),
      ) {
        Text(if (isEditing) "Update Question" else "Save Question")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectFinalExamQuestionsDialog(
  courses: List<Course>,
  allQuestions: List<TestQuestion>,
  initialCourse: Course? = null,
  onConfirm: (course: Course, selectedFinalQuestionIds: Set<String>) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedCourseId by remember(courses, initialCourse) {
    mutableStateOf(initialCourse?.id ?: courses.firstOrNull()?.id.orEmpty())
  }
  val courseQuestions = remember(allQuestions, selectedCourseId) {
    allQuestions.filter { it.courseId == selectedCourseId }
  }
  var selectedFinalIds by remember(selectedCourseId, courseQuestions) {
    mutableStateOf(
      courseQuestions.filter { it.isIncludedInFinal() }.map { it.id }.toSet()
    )
  }

  LaunchedEffect(selectedCourseId, allQuestions) {
    val qList = allQuestions.filter { it.courseId == selectedCourseId }
    selectedFinalIds = qList.filter { it.isIncludedInFinal() }.map { it.id }.toSet()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Select Questions for Final Exam") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Pick existing MCQ questions to include in the Final Exam without recreating them separately.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (courses.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            courses.forEach { course ->
              FilterChip(
                selected = selectedCourseId == course.id,
                onClick = { selectedCourseId = course.id },
                label = { Text(course.code) },
              )
            }
          }
        }

        if (courseQuestions.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "No questions added for this course yet. Add MCQ questions first.",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "${selectedFinalIds.size} of ${courseQuestions.size} selected",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              TextButton(onClick = { selectedFinalIds = courseQuestions.map { it.id }.toSet() }) {
                Text("Select All")
              }
              TextButton(onClick = { selectedFinalIds = emptySet() }) {
                Text("Clear")
              }
            }
          }

          val tokens = LocalPortalGlassTokens.current
          courseQuestions.forEachIndexed { index, q ->
            val checked = q.id in selectedFinalIds
            Surface(
              color = if (checked) tokens.primaryAccentBg else MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurface,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  selectedFinalIds = if (checked) selectedFinalIds - q.id else selectedFinalIds + q.id
                }
                .testTag("final_pick_row_${q.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { isChecked ->
                    selectedFinalIds = if (isChecked) selectedFinalIds + q.id else selectedFinalIds - q.id
                  },
                  modifier = Modifier.testTag("final_pick_checkbox_${q.id}"),
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "Q${index + 1}. ${q.questionText}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (q.isIncludedInPractice()) {
                      Surface(color = tokens.warningBg, shape = RoundedCornerShape(4.dp)) {
                        Text(
                          text = "Practice",
                          color = tokens.warningText,
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    if (checked) {
                      Surface(color = tokens.successBg, shape = RoundedCornerShape(4.dp)) {
                        Text(
                          text = "Final Exam",
                          color = tokens.successText,
                          style = MaterialTheme.typography.labelSmall,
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
      }
    },
    confirmButton = {
      val chosenCourse = courses.firstOrNull { it.id == selectedCourseId }
      Button(
        enabled = chosenCourse != null && courseQuestions.isNotEmpty(),
        onClick = {
          if (chosenCourse != null) {
            onConfirm(chosenCourse, selectedFinalIds)
          }
        },
        modifier = Modifier.testTag("save_final_selection_button"),
      ) {
        Text("Save Final Selection")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkUploadMcqDialog(
  courses: List<Course>,
  initialCourse: Course? = null,
  existingCourseQuestionCount: (String) -> Int = { 0 },
  onConfirm: (
    course: Course,
    questions: List<ParsedMcq>,
    includeInPractice: Boolean,
    includeInFinal: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val tokens = LocalPortalGlassTokens.current
  var selectedCourseId by remember(courses, initialCourse) {
    mutableStateOf(initialCourse?.id ?: courses.firstOrNull()?.id.orEmpty())
  }
  LaunchedEffect(courses, initialCourse) {
    if (selectedCourseId.isBlank() || courses.none { it.id == selectedCourseId }) {
      selectedCourseId = initialCourse?.id ?: courses.firstOrNull()?.id.orEmpty()
    }
  }
  var dualModeEnabled by remember { mutableStateOf(true) }
  var singleModeTargetFinal by remember { mutableStateOf(false) }

  var inputTab by remember { mutableIntStateOf(0) }
  var rawText by remember { mutableStateOf("") }
  var pickedFileName by remember { mutableStateOf<String?>(null) }
  var fileReadError by remember { mutableStateOf<String?>(null) }
  var showSampleGuide by remember { mutableStateOf(false) }
  var showErrorsList by remember { mutableStateOf(false) }

  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      try {
        fileReadError = null
        val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
          val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
          if (nameIdx != -1 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
        } ?: "uploaded_questions.txt"
        val content = context.contentResolver.openInputStream(uri)?.use { stream ->
          stream.bufferedReader(Charsets.UTF_8).readText()
        }.orEmpty().removePrefix("\uFEFF")
        if (content.isBlank()) {
          fileReadError = "Selected file '$fileName' is empty or could not be read as text."
        } else {
          pickedFileName = fileName
          rawText = content
        }
      } catch (e: Exception) {
        fileReadError = "Could not read file: ${e.localizedMessage ?: "Unsupported file type. Use CSV, TXT, or JSON."}"
      }
    }
  }

  val parseResult = remember(rawText) {
    if (rawText.isBlank()) null else McqBulkParserEngine.parse(rawText)
  }

  val chosenCourse = courses.firstOrNull { it.id == selectedCourseId }
  val validQuestions = parseResult?.questions.orEmpty()
  val skippedErrors = parseResult?.skippedErrors.orEmpty()

  val effPractice = if (dualModeEnabled) true else !singleModeTargetFinal
  val effFinal = if (dualModeEnabled) true else singleModeTargetFinal

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("Bulk Upload MCQs")
      }
    },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Upload a CSV, TXT, or JSON file to auto-import questions without manual typing. Questions can be assigned to Practice, Final Exam, or both.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // 1. Target Course Selector
        Text(
          text = "1. Target Course",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
        )
        if (courses.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            courses.forEach { course ->
              val currentCount = existingCourseQuestionCount(course.id)
              FilterChip(
                selected = selectedCourseId == course.id,
                onClick = { selectedCourseId = course.id },
                label = { Text("${course.code} ($currentCount Qs)") },
                modifier = Modifier.testTag("bulk_target_course_${course.id}"),
              )
            }
          }
        }

        // 2. Main Exam Inclusion Toggle Switch
        Surface(
          color = tokens.primaryAccentBg,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Use in Both Practice & Final Exam",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = if (dualModeEnabled) {
                    "Questions will be available for Practice Tests AND selected for the Final Exam."
                  } else {
                    "Single mode: select whether to add as Practice only or Final Exam only."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = dualModeEnabled,
                onCheckedChange = { dualModeEnabled = it },
                modifier = Modifier.testTag("bulk_question_dual_mode_switch"),
              )
            }

            if (!dualModeEnabled) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(
                  selected = !singleModeTargetFinal,
                  onClick = { singleModeTargetFinal = false },
                  label = { Text("Practice Test Only") },
                  modifier = Modifier.testTag("bulk_mode_practice_chip"),
                )
                FilterChip(
                  selected = singleModeTargetFinal,
                  onClick = { singleModeTargetFinal = true },
                  label = { Text("Final Exam Only") },
                  modifier = Modifier.testTag("bulk_mode_final_chip"),
                )
              }
            }

            Text(
              text = "💡 Note: You can also toggle any question in or out of the Final Exam individually later using the switch beside each question or via 'Select Final Questions'.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // 3. Input Source Tabs (File vs Paste)
        TabRow(
          selectedTabIndex = inputTab,
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ) {
          Tab(
            selected = inputTab == 0,
            onClick = { inputTab = 0 },
            text = { Text("Upload File") },
            icon = { Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("upload_file_tab"),
          )
          Tab(
            selected = inputTab == 1,
            onClick = { inputTab = 1 },
            text = { Text("Paste Text") },
            icon = { Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("paste_text_tab"),
          )
        }

        // Tab Content
        if (inputTab == 0) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                filePickerLauncher.launch(arrayOf("text/*", "text/csv", "application/json", "*/*"))
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("select_mcq_file_button"),
            ) {
              Icon(Icons.Filled.CloudUpload, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(if (pickedFileName != null) "Choose Different File" else "Choose File (CSV, TXT, JSON)")
            }

            if (fileReadError != null) {
              Surface(
                color = tokens.dangerBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = fileReadError!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = tokens.dangerText,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            if (pickedFileName != null) {
              Surface(
                color = tokens.successBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = tokens.successText)
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = pickedFileName.orEmpty(),
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Bold,
                      color = tokens.successText,
                    )
                    Text(
                      text = "${rawText.length} characters loaded",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  TextButton(onClick = {
                    pickedFileName = null
                    fileReadError = null
                    rawText = ""
                  }) {
                    Text("Clear")
                  }
                }
              }
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
              value = rawText,
              onValueChange = {
                rawText = it
                pickedFileName = null
              },
              label = { Text("Paste questions here (Numbered text, CSV, or JSON)") },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 200.dp)
                .testTag("paste_questions_input"),
              placeholder = {
                Text("1. What is JVM?\nA) Java Virtual Machine\nB) Visual Memory\nC) Virtual Method\nD) Variable Module\nAnswer: A")
              },
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${rawText.length} characters",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (rawText.isNotBlank()) {
                TextButton(onClick = { rawText = "" }) { Text("Clear Text") }
              }
            }
          }
        }

        // Format Guide & Load Sample Button
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          TextButton(onClick = { showSampleGuide = !showSampleGuide }) {
            Icon(Icons.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (showSampleGuide) "Hide Format Guide" else "View Format Guide")
          }
          TextButton(
            onClick = {
              rawText = McqBulkParserEngine.SAMPLE_TEXT
              pickedFileName = "sample_mcqs.txt"
            },
            modifier = Modifier.testTag("load_sample_mcqs_button"),
          ) {
            Text("Load Sample MCQs")
          }
        }

        if (showSampleGuide) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Supported Formats:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "• Numbered Text:\n1. Question text?\nA) Option 1\nB) Option 2\nC) Option 3\nD) Option 4\nAnswer: B",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = "• CSV Spreadsheet:\nQuestion,Option A,Option B,Option C,Option D,Answer",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = "• JSON Array:\n[{\"question\":\"...\", \"options\":[\"...\"], \"answer\":\"A\"}]",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }

        // Live Parse Results & Preview
        if (parseResult != null) {
          if (validQuestions.isNotEmpty()) {
            Surface(
              color = tokens.successBg,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = tokens.successText)
                Column {
                  Text(
                    text = "${validQuestions.size} Questions Auto-Detected (${parseResult.formatDetected})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.successText,
                  )
                  val startNo = (chosenCourse?.let { existingCourseQuestionCount(it.id) } ?: 0) + 1
                  val endNo = startNo + validQuestions.size - 1
                  Text(
                    text = "Will be numbered Q$startNo – Q$endNo in ${chosenCourse?.code ?: "course"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }

          if (skippedErrors.isNotEmpty()) {
            Surface(
              color = tokens.warningBg,
              contentColor = MaterialTheme.colorScheme.onSurface,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { showErrorsList = !showErrorsList },
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Filled.Warning, contentDescription = null, tint = tokens.warningText, modifier = Modifier.size(16.dp))
                  Text(
                    text = "${skippedErrors.size} item(s) skipped/unrecognized (tap to ${if (showErrorsList) "collapse" else "view"})",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.warningText,
                    fontWeight = FontWeight.Bold,
                  )
                }
                if (showErrorsList) {
                  skippedErrors.forEach { err ->
                    Text(
                      text = "• $err",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }

          // Question Previews (Show up to 5 with live question numbers)
          if (validQuestions.isNotEmpty()) {
            val startNo = (chosenCourse?.let { existingCourseQuestionCount(it.id) } ?: 0) + 1
            Text(
              text = "Preview (${validQuestions.size} questions, starting at Q$startNo):",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            validQuestions.take(5).forEachIndexed { idx, q ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = "Q${startNo + idx}. ${q.questionText}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  val optLabels = listOf("A", "B", "C", "D")
                  q.options.forEachIndexed { optIdx, optText ->
                    val isCorrect = optIdx == q.correctOptionIndex
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = "${optLabels.getOrElse(optIdx) { "${optIdx + 1}" }}) $optText",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCorrect) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                      )
                      if (isCorrect) {
                        Surface(color = tokens.successBg, shape = RoundedCornerShape(4.dp)) {
                          Text(
                            text = "Correct Answer",
                            color = tokens.successText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
            if (validQuestions.size > 5) {
              Text(
                text = "+ ${validQuestions.size - 5} more questions ready to import",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = chosenCourse != null && validQuestions.isNotEmpty(),
        onClick = {
          if (chosenCourse != null && validQuestions.isNotEmpty()) {
            onConfirm(chosenCourse, validQuestions, effPractice, effFinal)
          }
        },
        modifier = Modifier.testTag("confirm_bulk_import_button"),
      ) {
        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          if (validQuestions.isNotEmpty()) {
            "Import ${validQuestions.size} Question${if (validQuestions.size > 1) "s" else ""}"
          } else {
            "Import Questions"
          }
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfigureStudentTestsDialog(
  student: StudentRecord,
  assignedCourses: List<Course>,
  onConfirm: (
    practiceEnabled: Boolean,
    finalEnabled: Boolean,
    practiceQty: Int,
    practiceTimeMin: Int,
    finalQty: Int,
    finalTimeMin: Int,
    passingScorePercent: Int,
    practiceAllowMultiple: Boolean,
    reexamEnabled: Boolean,
  ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
  onConfirmWithCourses: ((
    practiceEnabled: Boolean,
    finalEnabled: Boolean,
    practiceQty: Int,
    practiceTimeMin: Int,
    finalQty: Int,
    finalTimeMin: Int,
    passingScorePercent: Int,
    practiceAllowMultiple: Boolean,
    reexamEnabled: Boolean,
    practiceCourseIds: List<String>,
    finalCourseIds: List<String>,
    reexamCourseIds: List<String>,
  ) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val assignedIds = remember(assignedCourses) { assignedCourses.map { it.id } }
  val assignedIdSet = remember(assignedIds) { assignedIds.toSet() }

  val selectedPracticeCourseIds = remember(student.id, assignedIds) {
    mutableStateListOf<String>().apply {
      val initial = student.practiceTestCourseIds
        ?.filter { it in assignedIdSet }
        ?.distinct()
        ?: assignedIds
      addAll(initial)
    }
  }
  val selectedFinalCourseIds = remember(student.id, assignedIds) {
    mutableStateListOf<String>().apply {
      val initial = student.finalTestCourseIds
        ?.filter { it in assignedIdSet }
        ?.distinct()
        ?: assignedIds
      addAll(initial)
    }
  }
  val selectedReexamCourseIds = remember(student.id, assignedIds) {
    mutableStateListOf<String>().apply {
      val initial = student.reexamCourseIds
        ?.filter { it in assignedIdSet }
        ?.distinct()
        ?: assignedIds
      addAll(initial)
    }
  }

  val maxPracticeBank = assignedCourses
    .filter { it.id in selectedPracticeCourseIds }
    .maxOfOrNull { it.practiceQuestionCount.toInt() } ?: 0
  val maxFinalBank = assignedCourses
    .filter { it.id in selectedFinalCourseIds }
    .maxOfOrNull { it.finalQuestionCount.toInt() } ?: 0
  val maxReexamBank = assignedCourses
    .filter { it.id in selectedReexamCourseIds }
    .maxOfOrNull { it.finalQuestionCount.toInt() } ?: 0

  var practiceEnabled by remember(student.id) { mutableStateOf(student.practiceTestEnabled) }
  var practiceQtyText by remember(student.id) {
    mutableStateOf(if (student.practiceQuestionLimit > 0) student.practiceQuestionLimit.toString() else "0")
  }
  var practiceTimeText by remember(student.id) {
    mutableStateOf(if (student.practiceTimeLimitMinutes > 0) student.practiceTimeLimitMinutes.toString() else "15")
  }

  var finalEnabled by remember(student.id) { mutableStateOf(student.finalTestEnabled) }
  var finalQtyText by remember(student.id) {
    mutableStateOf(if (student.finalQuestionLimit > 0) student.finalQuestionLimit.toString() else "0")
  }
  var finalTimeText by remember(student.id) {
    mutableStateOf(if (student.finalTimeLimitMinutes > 0) student.finalTimeLimitMinutes.toString() else "30")
  }
  var passingScoreText by remember(student.id) {
    mutableStateOf(student.passingScorePercent.coerceIn(10, 100).toString())
  }
  var practiceAllowMultiple by remember(student.id) { mutableStateOf(student.practiceAllowMultiple) }
  var reexamEnabled by remember(student.id) { mutableStateOf(student.reexamEnabled) }

  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Configure Online Exams • ${student.fullName}") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Select which assigned course(s) this student should take each test for, set max random questions (0 = all), and configure countdown timers.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Practice Test Card
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Practice Test", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "Bank max in selected course(s): $maxPracticeBank Qs",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = practiceEnabled,
                onCheckedChange = { enabled ->
                  practiceEnabled = enabled
                  if (enabled && selectedPracticeCourseIds.isEmpty() && assignedIds.isNotEmpty()) {
                    selectedPracticeCourseIds.addAll(assignedIds)
                  }
                  error = null
                },
                modifier = Modifier.testTag("dialog_practice_switch"),
              )
            }

            if (assignedCourses.isNotEmpty()) {
              Text(
                text = "Select Course(s) for Practice Test (${selectedPracticeCourseIds.size}/${assignedCourses.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                assignedCourses.forEach { course ->
                  val isSelected = course.id in selectedPracticeCourseIds
                  FilterChip(
                    selected = isSelected,
                    onClick = {
                      if (isSelected) selectedPracticeCourseIds.remove(course.id)
                      else selectedPracticeCourseIds.add(course.id)
                      error = null
                    },
                    leadingIcon = if (isSelected) {
                      { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    label = { Text("${course.code} (${course.practiceQuestionCount} Qs)") },
                    modifier = Modifier.testTag("practice_course_chip_${course.id}"),
                  )
                }
              }
            }

            OutlinedTextField(
              value = practiceQtyText,
              onValueChange = { v ->
                practiceQtyText = v.filter { it.isDigit() }.take(3)
                error = null
              },
              label = { Text("Max Practice Questions Qty (0 = All)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("practice_qty_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(0, 5, 10, 20, 30)
                .filter { it == 0 || maxPracticeBank == 0 || it <= maxPracticeBank }
                .forEach { preset ->
                  FilterChip(
                    selected = practiceQtyText.toIntOrNull() == preset,
                    onClick = { practiceQtyText = preset.toString(); error = null },
                    label = { Text(if (preset == 0) "All ($maxPracticeBank)" else "$preset Qs") },
                  )
                }
            }

            OutlinedTextField(
              value = practiceTimeText,
              onValueChange = { v ->
                practiceTimeText = v.filter { it.isDigit() }.take(3)
                error = null
              },
              label = { Text("Practice Time Limit (Minutes, 0 = Untimed)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("practice_time_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(0, 10, 15, 30, 45).forEach { mins ->
                FilterChip(
                  selected = practiceTimeText.toIntOrNull() == mins,
                  onClick = { practiceTimeText = mins.toString(); error = null },
                  label = { Text(if (mins == 0) "Untimed" else "${mins}m") },
                )
              }
            }

            Text(
              text = "Practice Attempts Allowed (Taken: ${student.practiceAttemptsUsed}x)",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = !practiceAllowMultiple,
                onClick = { practiceAllowMultiple = false },
                label = { Text("1 Time Only") },
              )
              FilterChip(
                selected = practiceAllowMultiple,
                onClick = { practiceAllowMultiple = true },
                label = { Text("Multiple Times") },
              )
            }
          }
        }

        // Final Completion Exam Card
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Final Completion Exam", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "Bank max in selected course(s): $maxFinalBank Qs",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = finalEnabled,
                onCheckedChange = { enabled ->
                  finalEnabled = enabled
                  if (enabled && selectedFinalCourseIds.isEmpty() && assignedIds.isNotEmpty()) {
                    selectedFinalCourseIds.addAll(assignedIds)
                  }
                  error = null
                },
                modifier = Modifier.testTag("dialog_final_switch"),
              )
            }

            if (assignedCourses.isNotEmpty()) {
              Text(
                text = "Select Course(s) for Final Exam (${selectedFinalCourseIds.size}/${assignedCourses.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                assignedCourses.forEach { course ->
                  val isSelected = course.id in selectedFinalCourseIds
                  FilterChip(
                    selected = isSelected,
                    onClick = {
                      if (isSelected) selectedFinalCourseIds.remove(course.id)
                      else selectedFinalCourseIds.add(course.id)
                      error = null
                    },
                    leadingIcon = if (isSelected) {
                      { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    label = { Text("${course.code} (${course.finalQuestionCount} Qs)") },
                    modifier = Modifier.testTag("final_course_chip_${course.id}"),
                  )
                }
              }
            }

            OutlinedTextField(
              value = finalQtyText,
              onValueChange = { v ->
                finalQtyText = v.filter { it.isDigit() }.take(3)
                error = null
              },
              label = { Text("Max Final Exam Questions Qty (0 = All)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("final_qty_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(0, 10, 20, 30, 50)
                .filter { it == 0 || maxFinalBank == 0 || it <= maxFinalBank }
                .forEach { preset ->
                  FilterChip(
                    selected = finalQtyText.toIntOrNull() == preset,
                    onClick = { finalQtyText = preset.toString(); error = null },
                    label = { Text(if (preset == 0) "All ($maxFinalBank)" else "$preset Qs") },
                  )
                }
            }

            OutlinedTextField(
              value = finalTimeText,
              onValueChange = { v ->
                finalTimeText = v.filter { it.isDigit() }.take(3)
                error = null
              },
              label = { Text("Final Exam Time Limit (Minutes, 0 = Untimed)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("final_time_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(0, 15, 30, 45, 60, 90).forEach { mins ->
                FilterChip(
                  selected = finalTimeText.toIntOrNull() == mins,
                  onClick = { finalTimeText = mins.toString(); error = null },
                  label = { Text(if (mins == 0) "Untimed" else "${mins}m") },
                )
              }
            }
          }
        }

        // Auto-Validation Passing Score Threshold Card
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Auto-Validation Pass Threshold (%)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Exams are graded automatically on submission or timer expiry against this percentage.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
              value = passingScoreText,
              onValueChange = { v ->
                passingScoreText = v.filter { it.isDigit() }.take(3)
                error = null
              },
              label = { Text("Passing Score % (10–100)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("passing_score_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(40, 50, 60, 75, 80).forEach { pct ->
                FilterChip(
                  selected = passingScoreText.toIntOrNull() == pct,
                  onClick = { passingScoreText = pct.toString(); error = null },
                  label = { Text("$pct%") },
                )
              }
            }
          }
        }

        // Reexamination Card
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Allow Reexamination", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "For low-score students to retake Final Exam (${student.reexamAttemptsUsed} taken)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = reexamEnabled,
                onCheckedChange = { enabled ->
                  reexamEnabled = enabled
                  if (enabled && selectedReexamCourseIds.isEmpty() && assignedIds.isNotEmpty()) {
                    selectedReexamCourseIds.addAll(assignedIds)
                  }
                  error = null
                },
                modifier = Modifier.testTag("dialog_reexam_switch"),
              )
            }

            if (assignedCourses.isNotEmpty()) {
              Text(
                text = "Select Course(s) for Reexamination (${selectedReexamCourseIds.size}/${assignedCourses.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                assignedCourses.forEach { course ->
                  val isSelected = course.id in selectedReexamCourseIds
                  FilterChip(
                    selected = isSelected,
                    onClick = {
                      if (isSelected) selectedReexamCourseIds.remove(course.id)
                      else selectedReexamCourseIds.add(course.id)
                      error = null
                    },
                    leadingIcon = if (isSelected) {
                      { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    label = { Text("${course.code} (${course.finalQuestionCount} Qs)") },
                    modifier = Modifier.testTag("reexam_course_chip_${course.id}"),
                  )
                }
              }
            }
          }
        }

        if (error != null) {
          Text(
            text = error!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val pQty = practiceQtyText.toIntOrNull() ?: 0
          val pMin = practiceTimeText.toIntOrNull() ?: 0
          val fQty = finalQtyText.toIntOrNull() ?: 0
          val fMin = finalTimeText.toIntOrNull() ?: 0
          val passPct = passingScoreText.toIntOrNull() ?: -1
          val validationError = ExamValidationEngine.validateTestAssignment(
            practiceEnabled = practiceEnabled,
            finalEnabled = finalEnabled,
            practiceQty = pQty,
            practiceTimeMin = pMin,
            finalQty = fQty,
            finalTimeMin = fMin,
            passingScorePercent = passPct,
            maxPracticeBank = maxPracticeBank,
            maxFinalBank = maxFinalBank,
            assignedCourseCount = assignedCourses.size,
            selectedPracticeCourseCount = selectedPracticeCourseIds.size,
            selectedFinalCourseCount = selectedFinalCourseIds.size,
            reexamEnabled = reexamEnabled,
            selectedReexamCourseCount = selectedReexamCourseIds.size,
            maxReexamBank = maxReexamBank,
          )
          if (validationError != null) {
            error = validationError
          } else {
            val practiceCoursesList = selectedPracticeCourseIds.toList()
            val finalCoursesList = selectedFinalCourseIds.toList()
            val reexamCoursesList = selectedReexamCourseIds.toList()
            if (onConfirmWithCourses != null) {
              onConfirmWithCourses(
                practiceEnabled,
                finalEnabled,
                pQty,
                pMin,
                fQty,
                fMin,
                passPct,
                practiceAllowMultiple,
                reexamEnabled,
                practiceCoursesList,
                finalCoursesList,
                reexamCoursesList,
              )
            } else {
              onConfirm(
                practiceEnabled,
                finalEnabled,
                pQty,
                pMin,
                fQty,
                fMin,
                passPct,
                practiceAllowMultiple,
                reexamEnabled,
              )
            }
          }
        },
        modifier = Modifier.testTag("save_student_test_config_button"),
      ) {
        Text("Save Exam Settings")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun ConductReexaminationDialog(
  selectedStudents: List<StudentRecord>,
  lowestScoreByStudentId: Map<String, Int>,
  onConfirm: (finalQty: Int?, finalTimeMin: Int?) -> Unit,
  onDismiss: () -> Unit,
) {
  var overrideLimits by remember { mutableStateOf(false) }
  var qtyText by remember { mutableStateOf("20") }
  var timeText by remember { mutableStateOf("30") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Conduct Reexamination (${selectedStudents.size})") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Enable Reexamination access for the selected student(s). Reexamination samples randomized questions from the Final Exam bank.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        selectedStudents.forEach { st ->
          val lowPct = lowestScoreByStudentId[st.id]
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(st.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  text = "${st.enrollmentNumber} • ${st.email}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (lowPct != null) {
                Text(
                  text = "Low: $lowPct%",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Update Qs & Timer for Reexam",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
          )
          Switch(checked = overrideLimits, onCheckedChange = { overrideLimits = it })
        }

        if (overrideLimits) {
          OutlinedTextField(
            value = qtyText,
            onValueChange = { qtyText = it.filter { c -> c.isDigit() }.take(3); error = null },
            label = { Text("Max Questions Qty (0 = All)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
            ),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = timeText,
            onValueChange = { timeText = it.filter { c -> c.isDigit() }.take(3); error = null },
            label = { Text("Time Limit Minutes (0 = Untimed)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        if (error != null) {
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (overrideLimits) {
            val q = qtyText.toIntOrNull() ?: -1
            val t = timeText.toIntOrNull() ?: -1
            when {
              q !in 0..500 -> error = "Quantity must be 0 to 500"
              t !in 0..300 -> error = "Time limit must be 0 to 300 minutes"
              else -> onConfirm(q, t)
            }
          } else {
            onConfirm(null, null)
          }
        },
        modifier = Modifier.testTag("confirm_conduct_reexam_button"),
      ) {
        Text("Grant Reexamination")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
