import SwiftUI

/// Branded segmented tab selector — an underline indicator under the selected label, not a
/// pill/capsule. SwiftUI has no native equivalent to Android's `TabRow`/`TabRowDefaults
/// .SecondaryIndicator` (the closest native control, `Picker` with `.segmentedPickerStyle()`,
/// renders as a system-grey capsule that doesn't take branding), so this hand-builds the same
/// visual language: `KluvsTheme.typography.label` text, accent-colored underline that animates
/// between tabs, `colors.background` container. Mirrors Android's `TabRow` usage in
/// `ClubsScreen`.
public struct TabRow: View {
    @Binding var selectedIndex: Int
    let titles: [String]

    @Namespace private var indicatorNamespace

    public init(selectedIndex: Binding<Int>, titles: [String]) {
        self._selectedIndex = selectedIndex
        self.titles = titles
    }

    public var body: some View {
        HStack(spacing: 0) {
            ForEach(Array(titles.enumerated()), id: \.offset) { index, title in
                let isSelected = index == selectedIndex
                Button(action: { selectedIndex = index }) {
                    Text(title)
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(isSelected ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted)
                        .frame(maxWidth: .infinity, minHeight: 48) // component.tab-strip.height
                        .overlay(alignment: .bottom) {
                            if isSelected {
                                Rectangle()
                                    .fill(KluvsTheme.colors.accent)
                                    .frame(height: 2) // component.tab-strip.indicator-height
                                    .matchedGeometryEffect(id: "indicator", in: indicatorNamespace)
                            }
                        }
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .background(KluvsTheme.colors.background)
        .animation(.easeInOut(duration: 0.2), value: selectedIndex)
    }
}

#Preview {
    StatefulTabRowPreview()
}

private struct StatefulTabRowPreview: View {
    @State private var selected = 0

    var body: some View {
        TabRow(selectedIndex: $selected, titles: ["General", "Discussions", "Members"])
            .background(KluvsTheme.colors.background)
    }
}
