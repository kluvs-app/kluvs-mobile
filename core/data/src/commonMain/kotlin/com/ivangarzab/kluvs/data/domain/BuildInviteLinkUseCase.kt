package com.ivangarzab.kluvs.data.domain

/**
 * Builds a club's shareable invite link. The one builder for invite links; reading them back is
 * [ParseInviteLinkUseCase].
 *
 * @param webAppUrl Origin of the web app for this build's flavor
 */
class BuildInviteLinkUseCase(
    private val webAppUrl: String
) {

    operator fun invoke(token: String): String = "$webAppUrl/join/$token"
}
