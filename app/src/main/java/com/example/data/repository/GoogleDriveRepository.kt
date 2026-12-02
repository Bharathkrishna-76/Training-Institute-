package com.example.data.repository

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.MaterialFileType
import com.example.data.model.StudentRecord
import com.example.data.model.TestResult
import com.example.ui.components.PortalFormatters
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface DriveAuthResult {
  data class Authorized(val accessToken: String) : DriveAuthResult
  data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthResult
  data class Error(val message: String) : DriveAuthResult
}

data class DriveUploadResult(
  val driveFileId: String,
  val webViewLink: String,
  val fileName: String,
  val mimeType: String,
  val fileSizeBytes: Long,
  val fileType: MaterialFileType,
  val mainFolderName: String = "",
  val subFolderName: String = "",
)

data class SheetSyncResult(
  val sheetFileId: String,
  val webViewLink: String,
  val studentRows: Int,
  val resultRows: Int,
  val syncedAtMillis: Long,
)

class GoogleDriveRepository {

  private val client = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(120, TimeUnit.SECONDS)
    .build()

  private val uploadClient = OkHttpClient.Builder()
    .connectTimeout(45, TimeUnit.SECONDS)
    .readTimeout(10, TimeUnit.MINUTES)
    .writeTimeout(10, TimeUnit.MINUTES)
    .build()

