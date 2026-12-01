package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DiscussionDetailDto
import com.ivangarzab.kluvs.api.models.DiscussionDto
import com.ivangarzab.kluvs.api.models.SessionDiscussionInputDto
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.Role

/**
 * Maps a [com.ivangarzab.kluvs.api.models.DiscussionDto] from the API to a [Discussion] domain model.
 */
fun DiscussionDto.toDomain(): Discussion {
    return Discussion(
        id = id,
        sessionId = sessionId,
        title = title,
        date = scheduledAt.parseDateString(),
        location = location
    )
}

/**
 * Maps a [com.ivangarzab.kluvs.api.models.DiscussionDetailDto] from the API to a
 * [DiscussionDetail] domain model.
 */
fun DiscussionDetailDto.toDomain(): DiscussionDetail {
    return DiscussionDetail(
        discussion = Discussion(
            id = id,
            sessionId = sessionId,
            title = title,
            date = scheduledAt.parseDateString(),
            location = location
        ),
        clubId = clubId,
        book = book.toDomain(),
        myRole = when (myRole) {
            DiscussionDetailDto.MyRole.owner -> Role.OWNER
            DiscussionDetailDto.MyRole.admin -> Role.ADMIN
            DiscussionDetailDto.MyRole.member -> Role.MEMBER
            // Least privilege: never show admin actions for a role we can't read.
            DiscussionDetailDto.MyRole.unknown_default_open_api -> {
                Bark.w("Unknown club role from API; falling back to MEMBER (Discussion ID: $id)")
                Role.MEMBER
            }
        },
        attendance = attendance.toDomain(),
        myNote = myNote?.toDomain()
    )
}

/**
 * Maps a [Discussion] domain model to a [SessionDiscussionInputDto] request payload.
 */
fun Discussion.toDto(): SessionDiscussionInputDto = SessionDiscussionInputDto(
    title = title,
    scheduledAt = date.toString(),
    location = location
)
