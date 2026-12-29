package com.ivangarzab.kluvs.presentation.error

import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText

/**
 * The text shown to the user for each [AppError] category: the backend's own detail when it sent
 * one, our copy otherwise. [AppError.ServerError] deliberately
 * never surfaces backend detail — 5xx bodies can contain raw Postgres error text (see
 * `Throwable.toAppError()` in `core:data`).
 */
internal fun AppError.toUserMessage(): UiText = when (this) {
    AppError.NoConnection -> UiText.Res(TextKey.NoConnection)
    AppError.Timeout -> UiText.Res(TextKey.Timeout)
    AppError.Unauthorized -> UiText.Res(TextKey.SessionExpired)
    AppError.Forbidden -> UiText.Res(TextKey.NotAllowed)
    is AppError.NotFound -> detail.orCopy(TextKey.NotFound)
    is AppError.ValidationError -> detail.orCopy(TextKey.InvalidRequest)
    is AppError.Conflict -> detail.orCopy(TextKey.AlreadyExists)
    AppError.ServerError -> UiText.Res(TextKey.ServerError)
    AppError.Unknown -> UiText.Res(TextKey.UnknownError)
}

private fun String?.orCopy(key: TextKey): UiText = this?.let { UiText.Raw(it) } ?: UiText.Res(key)
