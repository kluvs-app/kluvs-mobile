package com.ivangarzab.kluvs.data.local.mappers

import com.ivangarzab.kluvs.data.remote.mappers.parseDateString
import com.ivangarzab.kluvs.database.entities.DiscussionDetailEntity
import com.ivangarzab.kluvs.database.entities.DiscussionEntity
import com.ivangarzab.kluvs.model.BookSummary
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Maps a [DiscussionEntity] from the local database to a [Discussion] domain model.
 */
fun DiscussionEntity.toDomain(): Discussion {
    return Discussion(
        id = id,
        sessionId = sessionId,
        title = title,
        date = date.parseDateString(),
        location = location
    )
}

/**
 * Maps a [Discussion] domain model to a [DiscussionEntity] for local database storage.
 * Sets lastFetchedAt to current time.
 */
@OptIn(ExperimentalTime::class)
fun Discussion.toEntity(): DiscussionEntity {
    return DiscussionEntity(
        id = id,
        sessionId = sessionId,
        title = title,
        date = date.toString(),
        location = location,
        lastFetchedAt = Clock.System.now().toEpochMilliseconds()
    )
}

/**
 * Maps a [DiscussionDetail] to the row that marks it cached. The roster, own status and note are
 * stored in their own tables. Sets lastFetchedAt to current time.
 */
@OptIn(ExperimentalTime::class)
fun DiscussionDetail.toDetailEntity(): DiscussionDetailEntity {
    return DiscussionDetailEntity(
        discussionId = discussion.id,
        clubId = clubId,
        sessionId = discussion.sessionId,
        title = discussion.title,
        scheduledAt = discussion.date.toString(),
        location = discussion.location,
        bookId = book.id,
        bookTitle = book.title,
        bookAuthor = book.author,
        bookPageCount = book.pageCount,
        bookImageUrl = book.imageUrl,
        myRole = myRole.name,
        totalMembers = attendance.totalMembers,
        lastFetchedAt = Clock.System.now().toEpochMilliseconds()
    )
}

/** The discussion's own fields as the detail row last saw them. */
fun DiscussionDetailEntity.toDiscussion(): Discussion {
    return Discussion(
        id = discussionId,
        sessionId = sessionId,
        title = title,
        date = scheduledAt.parseDateString(),
        location = location
    )
}

fun DiscussionDetailEntity.toBookSummary(): BookSummary {
    return BookSummary(
        id = bookId,
        title = bookTitle,
        author = bookAuthor,
        pageCount = bookPageCount,
        imageUrl = bookImageUrl
    )
}
