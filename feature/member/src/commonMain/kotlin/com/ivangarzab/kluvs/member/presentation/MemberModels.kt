package com.ivangarzab.kluvs.member.presentation

import com.ivangarzab.kluvs.model.ClubReading
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.presentation.progress.OwnProgressInfo
import com.ivangarzab.kluvs.presentation.progress.toOwnProgressInfo
import kotlinx.datetime.LocalDate

/**
 * UI model for current user's profile displayed in MeScreen header.
 */
data class UserProfile(
    val memberId: String,
    val name: String,
    val handle: String?,
    /** The year the member joined. */
    val joinYear: Int?,
    val avatarUrl: String?
)

/**
 * UI model for user statistics displayed in MeScreen StatisticsSection.
 *
 * Aggregates user metrics across all clubs.
 */
data class UserStatistics(
    val clubsCount: Int,
    val booksRead: Int
)

/**
 * UI model for a row in MeScreen's "On Your Shelf" section: the active-session
 * book for one of the member's clubs, with their own reading progress.
 *
 * Mirrors web's ProfilePage `ShelfRow`.
 */
data class ShelfItem(
    val sessionId: String,
    val bookId: String,
    val bookTitle: String,
    val bookAuthor: String,
    val bookCoverUrl: String?,
    val bookPageCount: Int?,
    val clubId: String,
    val clubName: String,
    val nextDiscussionDate: LocalDate?,
    val ownProgress: OwnProgressInfo?
)

/**
 * UI model for the nearest upcoming discussion across all of the member's
 * clubs, shown in MeScreen's "Up Next" section. Tapping it opens the
 * discussion's own screen by [discussionId]; [clubId] is its club, the discussion's parent
 * screen.
 */
data class UpNextItem(
    val discussionId: String,
    val clubId: String,
    val title: String,
    val clubName: String,
    val location: String?,
    val date: LocalDate
)

/**
 * Builds the Me screen header's [UserProfile].
 *
 * @param avatarUrl Resolves the member's stored avatar path into a loadable URL
 */
fun Member.toUserProfile(avatarUrl: (String?) -> String?): UserProfile = UserProfile(
    memberId = id,
    name = name,
    handle = handle,
    joinYear = createdAt?.year,
    avatarUrl = avatarUrl(avatarPath)
)

/** Builds the StatisticsSection's [UserStatistics]. */
fun Member.toUserStatistics(): UserStatistics = UserStatistics(
    clubsCount = clubs?.size ?: 0,
    booksRead = booksRead
)

/** Builds an "On Your Shelf" row. */
fun ClubReading.toShelfItem(): ShelfItem = ShelfItem(
    sessionId = session.id,
    bookId = session.book.id,
    bookTitle = session.book.title,
    bookAuthor = session.book.author,
    bookCoverUrl = session.book.imageUrl,
    bookPageCount = session.book.pageCount,
    clubId = club.id,
    clubName = club.name,
    nextDiscussionDate = nextDiscussion?.date?.date,
    ownProgress = ownProgress?.toOwnProgressInfo(session.book.pageCount)
)

/** Builds the "Up Next" item from the reading's next discussion; null when it has none. */
fun ClubReading.toUpNextItem(): UpNextItem? = nextDiscussion?.let { discussion ->
    UpNextItem(
        discussionId = discussion.id,
        clubId = club.id,
        title = discussion.title,
        clubName = club.name,
        location = discussion.location,
        date = discussion.date.date
    )
}
