import SwiftUI

/// Minimal member shape `AvatarStack` needs — decoupled from any specific UI model.
public struct AvatarStackMember: Identifiable {
    public let id: String
    public let name: String
    public let avatarUrl: String?

    public init(id: String, name: String, avatarUrl: String?) {
        self.id = id
        self.name = name
        self.avatarUrl = avatarUrl
    }
}

/// Overlapping row of avatars with a "+N" overflow chip. Mirrors web's `AvatarStack` /
/// Android's `AvatarStack`: first avatar on top, ~1/3-size overlap, up to `max` shown.
public struct AvatarStack: View {
    let members: [AvatarStackMember]
    var size: CGFloat
    var max: Int
    var ringColor: Color

    public init(members: [AvatarStackMember], size: CGFloat = 24, max: Int = 3, ringColor: Color = Color(uiColor: .systemBackground)) {
        self.members = members
        self.size = size
        self.max = max
        self.ringColor = ringColor
    }

    private var shown: [AvatarStackMember] { Array(members.prefix(max)) }
    private var extra: Int { members.count - shown.count }
    private var overlap: CGFloat { size / 3 }

    public var body: some View {
        HStack(spacing: 0) {
            ForEach(Array(shown.enumerated()), id: \.element.id) { index, member in
                Avatar(name: member.name, avatarUrl: member.avatarUrl, size: size, memberId: member.id)
                    .overlay(Circle().strokeBorder(ringColor, lineWidth: 2))
                    .zIndex(Double(shown.count - index))
                    .offset(x: -overlap * CGFloat(index))
            }
            if extra > 0 {
                ZStack {
                    Circle().fill(Color.avatarStackOverflowBg)
                    Text("+\(extra)")
                        .font(.plexSansMedium(size: size * 0.4))
                        .foregroundColor(.white)
                }
                .frame(width: size, height: size)
                .overlay(Circle().strokeBorder(ringColor, lineWidth: 2))
                .zIndex(0)
                .offset(x: -overlap * CGFloat(shown.count))
            }
        }
        .padding(.trailing, extra > 0 ? overlap * CGFloat(shown.count) : overlap * CGFloat(Swift.max(shown.count - 1, 0)))
    }
}

// design-system tokens.json § component.avatar-stack.fill (size: lg) and § overlap / ring
private let fillAvatarSize: CGFloat = 40
private let fillOverlap: CGFloat = 8
private let fillRing: CGFloat = 1

/// The Avatar Stack's fill mode (design-system/docs/avatars.md § Fill mode): one centered row of
/// `lg` avatars that shows as many as fit the width it's given, to show how big a club is rather
/// than who's in it. If everyone fits, all show and there's no chip; otherwise one fewer than the
/// slots show, then `+N`, where N is `total` minus the avatars shown. It never wraps.
///
/// `total` is the member count, which can exceed `initials` (a capped list). Avatar `i` uses
/// palette hue `i`, so the row reads the same on every launch. Each avatar after the first is cut
/// 1px around the one before it, so the background shows through (no colored ring).
public struct AvatarStackFill: View {
    let initials: [String]
    let total: Int

    /// - Parameters:
    ///   - initials: the members' initials (or names), in order.
    ///   - total: the club's member count.
    public init(initials: [String], total: Int) {
        self.initials = initials
        self.total = total
    }

    public var body: some View {
        GeometryReader { geometry in
            let layout = Self.layout(width: geometry.size.width, available: initials.count, total: total)
            HStack(spacing: -fillOverlap) {
                ForEach(0..<layout.shown, id: \.self) { index in
                    Avatar(name: initials[index], avatarUrl: nil, size: fillAvatarSize, hueIndex: index)
                        .modifier(StackCutout(isFirst: index == 0))
                }
                if layout.overflow > 0 {
                    Text("+\(layout.overflow)")
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.labelVariant)
                        .frame(width: fillAvatarSize, height: fillAvatarSize)
                        .background(Circle().fill(KluvsTheme.colors.divider))
                        .modifier(StackCutout(isFirst: layout.shown == 0))
                }
            }
            .frame(width: geometry.size.width, height: fillAvatarSize)
        }
        .frame(height: fillAvatarSize)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(total == 1 ? "1 member" : "\(total) members")
    }

    /// How many avatars show and the `+N` (0 for no chip) for a row `width` wide.
    static func layout(width: CGFloat, available: Int, total: Int) -> (shown: Int, overflow: Int) {
        guard width >= fillAvatarSize, total > 0 else { return (0, 0) }
        // tokens.json § component.avatar-stack.fill.slots
        let slots = Int(((width - fillAvatarSize) / (fillAvatarSize - fillOverlap)).rounded(.down)) + 1
        if total <= slots {
            return (min(total, available), 0)
        }
        let shown = min(slots - 1, available)
        return (shown, total - shown)
    }
}

/// Cuts the 1px ring out of an avatar where the one before it overlaps (tokens.json
/// § component.avatar-stack.ring).
private struct StackCutout: ViewModifier {
    let isFirst: Bool

    func body(content: Content) -> some View {
        if isFirst {
            content
        } else {
            content.mask {
                Rectangle()
                    .overlay(alignment: .leading) {
                        Circle()
                            .frame(width: fillAvatarSize + fillRing * 2, height: fillAvatarSize + fillRing * 2)
                            // The previous avatar's center sits (overlap - size / 2) from this one's left edge
                            .offset(x: fillOverlap - fillAvatarSize - fillRing)
                            .blendMode(.destinationOut)
                    }
                    .compositingGroup()
            }
        }
    }
}

#Preview {
    AvatarStack(members: [
        AvatarStackMember(id: "1", name: "Ana Silva", avatarUrl: nil),
        AvatarStackMember(id: "2", name: "Ben Choi", avatarUrl: nil),
        AvatarStackMember(id: "3", name: "Cara Doyle", avatarUrl: nil),
        AvatarStackMember(id: "4", name: "Dev Patel", avatarUrl: nil),
    ])
    .padding()
}

#Preview("AvatarStackFill") {
    let initials = ["MR", "DO", "AS", "BC", "CD", "DP", "EF", "GH", "IJ", "KL", "MN", "OP", "QR", "ST"]
    VStack(spacing: 24) {
        AvatarStackFill(initials: Array(initials.prefix(1)), total: 1)
        AvatarStackFill(initials: Array(initials.prefix(5)), total: 5)
        AvatarStackFill(initials: initials, total: 42)
        AvatarStackFill(initials: initials, total: 42)
            .frame(width: 200)
    }
    .padding(20)
    .background(KluvsTheme.colors.background)
}
