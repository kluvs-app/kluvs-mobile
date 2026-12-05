package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.BoardFeedResponseDto
import com.ivangarzab.kluvs.api.models.BoardPostAuthorDto
import com.ivangarzab.kluvs.api.models.BoardPostDto
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostAuthor
import com.ivangarzab.kluvs.model.BoardPostKind

/**
 * Maps a [com.ivangarzab.kluvs.api.models.BoardFeedResponseDto] from the API to a
 * [BoardFeedPage] domain model, dropping entries of a kind this app version doesn't know.
 */
fun BoardFeedResponseDto.toDomain(): BoardFeedPage {
    return BoardFeedPage(
        posts = posts.mapNotNull { it.toDomain() },
        nextCursor = nextCursor,
        myReady = myReady
    )
}

/**
 * Maps a [com.ivangarzab.kluvs.api.models.BoardPostDto] from the API to a [BoardPost] domain model.
 *
 * Returns null (the entry is dropped from the Board) when its kind is unknown to this app
 * version: rendering it as a post or a Ready notice would misstate what it is.
 */
fun BoardPostDto.toDomain(): BoardPost? {
    val kind = when (kind) {
        BoardPostDto.Kind.post -> BoardPostKind.POST
        BoardPostDto.Kind.ready -> BoardPostKind.READY
        BoardPostDto.Kind.unknown_default_open_api -> {
            Bark.w("Unknown Board entry kind from API; dropping entry (ID: $id)")
            return null
        }
    }
    return BoardPost(
        id = id,
        clubId = clubId,
        discussionId = discussionId,
        kind = kind,
        content = content,
        hasSpoilers = hasSpoilers,
        author = author.toDomain(),
        createdAt = createdAt.parseDateStringOrNull(),
        editedAt = editedAt.parseDateStringOrNull()
    )
}

/**
 * Maps a [com.ivangarzab.kluvs.api.models.BoardPostAuthorDto] to a [BoardPostAuthor] domain model.
 */
fun BoardPostAuthorDto.toDomain(): BoardPostAuthor {
    return BoardPostAuthor(
        memberId = memberId.toString(),
        name = name,
        handle = handle,
        avatarPath = avatarPath
    )
}
