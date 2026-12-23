package jp.co.yumemi.codecheck.composeapp

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * iOS（SwiftUI）から呼び出される Compose Multiplatform エントリポイント。
 */
@Suppress("FunctionName")
fun MainViewController(): UIViewController =
    ComposeUIViewController {
        App()
    }
