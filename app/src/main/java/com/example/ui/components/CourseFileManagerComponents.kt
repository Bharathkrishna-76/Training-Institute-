package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseFolderEntry
import com.example.data.local.CourseFolderPath
import com.example.ui.theme.LocalPortalDesignConfig
import com.example.ui.theme.LocalPortalGlassTokens

/**
 * Scrollable mobile file-manager breadcrumb bar: Course Root > Main Folder > Subfolder.
 */
@Composable
fun CourseFolderBreadcrumbBar(
  courseCode: String,
  currentPath: CourseFolderPath,
  onNavigate: (CourseFolderPath) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = LocalPortalDesignConfig.current

  Surface(
    shape = RoundedCornerShape(designConfig.corners.mediumDp),
    color = tokens.glassSurfaceElevated,
    border = BorderStroke(1.dp, tokens.glassBorder),
    modifier = modifier
      .fillMaxWidth()
      .testTag("course_folder_breadcrumb_bar"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (!currentPath.isRoot) {
        PortalActionIconPill(
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Go up one folder",
          onClick = {
            if (currentPath.subFolder.isNotBlank()) {
              onNavigate(CourseFolderPath(currentPath.mainFolder, ""))
            } else {
              onNavigate(CourseFolderPath("", ""))
            }
          },
          tint = tokens.primaryAccent,
          modifier = Modifier.testTag("folder_navigate_up_button"),
        )
        Spacer(Modifier.width(4.dp))
      }

      BreadcrumbChip(
        label = courseCode.ifBlank { "Course Root" },
        isRoot = true,
        isCurrent = currentPath.isRoot,
        onClick = { onNavigate(CourseFolderPath("", "")) },
        testTag = "folder_breadcrumb_root",
      )

      if (currentPath.mainFolder.isNotBlank()) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
        BreadcrumbChip(
          label = currentPath.mainFolder,
          isRoot = false,
          isCurrent = currentPath.subFolder.isBlank(),
          onClick = { onNavigate(CourseFolderPath(currentPath.mainFolder, "")) },
          testTag = "folder_breadcrumb_main",
        )
      }

      if (currentPath.subFolder.isNotBlank()) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
        BreadcrumbChip(
          label = currentPath.subFolder,
          isRoot = false,
          isCurrent = true,
          onClick = { onNavigate(currentPath) },
          testTag = "folder_breadcrumb_sub",
        )
      }
    }
  }
}

@Composable
private fun BreadcrumbChip(
  label: String,
  isRoot: Boolean,
  isCurrent: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = LocalPortalDesignConfig.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(designConfig.corners.smallDp),
    color = if (isCurrent) tokens.primaryAccentBg else androidx.compose.ui.graphics.Color.Transparent,
    contentColor = if (isCurrent) tokens.primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (isRoot) Icons.Filled.Home else Icons.Filled.FolderOpen,
        contentDescription = null,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Super Admin quick toolbar inside a course: create a folder inside the current path or upload here.
 */
@Composable
fun CourseFolderActionToolbar(
  currentPath: CourseFolderPath,
  onCreateFolderClick: () -> Unit,
  onUploadHereClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val canCreateSubfolder = currentPath.subFolder.isBlank()
  val folderButtonLabel = if (currentPath.isRoot) "New Folder" else "New Subfolder"

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (canCreateSubfolder) {
      PortalSoftActionButton(
        onClick = onCreateFolderClick,
        accentColor = tokens.amberAccent,
        modifier = Modifier
          .weight(1f)
          .testTag("course_new_folder_button"),
      ) {
        Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(folderButtonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
    PortalPrimaryButton(
      onClick = onUploadHereClick,
      modifier = Modifier
        .weight(1f)
        .testTag("course_upload_here_button"),
    ) {
      Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(
        text = if (currentPath.isRoot) "Upload File" else "Upload Here",
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Tactile mobile file-manager folder card with count badge and optional Super Admin rename / delete-empty controls.
 */
@Composable
fun CourseFolderCard(
  entry: CourseFolderEntry,
  onOpenClick: () -> Unit,
  modifier: Modifier = Modifier,
  onRenameClick: (() -> Unit)? = null,
  onDeleteEmptyClick: (() -> Unit)? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  val metaParts = buildList {
    if (entry.subFolderCount > 0) {
      add("${entry.subFolderCount} folder${if (entry.subFolderCount == 1) "" else "s"}")
    }
    add("${entry.fileCount} file${if (entry.fileCount == 1) "" else "s"}")
  }.joinToString(" • ")

  TonalInsetCard(
    onClick = onOpenClick,
    accentColor = tokens.amberAccent,
    modifier = modifier
      .fillMaxWidth()
      .testTag("course_folder_card_${entry.path.key}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      StylishIconBadge(
        icon = if (entry.isEmpty) Icons.Filled.FolderOpen else Icons.Filled.Folder,
        contentDescription = "Folder ${entry.name}",
        accentColor = tokens.amberAccent,
        style = IconBadgeStyle.DUOTONE_PILL,
        size = 42.dp,
        iconSize = 22.dp,
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = entry.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = metaParts,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (onRenameClick != null) {
        PortalActionIconPill(
          icon = Icons.Filled.Edit,
          contentDescription = "Rename folder ${entry.name}",
          onClick = onRenameClick,
          tint = tokens.primaryAccent,
          modifier = Modifier.testTag("rename_folder_${entry.path.key}"),
        )
      }
      if (onDeleteEmptyClick != null && entry.isEmpty) {
        PortalActionIconPill(
          icon = Icons.Filled.DeleteOutline,
          contentDescription = "Delete empty folder ${entry.name}",
          onClick = onDeleteEmptyClick,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("delete_folder_${entry.path.key}"),
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
