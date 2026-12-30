package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CourseFolderEntry
import com.example.data.local.CourseFolderPath
import com.example.data.local.CourseFolderStore
import com.example.data.model.ActivityLog
import com.example.data.model.CourseMaterial
import com.google.firebase.Timestamp
import com.example.ui.components.CourseFolderBreadcrumbBar
import com.example.ui.components.CourseFolderCard
import com.example.ui.screens.CreateCourseDialog
import com.example.ui.theme.LearningPortalTheme
import com.example.ui.theme.PortalDesignConfig
import com.example.ui.theme.PortalDesignStyle
import com.example.ui.theme.PortalNavLayoutStyle
import com.example.ui.theme.PortalPalettePreset
import com.example.ui.theme.PortalTypographyPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CourseFolderManagerTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun curatedBestDesignPresetIsLockedAndCohesive() {
    val best = PortalDesignConfig.CuratedBest
    assertEquals(PortalPalettePreset.ROYAL_INDIGO, best.palette)
    assertEquals(PortalDesignStyle.BENTO_EDITORIAL, best.designStyle)
    assertEquals(PortalNavLayoutStyle.FLOATING_PILL, best.navLayout)
    assertEquals(PortalTypographyPreset.MODERN_INTER, best.typography)
    assertTrue(best.animationsEnabled)
  }

  @Test
  fun sanitizeAndReplayCourseFoldersFromActivityLogs() {
    assertEquals("Module 1 - Intro", CourseFolderStore.sanitizeFolderName("  Module 1 / Intro  "))

    val logs = listOf(
      ActivityLog(
        id = "1",
        action = CourseFolderStore.ACTIVITY_ACTION,
        details = CourseFolderStore.encodeBatchAddEvent("c1", listOf(CourseFolderPath("Lecture Notes"), CourseFolderPath("Lab Manuals"))),
        createdAt = Timestamp(100L, 0),
      ),
      ActivityLog(
        id = "2",
        action = CourseFolderStore.ACTIVITY_ACTION,
        details = CourseFolderStore.encodeAddEvent("c1", "Lecture Notes", "Unit 1"),
        createdAt = Timestamp(200L, 0),
      ),
      ActivityLog(
        id = "3",
        action = CourseFolderStore.ACTIVITY_ACTION,
        details = CourseFolderStore.encodeRenameEvent("c1", "Lecture Notes", "", "Class Notes", ""),
        createdAt = Timestamp(300L, 0),
      ),
      ActivityLog(
        id = "4",
        action = CourseFolderStore.ACTIVITY_ACTION,
        details = CourseFolderStore.encodeDeleteEvent("c1", "Lab Manuals", ""),
        createdAt = Timestamp(400L, 0),
      ),
    )

    val replayed = CourseFolderStore.replayFoldersFromLogs("c1", logs)
    assertTrue(replayed.any { it.mainFolder == "Class Notes" && it.subFolder.isBlank() })
    assertTrue(replayed.any { it.mainFolder == "Class Notes" && it.subFolder == "Unit 1" })
    assertFalse(replayed.any { it.mainFolder == "Lab Manuals" })
  }

  @Test
  fun localCourseFolderStoreCrudAndChildTreeCounts() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val courseId = "course_folder_test_01"
    CourseFolderStore.saveLocalFolders(context, courseId, emptyList())

    CourseFolderStore.addLocalFolder(context, courseId, "Modules")
    CourseFolderStore.addLocalFolder(context, courseId, "Modules", "PDFs")
    CourseFolderStore.renameLocalFolder(context, courseId, "Modules", "", "Units", "")

    val loaded = CourseFolderStore.loadLocalFolders(context, courseId)
    assertTrue(loaded.any { it.mainFolder == "Units" && it.subFolder.isBlank() })
    assertTrue(loaded.any { it.mainFolder == "Units" && it.subFolder == "PDFs" })

    val materials = listOf(
      CourseMaterial(id = "m1", courseId = courseId, title = "Syllabus", mainFolderName = "", subFolderName = ""),
      CourseMaterial(id = "m2", courseId = courseId, title = "Unit 1 Notes", mainFolderName = "Units", subFolderName = "PDFs"),
    )
    val merged = CourseFolderStore.mergeAllFolders(loaded, emptyList(), materials)
    val rootFolders = CourseFolderStore.childFoldersAt(CourseFolderPath(""), merged, materials)
    assertEquals(1, rootFolders.size)
    assertEquals("Units", rootFolders.first().name)
    assertEquals(1, rootFolders.first().fileCount)
    assertEquals(1, rootFolders.first().subFolderCount)

    val rootFiles = CourseFolderStore.materialsDirectlyAt(CourseFolderPath(""), materials)
    assertEquals(listOf("m1"), rootFiles.map { it.id })

    val unitPdfFiles = CourseFolderStore.materialsDirectlyAt(CourseFolderPath("Units", "PDFs"), materials)
    assertEquals(listOf("m2"), unitPdfFiles.map { it.id })

    CourseFolderStore.removeLocalFolder(context, courseId, "Units", "PDFs")
    assertFalse(CourseFolderStore.loadLocalFolders(context, courseId).any { it.subFolder == "PDFs" })
  }

  @Test
  fun createCourseDialogSupportsAddingRenamingAndRemovingFolders() {
    var capturedFolders: List<String> = emptyList()
    composeRule.setContent {
      LearningPortalTheme(designConfig = PortalDesignConfig.CuratedBest) {
        CreateCourseDialog(
          onConfirm = { _, _, _, _, _ -> },
          onConfirmWithFolders = { _, _, _, _, _, folders ->
            capturedFolders = folders
          },
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("course_title_input").performTextInput("Android Bootcamp")
    composeRule.onNodeWithTag("course_code_input").performTextInput("AND-101")
    composeRule.onNodeWithText("Instructor Name").performTextInput("Dr. Kumar")

    // Add a custom folder, rename it, and add a preset folder
    composeRule.onNodeWithTag("create_course_folder_input").performScrollTo().performTextInput("Week 1")
    composeRule.onNodeWithTag("create_course_add_folder_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("create_course_rename_folder_0").performScrollTo().performClick()
    composeRule.onNodeWithTag("create_course_rename_input_0").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("create_course_rename_input_0").performTextInput("Module 1")
    composeRule.onNodeWithTag("create_course_save_rename_0").performScrollTo().performClick()
    composeRule.onNodeWithText("Module 1").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("create_course_preset_folder_assignments").performScrollTo().performClick()
    composeRule.onNodeWithTag("save_course_button").performClick()

    assertEquals(listOf("Module 1", "Assignments"), capturedFolders)
  }

  @Test
  fun fileManagerBreadcrumbAndFolderCardRenderAndNavigate() {
    var navigatedPath: CourseFolderPath? = null
    var renamedClicked = false

    composeRule.setContent {
      MaterialTheme {
        Column {
          CourseFolderBreadcrumbBar(
            courseCode = "CS-101",
            currentPath = CourseFolderPath("Units", "PDFs"),
            onNavigate = { navigatedPath = it },
          )
          CourseFolderCard(
            entry = CourseFolderEntry(
              name = "Module 1",
              path = CourseFolderPath("Module 1", ""),
              fileCount = 3,
              subFolderCount = 1,
            ),
            onOpenClick = { navigatedPath = CourseFolderPath("Module 1", "") },
            onRenameClick = { renamedClicked = true },
            onDeleteEmptyClick = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("folder_navigate_up_button").performClick()
    assertEquals(CourseFolderPath("Units", ""), navigatedPath)

    composeRule.onNodeWithTag("rename_folder_module 1").performClick()
    assertTrue(renamedClicked)
  }
}
