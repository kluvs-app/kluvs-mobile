package com.ivangarzab.kluvs.auth.remote

import io.github.jan.supabase.auth.user.Identity
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession

/**
 * Service for interacting with Supabase Auth.
 *
 * This is a thin wrapper around Supabase's GoTrue client that provides
 * auth operations. The repository layer will handle mapping to domain models
 * and managing secure storage.
 */
interface AuthService {

    /**
     * Signs up a new user with email and password.
     *
     * @param email User's email address
     * @param password User's password
     * @return UserSession containing access/refresh tokens and user info
     * @throws Exception if sign up fails (e.g., email already exists, weak password)
     */
    suspend fun signUpWithEmail(email: String, password: String): UserSession

    /**
     * Signs in an existing user with email and password.
     *
     * @param email User's email address
     * @param password User's password
     * @return [UserSession] containing access/refresh tokens and user info
     * @throws Exception if sign in fails (e.g., invalid credentials)
     */
    suspend fun signInWithEmail(email: String, password: String): UserSession

    /**
     * Initiates OAuth sign-in flow.
     *
     * For web-based OAuth (Discord, Google on Android without SDK), this returns
     * a URL that the app should open in a browser. The browser will redirect back
     * to the app via deep link with the auth code.
     *
     * @param provider OAuth provider (discord, google, apple)
     * @return OAuth URL to open in browser
     */
    suspend fun getOAuthUrl(provider: String): String

    /**
     * Completes OAuth sign-in after receiving callback from provider.
     *
     * This is called after the OAuth provider redirects back to the app.
     * The deep link will contain an auth code or token that we exchange
     * for a session.
     *
     * @param url The deep link URL received from OAuth callback
     * @return [UserSession] if OAuth was successful
     * @throws Exception if OAuth completion fails
     */
    suspend fun handleOAuthCallback(url: String): UserSession

    /**
     * Signs in with Apple using an ID token from native Apple Sign In.
     *
     * This is used on iOS where we get the identity token from
     * ASAuthorizationAppleIDCredential and send it to Supabase for verification.
     *
     * @param idToken The identity token from Apple Sign In
     * @return [UserSession] if sign in was successful
     * @throws Exception if sign in fails
     */
    suspend fun signInWithAppleIdToken(idToken: String): UserSession

    /**
     * Sends a password reset email to the given address.
     *
     * @param email User's email address
     * @throws Exception if the request fails (e.g., invalid email, rate limited)
     */
    suspend fun resetPasswordForEmail(email: String)

    /**
     * Updates the password of the currently authenticated user.
     *
     * Requires a valid active session — unlike [resetPasswordForEmail], this does not send an
     * email; it applies the change immediately using the current session's access token.
     *
     * @param newPassword The new password to set
     * @throws Exception if the update fails (e.g., weak password, no active session)
     */
    suspend fun updatePassword(newPassword: String)

    /**
     * The signed-in user's linked identities.
     *
     * @param refresh If true, reads them from the server and updates the local session's user
     *   with them; otherwise reads the local session's user, with no request
     * @throws Exception if the request fails or no user is signed in
     */
    suspend fun getIdentities(refresh: Boolean): List<Identity>

    /**
     * Generates the URL that links an OAuth provider to the signed-in user. Opened in the
     * browser, it ends at the same callback as an OAuth sign in ([handleOAuthCallback]).
     *
     * @param provider The provider name ("discord", "google", "apple")
     * @throws Exception if the URL can't be generated (e.g. manual linking is off on the server)
     */
    suspend fun getIdentityLinkUrl(provider: String): String

    /**
     * Links Apple to the signed-in user with an ID token from native Apple Sign In (iOS).
     *
     * @throws Exception if linking fails (e.g. that Apple account belongs to another user)
     */
    suspend fun linkAppleIdToken(idToken: String)

    /**
     * Unlinks the identity [identityId] from the signed-in user.
     *
     * @throws Exception if unlinking fails (e.g. it's the user's only identity)
     */
    suspend fun unlinkIdentity(identityId: String)

    /**
     * Signs out the current user.
     *
     * Invalidates the current session on the server.
     */
    suspend fun signOut()

    /**
     * Returns the session Supabase persisted for the signed-in user, waiting for Supabase to
     * finish restoring (and, if needed, refreshing) it.
     *
     * Supabase owns session persistence and token rotation. When offline, the saved session is
     * returned as-is so the user stays signed in while Supabase keeps retrying the refresh.
     *
     * @return The user's session, or null if none is saved or Supabase rejected it
     */
    suspend fun restoreSession(): UserSession?

    /**
     * Fetches the current session's user from the server, rather than the locally cached copy.
     *
     * Used to confirm the account still exists server-side.
     *
     * @return The server's [UserInfo] for the current session
     * @throws Exception if the request fails — a deleted account surfaces as an
     * [io.github.jan.supabase.auth.exception.AuthRestException] with `user_not_found`
     */
    suspend fun retrieveCurrentUser(): UserInfo
}