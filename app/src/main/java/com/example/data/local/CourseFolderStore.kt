package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.model.ActivityLog
import com.example.data.model.CourseMaterial

/**
 * Represents a normalized main folder / optional subfolder path inside a course.
 */
@Immutable
data class CourseFolderPath(
  val mainFolder: String,
  val subFolder: String = "",
) {
  val isRoot: Boolean get() = mainFolder.isBlank()

  val displayLabel: String
    get() = when {
      mainFolder.isBlank() -> "Course Root"
      subFolder.isBlank() -> mainFolder
      else -> "$mainFolder / $subFolder"
    }

  val key: String
    get() = if (subFolder.isBlank()) mainFolder.lowercase() else "${mainFolder.lowercase()}/${subFolder.lowercase()}"
}

/**
 * Folder summary item rendered in the mobile file-manager folder browser.
 */
@Immutable
data class CourseFolderEntry(
  val name: String,
  val path: CourseFolderPath,
  val fileCount: Int,
  val subFolderCount: Int,
) {
  val isEmpty: Boolean get() = fileCount == 0 && subFolderCount == 0
}

/**
 * Client-side folder registry + Firestore activity_logs codec for course folders.
 *
 * Uses `activity_logs` (`action = "COURSE_FOLDERS"`) alongside `SharedPreferences` so custom
 * empty folders sync between Super Admin and Staff devices WITHOUT modifying `courses/{courseId}`
 * Firestore document fields (which are strictly validated by live security rules).
 */
object CourseFolderStore {
  const val ACTIVITY_ACTION = "COURSE_FOLDERS"
  private const val PREFS_NAME = "portal_course_folders_prefs"
  private const val KEY_PREFIX = "course_folders_"
  private const val ENTRY_SEP = "\u001F"
  private const val FIELD_SEP = "|"

  fun sanitizeFolderName(raw: String): String {
    return raw
      .trim()
      .replace("/", " - ")
      .replace("\\", " - ")
      .replace("|", " ")
      .replace(Regex("\\s+"), " ")
      .take(64)
  }

  fun normalizePath(mainFolder: String, subFolder: String = ""): CourseFolderPath {
    val cleanMain = sanitizeFolderName(mainFolder)
    val cleanSub = if (cleanMain.isBlank()) "" else sanitizeFolderName(subFolder)
    return CourseFolderPath(mainFolder = cleanMain, subFolder = cleanSub)
  }

  fun encodeAddEvent(courseId: String, mainFolder: String, subFolder: String = ""): String {
    val norm = normalizePath(mainFolder, subFolder)
    return listOf("ADD", courseId.trim(), norm.mainFolder, norm.subFolder).joinToString(FIELD_SEP)
  }

  fun encodeRenameEvent(
    courseId: String,
    oldMain: String,
    oldSub: String,
    newMain: String,
    newSub: String,
  ): String {
    val oldNorm = normalizePath(oldMain, oldSub)
    val newNorm = normalizePath(newMain, newSub)
    return listOf(
      "REN",
      courseId.trim(),
      oldNorm.mainFolder,
      oldNorm.subFolder,
      newNorm.mainFolder,
      newNorm.subFolder,
    ).joinToString(FIELD_SEP)
  }

  fun encodeDeleteEvent(courseId: String, mainFolder: String, subFolder: String = ""): String {
    val norm = normalizePath(mainFolder, subFolder)
    return listOf("DEL", courseId.trim(), norm.mainFolder, norm.subFolder).joinToString(FIELD_SEP)
  }

  fun encodeBatchAddEvent(courseId: String, folders: List<CourseFolderPath>): String {
    val serialized = folders
      .map { normalizePath(it.mainFolder, it.subFolder) }
      .filter { !it.isRoot }
      .distinctBy { it.key }
      .joinToString(",") { path ->
        if (path.subFolder.isBlank()) path.mainFolder else "${path.mainFolder}::${path.subFolder}"
      }
    return listOf("INIT", courseId.trim(), serialized).joinToString(FIELD_SEP)
  }

