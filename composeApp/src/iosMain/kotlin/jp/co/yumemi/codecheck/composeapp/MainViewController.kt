package jp.co.yumemi.codecheck.composeapp

import androidx.compose.ui.window.ComposeUIViewController
import jp.co.yumemi.codecheck.composeapp.di.initKoin
import platform.UIKit.UIViewController

/**
 * iOS アプリ起動時（`iOSApp.init()`）から呼び出される Koin 初期化ヘルパー。
 */
fun initKoinIos() {
    initKoin()
}

/**
 * iOS（SwiftUI）から呼び出される Compose Multiplatform エントリポイント。
 */
@Suppress("FunctionName")
fun MainViewController(): UIViewController {
    initKoin()
    return ComposeUIViewController {
        App()
    }
}
