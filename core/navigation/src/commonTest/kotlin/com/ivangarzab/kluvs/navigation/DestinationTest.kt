package com.ivangarzab.kluvs.navigation

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DestinationTest {

    private val allDestinations: List<Destination> = listOf(
        Destination.Splash,
        Destination.Update,
        Destination.Login,
        Destination.Signup,
        Destination.ForgotPassword,
        Destination.Home,
        Destination.Me,
        Destination.Clubs,
        Destination.Books,
        Destination.ClubDetails(clubId = "c1"),
        Destination.Discussion(clubId = "c1", discussionId = "d1"),
        Destination.BookDetails(bookId = "b1"),
        Destination.Settings,
        Destination.Join(token = "invite-token"),
        Destination.Join(),
    )

    @Test
    fun `switcher children hang under their switcher`() {
        listOf(Destination.Me, Destination.Clubs, Destination.Books)
            .forEach { assertEquals(Destination.Home, it.parent, "$it") }
    }

    @Test
    fun `app root children and presented flows have no parent`() {
        listOf(Destination.Splash, Destination.Update, Destination.Login, Destination.Home, Destination.Join("t"), Destination.Join())
            .forEach { assertNull(it.parent, "$it") }
    }

    @Test
    fun `auth screens open on Login`() {
        assertEquals(Destination.Login, Destination.Signup.parent)
        assertEquals(Destination.Login, Destination.ForgotPassword.parent)
    }

    @Test
    fun `a discussion opens as Clubs then its club then the discussion`() {
        val discussion = Destination.Discussion(clubId = "c1", discussionId = "d1")

        assertEquals(
            listOf(Destination.Home, Destination.Clubs, Destination.ClubDetails("c1"), discussion),
            chainOf(discussion)
        )
    }

    @Test
    fun `book details opens in Books and settings opens in Me`() {
        assertEquals(listOf(Destination.Home, Destination.Books, Destination.BookDetails("b1")), chainOf(Destination.BookDetails("b1")))
        assertEquals(listOf(Destination.Home, Destination.Me, Destination.Settings), chainOf(Destination.Settings))
    }

    @Test
    fun `every destination survives a serialization round trip`() {
        allDestinations.forEach { destination ->
            val encoded = Json.encodeToString(Destination.serializer(), destination)

            assertEquals(destination, Json.decodeFromString(Destination.serializer(), encoded))
        }
    }

    /** [destination]'s parent chain, top first, ending with [destination]. */
    private fun chainOf(destination: Destination): List<Destination> =
        generateSequence(destination) { it.parent }.toList().reversed()
}
