package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.redactEmailForLogs
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthSignInResult {
  data class Success(val user: FirebaseUser) : AuthSignInResult
  data object Cancelled : AuthSignInResult
  data class Error(val message: String) : AuthSignInResult
}

class AuthRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId).trim() }.getOrNull()?.takeIf { it.isNotBlank() }
  }

  suspend fun attemptAutoSignIn(context: Context): Boolean {
    if (auth.currentUser != null) return true
    val clientId = resolveDefaultWebClientId(context) ?: return false
    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleIdOption)
      .build()

    return try {
      val cred = credentialManager.getCredential(context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        true
      } else {
        false
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      false
    }
  }

  suspend fun signInWithGoogle(activity: Activity): AuthSignInResult {
    val clientId = resolveDefaultWebClientId(activity)
      ?: return AuthSignInResult.Error(
        "Google Sign-In configuration missing: default_web_client_id not found"
      )

    val credentialManager = CredentialManager.create(activity)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(signInOption)
      .build()

    return try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val authResult = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        val user = authResult.user
          ?: return AuthSignInResult.Error("Firebase sign-in returned no user")
        AuthSignInResult.Success(user)
      } else {
        AuthSignInResult.Error("Unexpected credential type received")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      AuthSignInResult.Cancelled
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google account found on device/emulator", e)
      AuthSignInResult.Error(
        "No Google account found on this emulator or device. Open Android Settings > Passwords & accounts to sign into Google, then try again."
      )
    } catch (e: GetCredentialProviderConfigurationException) {
      Log.e(TAG, "Credential provider configuration issue", e)
      AuthSignInResult.Error(
        "Google Play Services / Credential Manager is unavailable or outdated on this emulator. Update Google Play Services or use a Google Play emulator image."
      )
    } catch (e: GetCredentialUnsupportedException) {
      Log.e(TAG, "Credential Manager unsupported on this device", e)
      AuthSignInResult.Error(
        "Google Sign-In is not supported on this emulator image. Please run on an emulator image with Google Play Services."
      )
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Credential Manager sign-in error", e)
      AuthSignInResult.Error(e.errorMessage?.toString() ?: e.localizedMessage ?: "Google Sign-In failed")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Google Sign-In failed", e)
      AuthSignInResult.Error(e.localizedMessage ?: "Sign in failed")
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      try {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Failed to clear credential state: ${e.message}")
      } finally {
        auth.signOut()
      }
    }
  }

  private fun resolveUserEmail(user: FirebaseUser): String {
    val raw = user.email?.takeIf { it.isNotBlank() }
      ?: user.providerData.firstNotNullOfOrNull { it.email?.takeIf { e -> e.isNotBlank() } }
      ?: ""
    return PortalRepository.normalizeEmail(raw)
  }

  fun observeStaffAuthorization(user: FirebaseUser): Flow<Boolean> = flow {
    val emailLower = resolveUserEmail(user)
    if (emailLower.isBlank() || emailLower == BOOTSTRAPPED_SUPER_ADMIN_EMAIL) {
      return@flow
    }
    val staffDocId = PortalRepository.emailToKey(emailLower)
    val directFlow = db.collection("staff")
      .document(staffDocId)
      .snapshots()
      .map { snapshot ->
        if (snapshot.exists()) {
          snapshot.getBoolean("active") == true
        } else {
          null
        }
      }
      .catch { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Direct staff listener error for ${redactEmailForLogs(emailLower)}: ${error.message}")
        emit(null)
      }

    val queryFlow = db.collection("staff")
      .whereEqualTo("email", emailLower)
      .snapshots()
      .map { snapshot ->
        val docs = snapshot.documents
        if (docs.isEmpty()) {
          null
        } else {
          docs.any { it.getBoolean("active") == true }
        }
      }
      .catch { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Staff email query listener error for ${redactEmailForLogs(emailLower)}: ${error.message}")
        emit(null)
      }

    emitAll(
      kotlinx.coroutines.flow.combine(directFlow, queryFlow) { directActive, queryActive ->
        when {
          directActive == true || queryActive == true -> true
          directActive == false || queryActive == false -> false
          else -> emailLower in BOOTSTRAPPED_STAFF_EMAILS
        }
      }
        .distinctUntilChanged()
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Staff authorization watcher error for ${redactEmailForLogs(emailLower)}: ${error.message}")
        }
    )
  }

  private suspend fun fetchFreshDocument(
    collection: String,
    docId: String,
    retryOnFailure: Boolean = false,
  ): DocumentSnapshot {
    val ref = db.collection(collection).document(docId)
    return try {
      ref.get(Source.SERVER).await()
    } catch (e: CancellationException) {
      throw e
    } catch (firstErr: Exception) {
      if (retryOnFailure) {
        kotlinx.coroutines.delay(350L)
        try {
          return ref.get(Source.SERVER).await()
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Exception) {
          // Fall through to cache lookup
        }
      }
      Log.w(TAG, "Server fetch failed for $collection/$docId (${firstErr.message}), falling back to default")
      ref.get().await()
    }
  }

  private suspend fun checkIsActiveStaff(user: FirebaseUser, emailLower: String): Boolean {
    if (emailLower.isBlank()) return false
    val staffDocId = PortalRepository.emailToKey(emailLower)

    val directSnap = try {
      fetchFreshDocument("staff", staffDocId, retryOnFailure = true)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Direct staff lookup failed for $staffDocId: ${e.message}")
      null
    }

    if (directSnap != null && directSnap.exists()) {
      return directSnap.getBoolean("active") == true
    }

    // Fallback query by email field in case a staff document used a different ID
    val queryMatch = try {
      val serverQuery = try {
        db.collection("staff")
          .whereEqualTo("email", emailLower)
          .limit(5)
          .get(Source.SERVER)
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        db.collection("staff")
          .whereEqualTo("email", emailLower)
          .limit(5)
          .get()
          .await()
      }
      serverQuery.documents
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Staff email query fallback failed for ${redactEmailForLogs(emailLower)}: ${e.message}")
      emptyList()
    }

    if (queryMatch.isNotEmpty()) {
      return queryMatch.any { it.getBoolean("active") == true }
    }

    return user.isEmailVerified && emailLower in BOOTSTRAPPED_STAFF_EMAILS
  }

  private suspend fun ensureBootstrappedStudentRecord(
    emailLower: String,
    displayName: String,
  ) {
    if (emailLower !in BOOTSTRAPPED_STUDENT_EMAILS) return
    val studentDocId = "stu_${PortalRepository.emailToKey(emailLower)}"
    try {
      val existingByEmail = try {
        db.collection("students")
          .whereEqualTo("email", emailLower)
          .limit(1)
          .get(Source.SERVER)
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        db.collection("students")
          .whereEqualTo("email", emailLower)
          .limit(1)
          .get()
          .await()
      }
      if (!existingByEmail.isEmpty) return

      val docRef = db.collection("students").document(studentDocId)
      val existingById = try {
        docRef.get(Source.SERVER).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        docRef.get().await()
      }
      if (existingById.exists()) return

      val safeName = displayName.trim().let {
        if (it.length >= 2) it.take(100) else "MIT Student"
      }
      val oneYearExpiryMillis = System.currentTimeMillis() + 365L * 24L * 60L * 60L * 1000L
      val payload = mapOf(
        "fullName" to safeName,
        "email" to emailLower,
        "phone" to "",
        "batchName" to "MIT Training Batch",
        "enrollmentNumber" to "MIT-STU-001",
        "assignedCourseIds" to emptyList<String>(),
        "licenseExpiryMillis" to oneYearExpiryMillis,
        "active" to true,
        "profileCompleted" to true,
        "practiceTestEnabled" to false,
        "finalTestEnabled" to false,
        "practiceQuestionLimit" to 0,
        "practiceTimeLimitMinutes" to 0,
        "finalQuestionLimit" to 0,
        "finalTimeLimitMinutes" to 0,
        "passingScorePercent" to 60,
        "practiceAllowMultiple" to false,
        "practiceAttemptsUsed" to 0,
        "finalAttemptsUsed" to 0,
        "reexamEnabled" to false,
        "reexamAttemptsUsed" to 0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Bootstrapped student record check skipped for ${redactEmailForLogs(emailLower)}: ${e.message}")
    }
  }

  suspend fun resolveOrCreateUserProfile(
    user: FirebaseUser,
    forceTokenRefresh: Boolean = false,
  ): Result<UserProfile> {
    try {
      if (forceTokenRefresh || !user.isEmailVerified || user.email.isNullOrBlank()) {
        user.reload().await()
      }
      if (forceTokenRefresh) {
        user.getIdToken(true).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Proceed with cached auth user if offline
    }

    val uid = user.uid
    val emailLower = resolveUserEmail(user)
    val displayName = user.displayName?.takeIf { it.isNotBlank() }
      ?: emailLower.substringBefore("@").ifBlank { "Portal User" }
    val userPath = "users/$uid"

    return try {
      val isBootstrappedSuperAdmin = emailLower == BOOTSTRAPPED_SUPER_ADMIN_EMAIL
      val isAllowlistedSuperAdmin = if (isBootstrappedSuperAdmin) {
        true
      } else {
        try {
          fetchFreshDocument("admins", uid).exists()
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          false
        }
      }

      val isActiveStaff = if (!isAllowlistedSuperAdmin) {
        checkIsActiveStaff(user, emailLower)
      } else {
        false
      }

      val resolvedRole = when {
        isAllowlistedSuperAdmin -> UserRole.SUPER_ADMIN
        isActiveStaff -> UserRole.STAFF
        else -> UserRole.STUDENT
      }

      val userDocRef = db.collection("users").document(uid)
      val existingSnap = try {
        fetchFreshDocument("users", uid)
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        null
      }
      val safeEmail = emailLower.ifBlank { "$uid@portal.local" }.take(150)
      val safeName = displayName.take(100)

      if (existingSnap == null || !existingSnap.exists()) {
        val payload = mapOf(
          "uid" to uid,
          "displayName" to safeName,
          "email" to safeEmail,
          "role" to resolvedRole.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        try {
          userDocRef.set(payload).await()
        } catch (e: CancellationException) {
          throw e
        } catch (writeErr: Exception) {
          Log.w(TAG, "Non-fatal user profile create error for $uid: ${writeErr.message}")
        }
      } else {
        val currentRole = existingSnap.getString("role")
        if (currentRole != resolvedRole.name) {
          try {
            userDocRef.update(
              mapOf(
                "role" to resolvedRole.name,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            ).await()
          } catch (e: CancellationException) {
            throw e
          } catch (updateErr: Exception) {
            // Never trap an authorized Staff/Super Admin in Student view due to a stale users/{uid} doc
            Log.w(TAG, "Non-fatal user role sync error for $uid: ${updateErr.message}")
          }
        }
      }

      if (resolvedRole == UserRole.STUDENT && emailLower.isNotBlank()) {
        ensureBootstrappedStudentRecord(emailLower = emailLower, displayName = safeName)
      }

      // Log login event
      try {
        val logRef = db.collection("activity_logs").document()
        logRef.set(
          mapOf(
            "actorUid" to uid,
            "actorEmail" to safeEmail,
            "actorName" to safeName,
            "actorRole" to resolvedRole.name,
            "studentId" to "",
            "studentEmail" to if (resolvedRole == UserRole.STUDENT) safeEmail else "",
            "action" to "LOGIN",
            "details" to "${resolvedRole.displayLabel} signed in ($safeEmail)",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } catch (_: Exception) {
        // Non-blocking audit log
      }

      val persistedDisplayName = existingSnap?.getString("displayName")?.takeIf { it.isNotBlank() } ?: safeName
      val profile = UserProfile(
        id = uid,
        uid = uid,
        displayName = persistedDisplayName,
        email = safeEmail,
        role = resolvedRole.name,
      )
      Result.success(profile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, userPath)
      Result.failure(e)
    }
  }

  companion object {
    private const val TAG = "AuthRepository"
    const val BOOTSTRAPPED_SUPER_ADMIN_EMAIL = "echo.cloud76@gmail.com"
    val BOOTSTRAPPED_STAFF_EMAILS = setOf("mitkolar23@gmail.com")
    val BOOTSTRAPPED_STUDENT_EMAILS = setOf("digital.mittraining@gmail.com")
  }
}
