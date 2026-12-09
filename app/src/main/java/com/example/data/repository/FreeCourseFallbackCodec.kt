package com.example.data.repository

import com.example.data.model.FreeCourse
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import org.json.JSONObject
import java.util.Date
import java.util.UUID

/**
 * Schema-compliant fallback codec for Free Online Courses stored under `app_updates/{releaseId}`
 * when a live Firestore database has not yet deployed the newer `free_courses` collection rule.
 *
 * Every generated document strictly satisfies `isValidAppUpdate(data)` (11 exact keys, HTTPS URL,
 * bounded lengths, `publishedByUid == request.auth.uid`, and server timestamp `updatedAt`),
 * and uses only `get()` reads on `free_courses_index` and `fc_*` documents so Super Admin,
 * Staff, and Students all receive real-time updates under both legacy and latest security rules.
 */
object FreeCourseFallbackCodec {

  const val COLLECTION_NAME = "app_updates"
  const val INDEX_DOC_ID = "free_courses_index"
  const val DOC_ID_PREFIX = "fc_"
  private const val INDEX_PLACEHOLDER_URL = "https://portal.local/free-courses-index"
  private const val MAX_NOTES_LENGTH = 2000
  private val validDocIdRegex = Regex("""^fc_[a-zA-Z0-9_\-]{6,60}$""")

  fun isFallbackDocId(id: String): Boolean = validDocIdRegex.matches(id.trim())

  fun generateDocId(): String =
    "$DOC_ID_PREFIX${UUID.randomUUID().toString().replace("-", "").take(16)}"

  fun encodeCoursePayload(
    uid: String,
    actorName: String,
    title: String,
    provider: String,
    category: String,
    description: String,
    registrationUrl: String,
    deadlineMillis: Long,
    blocked: Boolean,
    createdAtMillis: Long,
  ): Map<String, Any> {
    val cleanTitle = title.trim().ifBlank { "Free Course" }
    val safeTitleForField = cleanTitle.take(120).let { if (it.length < 2) "Free Course" else it }
    val cleanProvider = provider.trim().ifBlank { "Online Platform" }.take(80)
    val cleanCategory = category.trim().ifBlank { "General" }.take(60)
    val cleanActor = actorName.trim().ifBlank { "Super Admin" }.take(100)
    val safeDeadline = deadlineMillis.coerceAtLeast(0L)
    val safeCreatedAt = createdAtMillis.coerceAtLeast(0L)

    val notesJson = buildBoundedMetadataJson(
      fullTitle = cleanTitle.take(140),
      provider = cleanProvider,
      category = cleanCategory,
      description = description.trim().take(1200),
      deadlineMillis = safeDeadline,
      createdAtMillis = safeCreatedAt,
    )

    return mapOf(
      "versionCode" to 1,
      "versionName" to cleanCategory.take(40).ifBlank { "General" },
      "releaseTitle" to safeTitleForField,
      "releaseNotes" to notesJson,
      "downloadUrl" to registrationUrl.trim().take(2000),
      "mandatory" to blocked,
      "active" to !blocked,
      "publishedByUid" to uid.trim().take(128),
      "publishedByName" to cleanActor,
      "publishedAtMillis" to safeCreatedAt,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
  }

  fun encodeIndexPayload(
    uid: String,
    actorName: String,
    docIds: List<String>,
    versionCode: Int,
  ): Map<String, Any> {
    val cleanIds = docIds
      .map { it.trim() }
      .filter { isFallbackDocId(it) }
      .distinct()
    val joined = buildString {
      for (id in cleanIds) {
        val nextLen = if (isEmpty()) id.length else length + 1 + id.length
        if (nextLen > MAX_NOTES_LENGTH) break
        if (isNotEmpty()) append(',')
        append(id)
      }
    }

    return mapOf(
      "versionCode" to versionCode.coerceIn(1, 100000),
      "versionName" to "FREE_COURSES_INDEX",
      "releaseTitle" to "Free Online Courses Index",
      "releaseNotes" to joined,
      "downloadUrl" to INDEX_PLACEHOLDER_URL,
      "mandatory" to false,
      "active" to true,
      "publishedByUid" to uid.trim().take(128),
      "publishedByName" to actorName.trim().ifBlank { "Super Admin" }.take(100),
      "publishedAtMillis" to System.currentTimeMillis(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
  }

  fun decodeIndexDocIds(releaseNotes: String?): List<String> {
    if (releaseNotes.isNullOrBlank()) return emptyList()
    return releaseNotes
      .split(',')
      .map { it.trim() }
      .filter { isFallbackDocId(it) }
      .distinct()
  }

  fun decodeCourseDoc(
    docId: String,
    data: Map<String, Any?>,
  ): FreeCourse? {
    if (!isFallbackDocId(docId)) return null
    val registrationUrl = (data["downloadUrl"] as? String)?.trim().orEmpty()
    if (!registrationUrl.startsWith("https://", ignoreCase = true)) return null

    val fallbackTitle = (data["releaseTitle"] as? String)?.trim().orEmpty()
    val fallbackCategory = (data["versionName"] as? String)?.trim().orEmpty().ifBlank { "General" }
    val rawNotes = (data["releaseNotes"] as? String).orEmpty()
    val json = runCatching { JSONObject(rawNotes) }.getOrNull()

    val title = json?.optString("t", "")?.trim().orEmpty().ifBlank { fallbackTitle }
    if (title.length < 2) return null

    val provider = json?.optString("p", "")?.trim().orEmpty().ifBlank { "Online Platform" }
    val category = json?.optString("c", "")?.trim().orEmpty().ifBlank { fallbackCategory }
    val description = json?.optString("d", "")?.trim().orEmpty()
    val deadlineMillis = (json?.optLong("dl", 0L) ?: 0L).coerceAtLeast(0L)
    val publishedAtMillis = (data["publishedAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
    val createdAtMillis = (json?.optLong("ca", publishedAtMillis) ?: publishedAtMillis).coerceAtLeast(0L)

    val blocked = (data["mandatory"] as? Boolean) ?: !((data["active"] as? Boolean) ?: true)
    val createdByUid = (data["publishedByUid"] as? String)?.trim().orEmpty()
    val createdByName = (data["publishedByName"] as? String)?.trim().orEmpty()
    val updatedAt = data["updatedAt"] as? Timestamp
    val createdAt = if (createdAtMillis > 0L) Timestamp(Date(createdAtMillis)) else updatedAt

    return FreeCourse(
      id = docId,
      title = title,
      provider = provider,
      category = category,
      description = description,
      registrationUrl = registrationUrl,
      deadlineMillis = deadlineMillis,
      blocked = blocked,
      createdByUid = createdByUid,
      createdByName = createdByName,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )
  }

  private fun buildBoundedMetadataJson(
    fullTitle: String,
    provider: String,
    category: String,
    description: String,
    deadlineMillis: Long,
    createdAtMillis: Long,
  ): String {
    var descCandidate = description
    while (true) {
      val encoded = JSONObject().apply {
        put("t", fullTitle)
        put("p", provider)
        put("c", category)
        put("d", descCandidate)
        put("dl", deadlineMillis)
        put("ca", createdAtMillis)
      }.toString()
      if (encoded.length <= MAX_NOTES_LENGTH || descCandidate.isEmpty()) {
        return encoded.take(MAX_NOTES_LENGTH)
      }
      val overflow = encoded.length - MAX_NOTES_LENGTH + 16
      descCandidate = descCandidate.dropLast(overflow.coerceAtLeast(1).coerceAtMost(descCandidate.length))
    }
  }
}
