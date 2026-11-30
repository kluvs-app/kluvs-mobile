package com.ivangarzab.kluvs.clubs.presentation

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class SwiftDateFormatTest {

    @Test
    fun `keeps zero seconds that toString drops`() {
        assertEquals("2099-03-01T19:00:00", LocalDateTime(2099, 3, 1, 19, 0).toSwiftIsoString())
    }

    @Test
    fun `pads single-digit hours minutes and seconds`() {
        assertEquals("2099-03-01T07:05:09", LocalDateTime(2099, 3, 1, 7, 5, 9).toSwiftIsoString())
    }
}
