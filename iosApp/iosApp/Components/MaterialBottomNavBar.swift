import SwiftUI
import Shared
import DesignSystem

struct MaterialBottomNavBar: View {
    /// Its height, including the home indicator area it sits over.
    static let height: CGFloat = 80

    let selectedTab: HomeTab
    let onTabSelected: (HomeTab) -> Void

    var body: some View {
        HStack(spacing: 0) {
            MaterialNavBarItem(
                icon: .profileOutlined,
                selectedIcon: .profile,
                label: String(localized: "tab_me"),
                isSelected: selectedTab == .me,
                action: { onTabSelected(.me) }
            )

            MaterialNavBarItem(
                icon: .clubOutlined,
                selectedIcon: .club,
                label: String(localized: "tab_clubs"),
                isSelected: selectedTab == .clubs,
                action: { onTabSelected(.clubs) }
            )

            MaterialNavBarItem(
                icon: .bookOutlined,
                selectedIcon: .book,
                label: String(localized: "tab_books"),
                isSelected: selectedTab == .books,
                action: { onTabSelected(.books) }
            )
        }
        .frame(height: Self.height)
        .background(KluvsTheme.colors.bar)
        .overlay(
            Rectangle()
                .fill(KluvsTheme.colors.divider)
                .frame(height: 0.5),
            alignment: .top
        )
    }
}

struct MaterialNavBarItem: View {
    let icon: IconType
    let selectedIcon: IconType
    let label: String
    let isSelected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 4) {
                ZStack {
                    // Indicator background (like Android's indicatorColor)
                    if isSelected {
                        RoundedRectangle(cornerRadius: 16)
                            .fill(KluvsTheme.colors.accent.opacity(0.2))
                            .frame(width: 64, height: 32)
                    }

                    // Icon
                    (isSelected ? selectedIcon : icon).image
                        .font(.system(size: 24))
                        .foregroundColor(isSelected ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted)
                        .scaleEffect(isSelected ? 1.0 : 0.85)
                        .animation(.spring(response: 0.3, dampingFraction: 0.6), value: isSelected)
                }

                // Label
                Text(label)
                    .font(.caption)
                    .foregroundColor(isSelected ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted)
            }
            .frame(maxWidth: .infinity)
            .contentShape(Rectangle())
        }
        .buttonStyle(PlainButtonStyle())
    }
}

#Preview {
    @Previewable @State var selectedTab: HomeTab = .clubs
    VStack {
        Spacer()
        MaterialBottomNavBar(selectedTab: selectedTab, onTabSelected: { selectedTab = $0 })
    }
}
