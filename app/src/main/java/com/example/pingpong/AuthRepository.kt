package com.example.pingpong

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

enum class AuthProviderKind {
    ANONYMOUS,
    GOOGLE,
    NONE
}

data class AuthState(
    val uid: String?,
    val displayName: String?,
    val email: String?,
    val provider: AuthProviderKind,
    val isSignedIn: Boolean
)

/**
 * Firebase Auth: Anonymous + Google Sign-In.
 */
class AuthRepository private constructor(
    private val context: Context
) {
    private val firebaseReady: Boolean by lazy {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun auth(): FirebaseAuth? =
        if (firebaseReady) FirebaseAuth.getInstance() else null

    fun currentUser(): FirebaseUser? = auth()?.currentUser

    fun currentState(): AuthState {
        val user = currentUser()
        if (user == null) {
            return AuthState(null, null, null, AuthProviderKind.NONE, false)
        }
        val provider = when {
            user.isAnonymous -> AuthProviderKind.ANONYMOUS
            user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } ->
                AuthProviderKind.GOOGLE
            else -> AuthProviderKind.ANONYMOUS
        }
        return AuthState(
            uid = user.uid,
            displayName = user.displayName,
            email = user.email,
            provider = provider,
            isSignedIn = !user.isAnonymous
        )
    }

    fun webClientId(): String {
        try {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) {
                val v = context.getString(resId).trim()
                if (isValidWebClientId(v)) return v
            }
        } catch (_: Exception) {
        }
        try {
            val v = context.getString(R.string.oauth_web_client_id).trim()
            if (isValidWebClientId(v)) return v
        } catch (_: Exception) {
        }
        return FALLBACK_WEB_CLIENT_ID
    }

    private fun isValidWebClientId(v: String): Boolean =
        v.isNotEmpty() &&
            v.contains("apps.googleusercontent.com") &&
            !v.contains("default_web_client")

    suspend fun ensureSignedIn(): String? {
        if (!firebaseReady) return null
        val auth = auth() ?: return null
        auth.currentUser?.uid?.let { return it }
        return try {
            auth.signInAnonymously().await().user?.uid
        } catch (_: Exception) {
            null
        }
    }

    fun googleSignInIntent(activity: Activity): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId())
            .requestEmail()
            .requestProfile()
            .build()
        val client = GoogleSignIn.getClient(activity, gso)
        // Best-effort clear previous session so the account picker shows
        try {
            client.signOut()
        } catch (_: Exception) {
        }
        return client.signInIntent
    }

    suspend fun finishGoogleSignIn(data: Intent?): Result<FirebaseUser> {
        val auth = auth() ?: return Result.failure(IllegalStateException("Firebase nicht initialisiert"))
        return try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
            val idToken = account.idToken
                ?: return Result.failure(IllegalStateException("Kein ID-Token von Google"))
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val user = auth.signInWithCredential(credential).await().user
                ?: return Result.failure(IllegalStateException("Firebase Sign-In fehlgeschlagen"))
            Result.success(user)
        } catch (e: ApiException) {
            Log.w(TAG, "GoogleSignIn ApiException ${e.statusCode}", e)
            if (e.statusCode == 12501) Result.failure(Exception("Google-Anmeldung abgebrochen."))
            else Result.failure(Exception("Google-Login fehlgeschlagen (Code ${e.statusCode})."))
        } catch (e: Exception) {
            Log.w(TAG, "GoogleSignIn failed", e)
            Result.failure(e)
        }
    }

    fun signOut() {
        try {
            auth()?.signOut()
            GoogleSignIn.getClient(
                context,
                GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
            ).signOut()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "AuthRepository"
        private const val FALLBACK_WEB_CLIENT_ID =
            "938352188782-me7au26qtu1joi69q28c29g8ieb10khh.apps.googleusercontent.com"

        @Volatile
        private var instance: AuthRepository? = null

        fun getInstance(context: Context): AuthRepository {
            return instance ?: synchronized(this) {
                instance ?: AuthRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
