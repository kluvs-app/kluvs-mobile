import SwiftUI

// design-system tokens.json § component.illustration.size.mobile
private let illustrationSize: CGFloat = 240

// design-system tokens.json § component.illustration.inline-size.mobile
private let illustrationInlineSize: CGFloat = 160

/// The woodcut spot illustrations from design-system/docs/illustrations.md, one per empty, error
/// or blocking screen. Mirrors Android's `IllustrationType`.
public enum IllustrationType: String, CaseIterable {
    case bookSearch = "illustration_book_search"
    case connectionError = "illustration_connection_error"
    case emptyBoard = "illustration_empty_board"
    case emptyClubs = "illustration_empty_clubs"
    case emptyDiscussions = "illustration_empty_discussions"
    case emptyMembers = "illustration_empty_members"
    case emptyShelf = "illustration_empty_shelf"
    case emptyTracking = "illustration_empty_tracking"
    case error = "illustration_error"
    case forceUpdate = "illustration_force_update"
    case inviteInvalid = "illustration_invite_invalid"
    case noSession = "illustration_no_session"
}

/// Draws the `type` illustration at the token size. The same PNG is used on light and dark,
/// untinted, and it must sit directly on the screen background, never on a card or bar.
/// `inline` uses the smaller inline size, for a state inside one section of a screen.
/// Mirrors Android's `Illustration` composable.
public struct Illustration: View {
    private let type: IllustrationType
    private let inline: Bool

    public init(type: IllustrationType, inline: Bool = false) {
        self.type = type
        self.inline = inline
    }

    public var body: some View {
        Image(type.rawValue, bundle: .module)
            .resizable()
            .scaledToFit()
            .frame(
                width: inline ? illustrationInlineSize : illustrationSize,
                height: inline ? illustrationInlineSize : illustrationSize
            )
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
