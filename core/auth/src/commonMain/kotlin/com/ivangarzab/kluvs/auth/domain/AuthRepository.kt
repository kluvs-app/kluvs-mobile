package com.ivangarzab.kluvs.auth.domain

import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import com.ivangarzab.kluvs.model.User
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository for managing user authentication state.
 *
 * This is the single source of truth for authentication in the app.
 * It wraps AuthService (Supabase Auth); Supabase persists the session itself.
 */
interface AuthRepository {

    /**
     * Current authenticated user.
     * Emits null when user is not authenticated.
     */
    val currentUser: StateFlow<User?>

    /**
     * Whether a user is currently authenticated.
     */
    val isAuthenticated: StateFlow<Boolean>

    /**
     * Initializes the auth repository.
     *
     * Call on app startup, or before background work, to restore the session Supabase saved and
     * set the initial auth state. Never signs the user out on failure.
     *
     * @return Result with authenticated User if session was restored, null otherwise
     */
    suspend fun initialize(): Result<User?>

    /**
     * Signs up a new user with email and password.
     *
     * On success:
     * - Updates currentUser state
     *
     * @param email User's email address
     * @param password User's password
     * @return Result with [User] if successful, or error
     */
    suspend fun signUpWithEmail(email: String, password: String): Result<User>

    /**
     * Signs in an existing user with email and password.
     *
     * On success:
     * - Updates currentUser state
     *
     * @param email User's email address
     * @param password User's password
     * @return Result with [User] if successful, or error
     */
    suspend fun signInWithEmail(email: String, password: String): Result<User>

    /**
     * Initiates OAuth sign-in flow with Discord.
     *
     * @return Result with OAuth URL to open in browser
     */
    suspend fun signInWithDiscord(): Result<String>

    /**
     * Initiates OAuth sign-in flow with Google.
     *
     * @return Result with OAuth URL to open in browser
     */
    suspend fun signInWithGoogle(): Result<String>

    /**
     * Completes OAuth sign-in after callback from provider.
     *
     * @param callbackUrl The deep link URL from OAuth provider
     * @return Result with [User] if successful, or error
     */
    suspend fun handleOAuthCallback(callbackUrl: String): Result<User>

    /**
     * Signs in with Apple using a native ID token.
     *
     * Used on iOS where we obtain the ID token from ASAuthorizationAppleIDCredential
     * and send it to Supabase for verification.
     *
     * @param idToken The identity token from Apple Sign In
     * @return Result with [User] if successful, or error
     */
    suspend fun signInWithAppleNative(idToken: String): Result<User>

    /**
     * Sends a password reset email to the given address.
     *
     * @param email User's email address
     * @return Result with success or error
     */
    suspend fun resetPasswordForEmail(email: String): Result<Unit>

    /**
     * Changes the password of the currently authenticated user.
     *
     * Applies immediately using the current session, unlike [resetPasswordForEmail] which sends
     * an email-based reset link instead.
     *
     * @param newPassword The new password to set
     * @return Result with success or error
     */
    suspend fun changePassword(newPassword: String): Result<Unit>

    /**
     * Gets the signed-in user's linked sign-in methods. Linking and unlinking in the app keep the
     * local session's copy current; [forceRefresh] also picks up changes made elsewhere (web).
     *
     * @param forceRefresh If true, reads them from the server instead of the local session
     * @return Result with the [LinkedIdentity]s, in the order the server lists them, or error
     */
    suspend fun getLinkedIdentities(forceRefresh: Boolean = false): Result<List<LinkedIdentity>>

    /**
     * Generates the URL that links [provider] to the signed-in user. Opened in the browser, it
     * ends at the OAuth callback, which [handleOAuthCallback] completes.
     *
     * @return Result with the URL, or error
     */
    suspend fun getIdentityLinkUrl(provider: AuthProvider): Result<String>

    /**
     * Links Apple to the signed-in user with an ID token from native Apple Sign In (iOS).
     *
     * @return Result with success or error
     */
    suspend fun linkAppleIdentity(idToken: String): Result<Unit>

    /**
     * Unlinks [identity] from the signed-in user.
     *
     * @return Result with success or error
     */
    suspend fun unlinkIdentity(identity: LinkedIdentity): Result<Unit>

    /**
     * Signs out the current user.
     *
     * - Clears session on server
     * - Removes stored session data
     * - Updates currentUser to null
     *
     * @return Result with success or error
     */
    suspend fun signOut(): Result<Unit>

    /**
     * Asks the server whether the signed-in user's account still exists.
     *
     * Does not change local auth state — callers decide what to do with the answer.
     *
     * @return Result with true if the server returns the user, false if the server reports the
     * account no longer exists, or failure if that can't be determined (e.g. no connection)
     */
    suspend fun currentUserExists(): Result<Boolean>
}