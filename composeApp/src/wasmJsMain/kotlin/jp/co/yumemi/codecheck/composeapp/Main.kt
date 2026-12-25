package jp.co.yumemi.codecheck.composeapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import jp.co.yumemi.codecheck.composeapp.di.initKoin
import kotlinx.browser.document

/**
 * Web（Kotlin/Wasm）プラットフォームのエントリポイント。
 *
 * Wasm モジュール読込完了後に初期スプラッシュ（`#appLoading`）を除去し、
 * `ComposeViewport` へ共通 UI をマウントする。
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    document.getElementById("appLoading")?.remove()
    ComposeViewport(viewportContainerId = "composeApplication") {
        App()
    }
}
