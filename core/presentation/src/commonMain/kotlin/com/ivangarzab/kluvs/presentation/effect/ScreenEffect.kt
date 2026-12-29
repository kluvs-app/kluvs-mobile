package com.ivangarzab.kluvs.presentation.effect

import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText

/**
 * A one-shot event the visible screen reacts to (show a snackbar): it needs this screen and
 * leaves nothing behind once it's shown. One shared listener per platform shows every case, so
 * screens never handle them one by one.
 *
 * Cases are named after what the screen does, never why: `ShowSnackbar`, not `ShowSaveSuccess`.
 */
sealed class ScreenEffect {
    /**
     * Shows a snackbar. Duration and dismissal follow design-system/docs/states.md § Snackbar;
     * [tone] is the only style choice.
     */
    data class ShowSnackbar(
        val message: UiText,
        val tone: SnackbarTone = SnackbarTone.SUCCESS
    ) : ScreenEffect() {
        companion object {
            /** A success snackbar. Its text always comes from the app's strings. */
            fun success(key: TextKey) = ShowSnackbar(UiText.Res(key), SnackbarTone.SUCCESS)

            /** A danger snackbar with text from the app's strings. */
            fun error(key: TextKey) = ShowSnackbar(UiText.Res(key), SnackbarTone.DANGER)

            /** A danger snackbar with an error's text, usually from `toDisplayMessage()`. */
            fun error(text: String) = ShowSnackbar(UiText.Raw(text), SnackbarTone.DANGER)
        }
    }
}

/** The design system's two snackbar tones. */
enum class SnackbarTone {
    SUCCESS,
    DANGER
}
