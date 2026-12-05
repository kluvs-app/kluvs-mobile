package com.ivangarzab.kluvs.ui.clubs

import com.ivangarzab.kluvs.clubs.presentation.BoardAuthorInfo
import com.ivangarzab.kluvs.clubs.presentation.BoardPostInfo
import com.ivangarzab.kluvs.designsystem.components.posts.PostAuthor

// UI mappers: presentation types into the hollow Board components (:designsystem sees no domain
// types). Not the data layer's mappers, which turn DTOs into domain models.

internal fun BoardAuthorInfo.toPostAuthor(isOwn: Boolean): PostAuthor =
    PostAuthor(id = memberId, name = name, handle = handle, avatarUrl = avatarUrl, isOwn = isOwn)

internal fun BoardPostInfo.toPostAuthor(): PostAuthor = author.toPostAuthor(isOwn = isMine)
