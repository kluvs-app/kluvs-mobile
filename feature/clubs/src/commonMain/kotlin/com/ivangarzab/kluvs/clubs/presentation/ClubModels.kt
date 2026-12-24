package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubMember
import com.ivangarzab.kluvs.model.ClubOverview
import com.ivangarzab.kluvs.model.JoinPolicy
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.model.SessionTimeline
import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import com.ivangarzab.kluvs.presentation.util.formatBookYear
import com.ivangarzab.kluvs.presentation.util.toDisplayText
import kotlinx.datetime.LocalDateTime

/**
 * UI model for a row in the clubs list screen (mirrors web's `/clubs` page).
 *
 * [bookTitle], [memberAvatarUrls], and [memberCount] are enriched via a per-club
 * detail fetch (mirroring web's `ClubsPage` per-row enrichment) and may be absent
 * if that fetch fails — the row still renders with [name] and [role].
 */
data class ClubListItem(
    val id: String,
    val name: String,
    val role: Role? = null,
    val bookTitle: String? = null,
    val bookCoverUrl: String? = null,
    val memberAvatarUrls: List<MemberAvatarInfo> = emptyList(),
    val memberCount: Int = 0
)

/**
 * Minimal member identity needed to render an [AvatarStackMember]-equivalent row.
 * [isOwn] marks the signed-in member.
 */
data class MemberAvatarInfo(
    val memberId: String,
    val name: String,
    val avatarUrl: String?,
    val isOwn: Boolean = false
)

/**
 * UI model for club overview displayed in GeneralTab.
 *
 * Contains formatted and derived data ready for direct display.
 */
data class ClubDetails(
    val clubId: String,
    val clubName: String,
    val memberCount: Int,
    val foundedYear: String?,
    val currentBook: BookInfo?,
    val nextDiscussion: DiscussionInfo?,
    /**
     * Join policy and invite link for the share sheet. A null policy means "not loaded", never
     * "private": these fields aren't persisted to the local cache (see
     * [com.ivangarzab.kluvs.model.Club.joinPolicy]), so opening the share sheet fetches them
     * when they're missing.
     */
    val joinPolicy: JoinPolicy? = null,
    val inviteUrl: String? = null
)

/**
 * UI model for active reading session displayed in ActiveSessionTab.
 *
 * Contains the current book being read and a timeline of discussions.
 */
data class ActiveSessionDetails(
    val sessionId: String,
    val book: BookInfo,
    val dueDate: String,
    val rawDueDate: LocalDateTime?,
    val discussions: List<DiscussionTimelineItemInfo>,
    /** ID of the session's book — needed to create a progress entry against it. */
    val bookId: String = "",
    /** Per-member participation list; empty when the API response omits it. */
    val participants: List<SessionParticipantInfo> = emptyList()
)

/**
 * UI model for a member's participation in the active session.
 *
 * Powers the reading/skipping indicator in MembersTab and the
 * credited-readers preview in the end-session confirmation.
 */
data class SessionParticipantInfo(
    val memberId: String,
    val isReading: Boolean
)

/**
 * UI model for a discussion in the timeline.
 *
 * Status flags (isPast, isNext, isFuture) enable UI to render different states.
 */
data class DiscussionTimelineItemInfo(
    val id: String,
    val title: String,
    val location: String,
    val date: String,
    val rawDate: LocalDateTime,
    val isPast: Boolean,
    val isNext: Boolean
)

/**
 * UI model for book information.
 *
 * Simplified view of Book domain model with only UI-needed fields.
 */
data class BookInfo(
    val title: String,
    val author: String,
    val year: String?,
    val pageCount: Int?,
    val imageUrl: String? = null
)

/**
 * UI model for upcoming discussion information.
 *
 * Used in GeneralTab to show next scheduled discussion.
 */
data class DiscussionInfo(
    val title: String,
    val location: String,
    val formattedDate: String
)

/**
 * UI model for member displayed in MembersTab list.
 *
 * [userId] mirrors [com.ivangarzab.kluvs.model.Member.userId] and is null for a club fetched from
 * the server, so match on [memberId] to tell which row is the signed-in member's.
 */
