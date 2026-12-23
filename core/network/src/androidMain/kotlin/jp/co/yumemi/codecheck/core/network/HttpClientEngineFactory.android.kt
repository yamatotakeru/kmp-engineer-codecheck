package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp

actual fun createPlatformHttpClientEngineFactory(): HttpClientEngineFactory<*> = OkHttp

actual suspend fun <T> runWithPlatformErrorMapping(block: suspend () -> T): T = block()

actual val supportsEmbeddedApiToken: Boolean = true
