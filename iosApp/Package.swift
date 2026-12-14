// swift-tools-version:5.9
// Distribution option for iOS teams that don't build Kotlin locally:
// CI runs `./gradlew :composeApp:assembleSharedXCFramework`, zips the release XCFramework,
// attaches it to a GitHub Release, and iOS consumes it as a versioned binary package.
import PackageDescription

let package = Package(
    name: "Shared",
    platforms: [.iOS(.v15)],
    products: [
        .library(name: "Shared", targets: ["Shared"])
    ],
    targets: [
        .binaryTarget(
            name: "Shared",
            url: "https://github.com/<your-username>/market-insights-cmp/releases/download/0.1.0/Shared.xcframework.zip",
            checksum: "<output of: swift package compute-checksum Shared.xcframework.zip>"
        )
    ]
)
