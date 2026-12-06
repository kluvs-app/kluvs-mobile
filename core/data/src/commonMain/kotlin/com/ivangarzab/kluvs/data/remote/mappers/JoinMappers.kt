package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.ClubPreviewBookDto
import com.ivangarzab.kluvs.api.models.ClubPreviewDto
import com.ivangarzab.kluvs.model.InviteBook
import com.ivangarzab.kluvs.model.InvitePreview
import com.ivangarzab.kluvs.network.utils.parseDateOnlyString

/**
 * Maps a [ClubPreviewDto] (`GET /join`) to an [InvitePreview] domain model.
 *
 * Dates that can't be parsed map to null rather than failing the whole preview.
 */
fun ClubPreviewDto.toInvitePreview(): InvitePreview {
    return InvitePreview(
        id = id,
        name = name,
        memberCount = memberCount,
        memberInitials = membersPreview.map { it.initials },
        currentBook = currentBook?.toInviteBook(),
        nextDiscussionAt = nextDiscussionAt.parseDateStringOrNull(),
        foundedYear = parseDateOnlyString(foundedDate)?.year
    )
}

/** A blank author maps to null, so the author line is left out. */
private fun ClubPreviewBookDto.toInviteBook(): InviteBook = InviteBook(
    title = title,
    author = author.takeIf { it.isNotBlank() },
    imageUrl = imageUrl
)
