package com.ivangarzab.kluvs.navigation

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class DestinationTest {

    private val allDestinations: List<Destination> = listOf(
        Destination.ClubDetails(clubId = "c1"),
        Destination.Discussion(clubId = "c1", discussionId = "d1"),
        Destination.BookDetails(bookId = "b1"),
        Destination.Settings,
        Destination.Join(token = "invite-token"),
    )

    @Test
    fun `club details opens in the Clubs tab`() {
        assertEquals(Placement.InTab(Tab.CLUBS), Destination.ClubDetails("c1").placement)
    }

    @Test
    fun `a discussion opens on the tab that is showing`() {
        assertEquals(Placement.CurrentTab, Destination.Discussion("c1", "d1").placement)
    }

    @Test
    fun `book details opens in the Books tab`() {
        assertEquals(Placement.InTab(Tab.BOOKS), Destination.BookDetails("b1").placement)
    }

    @Test
    fun `settings and join open over the tabs`() {
        assertEquals(Placement.OverTabs, Destination.Settings.placement)
        assertEquals(Placement.OverTabs, Destination.Join("invite-token").placement)
    }

    @Test
    fun `every destination survives a serialization round trip`() {
        allDestinations.forEach { destination ->
            val encoded = Json.encodeToString(Destination.serializer(), destination)

            assertEquals(destination, Json.decodeFromString(Destination.serializer(), encoded))
        }
    }
}
