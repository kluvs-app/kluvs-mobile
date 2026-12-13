package com.ivangarzab.kluvs.join.domain

import com.ivangarzab.kluvs.data.domain.ParseInviteLinkUseCase

/**
 * Reads what the user put in the Join screen's code field: an invite code (a UUID) or an invite
 * link a code can be taken from ([ParseInviteLinkUseCase]).
 */
class ParseInviteCodeUseCase(
    private val parseInviteLink: ParseInviteLinkUseCase
) {

    /**
     * @param input The field as typed or pasted: surrounding spaces are ignored.
     * @return The invite token, or null when [input] can't be a code. A blank field is null too;
     *         callers tell it apart from a wrong one themselves.
     */
    operator fun invoke(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (UUID.matches(trimmed)) return trimmed
        return parseInviteLink(trimmed)
    }

    private companion object {
        val UUID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    }
}
