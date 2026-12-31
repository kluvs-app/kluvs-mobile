//
//  AuthorSectionView.swift
//  iosApp
//
import SwiftUI
import Shared
import DesignSystem

/// "About the Author" body: photo + name/description row, then bio below full-width (mirrors
/// web's vertical stack). The description is a one-line eyebrow under the name, as on web, and a
/// long bio is cut with "Read more". The section eyebrow header and surrounding divider are owned
/// by the caller.
struct AuthorSectionView: View {
    let author: Shared.Author

    @State private var isBioExpanded = false

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .center, spacing: 12) {
                if let imageUrl = author.imageUrl, let url = URL(string: imageUrl) {
                    AsyncImage(url: url) { phase in
                        switch phase {
                        case .success(let image):
                            image.resizable().aspectRatio(contentMode: .fill)
                        default:
                            Circle().fill(KluvsTheme.colors.cardAlt)
                        }
                    }
                    .frame(width: 48, height: 48)
                    .clipShape(Circle())
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(author.name)
                        .kluvsStyle(KluvsTheme.typography.title.medium)
                        .foregroundColor(KluvsTheme.colors.content)
                    if let description = author.description_ {
                        Text(description.uppercased())
                            .kluvsStyle(KluvsTheme.typography.eyebrow)
                            .foregroundColor(KluvsTheme.colors.contentMuted)
                    }
                }
            }
            if let bio = author.bio {
                ClampedText(text: bio, isExpanded: isBioExpanded, onExpand: { isBioExpanded = true })
            }
        }
    }
}

#Preview {
    AuthorSectionView(
        author: Author(
            name: "J.R.R. Tolkien",
            description: "English writer",
            imageUrl: nil,
            bio: String(repeating: "Tolkien wrote for years before he published. ", count: 10),
            bioSource: .wikipedia,
            wikipediaUrl: nil,
            topBooks: []
        )
    )
    .padding()
}