data class MemberListItemInfo(
    val memberId: String,
    val name: String,
    val handle: String,
    val avatarUrl: String?,
    val role: Role,
    val userId: String? = null
)

/** Shown in place of a discussion's location when it has none. */
private const val NO_LOCATION = "TBD..."

/**
 * Builds a [ClubListItem] row. The club's members and active session are absent when its full
 * fetch failed; the row then shows only name and role.
 *
 * @param avatarUrl Resolves a member's stored avatar path into a loadable URL
 * @param currentMemberId The signed-in member's ID, marked [MemberAvatarInfo.isOwn]
 */
fun Club.toClubListItem(currentMemberId: String?, avatarUrl: (String?) -> String?): ClubListItem = ClubListItem(
    id = id,
    name = name,
    role = role,
    bookTitle = activeSession?.book?.title,
    bookCoverUrl = activeSession?.book?.imageUrl,
    memberAvatarUrls = members.orEmpty().map { clubMember ->
        MemberAvatarInfo(
            memberId = clubMember.member.id,
            name = clubMember.member.name,
            avatarUrl = avatarUrl(clubMember.member.avatarPath),
            isOwn = clubMember.member.id == currentMemberId
        )
    },
    memberCount = members?.size ?: 0
)

/**
 * Builds the GeneralTab's [ClubDetails].
 *
 * @param inviteUrl Turns the club's invite token into a shareable link
 */
fun ClubOverview.toClubDetails(inviteUrl: (String) -> String): ClubDetails = ClubDetails(
    clubId = club.id,
    clubName = club.name,
    memberCount = club.members?.size ?: 0,
    foundedYear = club.foundedDate?.year?.toString(),
    currentBook = club.activeSession?.book?.toBookInfo(),
    nextDiscussion = activeSession?.nextDiscussion?.let {
        DiscussionInfo(
            title = it.title,
            location = it.location ?: NO_LOCATION,
            formattedDate = it.date.toDisplayText(DateTimeFormat.FULL)
        )
    },
    joinPolicy = club.joinPolicy,
    inviteUrl = club.inviteToken?.let(inviteUrl)
)

/**
 * Builds the ActiveSessionTab's [ActiveSessionDetails], marking each discussion before the
 * next one as past. When there's no next discussion, every discussion is past.
 */
fun SessionTimeline.toActiveSessionDetails(): ActiveSessionDetails {
    val nextIndex = session.discussions.indexOfFirst { it.id == nextDiscussionId }
    return ActiveSessionDetails(
        sessionId = session.id,
        book = session.book.toBookInfo(),
        bookId = session.book.id,
        participants = session.members.map { member ->
            SessionParticipantInfo(memberId = member.memberId, isReading = member.isReading)
        },
        dueDate = session.dueDate?.toDisplayText(DateTimeFormat.DATE_ONLY) ?: "No due date",
        rawDueDate = session.dueDate,
        discussions = session.discussions.mapIndexed { index, discussion ->
            DiscussionTimelineItemInfo(
                id = discussion.id,
                title = discussion.title,
                location = discussion.location ?: NO_LOCATION,
                date = discussion.date.toDisplayText(DateTimeFormat.FULL),
                rawDate = discussion.date,
                isPast = nextIndex == -1 || index < nextIndex,
                isNext = index == nextIndex
            )
        }
    )
}

/**
 * Builds a MembersTab row.
 *
 * @param avatarUrl Resolves the member's stored avatar path into a loadable URL
 */
fun ClubMember.toMemberListItemInfo(avatarUrl: (String?) -> String?): MemberListItemInfo = MemberListItemInfo(
    memberId = member.id,
    name = member.name,
    handle = member.handle ?: "",
    avatarUrl = avatarUrl(member.avatarPath),
    role = role,
    userId = member.userId
)

private fun Book.toBookInfo(): BookInfo = BookInfo(
    title = title,
    author = author,
    year = year?.let(::formatBookYear),
    pageCount = pageCount,
    imageUrl = imageUrl
)
