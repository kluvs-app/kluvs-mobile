import SwiftUI

// design-system tokens.json § component.illustration.size.mobile
private let illustrationSize: CGFloat = 240

/// The woodcut spot illustrations from design-system/docs/illustrations.md, one per empty, error
/// or blocking screen. Mirrors Android's `IllustrationType`.
public enum IllustrationType: String, CaseIterable {
    case bookSearch = "illustration_book_search"
    case connectionError = "illustration_connection_error"
    case emptyClubs = "illustration_empty_clubs"
    case emptyDiscussions = "illustration_empty_discussions"
    case emptyMembers = "illustration_empty_members"
    case emptyShelf = "illustration_empty_shelf"
    case emptyTracking = "illustration_empty_tracking"
    case error = "illustration_error"
    case forceUpdate = "illustration_force_update"
    case noSession = "illustration_no_session"
}

/// Draws the `type` illustration at the token size. The same PNG is used on light and dark,
/// untinted, and it must sit directly on the screen background, never on a card or bar.
/// Mirrors Android's `Illustration` composable.
public struct Illustration: View {
    private let type: IllustrationType

    public init(type: IllustrationType) {
        self.type = type
    }

    public var body: some View {
        Image(type.rawValue, bundle: .module)
            .resizable()
            .scaledToFit()
            .frame(width: illustrationSize, height: illustrationSize)
            .accessibilityHidden(true)
    }
}

#Preview("Illustrations") {
    ScrollView {
        VStack(spacing: 24) {
            ForEach(IllustrationType.allCases, id: \.self) { type in
                Illustration(type: type)
            }
        }
        .frame(maxWidth: .infinity)
    }
    .background(KluvsTheme.colors.background)
}
