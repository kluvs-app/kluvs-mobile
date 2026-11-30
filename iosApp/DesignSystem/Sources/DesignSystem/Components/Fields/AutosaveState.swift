/// Where a self-saving field's save stands (design-system/docs/inputs.md § Autosave status).
/// Hollow — callers translate their own save state into this. Mirrors Android's `AutosaveStatus`.
public enum AutosaveStatus: Equatable {
    /// Before the first edit: nothing shows.
    case idle
    case saving
    /// `age`: how long ago it saved, aged like post timestamps ("just now", "5m").
    case saved(age: String)
    /// The save failed and retries on its own.
    case failed
}
