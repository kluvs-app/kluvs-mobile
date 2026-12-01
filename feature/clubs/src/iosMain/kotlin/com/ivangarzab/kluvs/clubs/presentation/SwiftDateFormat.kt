package com.ivangarzab.kluvs.clubs.presentation

import kotlinx.datetime.LocalDateTime

/**
 * A date as the Swift side's fixed `yyyy-MM-dd'T'HH:mm:ss` parser reads it ("2099-03-01T19:00:00").
 * [LocalDateTime.toString] drops zero seconds ("2099-03-01T19:00"), which that parser rejects.
 */
internal fun LocalDateTime.toSwiftIsoString(): String =
    "${date}T${hour.pad()}:${minute.pad()}:${second.pad()}"

private fun Int.pad(): String = toString().padStart(2, '0')
