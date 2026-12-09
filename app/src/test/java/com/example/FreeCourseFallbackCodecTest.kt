package com.example

import com.example.data.repository.FreeCourseFallbackCodec
import com.google.firebase.firestore.FieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FreeCourseFallbackCodecTest {

  private val expectedAppUpdateKeys = setOf(
    "versionCode",
    "versionName",
    "releaseTitle",
    "releaseNotes",
    "downloadUrl",
    "mandatory",
    "active",
    "publishedByUid",
    "publishedByName",
    "publishedAtMillis",
    "updatedAt",
  )

  @Test
  fun encodeCoursePayload_matchesExactAppUpdateSchemaAndRoundTripsLosslessly() {
    val docId = FreeCourseFallbackCodec.generateDocId()
    assertTrue(FreeCourseFallbackCodec.isFallbackDocId(docId))

    val deadlineMillis = 1_800_000_000_000L
    val createdAtMillis = 1_750_000_000_000L
    val payload = FreeCourseFallbackCodec.encodeCoursePayload(
      uid = "admin_uid_001",
      actorName = "Super Admin",
      title = "Google Cloud Skills Boost Free Certificate",
      provider = "Google",
      category = "Cloud",
      description = "Hands-on cloud fundamentals course with free badge.",
      registrationUrl = "https://www.cloudskillsboost.google/course_templates/60",
      deadlineMillis = deadlineMillis,
      blocked = false,
      createdAtMillis = createdAtMillis,
    )

    assertEquals(expectedAppUpdateKeys, payload.keys)
    assertEquals(1, payload["versionCode"])
    assertEquals("Cloud", payload["versionName"])
    assertEquals("Google Cloud Skills Boost Free Certificate", payload["releaseTitle"])
    assertEquals("https://www.cloudskillsboost.google/course_templates/60", payload["downloadUrl"])
    assertEquals(false, payload["mandatory"])
    assertEquals(true, payload["active"])
    assertEquals("admin_uid_001", payload["publishedByUid"])
    assertEquals("Super Admin", payload["publishedByName"])
    assertEquals(createdAtMillis, payload["publishedAtMillis"])
    assertEquals(FieldValue.serverTimestamp(), payload["updatedAt"])
    assertTrue((payload["releaseNotes"] as String).length <= 2000)

    val decoded = FreeCourseFallbackCodec.decodeCourseDoc(docId, payload)
    assertNotNull(decoded)
    assertEquals(docId, decoded?.id)
    assertEquals("Google Cloud Skills Boost Free Certificate", decoded?.title)
    assertEquals("Google", decoded?.provider)
    assertEquals("Cloud", decoded?.category)
    assertEquals("Hands-on cloud fundamentals course with free badge.", decoded?.description)
    assertEquals("https://www.cloudskillsboost.google/course_templates/60", decoded?.registrationUrl)
    assertEquals(deadlineMillis, decoded?.deadlineMillis)
    assertFalse(decoded?.blocked == true)
    assertEquals("admin_uid_001", decoded?.createdByUid)
    assertEquals("Super Admin", decoded?.createdByName)
    assertEquals(createdAtMillis / 1000L, decoded?.createdAt?.seconds)
  }

  @Test
  fun encodeCoursePayload_blockedFlagAndMaxLengthInputsStayWithinFirestoreLimits() {
    val docId = "fc_maxlength00001"
    val longTitle = "A".repeat(140)
    val longProvider = "P".repeat(80)
    val longCategory = "CategoryName".repeat(5) // 60 chars
    val longDesc = "Line \"quoted\" & unicode ★ ".repeat(60).take(1200)

    val payload = FreeCourseFallbackCodec.encodeCoursePayload(
      uid = "admin_uid_001",
      actorName = "Super Admin",
      title = longTitle,
      provider = longProvider,
      category = longCategory,
      description = longDesc,
      registrationUrl = "https://www.coursera.org/learn/machine-learning",
      deadlineMillis = 0L,
      blocked = true,
      createdAtMillis = 1_750_000_000_000L,
    )

    assertEquals(expectedAppUpdateKeys, payload.keys)
    assertTrue((payload["releaseTitle"] as String).length in 2..120)
    assertTrue((payload["versionName"] as String).length in 1..40)
    assertTrue((payload["releaseNotes"] as String).length <= 2000)
    assertEquals(true, payload["mandatory"])
    assertEquals(false, payload["active"])

    val decoded = FreeCourseFallbackCodec.decodeCourseDoc(docId, payload)
    assertNotNull(decoded)
    assertEquals(longTitle, decoded?.title)
    assertEquals(longProvider, decoded?.provider)
    assertEquals(longCategory, decoded?.category)
    assertTrue(decoded?.blocked == true)
    assertEquals(0L, decoded?.deadlineMillis)
    assertTrue((decoded?.description ?: "").isNotEmpty())
  }

  @Test
  fun encodeIndexPayload_deduplicatesValidatesAndBoundsWithin2000Chars() {
    val manyIds = (1..150).map { i -> "fc_${i.toString().padStart(16, '0')}" }
    val messyInput = listOf(
      "latest",
      "admin_prerelease",
      "../evil",
      "",
      "fc_abcdef1234567890",
      "fc_abcdef1234567890",
    ) + manyIds

    val indexPayload = FreeCourseFallbackCodec.encodeIndexPayload(
      uid = "admin_uid_001",
      actorName = "Super Admin",
      docIds = messyInput,
      versionCode = 7,
    )

    assertEquals(expectedAppUpdateKeys, indexPayload.keys)
    assertEquals(7, indexPayload["versionCode"])
    assertEquals("FREE_COURSES_INDEX", indexPayload["versionName"])
    assertTrue((indexPayload["downloadUrl"] as String).startsWith("https://"))

    val notes = indexPayload["releaseNotes"] as String
    assertTrue(notes.length <= 2000)

    val decodedIds = FreeCourseFallbackCodec.decodeIndexDocIds(notes)
    assertTrue(decodedIds.isNotEmpty())
    assertEquals("fc_abcdef1234567890", decodedIds.first())
    assertEquals(decodedIds.distinct().size, decodedIds.size)
    assertFalse(decodedIds.contains("latest"))
    assertFalse(decodedIds.contains("admin_prerelease"))
    assertFalse(decodedIds.contains("../evil"))

    // Reject non-fallback doc IDs and non-HTTPS URLs during decode
    assertNull(
      FreeCourseFallbackCodec.decodeCourseDoc(
        "latest",
        mapOf("downloadUrl" to "https://example.com", "releaseTitle" to "Latest"),
      )
    )
    assertNull(
      FreeCourseFallbackCodec.decodeCourseDoc(
        "fc_1234567890abcdef",
        mapOf("downloadUrl" to "http://insecure.example.com", "releaseTitle" to "Bad"),
      )
    )
  }
}
