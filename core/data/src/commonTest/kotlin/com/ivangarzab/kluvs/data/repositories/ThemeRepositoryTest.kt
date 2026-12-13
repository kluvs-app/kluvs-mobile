package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.storage.LocalStorage
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeRepositoryTest {

    private lateinit var localStorage: LocalStorage
    private lateinit var repository: ThemeRepositoryImpl

    @BeforeTest
    fun setup() {
        localStorage = mock<LocalStorage>()
        everySuspend { localStorage.setString(any(), any()) } returns Unit
        repository = ThemeRepositoryImpl(localStorage)
    }

    @Test
    fun `nothing stored follows the system theme`() = runTest {
        everySuspend { localStorage.getString("theme_preference") } returns null

        assertEquals(ThemePreference.SYSTEM, repository.themePreference.first())
    }

    @Test
    fun `the stored choice is read once`() = runTest {
        everySuspend { localStorage.getString("theme_preference") } returns "DARK"

        assertEquals(ThemePreference.DARK, repository.themePreference.first())
        assertEquals(ThemePreference.DARK, repository.themePreference.first())
        verifySuspend(VerifyMode.exactly(1)) { localStorage.getString("theme_preference") }
    }

    @Test
    fun `an unknown or unreadable value follows the system theme`() = runTest {
        everySuspend { localStorage.getString("theme_preference") } returns "SEPIA"
        assertEquals(ThemePreference.SYSTEM, repository.themePreference.first())

        val failing = ThemeRepositoryImpl(mock<LocalStorage> {
            everySuspend { getString(any()) } throws IllegalStateException("corrupt")
        })
        assertEquals(ThemePreference.SYSTEM, failing.themePreference.first())
    }

    @Test
    fun `a new choice is stored and emitted`() = runTest {
        everySuspend { localStorage.getString("theme_preference") } returns null

        repository.setThemePreference(ThemePreference.LIGHT)

        assertEquals(ThemePreference.LIGHT, repository.themePreference.first())
        verifySuspend { localStorage.setString("theme_preference", "LIGHT") }
    }

    @Test
    fun `a failed write still applies the choice`() = runTest {
        everySuspend { localStorage.setString(any(), any()) } throws IllegalStateException("disk full")

        repository.setThemePreference(ThemePreference.DARK)

        assertEquals(ThemePreference.DARK, repository.themePreference.first())
    }
}
