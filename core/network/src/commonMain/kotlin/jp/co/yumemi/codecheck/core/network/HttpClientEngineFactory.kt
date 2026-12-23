package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.HttpClientEngine

/**
 * 各プラットフォーム（Android: OkHttp / iOS: Darwin / Web: Js）固有の Ktor [HttpClientEngine] を生成する。
 */
expect fun createPlatformHttpClientEngine(): HttpClientEngine