  /**
   * Replays `COURSE_FOLDERS` activity logs in chronological order for [courseId] to reconstruct
   * synced custom/empty folders created by Super Admin.
   */
  fun replayFoldersFromLogs(courseId: String, logs: List<ActivityLog>): List<CourseFolderPath> {
    if (courseId.isBlank()) return emptyList()
    val folderMap = linkedMapOf<String, CourseFolderPath>()
    val relevant = logs
      .filter { it.action.equals(ACTIVITY_ACTION, ignoreCase = true) }
      .sortedBy { it.createdAt?.toDate()?.time ?: 0L }

    for (log in relevant) {
      val parts = log.details.split(FIELD_SEP)
      val op = parts.getOrNull(0) ?: continue
      val targetCourseId = parts.getOrNull(1)?.trim().orEmpty()
      if (targetCourseId != courseId) continue

      when (op) {
        "INIT" -> {
          val rawList = parts.getOrNull(2).orEmpty()
          if (rawList.isNotBlank()) {
            rawList.split(",").forEach { token ->
              val subParts = token.split("::", limit = 2)
              val path = normalizePath(subParts.getOrNull(0).orEmpty(), subParts.getOrNull(1).orEmpty())
              if (!path.isRoot) folderMap[path.key] = path
            }
          }
        }
        "ADD" -> {
          val path = normalizePath(parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty())
          if (!path.isRoot) folderMap[path.key] = path
        }
        "DEL" -> {
          val target = normalizePath(parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty())
          if (!target.isRoot) {
            if (target.subFolder.isBlank()) {
              folderMap.entries.removeAll { it.value.mainFolder.equals(target.mainFolder, ignoreCase = true) }
            } else {
              folderMap.remove(target.key)
            }
          }
        }
        "REN" -> {
          val oldP = normalizePath(parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty())
          val newP = normalizePath(parts.getOrNull(4).orEmpty(), parts.getOrNull(5).orEmpty())
          if (!oldP.isRoot && !newP.isRoot) {
            val snapshot = folderMap.values.toList()
            folderMap.clear()
            for (item in snapshot) {
              val renamed = when {
                oldP.subFolder.isBlank() && item.mainFolder.equals(oldP.mainFolder, ignoreCase = true) ->
                  normalizePath(newP.mainFolder, item.subFolder)
                oldP.subFolder.isNotBlank() &&
                  item.mainFolder.equals(oldP.mainFolder, ignoreCase = true) &&
                  item.subFolder.equals(oldP.subFolder, ignoreCase = true) ->
                  newP
                else -> item
              }
              if (!renamed.isRoot) folderMap[renamed.key] = renamed
            }
            folderMap[newP.key] = newP
          }
        }
      }
    }
    return folderMap.values.toList()
  }

  fun loadLocalFolders(context: Context, courseId: String): List<CourseFolderPath> {
    if (courseId.isBlank()) return emptyList()
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString("$KEY_PREFIX$courseId", null).orEmpty()
    if (raw.isBlank()) return emptyList()
    return raw.split(ENTRY_SEP)
      .mapNotNull { entry ->
        val pieces = entry.split(FIELD_SEP, limit = 2)
        val norm = normalizePath(pieces.getOrNull(0).orEmpty(), pieces.getOrNull(1).orEmpty())
        norm.takeUnless { it.isRoot }
      }
      .distinctBy { it.key }
  }

  fun saveLocalFolders(context: Context, courseId: String, folders: List<CourseFolderPath>) {
    if (courseId.isBlank()) return
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val serialized = folders
      .map { normalizePath(it.mainFolder, it.subFolder) }
      .filter { !it.isRoot }
      .distinctBy { it.key }
      .joinToString(ENTRY_SEP) { "${it.mainFolder}$FIELD_SEP${it.subFolder}" }
    prefs.edit().putString("$KEY_PREFIX$courseId", serialized).apply()
  }

  fun addLocalFolder(context: Context, courseId: String, mainFolder: String, subFolder: String = "") {
    val norm = normalizePath(mainFolder, subFolder)
    if (norm.isRoot) return
    val current = loadLocalFolders(context, courseId).toMutableList()
    if (current.none { it.key == norm.key }) {
      current.add(norm)
      saveLocalFolders(context, courseId, current)
    }
  }

  fun renameLocalFolder(
    context: Context,
    courseId: String,
    oldMain: String,
    oldSub: String,
    newMain: String,
    newSub: String,
  ) {
    val oldP = normalizePath(oldMain, oldSub)
    val newP = normalizePath(newMain, newSub)
    if (oldP.isRoot || newP.isRoot) return
    val updated = loadLocalFolders(context, courseId).map { item ->
      when {
        oldP.subFolder.isBlank() && item.mainFolder.equals(oldP.mainFolder, ignoreCase = true) ->
          normalizePath(newP.mainFolder, item.subFolder)
        oldP.subFolder.isNotBlank() &&
          item.mainFolder.equals(oldP.mainFolder, ignoreCase = true) &&
          item.subFolder.equals(oldP.subFolder, ignoreCase = true) -> newP
        else -> item
      }
    } + newP
    saveLocalFolders(context, courseId, updated)
  }

  fun removeLocalFolder(context: Context, courseId: String, mainFolder: String, subFolder: String = "") {
    val target = normalizePath(mainFolder, subFolder)
    if (target.isRoot) return
    val updated = loadLocalFolders(context, courseId).filterNot { item ->
      if (target.subFolder.isBlank()) {
        item.mainFolder.equals(target.mainFolder, ignoreCase = true)
      } else {
        item.key == target.key
      }
    }
    saveLocalFolders(context, courseId, updated)
  }

