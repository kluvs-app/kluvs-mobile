package com.ivangarzab.kluvs.presentation.error

import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.model.AccountError
import com.ivangarzab.kluvs.model.ClubError
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText

/**
 * The single place a failure becomes text for the user. [ClubError] and [AccountError] have their
 * own copy; anything else is classified via [toAppError], so raw exception text (HTTP bodies, class
 * names) never reaches the UI. Log the raw throwable with Bark separately.
 */
fun Throwable.toDisplayMessage(): UiText = when (this) {
    is ClubError -> UiText.Res(toTextKey())
    is AccountError -> UiText.Res(toTextKey())
    else -> toAppError().toUserMessage()
}

private fun ClubError.toTextKey(): TextKey = when (this) {
    ClubError.CannotChangeOwnRole -> TextKey.CannotChangeOwnRole
    ClubError.CannotAssignOwner -> TextKey.CannotAssignOwner
    ClubError.AlreadyOwner -> TextKey.AlreadyOwner
    ClubError.CannotRemoveSelf -> TextKey.CannotRemoveSelf
    ClubError.InvalidPost -> TextKey.InvalidPost
    is ClubError.InviteRotationFailed -> TextKey.InviteRotationFailed
}

private fun AccountError.toTextKey(): TextKey = when (this) {
    AccountError.NameBlank -> TextKey.NameBlank
    AccountError.HandleBlank -> TextKey.HandleBlank
    AccountError.HandleInvalid -> TextKey.HandleInvalid
    AccountError.LastSignInMethod -> TextKey.LastSignInMethod
}
