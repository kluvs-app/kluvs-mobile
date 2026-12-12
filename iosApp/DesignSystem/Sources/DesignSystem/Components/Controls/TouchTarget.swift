import SwiftUI

/// The invisible 48 tap area design-system gives every tappable control (`touch-target` in
/// tokens.json). Used as a button label's `.contentShape`, it reaches past the visible control
/// without taking layout space, so nothing around the control moves.
///
/// - Parameter axes: the directions to grow in. Segments that sit side by side grow only
///   vertically, so they don't cover each other.
struct TouchTarget: Shape {
    static let size: CGFloat = 48

    var axes: Axis.Set = [.horizontal, .vertical]

    func path(in rect: CGRect) -> Path {
        let dx = axes.contains(.horizontal) ? max(0, (Self.size - rect.width) / 2) : 0
        let dy = axes.contains(.vertical) ? max(0, (Self.size - rect.height) / 2) : 0
        return Path(rect.insetBy(dx: -dx, dy: -dy))
    }
}
