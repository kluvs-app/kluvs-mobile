package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.join.domain.InviteLinkToken
import com.ivangarzab.kluvs.shared.BuildKonfig

/**
 * Single source of truth for club invite links — both building them for the share sheet and
 * parsing them back out of an incoming deep link.
 *
 * Keeping both directions here is deliberate: before this existed, Android and iOS each
 * hardcoded their own copy of the web origin, and both had drifted to `https://kluvs.com`
 * (the marketing domain, which has no `/join/:token` route) while the web app itself shared
 * `app.kluvs.com` links. A shared builder makes that class of drift impossible.
 */
object InviteLink {

    private const val JOIN_PATH = "/join/"

    /** Shareable invite URL for [token], pointing at the origin this build was flavored for. */
    fun build(token: String): String = "${BuildKonfig.WEB_APP_URL}$JOIN_PATH$token"

    /**
     * Extracts the invite token from [url], or null when it isn't a Kluvs invite link. The
     * parsing itself lives in [InviteLinkToken] (`:feature:join`), so the Join screen's code
     * field reads links exactly as deep links are read.
     */
    fun parseToken(url: String): String? = InviteLinkToken.parse(url)
}
