package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

actual fun createPlatformHttpClientEngineFactory(): HttpClientEngineFactory<*> = Darwin

actual suspend fun <T> runWithPlatformErrorMapping(block: suspend () -> T): T = block()

actual val supportsEmbeddedApiToken: Boolean = true
