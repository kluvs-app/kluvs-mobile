import SwiftUI
import DesignSystem

/// The app's one snackbar host, mirroring Android's `RootSnackbars`. `ContentView` shows it at the
/// root, so a snackbar sent just before its screen closes (a delete that pops back) stays up on
/// the screen below until it times out. A new snackbar replaces the one showing
/// (design-system/docs/states.md § Snackbar).
@MainActor
final class RootSnackbars: ObservableObject {
    @Published var current: SnackbarData?

    func show(_ data: SnackbarData) {
        current = data
    }
}
