import SwiftUI

/// Minimal member shape `AvatarStack` needs — decoupled from any specific UI model.
public struct AvatarStackMember: Identifiable {
    public let id: String
    public let name: String
    public let avatarUrl: String?
    /// Marks the signed-in member, whose initials are always on copper.
    public let isOwn: Bool

    public init(id: String, name: String, avatarUrl: String?, isOwn: Bool = false) {
        self.id = id
        self.name = name
        self.avatarUrl = avatarUrl
        self.isOwn = isOwn
    }
}

// design-system tokens.json § component.avatar-stack.overlap and § ring, the same at every size
private let stackOverlap: CGFloat = 8
private let stackRing: CGFloat = 1

/// Overlapping row of avatars with a "+N" overflow chip (design-system/docs/avatars.md § Avatar
/// Stack). Each avatar sits above the one before it, with an 8 overlap and a 1px transparent ring
/// at every size, up to `max` shown. Mirrors Android's `AvatarStack`.
public struct AvatarStack: View {
    let members: [AvatarStackMember]
    var size: CGFloat
    var max: Int

    public init(members: [AvatarStackMember], size: CGFloat = 24, max: Int = 3) {
        self.members = members
        self.size = size
        self.max = max
    }

    private var shown: [AvatarStackMember] { Array(members.prefix(max)) }
    private var extra: Int { members.count - shown.count }

    public var body: some View {
        HStack(spacing: -stackOverlap) {
            ForEach(Array(shown.enumerated()), id: \.element.id) { index, member in
                Avatar(name: member.name, avatarUrl: member.avatarUrl, size: size, memberId: member.id, isOwn: member.isOwn)
                    .modifier(StackCutout(isLast: index == shown.count - 1 && extra == 0, size: size))
            }
            if extra > 0 {
                // 10 at md (24), scaled with the avatar like its initials
                OverflowChip(extra: extra, size: size, font: .plexSansMedium(size: (size * 0.4).rounded()))
            }
        }
    }
}

/// The "+N" circle that ends a stack (tokens.json § component.avatar-stack.overflow-chip).
private struct OverflowChip: View {
    let extra: Int
    let size: CGFloat
    let font: Font

    var body: some View {
        Text(verbatim: "+\(extra)")
            .font(font)
            .lineLimit(1)
            .foregroundColor(KluvsTheme.colors.onAvatarOverflow)
            .frame(width: size, height: size)
            .background(Circle().fill(KluvsTheme.colors.avatarOverflow))
    }
}

// design-system tokens.json § component.avatar-stack.fill.size (lg, fixed)
private let fillAvatarSize: CGFloat = 40

/// The Avatar Stack's fill mode (design-system/docs/avatars.md § Fill mode): one centered row of
/// `lg` avatars that shows as many as fit the width it's given, to show how big a club is rather
/// than who's in it. If everyone fits, all show and there's no chip; otherwise one fewer than the
/// slots show, then `+N`, where N is `total` minus the avatars shown. It never wraps.
///
/// `total` is the member count, which can exceed `initials` (a capped list). Avatar `i` uses
/// palette hue `i`, so the row reads the same on every launch. Each avatar is cut 1px around the
/// next one, which sits above it, so the background shows through (no colored ring).
public struct FillAvatarStack: View {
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
            HStack(spacing: -stackOverlap) {
                ForEach(0..<layout.shown, id: \.self) { index in
                    Avatar(name: initials[index], avatarUrl: nil, size: fillAvatarSize, hueIndex: index)
                        .modifier(StackCutout(isLast: index == layout.shown - 1 && layout.overflow == 0, size: fillAvatarSize))
                }
                if layout.overflow > 0 {
                    OverflowChip(extra: layout.overflow, size: fillAvatarSize, font: KluvsTheme.typography.label.font)
                }
            }
            .frame(width: geometry.size.width, height: fillAvatarSize)
        }
        .frame(height: fillAvatarSize)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(String.ds("ds_avatar_stack_members_x", total))
    }

    /// How many avatars show and the `+N` (0 for no chip) for a row `width` wide.
    static func layout(width: CGFloat, available: Int, total: Int) -> (shown: Int, overflow: Int) {
        guard width >= fillAvatarSize, total > 0 else { return (0, 0) }
        // tokens.json § component.avatar-stack.fill.slots
        let slots = Int(((width - fillAvatarSize) / (fillAvatarSize - stackOverlap)).rounded(.down)) + 1
        if total <= slots {
            return (min(total, available), 0)
        }
        let shown = min(slots - 1, available)
        return (shown, total - shown)
    }
}

/// Cuts the 1px ring out of an avatar where the next one overlaps it (tokens.json
/// § component.avatar-stack.ring). The last item has nothing above it, so it stays whole.
private struct StackCutout: ViewModifier {
    let isLast: Bool
    let size: CGFloat

    func body(content: Content) -> some View {
        if isLast {
            content
        } else {
            content.mask {
                Rectangle()
                    .overlay(alignment: .trailing) {
                        Circle()
                            .frame(width: size + stackRing * 2, height: size + stackRing * 2)
                            // The next avatar's center sits (size / 2 - overlap) past this one's right edge
                            .offset(x: size - stackOverlap + stackRing)
                            .blendMode(.destinationOut)
                    }
                    .compositingGroup()
            }
        }
    }
}

#Preview {
    AvatarStack(members: [
        AvatarStackMember(id: "1", name: "Ana Silva", avatarUrl: nil, isOwn: true),
        AvatarStackMember(id: "2", name: "Ben Choi", avatarUrl: nil),
        AvatarStackMember(id: "3", name: "Cara Doyle", avatarUrl: nil),
        AvatarStackMember(id: "4", name: "Dev Patel", avatarUrl: nil),
    ])
    .padding()
}

#Preview("FillAvatarStack") {
    let initials = ["MR", "DO", "AS", "BC", "CD", "DP", "EF", "GH", "IJ", "KL", "MN", "OP", "QR", "ST"]
    VStack(spacing: 24) {
        FillAvatarStack(initials: Array(initials.prefix(1)), total: 1)
        FillAvatarStack(initials: Array(initials.prefix(5)), total: 5)
        FillAvatarStack(initials: initials, total: 42)
        FillAvatarStack(initials: initials, total: 42)
            .frame(width: 200)
    }
    .padding(20)
    .background(KluvsTheme.colors.background)
}