  suspend fun requestDriveAccessToken(context: Context): DriveAuthResult {
    return try {
      val request = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
        .build()
      val result = Identity.getAuthorizationClient(context).authorize(request).await()
      if (result.hasResolution()) {
        val pendingIntent = result.pendingIntent
          ?: return DriveAuthResult.Error("Google Drive authorization intent missing")
        DriveAuthResult.NeedsConsent(pendingIntent)
      } else {
        val token = result.accessToken
        if (token.isNullOrBlank()) {
          DriveAuthResult.Error("Empty Google Drive access token returned")
        } else {
          DriveAuthResult.Authorized(token)
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      DriveAuthResult.Error(e.localizedMessage ?: "Failed to authorize Google Drive access")
    }
  }

  fun extractAccessTokenFromIntent(context: Context, data: Intent?): Result<String> {
    return try {
      val authResult = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
      val token = authResult.accessToken
      if (token.isNullOrBlank()) {
        Result.failure(IllegalStateException("Google Drive authorization did not return a token"))
      } else {
        Result.success(token)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun uploadCourseMaterialToDrive(
    context: Context,
    accessToken: String,
    fileUri: Uri,
    courseCode: String,
    mainFolderName: String = "",
    subFolderName: String = "",
    onProgress: (Float) -> Unit = {},
  ): Result<DriveUploadResult> = withContext(Dispatchers.IO) {
    try {
      onProgress(0.08f)
      val metadata = resolveFileMetadata(context, fileUri)
      val knownSize = if (metadata.fileSizeBytes > 0L) {
        metadata.fileSizeBytes
      } else {
        runCatching {
          context.contentResolver.openAssetFileDescriptor(fileUri, "r")?.use { it.length }
        }.getOrNull()?.takeIf { it > 0L } ?: -1L
      }

      if (knownSize > MAX_UPLOAD_BYTES) {
        return@withContext Result.failure(
          IllegalArgumentException("File exceeds 250 MB limit")
        )
      }

      onProgress(0.18f)
      val cleanMain = mainFolderName.trim().take(100)
      val cleanSub = subFolderName.trim().take(100)
      val folderId = findOrCreateFolderHierarchy(accessToken, cleanMain, cleanSub)
      onProgress(0.28f)

      val metadataJson = JSONObject().apply {
        put("name", "${courseCode}_${metadata.fileName}")
        put("mimeType", metadata.mimeType)
        if (folderId != null) {
          put("parents", JSONArray(listOf(folderId)))
        }
      }.toString()

      val initReqBuilder = Request.Builder()
        .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,webViewLink,webContentLink,size,mimeType")
        .header("Authorization", "Bearer $accessToken")
        .header("X-Upload-Content-Type", metadata.mimeType)
        .post(metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))

      if (knownSize > 0L) {
        initReqBuilder.header("X-Upload-Content-Length", knownSize.toString())
      }

      val sessionUri = uploadClient.newCall(initReqBuilder.build()).execute().use { resp ->
        if (!resp.isSuccessful) {
          val errBody = resp.body?.string().orEmpty()
          return@withContext Result.failure(
            IllegalStateException("Google Drive upload session failed (${resp.code}): $errBody")
          )
        }
        resp.header("Location")?.takeIf { it.isNotBlank() }
          ?: return@withContext Result.failure(
            IllegalStateException("Google Drive upload session did not return a Location URL")
          )
      }

      onProgress(0.35f)
      var streamedBytes = 0L
      val mediaType = metadata.mimeType.toMediaType()
      val streamingBody = object : okhttp3.RequestBody() {
        override fun contentType() = mediaType
        override fun contentLength(): Long = knownSize

        override fun writeTo(sink: okio.BufferedSink) {
          val input = context.contentResolver.openInputStream(fileUri)
            ?: throw IllegalStateException("Unable to open selected file stream")
          input.use { stream ->
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            var lastProgressEmit = 0L
            while (true) {
              val read = stream.read(buffer)
              if (read == -1) break
              total += read
              if (total > MAX_UPLOAD_BYTES) {
                throw IllegalArgumentException("File exceeds 250 MB limit")
              }
              sink.write(buffer, 0, read)
              if (knownSize > 0L && (total - lastProgressEmit >= 512L * 1024L || total == knownSize)) {
                lastProgressEmit = total
                val pct = 0.35f + (total.toFloat() / knownSize.toFloat()).coerceIn(0f, 1f) * 0.57f
                onProgress(pct)
              }
            }
            streamedBytes = total
          }
        }
      }

      val putReq = Request.Builder()
        .url(sessionUri)
        .put(streamingBody)
        .build()

      val responseBody = uploadClient.newCall(putReq).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return@withContext Result.failure(
            IllegalStateException("Google Drive upload failed (${resp.code}): $bodyStr")
          )
        }
        bodyStr
      }

      val json = JSONObject(responseBody)
      val driveFileId = json.getString("id")
      val webViewLink = json.optString("webViewLink").takeIf { it.isNotBlank() }
        ?: "https://drive.google.com/file/d/$driveFileId/view"
      val reportedSize = json.optString("size").toLongOrNull()
        ?: streamedBytes.takeIf { it > 0L }
        ?: knownSize.coerceAtLeast(0L)

      // Grant anyone-with-link read access so enrolled students can open/download via Drive
      grantLinkReaderPermission(accessToken, driveFileId)
      onProgress(1.0f)

      Result.success(
        DriveUploadResult(
          driveFileId = driveFileId,
          webViewLink = webViewLink,
          fileName = metadata.fileName,
          mimeType = metadata.mimeType,
          fileSizeBytes = reportedSize,
          fileType = MaterialFileType.fromMimeOrName(metadata.mimeType, metadata.fileName),
          mainFolderName = cleanMain,
          subFolderName = cleanSub,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun findOrCreateFolderHierarchy(
    accessToken: String,
    mainFolderName: String,
    subFolderName: String,
  ): String? {
    val resolvedMainName = mainFolderName.trim().ifBlank { PORTAL_FOLDER_NAME }.take(100)
    val mainFolderId = findOrCreateDriveFolder(accessToken, resolvedMainName, parentId = null)
    val cleanSub = subFolderName.trim().take(100)
    if (cleanSub.isBlank()) {
      return mainFolderId
    }
    return findOrCreateDriveFolder(accessToken, cleanSub, parentId = mainFolderId) ?: mainFolderId
  }

  private fun findOrCreateDriveFolder(
    accessToken: String,
    folderName: String,
    parentId: String?,
  ): String? {
    val escapedName = folderName.replace("\\", "\\\\").replace("'", "\\'")
    val parentClause = if (!parentId.isNullOrBlank()) " and '$parentId' in parents" else ""
    val queryUrl =
      "https://www.googleapis.com/drive/v3/files?q=" +
        Uri.encode("name='$escapedName' and mimeType='application/vnd.google-apps.folder'$parentClause and trashed=false") +
        "&fields=files(id,name)"
    val searchReq = Request.Builder()
      .url(queryUrl)
      .header("Authorization", "Bearer $accessToken")
      .get()
      .build()

    client.newCall(searchReq).execute().use { resp ->
      if (resp.isSuccessful) {
        val body = resp.body?.string().orEmpty()
        val files = JSONObject(body).optJSONArray("files")
        if (files != null && files.length() > 0) {
          return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        }
      }
    }

    val createJson = JSONObject().apply {
      put("name", folderName)
      put("mimeType", "application/vnd.google-apps.folder")
      if (!parentId.isNullOrBlank()) {
        put("parents", JSONArray(listOf(parentId)))
      }
    }.toString()

    val createReq = Request.Builder()
      .url("https://www.googleapis.com/drive/v3/files?fields=id")
      .header("Authorization", "Bearer $accessToken")
      .post(createJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
      .build()

    return client.newCall(createReq).execute().use { resp ->
      if (resp.isSuccessful) {
        val body = resp.body?.string().orEmpty()
        JSONObject(body).optString("id").takeIf { it.isNotBlank() }
      } else {
        null
      }
    }
  }

  private fun findOrCreatePortalFolder(accessToken: String): String? =
    findOrCreateDriveFolder(accessToken, PORTAL_FOLDER_NAME, parentId = null)

  private fun grantLinkReaderPermission(accessToken: String, driveFileId: String) {
    val permJson = JSONObject().apply {
      put("role", "reader")
      put("type", "anyone")
    }.toString()

    val req = Request.Builder()
      .url("https://www.googleapis.com/drive/v3/files/$driveFileId/permissions")
      .header("Authorization", "Bearer $accessToken")
      .post(permJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
      .build()

    client.newCall(req).execute().close()
  }

  internal fun protectedMaterialsDir(context: Context): File =
    File(context.noBackupFilesDir, "protected_materials").apply { mkdirs() }

  suspend fun downloadMaterialToCache(
    context: Context,
    material: CourseMaterial,
    accessToken: String? = null,
  ): Result<File> = withContext(Dispatchers.IO) {
    try {
      // Remove any legacy unencrypted cacheDir/materials copy so files stay strictly in private storage
      runCatching {
        val legacyDir = File(context.cacheDir, "materials")
        if (legacyDir.exists()) legacyDir.deleteRecursively()
      }
      val materialsDir = protectedMaterialsDir(context)
      val targetFile = resolveSafeMaterialCacheFile(materialsDir, material.id, material.fileName)
        ?: return@withContext Result.failure(SecurityException("Invalid material cache file path."))

      if (targetFile.exists() && targetFile.length() > 0L) {
        return@withContext Result.success(targetFile)
      }

      val downloadEndpoint = when {
        material.driveFileId.isNotBlank() && !accessToken.isNullOrBlank() ->
          "https://www.googleapis.com/drive/v3/files/${material.driveFileId}?alt=media"
        material.driveFileId.isNotBlank() ->
          "https://drive.google.com/uc?export=download&id=${material.driveFileId}"
        else -> material.downloadUrl.trim()
      }

      if (!downloadEndpoint.startsWith("https://", ignoreCase = true)) {
        return@withContext Result.failure(
          SecurityException("Blocked non-HTTPS material download URL.")
        )
      }

      val requestBuilder = Request.Builder().url(downloadEndpoint).get()
      if (material.driveFileId.isNotBlank() && !accessToken.isNullOrBlank()) {
        requestBuilder.header("Authorization", "Bearer $accessToken")
      }

      val partFile = File(materialsDir, "${targetFile.name}.part")
      try {
        client.newCall(requestBuilder.build()).execute().use { response ->
          if (!response.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException("Download failed with HTTP ${response.code}")
            )
          }
          val contentType = response.header("Content-Type").orEmpty()
          if (contentType.contains("text/html", ignoreCase = true)) {
            return@withContext Result.failure(
              IllegalStateException("File requires browser preview in Google Drive")
            )
          }
          val body = response.body
            ?: return@withContext Result.failure(IllegalStateException("Empty download body"))
          val maxBytes = 100L * 1024L * 1024L
          body.byteStream().use { input ->
            FileOutputStream(partFile).use { output ->
              val buf = ByteArray(16 * 1024)
              var total = 0L
              while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                  throw IllegalStateException("Study material exceeds maximum cache size limit (100 MB).")
                }
                output.write(buf, 0, read)
              }
              output.flush()
            }
          }
        }
        if (!partFile.renameTo(targetFile)) {
          partFile.copyTo(targetFile, overwrite = true)
          partFile.delete()
        }
      } catch (e: Exception) {
        partFile.delete()
        throw e
      }

      Result.success(targetFile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  internal fun resolveSafeMaterialCacheFile(
    materialsDir: File,
    materialId: String,
    fileName: String,
  ): File? {
    val safeId = materialId
      .replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
      .replace(Regex("\\.{2,}"), "_")
      .trim('.')
      .ifBlank { "mat" }
      .take(64)
    val safeName = fileName
      .replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
      .replace(Regex("\\.{2,}"), "_")
      .trim('.')
      .ifBlank { "material.pdf" }
      .take(120)
    val candidate = File(materialsDir, "${safeId}_$safeName")
    val canonicalDir = runCatching { materialsDir.canonicalPath }.getOrNull() ?: return null
    val canonicalCandidate = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
    if (!canonicalCandidate.startsWith(canonicalDir + File.separator)) return null
    return candidate
  }

  suspend fun copyCachedFileToUri(
    context: Context,
    sourceFile: File,
    destinationUri: Uri,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    try {
      context.contentResolver.openOutputStream(destinationUri)?.use { output ->
        sourceFile.inputStream().use { input ->
          input.copyTo(output)
        }
      } ?: return@withContext Result.failure(IllegalStateException("Unable to open destination file"))
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun resolveFileMetadata(context: Context, uri: Uri): ResolvedFileMeta {
    var name = "document.pdf"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
      if (cursor.moveToFirst()) {
        if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
        if (sizeIndex >= 0) size = cursor.getLong(sizeIndex)
      }
    }
    val rawMime = context.contentResolver.getType(uri)
    val fileType = MaterialFileType.fromMimeOrName(rawMime, name)
    val finalMime = rawMime?.takeIf { it.isNotBlank() } ?: fileType.defaultMimeType
    return ResolvedFileMeta(
      fileName = name.take(200),
      mimeType = finalMime.take(150),
      fileSizeBytes = size.coerceAtLeast(0L),
      fileType = fileType,
    )
  }

  suspend fun syncMasterGoogleSheet(
    context: Context,
    accessToken: String,
    students: List<StudentRecord>,
    courses: List<Course>,
    results: List<TestResult>,
  ): Result<SheetSyncResult> = withContext(Dispatchers.IO) {
    try {
      val prefs = context.getSharedPreferences(SHEET_PREFS, Context.MODE_PRIVATE)
      val existingSheetId = prefs.getString(KEY_MASTER_SHEET_ID, null)?.takeIf { it.isNotBlank() }
      val csvBytes = buildMasterSheetCsv(students, courses, results).toByteArray(Charsets.UTF_8)

      val folderId = findOrCreatePortalFolder(accessToken)
      val nowMillis = System.currentTimeMillis()

      fun buildMultipartBody(includeParent: Boolean): MultipartBody {
        val metaJson = JSONObject().apply {
          put("name", MASTER_SHEET_NAME)
          put("mimeType", GOOGLE_SHEET_MIME)
          if (includeParent && folderId != null) {
            put("parents", JSONArray(listOf(folderId)))
          }
        }.toString()

        return MultipartBody.Builder()
          .setType("multipart/related".toMediaType())
          .addPart(metaJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
          .addPart(csvBytes.toRequestBody("text/csv; charset=UTF-8".toMediaType()))
          .build()
      }

      var responseBody: String? = null
      if (existingSheetId != null) {
        val patchReq = Request.Builder()
          .url("https://www.googleapis.com/upload/drive/v3/files/$existingSheetId?uploadType=multipart&fields=id,name,webViewLink")
          .header("Authorization", "Bearer $accessToken")
          .patch(buildMultipartBody(includeParent = false))
          .build()
        client.newCall(patchReq).execute().use { resp ->
          if (resp.isSuccessful) {
            responseBody = resp.body?.string().orEmpty()
          }
        }
      }

      if (responseBody == null) {
        val postReq = Request.Builder()
          .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,webViewLink")
          .header("Authorization", "Bearer $accessToken")
          .post(buildMultipartBody(includeParent = true))
          .build()
        responseBody = client.newCall(postReq).execute().use { resp ->
          val bodyStr = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException("Google Sheet sync failed (${resp.code}): $bodyStr")
            )
          }
          bodyStr
        }
      }

      val finalResponse = responseBody
        ?: return@withContext Result.failure(IllegalStateException("Google Sheet response was empty"))
      val json = JSONObject(finalResponse)
      val sheetId = json.getString("id")
      val sheetUrl = json.optString("webViewLink").takeIf { it.isNotBlank() }
        ?: "https://docs.google.com/spreadsheets/d/$sheetId/edit"

      prefs.edit()
        .putString(KEY_MASTER_SHEET_ID, sheetId)
        .putString(KEY_MASTER_SHEET_URL, sheetUrl)
        .putLong(KEY_MASTER_SHEET_SYNCED_AT, nowMillis)
        .apply()

      Result.success(
        SheetSyncResult(
          sheetFileId = sheetId,
          webViewLink = sheetUrl,
          studentRows = students.size,
          resultRows = results.size,
          syncedAtMillis = nowMillis,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun getLastSyncedSheetInfo(context: Context): Pair<String?, Long?> {
    val prefs = context.getSharedPreferences(SHEET_PREFS, Context.MODE_PRIVATE)
    val url = prefs.getString(KEY_MASTER_SHEET_URL, null)
    val ts = prefs.getLong(KEY_MASTER_SHEET_SYNCED_AT, 0L).takeIf { it > 0L }
    return url to ts
  }

  suspend fun exportMasterSheetCsvFile(
    context: Context,
    students: List<StudentRecord>,
    courses: List<Course>,
    results: List<TestResult>,
  ): Result<File> = withContext(Dispatchers.IO) {
    try {
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val csvFile = File(exportDir, "Institute_Learning_Portal_Master_Sheet.csv")
      val csvContent = buildMasterSheetCsv(students, courses, results)
      csvFile.writeText(csvContent, Charsets.UTF_8)
      Result.success(csvFile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun buildMasterSheetCsv(
    students: List<StudentRecord>,
    courses: List<Course>,
    results: List<TestResult>,
  ): String {
    val courseMap = courses.associateBy { it.id }
    val sb = StringBuilder()
    fun esc(v: Any?): String {
      val raw = v?.toString().orEmpty()
      val neutralized = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
        "'$raw"
      } else {
        raw
      }
      val s = neutralized.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
      return "\"$s\""
    }

    sb.appendLine("INSTITUTE LEARNING PORTAL - MASTER GOOGLE SHEET")
    sb.appendLine("Generated At,${esc(PortalFormatters.formatDate(System.currentTimeMillis()))}")
    sb.appendLine()
    sb.appendLine("STUDENT ROSTER & EXAM PERMISSIONS")
    sb.appendLine("Enrollment No,Student Name,Email,Batch,Active,License Expiry,Courses,Practice Access,Practice Mode,Practice Taken,Final Access,Final Taken,Reexamination Access,Reexams Taken,Pass Threshold %")
    students.forEach { s ->
      val courseCodes = s.assignedCourseIds.mapNotNull { courseMap[it]?.code }.joinToString(" | ")
      val practiceMode = if (s.practiceAllowMultiple) "Multiple Times" else "1 Time Only"
      sb.appendLine(
        listOf(
          esc(s.enrollmentNumber),
          esc(s.fullName),
          esc(s.email),
          esc(s.batchName),
          esc(if (s.active) "Active" else "Inactive"),
          esc(PortalFormatters.formatDate(s.licenseExpiryMillis)),
          esc(courseCodes),
          esc(if (s.practiceTestEnabled) "Enabled" else "Hidden"),
          esc(practiceMode),
          esc(s.practiceAttemptsUsed),
          esc(if (s.finalTestEnabled) "Enabled" else "Hidden"),
          esc(s.finalAttemptsUsed),
          esc(if (s.reexamEnabled) "Granted" else "No"),
          esc(s.reexamAttemptsUsed),
          esc("${s.passingScorePercent}%"),
        ).joinToString(",")
      )
    }

    sb.appendLine()
    sb.appendLine("AUTO-VALIDATED EXAM & REEXAMINATION RESULTS")
    sb.appendLine("Date,Student Name,Enrollment No,Course Code,Course Title,Test Mode,Total Qs,Correct,Wrong,Skipped,Score %,Pass Threshold %,Outcome,Timed Out,Duration Sec")
    results.forEach { r ->
      sb.appendLine(
        listOf(
          esc(PortalFormatters.formatDate(r.submittedAtMillis)),
          esc(r.studentName),
          esc(r.enrollmentNumber),
          esc(r.courseCode),
          esc(r.courseTitle),
          esc(r.parsedMode.label),
          esc(r.totalQuestions),
          esc(r.correctAnswers),
          esc(r.wrongAnswers),
          esc(r.unansweredCount),
          esc("${r.scorePercent}%"),
          esc("${r.passingScorePercent}%"),
          esc(if (r.passed) "PASSED" else "LOW SCORE - REEXAM ELIGIBLE"),
          esc(if (r.timedOut) "Yes" else "No"),
          esc(r.durationSeconds),
        ).joinToString(",")
      )
    }
    return sb.toString()
  }

  data class ResolvedFileMeta(
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val fileType: MaterialFileType,
  )

  companion object {
    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    const val PORTAL_FOLDER_NAME = "Learning Portal Course Materials"
    private const val MASTER_SHEET_NAME = "Institute Learning Portal - Master Sheet"
    private const val GOOGLE_SHEET_MIME = "application/vnd.google-apps.spreadsheet"
    private const val SHEET_PREFS = "portal_google_sheet_prefs"
    private const val KEY_MASTER_SHEET_ID = "master_sheet_id"
    private const val KEY_MASTER_SHEET_URL = "master_sheet_url"
    private const val KEY_MASTER_SHEET_SYNCED_AT = "master_sheet_synced_at"
    const val MAX_UPLOAD_BYTES = 250L * 1024L * 1024L
  }
}
