package com.example.data.local

import android.content.Context
import com.example.data.model.CourseMaterial
import com.example.data.model.StudentEngagementEngine
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local per-user persistence for Student Study Bookmarks, Pomodoro Focus Timer stats,
 * Login Strike history, Suggested Course requests, and offline Course Material metadata cache.
 */
object StudyPreferences {
  private const val PREFS_NAME = "portal_study_tools_prefs"
  private const val MATERIALS_CACHE_PREFS = "portal_materials_cache_prefs"

  data class CachedCourseMaterials(
    val signature: String,
    val materials: List<CourseMaterial>,
    val cachedAtMillis: Long,
  )

  private fun keyBookmarks(userKey: String) = "bookmarked_courses_${userKey.lowercase().trim()}"
  private fun keyFocusSessions(userKey: String) = "focus_sessions_${userKey.lowercase().trim()}"
  private fun keyFocusMinutes(userKey: String) = "focus_minutes_${userKey.lowercase().trim()}"
  private fun keyLoginDates(userKey: String) = "login_dates_${userKey.lowercase().trim()}"
  private fun keyBestStreak(userKey: String) = "best_streak_${userKey.lowercase().trim()}"
  private fun keyLastLoggedDay(userKey: String) = "last_logged_streak_day_${userKey.lowercase().trim()}"
  private fun keyRequestedCourses(userKey: String) = "requested_courses_${userKey.lowercase().trim()}"
  private fun keyMaterialsCache(userKey: String, courseId: String) =
    "course_materials_${userKey.lowercase().trim()}_${courseId.trim()}"

