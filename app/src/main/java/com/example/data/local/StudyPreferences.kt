package com.example.data.local

import android.content.Context

/**
 * Local per-user persistence for Student Study Bookmarks and Pomodoro Focus Timer stats.
 */
object StudyPreferences {
  private const val PREFS_NAME = "portal_study_tools_prefs"

  private fun keyBookmarks(userKey: String) = "bookmarked_courses_${userKey.lowercase().trim()}"
  private fun keyFocusSessions(userKey: String) = "focus_sessions_${userKey.lowercase().trim()}"
  private fun keyFocusMinutes(userKey: String) = "focus_minutes_${userKey.lowercase().trim()}"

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
}
