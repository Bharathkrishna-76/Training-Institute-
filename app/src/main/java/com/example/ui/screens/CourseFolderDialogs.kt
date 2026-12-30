package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CourseFolderPath
import com.example.data.local.CourseFolderStore
import com.example.data.model.CourseMaterial
import com.example.ui.components.PortalActionIconPill
import com.example.ui.components.ResponsiveDialogBody
import com.example.ui.components.SecureDialogWindowFlag
import com.example.ui.theme.LocalPortalGlassTokens

/**
 * Reusable inline folder builder used inside CreateCourseDialog so Super Admin can easily
 * add, rename, and remove initial course folders just like a mobile file manager.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseInitialFolderBuilder(
  folders: MutableList<String>,
  suggestedPresets: List<String> = listOf("Lecture Notes", "Assignments", "Lab Manuals", "Syllabus"),
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  var newFolderInput by remember { mutableStateOf("") }
  var editingIndex by remember { mutableStateOf<Int?>(null) }
  var editingName by remember { mutableStateOf("") }
  var folderError by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CreateNewFolder,
        contentDescription = null,
        tint = tokens.amberAccent,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Course Folders (Optional)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }
    Text(
      text = "Create and rename folders now so files are organized from day one.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    // Quick add presets
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      suggestedPresets.forEach { preset ->
        val alreadyAdded = folders.any { it.equals(preset, ignoreCase = true) }
        FilterChip(
          selected = alreadyAdded,
          onClick = {
            if (!alreadyAdded) {
              folders.add(preset)
              folderError = null
            } else {
              folders.removeAll { it.equals(preset, ignoreCase = true) }
            }
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Folder,
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
          },
          label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("create_course_preset_folder_${preset.lowercase().replace(" ", "_")}"),
        )
      }
    }

    // Custom folder add row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = newFolderInput,
        onValueChange = {
          newFolderInput = it.take(64)
          folderError = null
        },
        label = { Text("New Folder Name", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text("e.g. Module 1") },
        singleLine = true,
        modifier = Modifier
          .weight(1f)
          .testTag("create_course_folder_input"),
      )
      OutlinedButton(
        onClick = {
          val clean = CourseFolderStore.sanitizeFolderName(newFolderInput)
          when {
            clean.isBlank() -> folderError = "Enter a folder name"
            folders.any { it.equals(clean, ignoreCase = true) } -> folderError = "Folder already added"
            else -> {
              folders.add(clean)
              newFolderInput = ""
              folderError = null
            }
          }
        },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("create_course_add_folder_button"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Text("Add")
      }
    }

    if (folderError != null) {
      Text(
        text = folderError!!,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    // Added folders list with inline rename & remove
    folders.forEachIndexed { index, name ->
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = tokens.glassSurfaceElevated,
        border = BorderStroke(1.dp, tokens.glassBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        if (editingIndex == index) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedTextField(
              value = editingName,
              onValueChange = { editingName = it.take(64) },
              label = { Text("Rename Folder") },
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("create_course_rename_input_$index"),
            )
            TextButton(
              onClick = {
                val clean = CourseFolderStore.sanitizeFolderName(editingName)
                if (clean.isNotBlank() &&
                  folders.withIndex().none { it.index != index && it.value.equals(clean, ignoreCase = true) }
                ) {
                  folders[index] = clean
                  editingIndex = null
                  folderError = null
                } else {
                  folderError = "Enter a unique folder name"
                }
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("create_course_save_rename_$index"),
            ) {
              Text("Save")
            }
          }
        } else {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Folder,
              contentDescription = null,
              tint = tokens.amberAccent,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = name,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            PortalActionIconPill(
              icon = Icons.Filled.Edit,
              contentDescription = "Rename folder $name",
              onClick = {
                editingIndex = index
                editingName = name
                folderError = null
              },
              tint = tokens.primaryAccent,
              modifier = Modifier.testTag("create_course_rename_folder_$index"),
            )
            PortalActionIconPill(
              icon = Icons.Filled.Close,
              contentDescription = "Remove folder $name",
              onClick = {
                folders.removeAt(index)
                if (editingIndex == index) editingIndex = null
              },
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("create_course_remove_folder_$index"),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCourseFolderDialog(
  parentPath: CourseFolderPath,
  onConfirm: (folderName: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var folderName by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }
  val isSubfolder = !parentPath.isRoot
  val presets = if (isSubfolder) {
    listOf("PDF Notes", "PPT Slides", "Lab Manual", "Worksheet")
  } else {
    listOf("Module 1", "Lecture Notes", "Assignments", "Lab Manuals", "Syllabus")
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isSubfolder) "New Subfolder" else "New Course Folder") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isSubfolder) {
            "Creating inside: ${parentPath.displayLabel}"
          } else {
            "Create a top-level folder inside this course."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = folderName,
          onValueChange = {
            folderName = it.take(64)
            error = null
          },
          leadingIcon = { Icon(Icons.Filled.CreateNewFolder, contentDescription = null) },
          label = { Text("Folder Name") },
          placeholder = { Text(if (isSubfolder) "e.g. Week 1 PDFs" else "e.g. Module 1") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("new_folder_name_input"),
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          presets.forEach { preset ->
            FilterChip(
              selected = folderName.equals(preset, ignoreCase = true),
              onClick = { folderName = preset; error = null },
              label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
          }
        }
        if (error != null) {
          Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val clean = CourseFolderStore.sanitizeFolderName(folderName)
          if (clean.isBlank()) {
            error = "Folder name is required"
          } else {
            onConfirm(clean)
          }
        },
        modifier = Modifier.testTag("confirm_create_folder_button"),
      ) {
        Text("Create Folder")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun RenameCourseFolderDialog(
  targetPath: CourseFolderPath,
  fileCount: Int,
  onConfirm: (newName: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialName = if (targetPath.subFolder.isNotBlank()) targetPath.subFolder else targetPath.mainFolder
  var newName by remember(targetPath) { mutableStateOf(initialName) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Rename Folder") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (fileCount > 0) {
            "Renaming '${targetPath.displayLabel}' will automatically move all $fileCount file(s) inside it."
          } else {
            "Rename empty folder '${targetPath.displayLabel}'."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = newName,
          onValueChange = {
            newName = it.take(64)
            error = null
          },
          leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
          label = { Text("New Folder Name") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("rename_folder_name_input"),
        )
        if (error != null) {
          Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val clean = CourseFolderStore.sanitizeFolderName(newName)
          when {
            clean.isBlank() -> error = "Folder name cannot be empty"
            clean.equals(initialName, ignoreCase = false) -> onDismiss()
            else -> onConfirm(clean)
          }
        },
        modifier = Modifier.testTag("confirm_rename_folder_button"),
      ) {
        Text("Rename")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoveMaterialToFolderDialog(
  material: CourseMaterial,
  existingFolders: List<CourseFolderPath>,
  onConfirm: (mainFolder: String, subFolder: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var mainFolder by remember(material.id) { mutableStateOf(material.mainFolderName) }
  var subFolder by remember(material.id) { mutableStateOf(material.subFolderName) }

  val mainFolderOptions = remember(existingFolders) {
    existingFolders.map { it.mainFolder }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
  }
  val subFolderOptions = remember(existingFolders, mainFolder) {
    if (mainFolder.isBlank()) {
      emptyList()
    } else {
      existingFolders
        .filter { it.mainFolder.equals(mainFolder.trim(), ignoreCase = true) && it.subFolder.isNotBlank() }
        .map { it.subFolder }
        .distinctBy { it.lowercase() }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier
      .fillMaxWidth(0.92f)
      .widthIn(max = 520.dp),
    title = { Text("Move File to Folder") },
    text = {
      SecureDialogWindowFlag()
      ResponsiveDialogBody(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "File: ${material.title}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Choose an existing folder or type a new folder name.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = mainFolder.isBlank(),
            onClick = { mainFolder = ""; subFolder = "" },
            leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("Course Root", maxLines = 1) },
            modifier = Modifier.testTag("move_target_root"),
          )
          mainFolderOptions.forEach { folder ->
            FilterChip(
              selected = mainFolder.equals(folder, ignoreCase = true),
              onClick = {
                mainFolder = folder
                if (!existingFolders.any {
                    it.mainFolder.equals(folder, ignoreCase = true) &&
                      it.subFolder.equals(subFolder, ignoreCase = true)
                  }
                ) {
                  subFolder = ""
                }
              },
              leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(15.dp)) },
              label = { Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
          }
        }

        OutlinedTextField(
          value = mainFolder,
          onValueChange = { mainFolder = it.take(64) },
          leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null) },
          label = { Text("Main Folder (leave blank for Root)") },
          placeholder = { Text("e.g. Module 1") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("move_main_folder_input"),
        )

        if (mainFolder.isNotBlank()) {
          OutlinedTextField(
            value = subFolder,
            onValueChange = { subFolder = it.take(64) },
            leadingIcon = { Icon(Icons.Filled.CreateNewFolder, contentDescription = null) },
            label = { Text("Subfolder (Optional)") },
            placeholder = { Text("e.g. PDF Notes") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("move_sub_folder_input"),
          )
          if (subFolderOptions.isNotEmpty()) {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              subFolderOptions.forEach { sub ->
                FilterChip(
                  selected = subFolder.equals(sub, ignoreCase = true),
                  onClick = { subFolder = if (subFolder.equals(sub, ignoreCase = true)) "" else sub },
                  label = { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val norm = CourseFolderStore.normalizePath(mainFolder, subFolder)
          onConfirm(norm.mainFolder, norm.subFolder)
        },
        modifier = Modifier.testTag("confirm_move_material_button"),
      ) {
        Text("Move Here")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
