package com.ivangarzab.kluvs.model

/**
 * One way the signed-in member can sign in, linked to their account.
 *
 * @property identityId The auth server's ID for this identity, used to unlink it
 * @property provider Which sign-in method it is
 * @property detail What the account is on that provider: an email address, or a Discord handle.
 *   Null when the provider didn't send one.
 */
data class LinkedIdentity(
    val identityId: String,
    val provider: AuthProvider,
    val detail: String?
)
