package com.music.echo.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import androidx.datastore.preferences.core.edit
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import echo.music.iad1tya.utils.dataStore
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HoverAuthEntryPoint {
  fun hoverAuthRepository(): HoverAuthRepository
}

@Singleton
class HoverAuthRepository @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val firebaseAuth: FirebaseAuth? by lazy {
    runCatching {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      FirebaseAuth.getInstance()
    }.getOrElse {
      Timber.w(it, "FirebaseAuth unavailable")
      null
    }
  }

  private val firestore: FirebaseFirestore? by lazy {
    runCatching {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      FirebaseFirestore.getInstance()
    }.getOrElse {
      Timber.w(it, "FirebaseFirestore unavailable")
      null
    }
  }

  private val _sessionState = MutableStateFlow<HoverAuthSessionState>(HoverAuthSessionState.Loading)
  val sessionState: StateFlow<HoverAuthSessionState> = _sessionState.asStateFlow()

  init {
    scope.launch { refreshSession() }
  }

  suspend fun refreshSession() {
    val auth = firebaseAuth
    val user = auth?.currentUser
    if (user == null) {
      _sessionState.value = HoverAuthSessionState.Unauthenticated
      return
    }

    // Fast path from local DataStore cache so verified returning listeners enter smoothly
    val prefs = context.dataStore.data.first()
    val cachedCompleted = prefs[HoverAuthPreferences.AuthCompletedKey] == true
    val cachedUid = prefs[HoverAuthPreferences.UidKey]
    val cachedUsername = prefs[HoverAuthPreferences.UsernameKey].orEmpty()
    val cachedPhone = prefs[HoverAuthPreferences.PhoneKey].orEmpty()

    if (cachedCompleted && cachedUid == user.uid && cachedUsername.isNotBlank()) {
      _sessionState.value =
        HoverAuthSessionState.Authenticated(
          HoverUserProfile(
            uid = user.uid,
            username = cachedUsername,
            displayName = prefs[HoverAuthPreferences.DisplayNameKey].orEmpty().ifBlank { cachedUsername },
            email = prefs[HoverAuthPreferences.EmailKey].orEmpty().ifBlank { user.email.orEmpty() },
            phoneNumber = cachedPhone,
            phoneVerified = cachedPhone.isNotBlank(),
            photoUrl = prefs[HoverAuthPreferences.PhotoUrlKey].orEmpty(),
            authProvider = prefs[HoverAuthPreferences.AuthProviderKey].orEmpty().ifBlank { "multi" },
          ),
        )
    }

    // Background authoritative check against Firestore
    val resolved = evaluateUserCompletionState(user)
    _sessionState.value = resolved
  }

  private suspend fun evaluateUserCompletionState(user: FirebaseUser): HoverAuthSessionState {
    val db = firestore
    val remoteProfile =
      if (db != null) {
        runCatching {
          val doc = db.collection("users").document(user.uid).get().awaitResult()
          if (doc.exists()) HoverUserProfile.fromMap(user.uid, doc.data) else null
        }.getOrNull()
      } else null

    val providerIds = user.providerData.map { it.providerId }
    val providerId = inferPrimaryProvider(user, remoteProfile?.authProvider)
    if (providerId == "email" && !user.isEmailVerified) {
      runCatching { user.reload().awaitResult() }
    }

    val hasVerifiedPhone =
      (remoteProfile?.phoneVerified == true && remoteProfile.phoneNumber.isNotBlank()) ||
        !user.phoneNumber.isNullOrBlank()
    val hasGoogle = "google.com" in providerIds
    val hasVerifiedEmail = user.isEmailVerified
    val isIdentityVerified = hasVerifiedPhone || hasGoogle || hasVerifiedEmail

    val resolvedUsername = remoteProfile?.username.orEmpty()
    val resolvedPhone = remoteProfile?.phoneNumber.orEmpty().ifBlank { user.phoneNumber.orEmpty() }

    if (isIdentityVerified && resolvedUsername.isNotBlank()) {
      val completeProfile =
        (remoteProfile
          ?: HoverUserProfile(
            uid = user.uid,
            username = resolvedUsername,
            displayName = user.displayName.orEmpty().ifBlank { resolvedUsername },
            email = user.email.orEmpty(),
            phoneNumber = resolvedPhone,
            phoneVerified = hasVerifiedPhone,
            photoUrl = user.photoUrl?.toString().orEmpty(),
            authProvider = providerId,
          ))
          .copy(phoneVerified = hasVerifiedPhone, phoneNumber = resolvedPhone)
      cacheProfileLocally(completeProfile)
      return HoverAuthSessionState.Authenticated(completeProfile)
    }

    return HoverAuthSessionState.NeedsCompletion(
      uid = user.uid,
      provider = providerId,
      existingEmail = remoteProfile?.email.orEmpty().ifBlank { user.email.orEmpty() },
      existingDisplayName = remoteProfile?.displayName.orEmpty().ifBlank { user.displayName.orEmpty() },
      existingPhotoUrl = user.photoUrl?.toString().orEmpty(),
      existingPhone = resolvedPhone,
      existingUsername = resolvedUsername,
      phoneVerified = hasVerifiedPhone,
      emailVerified = hasVerifiedEmail,
    )
  }

  suspend fun isUsernameAvailable(username: String, currentUid: String? = null): Result<Boolean> =
    runCatching {
      val clean = HoverAuthValidators.normalizeUsername(username)
      require(HoverAuthValidators.isValidUsername(clean)) {
        "Username must be 3-24 characters (letters, numbers, underscores)."
      }
      val db = firestore ?: return@runCatching true
      val doc = db.collection("usernames").document(clean).get().awaitResult()
      if (!doc.exists()) return@runCatching true
      val ownerUid = doc.getString("uid")
      ownerUid == null || ownerUid == currentUid
    }

  suspend fun signUpWithEmailPassword(
    email: String,
    password: String,
    username: String,
  ): Result<FirebaseUser> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val cleanEmail = email.trim()
      val cleanUsername = username.trim()
      require(HoverAuthValidators.isValidEmail(cleanEmail)) { "Please enter a valid email address." }
      require(HoverAuthValidators.isStrongPassword(password)) { "Password must be at least 6 characters." }
      require(HoverAuthValidators.isValidUsername(cleanUsername)) {
        "Username must be 3-24 characters (letters, numbers, underscores)."
      }

      val result = auth.createUserWithEmailAndPassword(cleanEmail, password).awaitResult()
      val user = requireNotNull(result.user) { "Account creation failed. Please try again." }

      // Now authenticated: verify username is free before reserving/linking
      val available = isUsernameAvailable(cleanUsername, currentUid = user.uid).getOrDefault(true)
      if (!available) {
        runCatching { user.delete().awaitResult() }
        throw IllegalStateException("That username is already taken. Try another one.")
      }

      runCatching {
        user.updateProfile(
          UserProfileChangeRequest.Builder().setDisplayName(cleanUsername).build(),
        ).awaitResult()
      }

      user.sendEmailVerification().awaitResult()

      _sessionState.value =
        HoverAuthSessionState.NeedsCompletion(
          uid = user.uid,
          provider = "email",
          existingEmail = cleanEmail,
          existingDisplayName = cleanUsername,
          existingUsername = cleanUsername,
          phoneVerified = false,
          emailVerified = user.isEmailVerified,
        )
      user
    }.mapErrorMessage()

  suspend fun resendEmailVerification(): Result<Unit> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val user = requireNotNull(auth.currentUser) { "You must be signed in first." }
      user.sendEmailVerification().awaitResult()
      Unit
    }.mapErrorMessage()

  suspend fun checkEmailVerifiedAndComplete(
    desiredUsername: String,
  ): Result<HoverUserProfile> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val user = requireNotNull(auth.currentUser) { "You must be signed in first." }
      user.reload().awaitResult()
      val refreshedUser = auth.currentUser ?: user
      require(refreshedUser.isEmailVerified) {
        "Email not verified yet. Open the verification link sent to ${refreshedUser.email.orEmpty()}, then tap Continue."
      }
      completeUsernameSetupInternal(
        user = refreshedUser,
        desiredUsername = desiredUsername.ifBlank { refreshedUser.displayName.orEmpty() },
        emailOverride = refreshedUser.email,
      )
    }.mapErrorMessage()

  suspend fun signInWithEmailPassword(email: String, password: String): Result<HoverAuthSessionState> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val cleanEmail = email.trim()
      require(HoverAuthValidators.isValidEmail(cleanEmail)) { "Please enter a valid email address." }
      require(password.isNotEmpty()) { "Please enter your password." }

      val result = auth.signInWithEmailAndPassword(cleanEmail, password).awaitResult()
      val user = requireNotNull(result.user) { "Sign in failed." }
      val evaluated = evaluateUserCompletionState(user)
      _sessionState.value = evaluated
      evaluated
    }.mapErrorMessage()

  suspend fun sendPasswordReset(email: String): Result<Unit> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val cleanEmail = email.trim()
      require(HoverAuthValidators.isValidEmail(cleanEmail)) { "Enter a valid email address first." }
      auth.sendPasswordResetEmail(cleanEmail).awaitResult()
      Unit
    }.mapErrorMessage()

  suspend fun signInWithGoogle(activity: Activity): Result<HoverAuthSessionState> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val webClientIdRes =
        context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
      val webClientId = if (webClientIdRes != 0) context.getString(webClientIdRes) else ""

      val user: FirebaseUser =
        if (webClientId.isNotBlank()) {
          try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption =
              GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val request =
              GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
            val response = credentialManager.getCredential(activity, request)
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = auth.signInWithCredential(firebaseCred).awaitResult()
            requireNotNull(authResult.user)
          } catch (noCred: NoCredentialException) {
            signInWithGoogleWebOAuth(activity, auth)
          }
        } else {
          signInWithGoogleWebOAuth(activity, auth)
        }

      val evaluated = evaluateUserCompletionState(user)
      _sessionState.value = evaluated
      evaluated
    }.mapErrorMessage()

  private suspend fun signInWithGoogleWebOAuth(activity: Activity, auth: FirebaseAuth): FirebaseUser {
    val provider = OAuthProvider.newBuilder("google.com").build()
    val pending = auth.pendingAuthResult
    val result: AuthResult =
      if (pending != null) {
        pending.awaitResult()
      } else {
        auth.startActivityForSignInWithProvider(activity, provider).awaitResult()
      }
    return requireNotNull(result.user) { "Google sign-in did not return an account." }
  }

  fun startPhoneNumberVerification(
    activity: Activity,
    phoneE164: String,
    forceResendToken: PhoneAuthProvider.ForceResendingToken?,
    callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks,
  ) {
    val auth = firebaseAuth
    if (auth == null) {
      callbacks.onVerificationFailed(FirebaseException("Firebase Auth is not configured."))
      return
    }
    val builder =
      PhoneAuthOptions.newBuilder(auth)
        .setPhoneNumber(phoneE164)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
    if (forceResendToken != null) {
      builder.setForceResendingToken(forceResendToken)
    }
    PhoneAuthProvider.verifyPhoneNumber(builder.build())
  }

  suspend fun verifyOtpAndComplete(
    verificationId: String?,
    smsCode: String?,
    autoCredential: PhoneAuthCredential?,
    desiredUsername: String,
    emailOverride: String? = null,
    passwordToLink: String? = null,
    providerHint: String = "phone",
  ): Result<HoverAuthSessionState> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val credential =
        autoCredential
          ?: PhoneAuthProvider.getCredential(
            requireNotNull(verificationId) { "Missing verification ID. Request OTP again." },
            requireNotNull(smsCode) { "Enter the 6-digit OTP." }.trim(),
          )

      val existingUser = auth.currentUser
      val signedInUser: FirebaseUser =
        if (existingUser != null) {
          // Link mandatory OTP phone verification to the current Google / Email user
          try {
            val linked = existingUser.linkWithCredential(credential).awaitResult()
            linked.user ?: existingUser
          } catch (e: FirebaseAuthUserCollisionException) {
            if (e.errorCode == "ERROR_PROVIDER_ALREADY_LINKED" || e.errorCode == "ERROR_CREDENTIAL_ALREADY_IN_USE") {
              if (!existingUser.phoneNumber.isNullOrBlank()) {
                existingUser.updatePhoneNumber(credential).awaitResult()
                existingUser
              } else {
                throw IllegalStateException("This phone number is already linked to another Hover Music account.")
              }
            } else {
              throw e
            }
          }
        } else {
          val authResult = auth.signInWithCredential(credential).awaitResult()
          requireNotNull(authResult.user) { "OTP verification succeeded but user was null." }
        }

      // If this OTP completed an Email + Password sign-up, link Email/Password AFTER OTP succeeds
      // so zero half-created unverified accounts are left behind.
      val cleanEmail = emailOverride?.trim().orEmpty()
      val cleanPass = passwordToLink.orEmpty()
      if (cleanEmail.isNotBlank() && cleanPass.isNotBlank() && "password" !in signedInUser.providerData.map { it.providerId }) {
        val emailCred = EmailAuthProvider.getCredential(cleanEmail, cleanPass)
        try {
          signedInUser.linkWithCredential(emailCred).awaitResult()
        } catch (collision: FirebaseAuthUserCollisionException) {
          throw IllegalStateException("This email is already used by another account. Try Sign in instead.", collision)
        }
      }

      // Check Firestore for existing user profile first (returning Phone user!)
      val db = firestore
      val existingRemote =
        if (db != null) {
          runCatching {
            val snap = db.collection("users").document(signedInUser.uid).get().awaitResult()
            if (snap.exists()) HoverUserProfile.fromMap(signedInUser.uid, snap.data) else null
          }.getOrNull()
        } else null

      val candidateUsername = existingRemote?.username?.takeIf { it.isNotBlank() } ?: desiredUsername.trim()
      if (candidateUsername.isBlank()) {
        val pending =
          HoverAuthSessionState.NeedsCompletion(
            uid = signedInUser.uid,
            existingEmail =
              emailOverride?.trim()?.takeIf { it.isNotBlank() }
                ?: signedInUser.email.orEmpty().ifBlank { existingRemote?.email.orEmpty() },
            existingUsername = "",
            phoneVerified = true,
            provider = inferPrimaryProvider(signedInUser, providerHint),
          )
        _sessionState.value = pending
        return@runCatching pending
      }

      require(HoverAuthValidators.isValidUsername(candidateUsername)) {
        "Please choose a username (3-24 letters, numbers, or _)."
      }
      val finalUsername = candidateUsername

      val usernameOk = isUsernameAvailable(finalUsername, currentUid = signedInUser.uid).getOrDefault(true)
      require(usernameOk) { "Username @$finalUsername is already taken. Choose another." }

      val now = System.currentTimeMillis()
      val resolvedPhone = signedInUser.phoneNumber.orEmpty().ifBlank { existingRemote?.phoneNumber.orEmpty() }
      val resolvedEmail =
        emailOverride?.trim()?.takeIf { it.isNotBlank() }
          ?: signedInUser.email.orEmpty().ifBlank { existingRemote?.email.orEmpty() }
      val resolvedProvider =
        if (existingRemote != null && existingRemote.authProvider != providerHint) "multi"
        else inferPrimaryProvider(signedInUser, providerHint)

      if (signedInUser.displayName.isNullOrBlank()) {
        runCatching {
          signedInUser.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(finalUsername).build(),
          ).awaitResult()
        }
      }

      val profile =
        HoverUserProfile(
          uid = signedInUser.uid,
          username = finalUsername,
          usernameLower = HoverAuthValidators.normalizeUsername(finalUsername),
          displayName = signedInUser.displayName.orEmpty().ifBlank { finalUsername },
          email = resolvedEmail,
          phoneNumber = resolvedPhone,
          phoneVerified = true,
          photoUrl = signedInUser.photoUrl?.toString().orEmpty().ifBlank { existingRemote?.photoUrl.orEmpty() },
          authProvider = resolvedProvider,
          role = existingRemote?.role?.ifBlank { "listener" } ?: "listener",
          createdAt = existingRemote?.createdAt ?: now,
          updatedAt = now,
        )

      if (db != null) {
        val unameDocRef = db.collection("usernames").document(profile.usernameLower)
        val unameSnap = runCatching { unameDocRef.get().awaitResult() }.getOrNull()
        if (unameSnap == null || !unameSnap.exists()) {
          unameDocRef
            .set(
              mapOf(
                "uid" to profile.uid,
                "username" to profile.username,
                "createdAt" to (existingRemote?.createdAt ?: now),
              ),
            )
            .awaitResult()
        }
        db.collection("users").document(profile.uid).set(profile.toFirestoreMap()).awaitResult()
      }

      cacheProfileLocally(profile)
      val authed = HoverAuthSessionState.Authenticated(profile)
      _sessionState.value = authed
      authed
    }.mapErrorMessage()

  suspend fun completeUsernameSetup(
    desiredUsername: String,
    emailOverride: String? = null,
  ): Result<HoverUserProfile> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val user = requireNotNull(auth.currentUser) { "You must be signed in first." }
      completeUsernameSetupInternal(user, desiredUsername, emailOverride)
    }.mapErrorMessage()

  private suspend fun completeUsernameSetupInternal(
    user: FirebaseUser,
    desiredUsername: String,
    emailOverride: String?,
  ): HoverUserProfile {
    val cleanUsername = desiredUsername.trim()
    require(HoverAuthValidators.isValidUsername(cleanUsername)) {
      "Username must be 3-24 characters (letters, numbers, _)."
    }
    val available = isUsernameAvailable(cleanUsername, currentUid = user.uid).getOrDefault(true)
    require(available) { "Username @$cleanUsername is already taken. Try another one." }

    val db = firestore
    val existingRemote =
      if (db != null) {
        runCatching {
          val snap = db.collection("users").document(user.uid).get().awaitResult()
          if (snap.exists()) HoverUserProfile.fromMap(user.uid, snap.data) else null
        }.getOrNull()
      } else null

    val providerIds = user.providerData.map { it.providerId }
    val resolvedPhone = user.phoneNumber.orEmpty().ifBlank { existingRemote?.phoneNumber.orEmpty() }
    val hasVerifiedIdentity =
      resolvedPhone.isNotBlank() || "google.com" in providerIds || user.isEmailVerified
    require(hasVerifiedIdentity) {
      "Please verify your email link or phone number before continuing."
    }

    val now = System.currentTimeMillis()
    val profile =
      HoverUserProfile(
        uid = user.uid,
        username = cleanUsername,
        usernameLower = HoverAuthValidators.normalizeUsername(cleanUsername),
        displayName = user.displayName.orEmpty().ifBlank { cleanUsername },
        email =
          emailOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: user.email.orEmpty().ifBlank { existingRemote?.email.orEmpty() },
        phoneNumber = resolvedPhone,
        phoneVerified = resolvedPhone.isNotBlank(),
        photoUrl = user.photoUrl?.toString().orEmpty().ifBlank { existingRemote?.photoUrl.orEmpty() },
        authProvider = inferPrimaryProvider(user, existingRemote?.authProvider),
        role = existingRemote?.role?.ifBlank { "listener" } ?: "listener",
        createdAt = existingRemote?.createdAt ?: now,
        updatedAt = now,
      )

    if (db != null) {
      val unameRef = db.collection("usernames").document(profile.usernameLower)
      val snap = runCatching { unameRef.get().awaitResult() }.getOrNull()
      if (snap == null || !snap.exists()) {
        unameRef
          .set(
            mapOf(
              "uid" to profile.uid,
              "username" to profile.username,
              "createdAt" to (existingRemote?.createdAt ?: now),
            ),
          )
          .awaitResult()
      }
      db.collection("users").document(profile.uid).set(profile.toFirestoreMap()).awaitResult()
    }

    runCatching {
      user.updateProfile(
        UserProfileChangeRequest.Builder().setDisplayName(cleanUsername).build(),
      ).awaitResult()
    }

    cacheProfileLocally(profile)
    _sessionState.value = HoverAuthSessionState.Authenticated(profile)
    return profile
  }

  suspend fun updateUsername(desiredUsername: String): Result<HoverUserProfile> =
    runCatching {
      val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not initialized." }
      val user = requireNotNull(auth.currentUser) { "You must be signed in first." }
      val cleanUsername = desiredUsername.trim()
      require(HoverAuthValidators.isValidUsername(cleanUsername)) {
        "Username must be 3-24 characters (letters, numbers, _)."
      }
      val currentProfile =
        (_sessionState.value as? HoverAuthSessionState.Authenticated)?.profile
      val available = isUsernameAvailable(cleanUsername, currentUid = user.uid).getOrDefault(true)
      require(available) { "Username @$cleanUsername is already taken." }

      val now = System.currentTimeMillis()
      val newLower = HoverAuthValidators.normalizeUsername(cleanUsername)
      val db = firestore
      if (db != null) {
        db.collection("usernames").document(newLower)
          .set(
            mapOf(
              "uid" to user.uid,
              "username" to cleanUsername,
              "createdAt" to (currentProfile?.createdAt ?: now),
            ),
          )
          .awaitResult()
      }

      val updated =
        HoverUserProfile(
          uid = user.uid,
          username = cleanUsername,
          usernameLower = newLower,
          displayName = cleanUsername,
          email = currentProfile?.email.orEmpty().ifBlank { user.email.orEmpty() },
          phoneNumber = currentProfile?.phoneNumber.orEmpty().ifBlank { user.phoneNumber.orEmpty() },
          phoneVerified = true,
          photoUrl = currentProfile?.photoUrl.orEmpty().ifBlank { user.photoUrl?.toString().orEmpty() },
          authProvider = currentProfile?.authProvider ?: inferPrimaryProvider(user),
          role = currentProfile?.role?.ifBlank { "listener" } ?: "listener",
          createdAt = currentProfile?.createdAt ?: now,
          updatedAt = now,
        )

      if (db != null) {
        db.collection("users").document(user.uid).set(updated.toFirestoreMap()).awaitResult()
      }
      runCatching {
        user.updateProfile(
          UserProfileChangeRequest.Builder().setDisplayName(cleanUsername).build(),
        ).awaitResult()
      }

      cacheProfileLocally(updated)
      _sessionState.value = HoverAuthSessionState.Authenticated(updated)
      updated
    }.mapErrorMessage()

  suspend fun signOut() {
    runCatching { firebaseAuth?.signOut() }
    context.dataStore.edit { prefs ->
      prefs[HoverAuthPreferences.AuthCompletedKey] = false
      prefs.remove(HoverAuthPreferences.UidKey)
      prefs.remove(HoverAuthPreferences.UsernameKey)
      prefs.remove(HoverAuthPreferences.DisplayNameKey)
      prefs.remove(HoverAuthPreferences.EmailKey)
      prefs.remove(HoverAuthPreferences.PhoneKey)
      prefs.remove(HoverAuthPreferences.PhotoUrlKey)
      prefs.remove(HoverAuthPreferences.AuthProviderKey)
    }
    _sessionState.value = HoverAuthSessionState.Unauthenticated
  }

  private suspend fun cacheProfileLocally(profile: HoverUserProfile) {
    context.dataStore.edit { prefs ->
      prefs[HoverAuthPreferences.AuthCompletedKey] = true
      prefs[HoverAuthPreferences.UidKey] = profile.uid
      prefs[HoverAuthPreferences.UsernameKey] = profile.username
      prefs[HoverAuthPreferences.DisplayNameKey] = profile.displayName
      prefs[HoverAuthPreferences.EmailKey] = profile.email
      prefs[HoverAuthPreferences.PhoneKey] = profile.phoneNumber
      prefs[HoverAuthPreferences.PhotoUrlKey] = profile.photoUrl
      prefs[HoverAuthPreferences.AuthProviderKey] = profile.authProvider
    }
  }

  private fun inferPrimaryProvider(user: FirebaseUser, fallback: String? = null): String {
    val ids = user.providerData.map { it.providerId }
    return when {
      "google.com" in ids -> "google"
      "password" in ids -> "email"
      "phone" in ids -> "phone"
      else -> fallback ?: "email"
    }
  }
}

