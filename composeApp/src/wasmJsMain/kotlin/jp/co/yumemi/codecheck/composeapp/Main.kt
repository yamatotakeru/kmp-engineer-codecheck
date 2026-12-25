package jp.co.yumemi.codecheck.composeapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import jp.co.yumemi.codecheck.composeapp.di.initKoin

/**
 * Web（Kotlin/Wasm）プラットフォームのエントリポイント。
 *
 * `ComposeViewport` が `onDomReady`・`onSkikoReady` 完了時に `#composeApplication` 内の
 * 初期スプラッシュ（`#appLoading`）を自動的にクリアして共通 UI をマウントする。
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    ComposeViewport(viewportContainerId = "composeApplication") {
        App()
    }
}
