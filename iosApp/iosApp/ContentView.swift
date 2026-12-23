import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    let onDarkThemeChanged: (Bool) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController { isDark in
            let isDarkBool = isDark.boolValue
            DispatchQueue.main.async {
                onDarkThemeChanged(isDarkBool)
            }
        }
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    @State private var isDarkTheme: Bool? = nil

    var body: some View {
        ComposeView { isDark in
            if isDarkTheme != isDark {
                isDarkTheme = isDark
            }
        }
        .ignoresSafeArea()
        .preferredColorScheme(isDarkTheme.map { $0 ? .dark : .light })
    }
}
