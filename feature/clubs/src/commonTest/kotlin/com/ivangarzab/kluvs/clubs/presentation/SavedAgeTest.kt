package com.ivangarzab.kluvs.clubs.presentation

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class SavedAgeTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime(year, month, day, hour, minute).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()

    private val now = millis(2026, 6, 15, 20)

    @Test
    fun `under a minute is just now`() {
        assertEquals(SavedAge.JustNow, savedAge(now, now))
        assertEquals(SavedAge.JustNow, savedAge(now - 59_999, now))
    }

    @Test
    fun `a clock slightly behind the server is just now`() {
        assertEquals(SavedAge.JustNow, savedAge(now + 5_000, now))
    }

    @Test
    fun `under an hour counts whole minutes`() {
        assertEquals(SavedAge.Minutes(1), savedAge(now - 60_000, now))
        assertEquals(SavedAge.Minutes(59), savedAge(now - 59 * 60_000, now))
    }

    @Test
    fun `earlier today counts whole hours`() {
        assertEquals(SavedAge.Hours(1), savedAge(now - 60 * 60_000, now))
        assertEquals(SavedAge.Hours(19), savedAge(millis(2026, 6, 15, 0, 30), now))
    }

    @Test
    fun `the calendar day before is yesterday`() {
        assertEquals(SavedAge.Yesterday, savedAge(millis(2026, 6, 14, 23), now))
        assertEquals(SavedAge.Yesterday, savedAge(millis(2026, 6, 14, 1), now))
    }

    @Test
    fun `before yesterday is the date and whether it is this year`() {
        assertEquals(SavedAge.OnDate(LocalDate(2026, 6, 13), isThisYear = true), savedAge(millis(2026, 6, 13, 12), now))
        assertEquals(SavedAge.OnDate(LocalDate(2025, 12, 4), isThisYear = false), savedAge(millis(2025, 12, 4, 12), now))
    }
}
