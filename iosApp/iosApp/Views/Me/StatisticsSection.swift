//
//  StatisticsSection.swift
//  iosApp
//
//  Created by Ivan Garza Bermea on 12/5/25.
//
import SwiftUI
import Shared
import DesignSystem

/// "Your Statistics" section: a 3-column stat strip (Clubs / Books / Since),
/// separated by hairline dividers. Mirrors web's ProfilePage stats row.
struct StatisticsSection: View {
    let statistics: Shared.UserStatistics
    let joinDate: String?

    var body: some View {
        HStack(spacing: 0) {
            StatColumn(
                value: "\(statistics.clubsCount)",
                label: String(localized: "no_of_clubs")
            )
            statDivider
            StatColumn(
                value: "\(statistics.booksRead)",
                label: String(localized: "books_read")
            )
            statDivider
            StatColumn(
                value: (joinDate?.isEmpty == false ? joinDate! : String(localized: "na")),
                label: String(localized: "since")
            )
        }
    }

    private var statDivider: some View {
        Rectangle()
            .fill(KluvsTheme.colors.cardAlt)
            .frame(width: 1, height: 40)
    }
}

private struct StatColumn: View {
    let value: String
    let label: String

    var body: some View {
        VStack(spacing: 2) {
            Text(value)
                .kluvsStyle(KluvsTheme.typography.headline.small)
                .foregroundColor(KluvsTheme.colors.content)
            Text(label.uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)
        }
        .frame(maxWidth: .infinity)
    }
}

#Preview {
    StatisticsSection(
        statistics: Shared.UserStatistics(clubsCount: 3, booksRead: 3),
        joinDate: "2025"
    )
}
