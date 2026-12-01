package com.ivangarzab.kluvs.auth.domain

import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.bark.Bark

/**
 * Sign out the current user and clear local cached data.
 */
class SignOutUseCase(
    private val authRepository: AuthRepository,
    private val database: KluvsDatabase
) {
    suspend operator fun invoke(): Result<Unit> {
        // Sign out from auth first
        val result = authRepository.signOut()

        // Always clear the local database — AuthRepository drops the local session even when
        // the server call fails, so the user is signed out locally either way and the cache
        // must not outlive that session.
        clearLocalData()
        return result
    }

    private suspend fun clearLocalData() {
        Bark.v("Clearing local database on sign out")
        database.clubDao().deleteAll()
        database.serverDao().deleteAll()
        database.memberDao().deleteAll()
        database.memberDao().deleteAllCrossRefs()
        database.sessionDao().deleteAll()
        database.bookDao().deleteAll()
        database.bookEnrichmentDao().deleteAll()
        database.discussionDao().deleteAll()
        database.shelfDao().deleteAll()
        database.likeDao().deleteAll()
        database.progressDao().deleteAll()
        database.progressDao().deleteAllQueries()
        database.discussionNoteDao().deleteAll()
        database.discussionAttendanceDao().deleteAll()
        database.discussionDetailDao().deleteAllDetails()
        database.discussionDetailDao().deleteAllResponses()
        Bark.d("Local database cleared")
    }
}