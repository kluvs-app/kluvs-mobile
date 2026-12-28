// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "DesignSystem",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v17)
    ],
    products: [
        .library(
            name: "DesignSystem",
            targets: ["DesignSystem"]
        )
    ],
    targets: [
        .target(
            name: "DesignSystem",
            path: "Sources/DesignSystem",
            resources: [
                .process("Resources/Icons.xcassets"),
                .process("Resources/Illustrations.xcassets"),
                .process("Resources/Loading.xcassets"),
                .process("Resources/Localizable.xcstrings")
            ]
        )
    ]
)
