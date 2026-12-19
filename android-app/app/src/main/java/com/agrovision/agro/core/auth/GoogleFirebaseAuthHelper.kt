package com.agrovision.agro.core.auth

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.agrovision.agro.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

sealed interface FirebaseDeleteResult {
    data object Deleted : FirebaseDeleteResult
    data object NotSignedIn : FirebaseDeleteResult
    data object RequiresRecentLogin : FirebaseDeleteResult
}

/**
 * Coordinates AndroidX Credential Manager (`GetGoogleIdOption`) with Firebase Authentication
 * (`agrovision-agritech-26180`) to obtain Firebase Auth ID Token JWTs for `POST /api/auth/google`
 * and handle `FirebaseAuth.getInstance().currentUser?.delete()` with Google re-authentication.
 *
 * When `app/google-services.json` is not present at build time, [ensureFirebaseInitialized] still
 * initializes [FirebaseApp] using the `agrovision-agritech-26180` project config in [BuildConfig].
 */
object GoogleFirebaseAuthHelper {

    fun ensureFirebaseInitialized(context: Context): FirebaseApp {
        val appCtx = context.applicationContext
        FirebaseApp.getApps(appCtx).firstOrNull()?.let { return it }
        val options = FirebaseOptions.Builder()
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setApplicationId(BuildConfig.FIREBASE_APP_ID)
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
            .setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
            .build()
        return FirebaseApp.initializeApp(appCtx, options)
    }

    private tailrec fun Context.findActivityContext(): Context = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivityContext()
        else -> this
    }

    @SuppressLint("DiscouragedApi")
    fun resolveWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId != 0) {
            val fromJson = context.getString(resId).trim()
            if (fromJson.isNotEmpty()) return fromJson
        }
        return BuildConfig.FIREBASE_WEB_CLIENT_ID
    }

    private suspend fun requestGoogleIdToken(context: Context): String {
        val activityContext = context.findActivityContext()
        val credentialManager = CredentialManager.create(activityContext)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(resolveWebClientId(activityContext))
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val response = try {
            credentialManager.getCredential(
                request = request,
                context = activityContext,
            )
        } catch (cancelEx: GetCredentialCancellationException) {
            throw cancelEx
        } catch (noCred: NoCredentialException) {
            throw IllegalStateException(
                "No Google Sign-In credential returned. Sign into a Google account on this device, register com.agrovision.app + debug SHA-1 in Firebase Console (agrovision-agritech-26180), and add app/google-services.json.",
                noCred,
            )
        } catch (credEx: GetCredentialException) {
            val detail = credEx.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: credEx.javaClass.simpleName
            throw IllegalStateException(
                "Google Sign-In failed ($detail). Register com.agrovision.app + debug SHA-1 in Firebase Console (agrovision-agritech-26180) and place google-services.json in app/.",
                credEx,
            )
        }

        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            return googleCred.idToken
        }
        throw IllegalStateException("Unexpected credential type returned by Credential Manager.")
    }

    /**
     * Prompts Google account selection via Credential Manager, signs in to Firebase Auth,
     * and returns the Firebase ID Token JWT required by `POST /api/auth/google`.
     */
    suspend fun signInAndFetchFirebaseIdToken(context: Context): String {
        ensureFirebaseInitialized(context)
        val googleIdToken = requestGoogleIdToken(context)
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
        val authResult = FirebaseAuth.getInstance()
            .signInWithCredential(firebaseCred)
            .await()

        return authResult.user
            ?.getIdToken(true)
            ?.await()
            ?.token
            ?: throw IllegalStateException("Failed to retrieve Firebase ID token after Google sign-in.")
    }

    /**
     * Deletes the currently signed-in Firebase user if present.
     * Signals [FirebaseDeleteResult.RequiresRecentLogin] when Firebase requires fresh credentials.
     */
    suspend fun deleteCurrentFirebaseUser(): FirebaseDeleteResult {
        val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
            ?: return FirebaseDeleteResult.NotSignedIn
        val user = auth.currentUser ?: return FirebaseDeleteResult.NotSignedIn
        return try {
            user.delete().await()
            FirebaseDeleteResult.Deleted
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            FirebaseDeleteResult.RequiresRecentLogin
        }
    }

    /**
     * Prompts Google re-authentication via Credential Manager and retries `currentUser.delete()`.
     */
    suspend fun reauthenticateWithGoogleAndDelete(context: Context) {
        ensureFirebaseInitialized(context)
        val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull() ?: return
        val user = auth.currentUser ?: return
        val googleIdToken = requestGoogleIdToken(context)
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
        user.reauthenticate(firebaseCred).await()
        runCatching { FirebaseAuth.getInstance().currentUser?.delete()?.await() }
    }

    suspend fun signOut(context: Context) {
        runCatching { FirebaseAuth.getInstance().signOut() }
        runCatching {
            CredentialManager.create(context.findActivityContext())
                .clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