  fun loadBookmarkedCourses(context: Context, userKey: String): Set<String> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getStringSet(keyBookmarks(userKey), emptySet())?.toSet() ?: emptySet()
  }

  fun toggleBookmarkedCourse(context: Context, userKey: String, courseId: String): Set<String> {
    val current = loadBookmarkedCourses(context, userKey).toMutableSet()
    if (!current.add(courseId)) {
      current.remove(courseId)
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putStringSet(keyBookmarks(userKey), current)
      .apply()
    return current
  }

  fun loadFocusSessions(context: Context, userKey: String): Int {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getInt(keyFocusSessions(userKey), 0)
  }

  fun loadFocusMinutes(context: Context, userKey: String): Int {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getInt(keyFocusMinutes(userKey), 0)
  }

  fun recordCompletedFocusSession(context: Context, userKey: String, durationMinutes: Int): Pair<Int, Int> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val nextSessions = prefs.getInt(keyFocusSessions(userKey), 0) + 1
    val nextMinutes = prefs.getInt(keyFocusMinutes(userKey), 0) + durationMinutes.coerceAtLeast(1)
    prefs.edit()
      .putInt(keyFocusSessions(userKey), nextSessions)
      .putInt(keyFocusMinutes(userKey), nextMinutes)
      .apply()
    return nextSessions to nextMinutes
  }

  fun loadLoginDates(context: Context, userKey: String): Set<String> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getStringSet(keyLoginDates(userKey), emptySet())?.toSet() ?: emptySet()
  }

  fun loadBestStreak(context: Context, userKey: String): Int {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getInt(keyBestStreak(userKey), 0)
  }

  fun wasStreakSyncedToday(context: Context, userKey: String, todayKey: String = StudentEngagementEngine.todayDateKey()): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString(keyLastLoggedDay(userKey), "") == todayKey
  }

  fun markStreakSyncedToday(context: Context, userKey: String, todayKey: String = StudentEngagementEngine.todayDateKey()) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(keyLastLoggedDay(userKey), todayKey)
      .apply()
  }

  /**
   * Records a login date key (`yyyy-MM-dd`) locally for the user and returns (updatedDates, bestStreak).
   */
  fun recordLoginDate(
    context: Context,
    userKey: String,
    dateKey: String = StudentEngagementEngine.todayDateKey(),
  ): Pair<Set<String>, Int> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val updated = loadLoginDates(context, userKey).toMutableSet().apply { add(dateKey) }
    val summary = StudentEngagementEngine.computeStreakSummary(
      loginDateKeys = updated,
      savedBestStreak = loadBestStreak(context, userKey),
      focusSessionsCompleted = 0,
      focusMinutesCompleted = 0,
      enrolledCoursesCount = 0,
      requestedCoursesCount = 0,
      studentRecord = null,
      todayKey = dateKey,
    )
    prefs.edit()
      .putStringSet(keyLoginDates(userKey), updated)
      .putInt(keyBestStreak(userKey), summary.bestStreak)
      .apply()
    return updated to summary.bestStreak
  }

  fun loadRequestedCourseIds(context: Context, userKey: String): Set<String> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getStringSet(keyRequestedCourses(userKey), emptySet())?.toSet() ?: emptySet()
  }

  fun recordRequestedCourseId(context: Context, userKey: String, courseId: String): Set<String> {
    val updated = loadRequestedCourseIds(context, userKey).toMutableSet().apply {
      if (courseId.isNotBlank()) add(courseId)
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putStringSet(keyRequestedCourses(userKey), updated)
      .apply()
    return updated
  }

  fun saveCachedCourseMaterials(
    context: Context,
    userKey: String,
    courseId: String,
    signature: String,
    materials: List<CourseMaterial>,
  ) {
    if (courseId.isBlank()) return
    val itemsArray = JSONArray()
    materials.forEach { mat ->
      itemsArray.put(
        JSONObject().apply {
          put("id", mat.id)
          put("courseId", mat.courseId)
          put("title", mat.title)
          put("fileName", mat.fileName)
          put("fileType", mat.fileType)
          put("mimeType", mat.mimeType)
          put("fileSizeBytes", mat.fileSizeBytes)
          put("driveFileId", mat.driveFileId)
          put("downloadUrl", mat.downloadUrl)
          put("mainFolderName", mat.mainFolderName)
          put("subFolderName", mat.subFolderName)
          put("uploadedBy", mat.uploadedBy)
          put("createdAtSec", mat.createdAt?.seconds ?: 0L)
        }
      )
    }
    val payload = JSONObject().apply {
      put("signature", signature)
      put("cachedAtMillis", System.currentTimeMillis())
      put("items", itemsArray)
    }.toString()

    context.getSharedPreferences(MATERIALS_CACHE_PREFS, Context.MODE_PRIVATE)
      .edit()
      .putString(keyMaterialsCache(userKey, courseId), payload)
      .apply()
  }

  fun loadCachedCourseMaterials(
    context: Context,
    userKey: String,
    courseId: String,
  ): CachedCourseMaterials? {
    if (courseId.isBlank()) return null
    val raw = context.getSharedPreferences(MATERIALS_CACHE_PREFS, Context.MODE_PRIVATE)
      .getString(keyMaterialsCache(userKey, courseId), null)
      ?.takeIf { it.isNotBlank() }
      ?: return null

    return runCatching {
      val root = JSONObject(raw)
      val signature = root.optString("signature", "")
      val cachedAtMillis = root.optLong("cachedAtMillis", 0L)
      val arr = root.optJSONArray("items") ?: JSONArray()
      val items = buildList(arr.length()) {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val createdSec = obj.optLong("createdAtSec", 0L)
          add(
            CourseMaterial(
              id = obj.optString("id", ""),
              courseId = obj.optString("courseId", courseId),
              title = obj.optString("title", ""),
              fileName = obj.optString("fileName", ""),
              fileType = obj.optString("fileType", "PDF"),
              mimeType = obj.optString("mimeType", "application/pdf"),
              fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
              driveFileId = obj.optString("driveFileId", ""),
              downloadUrl = obj.optString("downloadUrl", ""),
              mainFolderName = obj.optString("mainFolderName", ""),
              subFolderName = obj.optString("subFolderName", ""),
              uploadedBy = obj.optString("uploadedBy", ""),
              createdAt = if (createdSec > 0L) Timestamp(createdSec, 0) else null,
            )
          )
        }
      }
      CachedCourseMaterials(
        signature = signature,
        materials = items,
        cachedAtMillis = cachedAtMillis,
      )
    }.getOrNull()
  }
}

