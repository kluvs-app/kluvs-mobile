import SwiftUI
import DesignSystem

/**
 * Displays a member's avatar image with fallback to initials on the brand copper background
 * (mirrors Android's `Avatar(isOwn = true)` — the "own profile" case never uses the generic
 * hue palette, matching web/Android).
 */
struct MemberAvatar: View {
    let avatarUrl: String?
    let size: CGFloat
    var name: String = ""
    var isLoading: Bool = false
    var onClick: (() -> Void)? = nil

    var body: some View {
        // isOwn: true forces the copper "own user" background for the initials fallback,
        // matching Android's Avatar(isOwn = true) used at both MemberAvatar call sites (Me's
        // profile section, Settings' edit-profile avatar) — never the generic hue palette.
        Avatar(name: name, avatarUrl: avatarUrl, size: size, isOwn: true, isLoading: isLoading)
            .padding(4)
            .frame(width: size + 8, height: size + 8) // account for 4pt padding on each side
            .onTapGesture {
                onClick?()
            }
    }
}

#Preview {
    VStack(spacing: 20) {
        MemberAvatar(avatarUrl: nil, size: 60, name: "Jane Doe")
        MemberAvatar(avatarUrl: nil, size: 60, name: "Jane Doe", isLoading: true)
    }
    .padding()
}
