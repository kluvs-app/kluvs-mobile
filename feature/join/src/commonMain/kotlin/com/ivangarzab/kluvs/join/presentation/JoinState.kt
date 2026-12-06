package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.model.InvitePreview

/**
 * UI state for the Join screen (design-system/docs/screens/join.md).
 *
 * How to render it, top to bottom:
 * - [invitation] is [InvitationStatus.Invalid]: only the full-screen "This invite doesn't open."
 *   state with "Try another code" (`onTryAnotherCode()`). No field, no code line, no Join.
 * - [showsCodeField] (phase 1): the code field holding [codeInput], with [codeError] as its
 *   inline error, enabled per [isCodeFieldEnabled].
 * - [showsCodeLine] (phase 2, not opened from a link, not joining): `ic_link`, [shortCode], and
 *   "Change" (`onChangeCode()`).
 * - The space below shows [invitation]: nothing ([InvitationStatus.Idle]), the spinner
 *   ([InvitationStatus.Loading]), the invitation ([InvitationStatus.Loaded]) or the section
 *   error with Retry ([InvitationStatus.CouldNotLoad], `onRetry()`).
 * - Join, pinned to the bottom: [joinLabel], enabled per [canJoin].
 *
 * Join outcomes are screen effects, not state: a failure sends an error snackbar, a success sends
 * "Welcome to {club}" and opens the club.
 */
data class JoinState(
    /** Phase 1 (entering a code) or phase 2 (the invitation). */
    val phase: JoinPhase = JoinPhase.CODE_ENTRY,
    /** The code field's text, as typed or pasted. */
    val codeInput: String = "",
    /** The code field's inline error: set when [codeInput] can't be a code. No request is made. */
    val codeError: String? = null,
    /** The invite token being previewed or joined; null until the field holds a valid code. */
    val token: String? = null,
    /** Opened from an invite link: phase 1 is skipped and there's no code line. */
    val openedFromLink: Boolean = false,
    val isAuthenticated: Boolean = false,
    val invitation: InvitationStatus = InvitationStatus.Idle,
    val isJoining: Boolean = false
) {
    /** Phase 1's code field shows. */
    val showsCodeField: Boolean
        get() = phase == JoinPhase.CODE_ENTRY && invitation !is InvitationStatus.Invalid

    /** The code field takes input: it's disabled while the preview loads. */
    val isCodeFieldEnabled: Boolean get() = invitation !is InvitationStatus.Loading

    /** Phase 2's code line shows: not when opened from a link, and hidden while joining. */
    val showsCodeLine: Boolean
        get() = phase == JoinPhase.INVITATION && !openedFromLink && !isJoining &&
            invitation !is InvitationStatus.Invalid && token != null

    /**
     * [token] shortened in the middle for the code line: its first 8 and last 4 characters around
     * an ellipsis, e.g. "9f8c1e2a…eeff". A token short enough to show whole is left as is.
     */
    val shortCode: String?
        get() = token?.let { if (it.length <= 13) it else "${it.take(8)}…${it.takeLast(4)}" }

    /** Join shows (everywhere but the invalid-invite state). */
    val showsJoin: Boolean get() = invitation !is InvitationStatus.Invalid

    /** Join can be tapped: a preview is loaded and no join is running. */
    val canJoin: Boolean get() = invitation is InvitationStatus.Loaded && !isJoining

    /** "Join", or "Joining…" while a join runs. */
    val joinLabel: String get() = if (isJoining) "Joining…" else "Join"
}

/** The Join screen's two phases. */
enum class JoinPhase {
    /** Phase 1: the code field. Skipped when opened from a link. */
    CODE_ENTRY,

    /** Phase 2: the code line and the invitation (or its loading or error state). */
    INVITATION
}

/** Where the invitation below the field or code line stands. */
sealed class InvitationStatus {
    /** Nothing to show yet: no valid code. */
    data object Idle : InvitationStatus()

    /** The preview is loading: the spinner, centered where the invitation will be. */
    data object Loading : InvitationStatus()

    /**
     * The invitation. [nextDiscussion] is the card's discussion line, null when there's no
     * upcoming discussion (or no current book).
     */
    data class Loaded(
        val preview: InvitePreview,
        val nextDiscussion: NextDiscussionText?
    ) : InvitationStatus() {
        /**
         * The Caption under the member row: "12 members" ("1 member"), then " · since 2019" when
         * the club's founding (or creation) year is known.
         */
        val countLine: String
            get() {
                val count = if (preview.memberCount == 1) "1 member" else "${preview.memberCount} members"
                return preview.foundedYear?.let { "$count · since $it" } ?: count
            }
    }

    /** The invite doesn't work (wrong, expired or used up): the full-screen state. */
    data object Invalid : InvitationStatus()

    /** The preview couldn't load (connection or server): the section error with Retry. */
    data object CouldNotLoad : InvitationStatus()
}

/** The next-discussion line of the Now reading card: [dateTime] in Label, [hint] under it in Caption. */
data class NextDiscussionText(
    /** "Today at 7:00 PM", "Tomorrow at 7:00 PM", or "December 10, 2026 at 7:00 PM". */
    val dateTime: String,
    /** "Next discussion" within a day, otherwise "Next discussion · in 5 days". */
    val hint: String
)
