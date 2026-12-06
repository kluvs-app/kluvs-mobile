package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.shared.BuildKonfig

/**
 * Builds club invite links for the share sheet. Parsing them back out of an incoming deep link
 * is `ParseInviteLinkUseCase` (`:feature:join`).
 *
 * Before this existed, Android and iOS each hardcoded their own copy of the web origin, and both
 * had drifted to `https://kluvs.com` (the marketing domain, which has no `/join/:token` route)
 * while the web app itself shared `app.kluvs.com` links. A shared builder makes that class of drift impossible.
 */
object InviteLink {

    private const val JOIN_PATH = "/join/"

    /** Shareable invite URL for [token], pointing at the origin this build was flavored for. */
    fun build(token: String): String = "${BuildKonfig.WEB_APP_URL}$JOIN_PATH$token"
}
