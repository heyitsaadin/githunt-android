package com.githunt.android.data.auth

import com.githunt.android.data.net.ApiResult
import com.githunt.android.data.net.SessionCookieJar
import com.githunt.android.data.net.apiCall
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

/** What we learned when the app opened and asked "am I still signed in?" */
sealed interface SessionCheck {
    data class SignedIn(val user: User) : SessionCheck
    data object SignedOut : SessionCheck

    /** The server could not answer (cold start, no network). The person is NOT signed out. */
    data class Unavailable(val message: String) : SessionCheck
}

class AuthRepository(
    private val api: AuthApi,
    private val cookieJar: SessionCookieJar,
    private val json: Json,
    /** Server-side cleanup that needs the session (best effort, time-limited). */
    private val beforeLogout: suspend () -> Unit = {},
    /** Local cleanup. Always runs, even when the server calls fail or time out. */
    private val afterLogout: () -> Unit = {},
) {

    suspend fun login(username: String, password: String): ApiResult<User> =
        apiCall(json) { api.login(LoginRequest(username.trim().lowercase(), password)) }.toUserWithProfile(api, json)

    suspend fun signup(username: String, email: String, password: String): ApiResult<User> =
        apiCall(json) {
            api.signup(SignupRequest(username.trim().lowercase(), password, email.trim().lowercase()))
        }.toUserWithProfile(api, json)

    suspend fun signInWithGoogle(idToken: String): ApiResult<User> =
        apiCall(json) { api.googleSignIn(GoogleTokenRequest(idToken)) }.toUserWithProfile(api, json)

    /**
     * Called once at launch. No stored cookie means signed out with no network
     * call at all. A 503 or a network error is retried, and if it still fails we
     * report [SessionCheck.Unavailable] instead of logging the person out (the
     * server's /me route answers 503 on purpose for transient failures).
     */
    suspend fun restoreSession(): SessionCheck {
        if (!cookieJar.hasSession()) return SessionCheck.SignedOut

        var lastMessage = "Can't reach GitHunt right now."
        for (attempt in 1..3) {
            when (val result = apiCall(json) { api.me() }) {
                is ApiResult.Ok -> {
                    val user = result.value.user
                    if (user != null) return SessionCheck.SignedIn(user)
                    cookieJar.clear()
                    return SessionCheck.SignedOut
                }
                is ApiResult.Err -> {
                    if (result.kind == ApiResult.Kind.Unauthorized) {
                        cookieJar.clear()
                        return SessionCheck.SignedOut
                    }
                    lastMessage = result.message
                }
            }
            if (attempt < 3) delay(1500)
        }
        return SessionCheck.Unavailable(lastMessage)
    }

    /** Re-reads the account (for example to see that the email got confirmed). Ok(null) means signed out. */
    suspend fun refreshUser(): ApiResult<User?> =
        when (val result = apiCall(json) { api.me() }) {
            is ApiResult.Ok -> {
                val user = result.value.user
                if (user == null) cookieJar.clear()
                ApiResult.Ok(user)
            }
            is ApiResult.Err -> {
                if (result.kind == ApiResult.Kind.Unauthorized) cookieJar.clear()
                result
            }
        }

    suspend fun resendVerification(): ApiResult<ResendResponse> =
        apiCall(json) { api.resendVerification() }

    /** Confirms the email using the token from the link the person tapped in their inbox. */
    suspend fun verifyEmail(token: String): ApiResult<VerifyEmailResponse> =
        apiCall(json) { api.verifyEmail(token) }

    /**
     * Revokes the session on the server, then forgets the cookie even if that failed.
     *
     * Both server calls are best effort and each has a short time limit, so a slow or
     * cold-starting server can't keep the person staring at a spinner. They stay in
     * order (unregister first) because the second one revokes the session the first
     * one needs. If the logout call times out, the cookie is still deleted here, so
     * the phone is signed out either way.
     */
    suspend fun logout() {
        try {
            withTimeoutOrNull(BEFORE_LOGOUT_TIMEOUT_MS) {
                try {
                    beforeLogout()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Never let this block signing out.
                }
            }
            withTimeoutOrNull(LOGOUT_CALL_TIMEOUT_MS) {
                apiCall(json) { api.logout() }
            }
        } finally {
            cookieJar.clear()
            try {
                afterLogout()
            } catch (e: Exception) {
                // Local cleanup must never stop the sign-out from finishing.
            }
        }
    }

    /** Used when the server tells us the session is gone. */
    fun forgetSession() = cookieJar.clear()
}

/** Longest we wait for "stop notifications for this phone" before signing out anyway. */
private const val BEFORE_LOGOUT_TIMEOUT_MS = 2_000L

/** Longest we wait for the server to revoke the session before signing out anyway. */
private const val LOGOUT_CALL_TIMEOUT_MS = 3_000L

/**
 * The login/signup/Google responses are intentionally small and may omit
 * profile fields such as background_url. Once the session cookie is stored,
 * read /me so the first signed-in screen gets the complete canonical user.
 * Keep the authentication response as a fallback if this extra read fails.
 */
private suspend fun ApiResult<UserEnvelope>.toUserWithProfile(api: AuthApi, json: Json): ApiResult<User> {
    val authenticated = when (this) {
        is ApiResult.Ok -> ApiResult.Ok(value.user)
        is ApiResult.Err -> return this
    }

    return when (val profile = apiCall(json) { api.me() }) {
        is ApiResult.Ok -> profile.value.user?.let { ApiResult.Ok(it) } ?: authenticated
        is ApiResult.Err -> authenticated
    }
}
