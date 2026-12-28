import SwiftUI
import Shared
import DesignSystem

/// The one iOS listener for shared `ScreenEffect`s, mirroring Android's `ScreenEffectHost`. A
/// screen attaches it once with `.screenEffects(viewModel.screenEffectSource)` and never handles
/// screen effects itself.
///
/// It listens only while the view is on screen. The ViewModel drops effects sent while nobody
/// listens, so a screen never shows one from before it reappeared. Snackbars go to the app's one
/// host (`RootSnackbars`), so one shown outlives its screen.
private struct ScreenEffectsModifier: ViewModifier {
    let source: ScreenEffectSource
    @EnvironmentObject private var snackbars: RootSnackbars
    @State private var subscription: Shared.Closeable?

    func body(content: Content) -> some View {
        content
            .onAppear {
                subscription?.close()
                subscription = source.observeScreenEffects { effect in
                    Task { @MainActor in show(effect) }
                }
            }
            .onDisappear {
                subscription?.close()
                subscription = nil
            }
    }

    @MainActor private func show(_ effect: ScreenEffect) {
        switch effect {
        case let effect as ScreenEffect.ShowSnackbar:
            snackbars.show(SnackbarData(message: effect.message.resolve(), variant: variant(of: effect.tone)))
        default:
            break
        }
    }

    private func variant(of tone: SnackbarTone) -> SnackbarVariant {
        tone == .danger ? .danger : .success
    }
}

extension View {
    /// Shows the shared ViewModel's screen effects (snackbars) while this view is on screen.
    func screenEffects(_ source: ScreenEffectSource) -> some View {
        modifier(ScreenEffectsModifier(source: source))
    }
}
