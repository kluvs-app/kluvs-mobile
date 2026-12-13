package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.database.dao.BookDao
import com.ivangarzab.kluvs.database.dao.BookEnrichmentDao
import com.ivangarzab.kluvs.database.dao.ClubDao
import com.ivangarzab.kluvs.database.dao.DiscussionAttendanceDao
import com.ivangarzab.kluvs.database.dao.DiscussionDao
import com.ivangarzab.kluvs.database.dao.DiscussionDetailDao
import com.ivangarzab.kluvs.database.dao.DiscussionNoteDao
import com.ivangarzab.kluvs.database.dao.LikeDao
import com.ivangarzab.kluvs.database.dao.MemberDao
import com.ivangarzab.kluvs.database.dao.ProgressDao
import com.ivangarzab.kluvs.database.dao.ServerDao
import com.ivangarzab.kluvs.database.dao.SessionDao
import com.ivangarzab.kluvs.database.dao.ShelfDao
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock

/**
 * A database whose DAOs accept every call, for SignOutUseCase, which clears every DAO on
 * sign-out (see SignOutUseCaseTest).
 */
internal fun mockDatabaseForSignOut(): KluvsDatabase {
    val database = mock<KluvsDatabase>()
    every { database.clubDao() } returns mock<ClubDao>(MockMode.autoUnit)
    every { database.serverDao() } returns mock<ServerDao>(MockMode.autoUnit)
    every { database.memberDao() } returns mock<MemberDao>(MockMode.autoUnit)
    every { database.sessionDao() } returns mock<SessionDao>(MockMode.autoUnit)
    every { database.bookDao() } returns mock<BookDao>(MockMode.autoUnit)
    every { database.bookEnrichmentDao() } returns mock<BookEnrichmentDao>(MockMode.autoUnit)
    every { database.discussionDao() } returns mock<DiscussionDao>(MockMode.autoUnit)
    every { database.shelfDao() } returns mock<ShelfDao>(MockMode.autoUnit)
    every { database.likeDao() } returns mock<LikeDao>(MockMode.autoUnit)
    every { database.progressDao() } returns mock<ProgressDao>(MockMode.autoUnit)
    every { database.discussionNoteDao() } returns mock<DiscussionNoteDao>(MockMode.autoUnit)
    every { database.discussionAttendanceDao() } returns mock<DiscussionAttendanceDao>(MockMode.autoUnit)
    every { database.discussionDetailDao() } returns mock<DiscussionDetailDao>(MockMode.autoUnit)
    return database
}
