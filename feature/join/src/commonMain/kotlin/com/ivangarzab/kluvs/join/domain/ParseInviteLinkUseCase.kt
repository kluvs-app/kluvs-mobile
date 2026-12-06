package com.ivangarzab.kluvs.join.domain

/**
 * Takes the invite token out of a Kluvs invite link. The one parser for invite links: the
 * deep-link entry (`PendingJoinCoordinator`) uses it, and the Join screen's code field through
 * [ParseInviteCodeUseCase]. Building links stays in `InviteLink` (`:shared`), since it needs the
 * build flavor's web origin.
 */
class ParseInviteLinkUseCase {

    /**
     * Only `https` is accepted, matching the Android intent filter and the iOS associated
     * domain: an App Link that verified over anything else did not come from us.
     *
     * @return The invite token in [url], or null when it isn't a Kluvs invite link.
     */
    operator fun invoke(url: String): String? {
        val afterScheme = url.trim()
            .takeIf { it.startsWith(SCHEME, ignoreCase = true) }
            ?.drop(SCHEME.length)
            ?: return null

        val pathStart = afterScheme.indexOf('/').takeIf { it >= 0 } ?: return null

        // Drop any :port before comparing, and normalize case: hosts are case-insensitive.
        val host = afterScheme.substring(0, pathStart).substringBefore(':').lowercase()
        if (host !in KNOWN_HOSTS) return null

        val path = afterScheme.substring(pathStart).substringBefore('#').substringBefore('?')
        if (!path.startsWith(JOIN_PATH)) return null

        val token = path.drop(JOIN_PATH.length).trimEnd('/')
        return token.takeIf { it.isNotEmpty() && !it.contains('/') }
    }

    private companion object {
        const val SCHEME = "https://"
        const val JOIN_PATH = "/join/"

        /**
         * Every origin whose invite links this app will accept, regardless of the flavor it was
         * built with. `InviteLink.build` emits only the current flavor's origin, but parsing stays
         * permissive: the Android `applicationId` and iOS bundle ID are identical across
         * environments, so one install can legitimately be handed a link from either origin, and
         * quietly failing to parse a valid link is worse than joining via the other environment's
         * web app.
         */
        val KNOWN_HOSTS = setOf("app.kluvs.com", "app.kluvs.xyz")
    }
}
