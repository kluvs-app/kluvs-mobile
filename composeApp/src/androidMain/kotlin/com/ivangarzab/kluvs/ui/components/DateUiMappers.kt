package com.ivangarzab.kluvs.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/** "January 5, 2027 at 7:00 PM". */
@Composable
internal fun LocalDateTime.toDateTimeText(): String =
    stringResource(R.string.date_at_time_x, date.toDateText(), time.toTimeText())

/** "7:00 PM", or "19:00" when the phone uses a 24-hour clock. */
@Composable
internal fun LocalTime.toTimeText(): String = toTimeText(is24Hour = DateFormat.is24HourFormat(LocalContext.current))

internal fun LocalTime.toTimeText(is24Hour: Boolean, locale: Locale = Locale.getDefault()): String =
    utcCalendar(1970, 0, 1, hour, minute).time.format(if (is24Hour) "Hm" else "hm", locale)

/** "January 5, 2027", or the parts of the date named by [skeleton], in the phone's language. */
internal fun LocalDate.toDateText(skeleton: String = "yMMMMd", locale: Locale = Locale.getDefault()): String =
    utcCalendar(year, month.ordinal, day).time.format(skeleton, locale)

// Built and formatted in UTC, so a time the phone's own time zone skips can't shift
private val utc = TimeZone.getTimeZone("UTC")

private fun utcCalendar(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0) =
    GregorianCalendar(utc).apply {
        clear()
        set(year, month, day, hour, minute)
    }

private fun Date.format(skeleton: String, locale: Locale): String =
    SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        .apply { timeZone = utc }
        .format(this)
