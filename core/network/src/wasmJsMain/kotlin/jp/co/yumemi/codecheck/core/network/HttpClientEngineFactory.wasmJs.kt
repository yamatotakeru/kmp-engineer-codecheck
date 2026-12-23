package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.js.Js
import kotlinx.io.IOException

actual fun createPlatformHttpClientEngineFactory(): HttpClientEngineFactory<*> = Js

@Suppress("TooGenericExceptionCaught")
actual suspend fun <T> runWithPlatformErrorMapping(block: suspend () -> T): T =
    try {
        block()
    } catch (error: Error) {
        // Ktor Js/WasmJs の fetch() 失敗時は Exception ではなく kotlin.Error("Fail to fetch") が送出されるため
        // 共通の通信エラー（IOException）へ正規化する。
        throw IOException(error.message ?: "Network fetch failed", error)
    }

actual val supportsEmbeddedApiToken: Boolean = false
