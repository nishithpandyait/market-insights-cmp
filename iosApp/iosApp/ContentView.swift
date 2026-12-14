import SwiftUI
import Shared

/// Hosts the shared Compose Multiplatform UI inside SwiftUI.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        // Keep top/bottom safe area so SwiftUI does not draw Compose under the status bar.
        // Only the keyboard may cover the Compose host; Compose Column uses statusBarsPadding too.
        ComposeView()
            .ignoresSafeArea(.keyboard)
    }
}
