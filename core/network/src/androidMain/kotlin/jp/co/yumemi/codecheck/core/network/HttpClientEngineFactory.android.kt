package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

actual fun createPlatformHttpClientEngine(): HttpClientEngine = OkHttp.create()
