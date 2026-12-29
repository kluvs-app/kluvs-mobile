package com.ivangarzab.kluvs.ui.components

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ivangarzab.kluvs.R
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale
import java.util.TimeZone

/** Instrumented, because the date patterns come from Android's own locale data. */
@RunWith(AndroidJUnit4::class)
class DateUiMappersTest {

    private val date = LocalDate(2026, 1, 5)
    private val originalTimeZone = TimeZone.getDefault()

    @After
    fun tearDown() = TimeZone.setDefault(originalTimeZone)

    @Test
    fun usEnglishDates() {
        assertEquals("January 5, 2026", date.toDateText(locale = Locale.US))
        assertEquals("Jan 5, 2026", date.toDateText("yMMMd", Locale.US))
        assertEquals("Jan 5", date.toDateText("MMMd", Locale.US))
    }

    @Test
    fun datesFollowTheLanguage() {
        assertEquals("5 de enero de 2026", date.toDateText(locale = Locale.forLanguageTag("es-ES")))
        assertEquals("5. Januar 2026", date.toDateText(locale = Locale.GERMANY))
    }

    @Test
    fun timesFollowTheClock() {
        assertEquals("7:00 PM", LocalTime(19, 0).toTimeText(is24Hour = false, Locale.US))
        assertEquals("19:00", LocalTime(19, 0).toTimeText(is24Hour = true, Locale.US))
        assertEquals("12:00 AM", LocalTime(0, 0).toTimeText(is24Hour = false, Locale.US))
        assertEquals("12:00 PM", LocalTime(12, 0).toTimeText(is24Hour = false, Locale.US))
        assertEquals("9:30 AM", LocalTime(9, 30).toTimeText(is24Hour = false, Locale.US))
    }

    @Test
    fun thePhonesTimeZoneDoesNotShiftThem() {
        listOf("Pacific/Kiritimati", "Pacific/Pago_Pago", "America/New_York").forEach { zone ->
            TimeZone.setDefault(TimeZone.getTimeZone(zone))

            assertEquals("January 5, 2026", date.toDateText(locale = Locale.US))
            assertEquals("2:30 AM", LocalTime(2, 30).toTimeText(is24Hour = false, Locale.US))
        }
    }

    @Test
    fun copyJoinsTheValues() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        assertEquals("January 5, 2026 at 7:00 PM", context.getString(R.string.date_at_time_x, "January 5, 2026", "7:00 PM"))
        assertEquals("380 BCE", context.getString(R.string.book_year_bce_x, "380"))
    }
}
