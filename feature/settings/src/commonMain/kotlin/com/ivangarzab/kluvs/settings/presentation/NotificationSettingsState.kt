package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.NotificationPreferences
import com.ivangarzab.kluvs.presentation.text.UiText

/** State of the Notifications page of Settings. */
data class NotificationSettingsState(
    val isLoading: Boolean = true,
    val error: UiText? = null,
    /** Null until loaded. */
    val preferences: NotificationPreferences? = null,
    /** The system permission; null until read. */
    val permission: NotificationPermission? = null,
    /** Whether the member owns or runs a club: only they get, and see, New members. */
    val managesAnyClub: Boolean = false,
) {
    /** The notice on top of the page, if the system stops these settings from working. */
    val notice: NotificationNotice? get() = notificationNotice(permission)

    /** The switches show, but can't be changed, while the system blocks notifications. */
    val areTogglesEnabled: Boolean get() = notice == null
}

/** The toggle groups on the Notifications page, in order. */
enum class NotificationToggleGroup {
    DISCUSSIONS,
    CLUBS
}

/**
 * The notification toggles, in the order they show. Labels: "Reminders", "New discussions",
 * "New posts", "New book", "New members".
 */
enum class NotificationToggle(val group: NotificationToggleGroup) {
    REMINDERS(NotificationToggleGroup.DISCUSSIONS),
    NEW_DISCUSSIONS(NotificationToggleGroup.DISCUSSIONS),
    NEW_POSTS(NotificationToggleGroup.DISCUSSIONS),
    NEW_BOOK(NotificationToggleGroup.CLUBS),
    NEW_MEMBERS(NotificationToggleGroup.CLUBS)
}

/** Why the Notifications page shows its notice. */
enum class NotificationNotice {
    /** Denied, or the app's notifications turned off: only the phone's settings bring them back. */
    BLOCKED,
    /** Never asked yet: "Turn On" asks. */
    NOT_ASKED
}

/** The Notifications row's value on the Settings page. */
sealed class NotificationSummary {
    /** "All on" */
    data object AllOn : NotificationSummary()
    /** "N on" */
    data class SomeOn(val count: Int) : NotificationSummary()
    /** "Off" */
    data object Off : NotificationSummary()
    /** "Off in phone settings" */
    data object BlockedBySystem : NotificationSummary()
}

/** The toggles the member sees: New members only for those who own or run a club. */
fun visibleNotificationToggles(managesAnyClub: Boolean): List<NotificationToggle> =
    NotificationToggle.entries.filter { it != NotificationToggle.NEW_MEMBERS || managesAnyClub }

/** The notice for [permission], or null when the settings work. */
fun notificationNotice(permission: NotificationPermission?): NotificationNotice? = when (permission) {
    NotificationPermission.DENIED -> NotificationNotice.BLOCKED
    NotificationPermission.NOT_DETERMINED -> NotificationNotice.NOT_ASKED
    NotificationPermission.GRANTED, null -> null
}

/** Summarizes the toggles the member sees, or says the system blocks them all. */
fun notificationSummary(
    preferences: NotificationPreferences,
    permission: NotificationPermission?,
    managesAnyClub: Boolean
): NotificationSummary {
    if (permission == NotificationPermission.DENIED) return NotificationSummary.BlockedBySystem
    // Nothing arrives until the permission is granted
    if (permission == NotificationPermission.NOT_DETERMINED) return NotificationSummary.Off
    val visible = visibleNotificationToggles(managesAnyClub)
    return when (val on = visible.count { preferences.isEnabled(it) }) {
        visible.size -> NotificationSummary.AllOn
        0 -> NotificationSummary.Off
        else -> NotificationSummary.SomeOn(on)
    }
}

/** Whether [toggle] is on in these preferences. */
fun NotificationPreferences.isEnabled(toggle: NotificationToggle): Boolean = when (toggle) {
    NotificationToggle.REMINDERS -> discussionReminders
    NotificationToggle.NEW_DISCUSSIONS -> newDiscussion
    NotificationToggle.NEW_POSTS -> newDiscussionPost
    NotificationToggle.NEW_BOOK -> sessionStarted
    NotificationToggle.NEW_MEMBERS -> memberJoined
}

/** These preferences with [toggle] turned on or off. */
fun NotificationPreferences.withToggle(toggle: NotificationToggle, enabled: Boolean): NotificationPreferences =
    when (toggle) {
        NotificationToggle.REMINDERS -> copy(discussionReminders = enabled)
        NotificationToggle.NEW_DISCUSSIONS -> copy(newDiscussion = enabled)
        NotificationToggle.NEW_POSTS -> copy(newDiscussionPost = enabled)
        NotificationToggle.NEW_BOOK -> copy(sessionStarted = enabled)
        NotificationToggle.NEW_MEMBERS -> copy(memberJoined = enabled)
    }
