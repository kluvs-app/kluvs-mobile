package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.model.Member

/**
 * UI model for the profile fields editable in SettingsScreen.
 *
 * Pre-populated with the member's current values when the screen loads.
 */
data class EditableProfile(
    val memberId: String,
    val name: String,
    val handle: String,
    val avatarUrl: String? = null
)

/**
 * Builds the [EditableProfile] the Edit Profile sheet starts from.
 *
 * @param avatarUrl Resolves the member's stored avatar path into a loadable URL
 */
fun Member.toEditableProfile(avatarUrl: (String?) -> String?): EditableProfile = EditableProfile(
    memberId = id,
    name = name,
    handle = handle.orEmpty(),
    avatarUrl = avatarUrl(avatarPath)
)