private suspend fun <T> Task<T>.awaitResult(): T =
  suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
      if (task.isSuccessful) {
        cont.resume(task.result)
      } else {
        cont.resumeWithException(task.exception ?: IllegalStateException("Firebase task failed"))
      }
    }
  }

private fun <T> Result<T>.mapErrorMessage(): Result<T> =
  recoverCatching { throwable ->
    val msg =
      when (throwable) {
        is FirebaseAuthException ->
          when (throwable.errorCode) {
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND" -> "Invalid email, password, or OTP code. Please double-check and try again."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Switch to Log In instead."
            "ERROR_WEAK_PASSWORD" -> "Please use a stronger password (at least 6 characters)."
            "ERROR_INVALID_PHONE_NUMBER" -> "Please enter a valid phone number with country code (e.g. +91...)."
            "ERROR_SESSION_EXPIRED" -> "The OTP code has expired. Tap Resend OTP to get a fresh code."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment before trying again."
            "ERROR_OPERATION_NOT_ALLOWED" ->
              "Enable this sign-in provider (Email, Phone, Google) in Firebase Console."
            "ERROR_APP_NOT_AUTHORIZED",
            "ERROR_INVALID_CERT_HASH" ->
              "App SHA-1/SHA-256 fingerprint must be added in Firebase Console (hovermusic -> com.ogrishi.hovermusic)."
            else -> throwable.localizedMessage ?: "Authentication failed (${throwable.errorCode})."
          }
        else -> {
          val raw = throwable.localizedMessage.orEmpty()
          when {
            raw.contains("BILLING_NOT_ENABLED", ignoreCase = true) ->
              "Phone SMS OTP requires Firebase Blaze billing (or a Test Phone Number) on project 'hovermusic'. Please use Continue with Email or Google instead."
            raw.contains("certificate hash", ignoreCase = true) || raw.contains("17028") ->
              "App SHA-1/SHA-256 fingerprint is missing in Firebase Console (hovermusic -> com.ogrishi.hovermusic). Register the app's fingerprint and download updated google-services.json."
            else -> raw.ifBlank { "Something went wrong. Please try again." }
          }
        }
      }
    throw IllegalStateException(msg, throwable)
  }
