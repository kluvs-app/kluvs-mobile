package com.ivangarzab.kluvs.notifications.data.remote

import com.ivangarzab.kluvs.api.models.NotificationPreferencesDto
import com.ivangarzab.kluvs.api.models.NotificationPreferencesUpdateDto
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.NotificationPreferences
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationPreferencesRemoteDataSourceTest {

    private lateinit var service: NotificationPreferencesService
    private lateinit var dataSource: NotificationPreferencesRemoteDataSource

    private val dto = NotificationPreferencesDto(
        discussionReminders = false,
        newDiscussion = true,
        newDiscussionPost = false,
        sessionStarted = false,
        memberJoined = true
    )
    private val preferences = NotificationPreferences(
        discussionReminders = false,
        newDiscussion = true,
        newDiscussionPost = false,
        sessionStarted = false,
        memberJoined = true
    )

    @BeforeTest
    fun setup() {
        service = mock<NotificationPreferencesService>()
        dataSource = NotificationPreferencesRemoteDataSourceImpl(service)
    }

    @Test
    fun `getPreferences maps every field`() = runTest {
        everySuspend { service.get() } returns dto

        assertEquals(preferences, dataSource.getPreferences().getOrNull())
    }

    @Test
    fun `getPreferences classifies a failure as an AppError`() = runTest {
        everySuspend { service.get() } throws AppError.Unauthorized

        assertEquals(AppError.Unauthorized, dataSource.getPreferences().exceptionOrNull())
    }

    @Test
    fun `updatePreferences sends every field and maps the response`() = runTest {
        everySuspend {
            service.update(
                NotificationPreferencesUpdateDto(
                    discussionReminders = false,
                    newDiscussion = true,
                    newDiscussionPost = false,
                    sessionStarted = false,
                    memberJoined = true
                )
            )
        } returns dto

        assertEquals(preferences, dataSource.updatePreferences(preferences).getOrNull())
    }

    @Test
    fun `updatePreferences classifies a failure as an AppError`() = runTest {
        everySuspend { service.update(any()) } throws
            IllegalStateException("bad body")

        assertEquals(AppError.Unknown, dataSource.updatePreferences(preferences).exceptionOrNull())
    }
}
