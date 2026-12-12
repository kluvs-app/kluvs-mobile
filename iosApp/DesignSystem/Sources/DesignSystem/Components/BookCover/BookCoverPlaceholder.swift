//
//  BookCoverPlaceholder.swift
//  iosApp
//
import SwiftUI

/// The design system's "no cover" artwork, shown when a book has no cover image and while one
/// loads. Full bleed, no label. The asset catalog picks the image for the current theme.
/// See design-system/docs/book-cover.md.
public struct BookCoverPlaceholder: View {
    public init() {}

    public var body: some View {
        // An overlay, so a slot that isn't 2:3 crops the artwork instead of being stretched by it
        Color.clear
            .overlay {
                Image("illustration_no_cover", bundle: .module)
                    .resizable()
                    .scaledToFill()
            }
            .clipped()
            .accessibilityHidden(true)
    }
}

#Preview {
    BookCoverPlaceholder()
        .frame(width: 120, height: 180)
}
