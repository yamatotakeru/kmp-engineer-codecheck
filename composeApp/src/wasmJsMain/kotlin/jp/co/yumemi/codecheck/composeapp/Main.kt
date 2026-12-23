package jp.co.yumemi.codecheck.composeapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import jp.co.yumemi.codecheck.composeapp.di.initKoin

/**
 * Web（Kotlin/Wasm）プラットフォームのエントリポイント。
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    ComposeViewport(viewportContainerId = "composeApplication") {
        App()
    }
}
