package com.ivangarzab.kluvs.designsystem.components.fields

/**
 * Where a self-saving field's save stands (design-system/docs/inputs.md § Autosave status).
 * Hollow — callers translate their own save state into this.
 */
sealed class AutosaveStatus {
    /** Before the first edit: nothing shows. */
    data object Idle : AutosaveStatus()
    data object Saving : AutosaveStatus()
    /** @param age how long ago it saved, aged like post timestamps ("just now", "5m"). */
    data class Saved(val age: String) : AutosaveStatus()
    /** The save failed and retries on its own. */
    data object Failed : AutosaveStatus()
}
