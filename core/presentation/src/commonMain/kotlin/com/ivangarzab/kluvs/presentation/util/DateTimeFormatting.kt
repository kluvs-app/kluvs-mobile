package com.ivangarzab.kluvs.presentation.util

import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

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
    DateTimeFormat.FULL -> "${monthName(date.monthNumber)} ${date.dayOfMonth}, ${date.year} at ${time.toDisplayTime()}"
    DateTimeFormat.DATE_ONLY -> "${monthName(date.monthNumber)} ${date.dayOfMonth}, ${date.year}"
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

/** Full month name for a month number (1 = January, 12 = December). */
private fun monthName(monthNumber: Int): String = when (monthNumber) {
    1 -> "January"
    2 -> "February"
    3 -> "March"
    4 -> "April"
    5 -> "May"
    6 -> "June"
    7 -> "July"
    8 -> "August"
    9 -> "September"
    10 -> "October"
    11 -> "November"
    12 -> "December"
    else -> "Unknown"
}
