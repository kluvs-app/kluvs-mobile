//
//  BookCoverCorner.swift
//  iosApp
//
import SwiftUI

/// `component.book-cover.corner.size`: the Corner's share of the cover's width.
private let cornerWidthFraction: CGFloat = 0.4

/// Copper triangle carrying the mark: the book was read, or is being read, with Kluvs.
/// Drawn from design-system/assets/book-cover-corner.svg. See design-system/docs/book-cover.md.
///
/// Lay it over the whole cover, inside its rounded clip; it sizes and pins itself to the top right.
public struct BookCoverCorner: View {
    private let contentDescription: String

    public init(contentDescription: String) {
        self.contentDescription = contentDescription
    }

    public var body: some View {
        GeometryReader { cover in
            let side = cover.size.width * cornerWidthFraction
            Canvas { context, size in
                // The SVG's viewBox is 100 x 100
                context.scaleBy(x: size.width / 100, y: size.height / 100)
                context.fill(triangle, with: .color(.brandOrange))

                context.translateBy(x: 68.853, y: 31.147)
                context.rotate(by: .degrees(-135))
                context.scaleBy(x: 0.112, y: 0.112)
                context.translateBy(x: -197.206, y: -176.010)

                let mark = GraphicsContext.Shading.color(KluvsTheme.colors.background)
                context.stroke(markOutline, with: mark, style: StrokeStyle(lineWidth: 14, lineJoin: .round))
                for hexagon in markHexagons {
                    context.fill(hexagon, with: mark)
                }
            }
            .frame(width: side, height: side)
            .accessibilityLabel(contentDescription)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
        }
    }
}

private let triangle = polygon([(0, 0), (100, 0), (100, 100)])

private let markOutline = polygon([(11, 68.51), (110.6, 11), (197.21, 61), (283.81, 11), (383.41, 68.51), (383.41, 183.52), (296.81, 233.52), (296.81, 333.52), (197.21, 391.02), (97.6, 333.52), (97.6, 233.52), (11, 183.52)])

private let markHexagons = [
    polygon([(191.58, 79.26), (191.58, 172.76), (110.6, 219.51), (29.63, 172.76), (29.63, 79.26), (110.6, 32.51)]),
    polygon([(364.78, 79.26), (364.78, 172.76), (283.81, 219.51), (202.83, 172.76), (202.83, 79.26), (283.81, 32.51)]),
    polygon([(278.18, 229.26), (278.18, 322.76), (197.21, 369.51), (116.23, 322.76), (116.23, 229.26), (197.21, 182.51)]),
]

/// A closed path through `points`.
private func polygon(_ points: [(CGFloat, CGFloat)]) -> Path {
    var path = Path()
    path.addLines(points.map { CGPoint(x: $0.0, y: $0.1) })
    path.closeSubpath()
    return path
}

#Preview {
    BookCoverPlaceholder()
        .overlay { BookCoverCorner(contentDescription: "Read with Kluvs") }
        .frame(width: 120, height: 180)
        .clipShape(RoundedRectangle(cornerRadius: 4))
}