  /**
   * Merges local folders, activity-log synced folders, and folders present on actual materials.
   */
  fun mergeAllFolders(
    localFolders: List<CourseFolderPath>,
    syncedFolders: List<CourseFolderPath>,
    materials: List<CourseMaterial>,
  ): List<CourseFolderPath> {
    val merged = linkedMapOf<String, CourseFolderPath>()
    (localFolders + syncedFolders).forEach { path ->
      val norm = normalizePath(path.mainFolder, path.subFolder)
      if (!norm.isRoot) {
        merged[norm.key] = norm
        if (norm.subFolder.isNotBlank()) {
          val parent = CourseFolderPath(norm.mainFolder, "")
          merged.putIfAbsent(parent.key, parent)
        }
      }
    }
    materials.forEach { mat ->
      val norm = normalizePath(mat.mainFolderName, mat.subFolderName)
      if (!norm.isRoot) {
        merged[norm.key] = norm
        if (norm.subFolder.isNotBlank()) {
          val parent = CourseFolderPath(norm.mainFolder, "")
          merged.putIfAbsent(parent.key, parent)
        }
      }
    }
    return merged.values.sortedWith(
      compareBy<CourseFolderPath, String>(String.CASE_INSENSITIVE_ORDER) { it.mainFolder }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.subFolder }
    )
  }

  /**
   * Returns immediate child folders to display at [currentPath] (root or inside a main folder).
   */
  fun childFoldersAt(
    currentPath: CourseFolderPath,
    allFolders: List<CourseFolderPath>,
    materials: List<CourseMaterial>,
  ): List<CourseFolderEntry> {
    return if (currentPath.isRoot) {
      val mainNames = linkedMapOf<String, String>()
      allFolders.forEach { folder ->
        if (folder.mainFolder.isNotBlank()) {
          mainNames.putIfAbsent(folder.mainFolder.lowercase(), folder.mainFolder)
        }
      }
      materials.forEach { mat ->
        val m = sanitizeFolderName(mat.mainFolderName)
        if (m.isNotBlank()) {
          mainNames.putIfAbsent(m.lowercase(), m)
        }
      }
      mainNames.values.sortedWith(String.CASE_INSENSITIVE_ORDER).map { mainName ->
        val fileCount = materials.count {
          sanitizeFolderName(it.mainFolderName).equals(mainName, ignoreCase = true)
        }
        val subCount = allFolders
          .filter {
            it.mainFolder.equals(mainName, ignoreCase = true) && it.subFolder.isNotBlank()
          }
          .map { it.subFolder.lowercase() }
          .distinct()
          .size
        CourseFolderEntry(
          name = mainName,
          path = CourseFolderPath(mainName, ""),
          fileCount = fileCount,
          subFolderCount = subCount,
        )
      }
    } else if (currentPath.subFolder.isBlank()) {
      val subNames = linkedMapOf<String, String>()
      allFolders.forEach { folder ->
        if (folder.mainFolder.equals(currentPath.mainFolder, ignoreCase = true) && folder.subFolder.isNotBlank()) {
          subNames.putIfAbsent(folder.subFolder.lowercase(), folder.subFolder)
        }
      }
      materials.forEach { mat ->
        val m = sanitizeFolderName(mat.mainFolderName)
        val s = sanitizeFolderName(mat.subFolderName)
        if (m.equals(currentPath.mainFolder, ignoreCase = true) && s.isNotBlank()) {
          subNames.putIfAbsent(s.lowercase(), s)
        }
      }
      subNames.values.sortedWith(String.CASE_INSENSITIVE_ORDER).map { subName ->
        val fileCount = materials.count {
          sanitizeFolderName(it.mainFolderName).equals(currentPath.mainFolder, ignoreCase = true) &&
            sanitizeFolderName(it.subFolderName).equals(subName, ignoreCase = true)
        }
        CourseFolderEntry(
          name = subName,
          path = CourseFolderPath(currentPath.mainFolder, subName),
          fileCount = fileCount,
          subFolderCount = 0,
        )
      }
    } else {
      emptyList()
    }
  }

  /**
   * Returns materials sitting directly inside [currentPath].
   */
  fun materialsDirectlyAt(
    currentPath: CourseFolderPath,
    materials: List<CourseMaterial>,
  ): List<CourseMaterial> {
    return materials.filter { mat ->
      val m = sanitizeFolderName(mat.mainFolderName)
      val s = sanitizeFolderName(mat.subFolderName)
      when {
        currentPath.isRoot -> m.isBlank()
        currentPath.subFolder.isBlank() -> m.equals(currentPath.mainFolder, ignoreCase = true) && s.isBlank()
        else -> m.equals(currentPath.mainFolder, ignoreCase = true) && s.equals(currentPath.subFolder, ignoreCase = true)
      }
    }
  }
}
