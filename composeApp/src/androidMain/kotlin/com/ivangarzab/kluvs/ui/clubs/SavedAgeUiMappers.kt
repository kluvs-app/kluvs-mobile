package com.ivangarzab.kluvs.ui.clubs

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.clubs.presentation.SavedAge
import java.text.SimpleDateFormat
import java.util.GregorianCalendar
import java.util.Locale

/** A note's age, read after "Saved · ": "just now", "5m", "Yesterday", "Dec 4". */
@Composable
internal fun SavedAge.toNoteAge(): String =
    if (this == SavedAge.JustNow) stringResource(R.string.age_just_now) else toPostTime()

/** A Board entry's time, on its own: "Just now", "5m", "3h", "Yesterday", "Dec 4, 2025". */
@Composable
internal fun SavedAge.toPostTime(): String = when (this) {
    SavedAge.JustNow -> stringResource(R.string.age_just_now_capitalized)
    is SavedAge.Minutes -> stringResource(R.string.age_minutes_x, count)
    is SavedAge.Hours -> stringResource(R.string.age_hours_x, count)
    SavedAge.Yesterday -> stringResource(R.string.age_yesterday)
    is SavedAge.OnDate -> dateText()
}

private fun SavedAge.OnDate.dateText(): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, if (isThisYear) "MMMd" else "yMMMd")
    val day = GregorianCalendar(date.year, date.month.ordinal, date.day)
    return SimpleDateFormat(pattern, locale).format(day.time)
}
