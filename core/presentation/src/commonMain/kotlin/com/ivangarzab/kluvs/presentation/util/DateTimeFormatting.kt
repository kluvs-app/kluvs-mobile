package com.ivangarzab.kluvs.presentation.util

import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month

/**
 * Formats this date/time as display text, consistently across the app.
 *
 * Examples:
 * - FULL: "February 12, 2025 at 7:00 PM"
 * - DATE_ONLY: "February 12, 2025"
 * - TIME_ONLY: "7:00 PM"
 * - YEAR_ONLY: "2026"
 *
 * @see DateTimeFormat for the available formats
 */
fun LocalDateTime.toDisplayText(format: DateTimeFormat): String = when (format) {
    DateTimeFormat.FULL -> "${monthName(date.month)} ${date.day}, ${date.year} at ${time.toDisplayTime()}"
    DateTimeFormat.DATE_ONLY -> "${monthName(date.month)} ${date.day}, ${date.year}"
    DateTimeFormat.TIME_ONLY -> time.toDisplayTime()
    DateTimeFormat.YEAR_ONLY -> date.year.toString()
}

/** 12-hour time with AM/PM, e.g. "7:00 PM". */
private fun LocalTime.toDisplayTime(): String {
    val displayHour = if (hour == 0 || hour == 12) 12 else hour % 12
    val displayMinute = minute.toString().padStart(2, '0')
    val amPm = if (hour < 12) "AM" else "PM"
    return "$displayHour:$displayMinute $amPm"
}

/** Full month name, e.g. "January". */
private fun monthName(month: Month): String = when (month) {
    Month.JANUARY -> "January"
    Month.FEBRUARY -> "February"
    Month.MARCH -> "March"
    Month.APRIL -> "April"
    Month.MAY -> "May"
    Month.JUNE -> "June"
    Month.JULY -> "July"
    Month.AUGUST -> "August"
    Month.SEPTEMBER -> "September"
    Month.OCTOBER -> "October"
    Month.NOVEMBER -> "November"
    Month.DECEMBER -> "December"
}
