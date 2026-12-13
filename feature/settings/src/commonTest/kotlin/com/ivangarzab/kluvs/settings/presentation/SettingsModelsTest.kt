package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.model.Member
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsModelsTest {

    private val avatarUrl: (String?) -> String? = { path -> path?.let { "https://cdn/$it" } }

    @Test
    fun `toEditableProfile copies the member and resolves the avatar`() {
        val member = Member(id = "member-456", name = "John Doe", handle = "johndoe", avatarPath = "j.png")

        assertEquals(
            EditableProfile(memberId = "member-456", name = "John Doe", handle = "johndoe", avatarUrl = "https://cdn/j.png"),
            member.toEditableProfile(avatarUrl)
        )
    }

    @Test
    fun `toEditableProfile uses an empty handle when the member has none`() {
        assertEquals("", Member(id = "m1", name = "John Doe").toEditableProfile(avatarUrl).handle)
    }
}
