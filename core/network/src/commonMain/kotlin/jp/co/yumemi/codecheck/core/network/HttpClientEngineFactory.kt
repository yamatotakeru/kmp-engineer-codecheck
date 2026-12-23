package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.HttpClientEngineFactory

/**
 * 各プラットフォーム（Android: OkHttp / iOS: Darwin / Web: Js）固有の Ktor [HttpClientEngineFactory] を返す。
 *
 * `HttpClient(factory)` 形式で生成することで `manageEngine = true` となり、
 * `HttpClient.close()` 時にエンジン側のスレッドプールやセッションが安全に解放される。
 */
expect fun createPlatformHttpClientEngineFactory(): HttpClientEngineFactory<*>

/**
 * プラットフォーム固有の通信例外を共通例外（`IOException` 等）へ正規化してブロックを実行する。
 *
 * `wasmJs` の Ktor `Js` エンジンはオフライン・CORS 失敗時に `Exception` ではなく
 * `kotlin.Error("Fail to fetch")` を送出するため、`wasmJsMain` のみで安全に `IOException` へ変換する。
 */
expect suspend fun <T> runWithPlatformErrorMapping(block: suspend () -> T): T

/**
 * クライアントから `Authorization` ヘッダにトークンを付与して安全かを示すフラグ。
 *
 * 公開 Web バンドル（`wasmJs`）ではクライアント側バンドルにシークレットを含めないため `false` を返す。
 */
expect val supportsEmbeddedApiToken: Boolean
