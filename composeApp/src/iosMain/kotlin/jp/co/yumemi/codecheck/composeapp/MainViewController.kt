package jp.co.yumemi.codecheck.composeapp

import androidx.compose.ui.window.ComposeUIViewController
import jp.co.yumemi.codecheck.composeapp.di.initKoin
import platform.UIKit.UIViewController

/**
 * iOS アプリ起動時（`iOSApp.init()`）から呼び出される Koin 初期化ヘルパー。
 *
 * Objective-C / Swift の `init` メソッドファミリー命名規則（自動 `do` プレフィックス付与）との
 * 衝突を避けるため `startKoinIos` として公開している。
 */
fun startKoinIos() {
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
