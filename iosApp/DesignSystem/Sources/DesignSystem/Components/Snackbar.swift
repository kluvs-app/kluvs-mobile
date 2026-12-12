import SwiftUI

/// Which of the design-system-approved looks a snackbar renders in — see
/// design-system/docs/states.md § Snackbar. Mirrors Android's `Snackbar.Variant`. Each variant
/// owns its own styling below (`spineColor`, `icon`) so adding a new case later means
/// adding one branch to each of those two, not threading a new boolean through `Snackbar`.
public enum SnackbarVariant: Hashable {
    case success
    case danger

    /// The spine and border color for this variant; the cover is mixed from it.
    var spineColor: Color {
        switch self {
        case .success: KluvsTheme.colors.success
        case .danger: KluvsTheme.colors.danger
        }
    }

    /// The leading icon for this variant.
    var icon: IconType {
        switch self {
        case .success: .check
        case .danger: .error
        }
    }
}

/// The content of a single snackbar message — mirrors Android's `Snackbar.Visuals`. No
/// action slot — nothing in this app currently needs one.
public struct SnackbarData: Equatable, Hashable {
    public let message: String
    public var variant: SnackbarVariant = .success

    public init(message: String, variant: SnackbarVariant = .success) {
        self.message = message
        self.variant = variant
    }
}

/// The design-system-branded snackbar surface — see design-system/docs/states.md § Snackbar.
/// Mirrors Android's `Snackbar`. Not used directly by screens; apply `.snackbar(_:)` instead,
/// which owns show/auto-dismiss timing the way `SnackbarHostState` does on Android.
///
/// Built like a book: a solid spine holds the icon, and the tinted cover beside it holds the
/// message. The cover's tint sits on the page background, so it comes out opaque: a snackbar
/// floats over arbitrary content and has to read clearly whatever is behind it.
public struct Snackbar: View {
    public let data: SnackbarData

    public init(data: SnackbarData) {
        self.data = data
    }

    public var body: some View {
        HStack(spacing: 0) {
            Icon(type: data.variant.icon, contentDescription: nil, tint: KluvsTheme.colors.onAccent)
                .frame(width: 16, height: 16)
                .frame(width: 36)
                .frame(maxHeight: .infinity)
                .background(data.variant.spineColor)

            Text(data.message)
                .kluvsStyle(KluvsTheme.typography.caption)
                .foregroundColor(KluvsTheme.colors.content)
                .lineLimit(2)
                .truncationMode(.tail)
                .padding(.horizontal, 12)
                .padding(.vertical, 10)
                .frame(minHeight: 38) // 40 with the border
        }
        // Lets the spine fill the height the message ends up with, and no more
        .fixedSize(horizontal: false, vertical: true)
        .padding(1)
        // Two-layer frame is deliberate, not redundant: `.frame(maxWidth: .infinity)` makes the
        // row greedy so it stretches to fill the available width (matching Android's
        // `fillMaxWidth()`); the second `.frame(maxWidth: 400)` then caps that at the design
        // spec's max width on wide/tablet layouts. `alignment: .leading` on both is required
        // too — `.frame`'s default alignment is `.center`, which would center the HStack's
        // (narrower) children inside the now-wide frame instead of leaving them packed at the
        // leading edge like Android's `fillMaxWidth()` row.
        .frame(maxWidth: .infinity, alignment: .leading)
        .frame(maxWidth: 400, alignment: .leading)
        .background(data.variant.spineColor.opacity(0.22))
        .background(KluvsTheme.colors.background)
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(data.variant.spineColor, lineWidth: 1))
    }
}

/// Shows `data` as a bottom-anchored snackbar, then clears the binding after `duration` — the
/// standalone-View equivalent of Android's `SnackbarHostState` for screens that aren't already
/// wrapped in a Scaffold-like container. A message that arrives while one is already showing
/// restarts the timer rather than queuing (matches design-system/docs/states.md § Snackbar):
/// `.task(id: data)` cancels the previous message's timer, so it can't cut the new one short.
private struct SnackbarModifier: ViewModifier {
    @Binding var data: SnackbarData?
    var duration: TimeInterval = 4.0

    func body(content: Content) -> some View {
        content.overlay(alignment: .bottom) {
            if let data {
                Snackbar(data: data)
                    .padding(.horizontal, 16)
                    .padding(.bottom, 24)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .id(data)
                    .task(id: data) {
                        try? await Task.sleep(for: .seconds(duration))
                        guard !Task.isCancelled else { return }
                        withAnimation { self.data = nil }
                    }
            }
        }
        .animation(.easeInOut(duration: 0.25), value: data)
    }
}

extension View {
    /// Shows `data` as a transient bottom snackbar, then clears the binding after `duration`.
    public func snackbar(_ data: Binding<SnackbarData?>, duration: TimeInterval = 4.0) -> some View {
        modifier(SnackbarModifier(data: data, duration: duration))
    }
}

#Preview("Success") {
    Snackbar(data: SnackbarData(message: "Club created"))
        .padding(16)
        .background(KluvsTheme.colors.background)
}

#Preview("Danger") {
    Snackbar(data: SnackbarData(message: "Couldn't save changes. Please try again.", variant: .danger))
        .padding(16)
        .background(KluvsTheme.colors.background)
}

#Preview("Two lines") {
    Snackbar(data: SnackbarData(
        message: "Couldn't save changes. Check your connection and try again in a moment; anything past the second line is cut off.",
        variant: .danger
    ))
    .padding(16)
    .background(KluvsTheme.colors.background)
}
