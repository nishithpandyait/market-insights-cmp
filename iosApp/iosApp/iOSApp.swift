import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        InitKoinKt.initKoin()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
