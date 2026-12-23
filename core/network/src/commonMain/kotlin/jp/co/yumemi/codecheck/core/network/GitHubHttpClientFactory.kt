package jp.co.yumemi.codecheck.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * GitHub REST API 通信用に設定済みの Ktor [HttpClient] を生成するファクトリ。
 *
 * 本番利用時は [HttpClientEngineFactory] 経由で生成してエンジンライフサイクルを [HttpClient] へ委譲し、
 * テスト時は [HttpClientEngine]（Ktor `MockEngine`）を直接注入するオーバーロードを使用する。
 */
object GitHubHttpClientFactory {
    private const val REQUEST_TIMEOUT_MS = 15_000L
    private const val CONNECT_TIMEOUT_MS = 10_000L
    private const val SOCKET_TIMEOUT_MS = 15_000L
    private const val GITHUB_ACCEPT_HEADER = "application/vnd.github+json"
    private const val GITHUB_API_VERSION_HEADER = "X-GitHub-Api-Version"
    private const val GITHUB_API_VERSION = "2022-11-28"

    /**
     * 共通シリアライズ設定の [Json] インスタンス。
     */
    val defaultJson: Json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }

    /**
     * プラットフォーム標準の [HttpClientEngineFactory] を用いて設定済み [HttpClient] を生成する。
     * `manageEngine = true` となるため、`HttpClient.close()` でエンジンも安全に解放される。
     */
    fun create(
        environment: ApiEnvironment = ApiEnvironment.fromBuildConfig(),
        engineFactory: HttpClientEngineFactory<*> = createPlatformHttpClientEngineFactory(),
    ): HttpClient =
        HttpClient(engineFactory) {
            configureGitHubClient(environment)
        }

    /**
     * テスト向けに任意の [HttpClientEngine]（例: Ktor `MockEngine`）を注入して [HttpClient] を生成する。
     */
    fun createWithEngine(
        engine: HttpClientEngine,
        environment: ApiEnvironment = ApiEnvironment.fromBuildConfig(),
    ): HttpClient =
        HttpClient(engine) {
            configureGitHubClient(environment)
        }

    /**
     * 画像取得（Coil 3 等）専用の軽量 [HttpClient] を生成する。
     *
     * GitHub API 用ヘッダや `Authorization` トークンを付与しないことで外部画像ホストへの
     * トークン漏洩および Web（`wasmJs`）での不要な CORS プリフライトを防ぎつつ、
     * R8 有効時でも安全に動作するよう明示的にプラットフォームエンジンとタイムアウトを構成する。
     */
    fun createImageClient(
        engineFactory: HttpClientEngineFactory<*> = createPlatformHttpClientEngineFactory(),
    ): HttpClient =
        HttpClient(engineFactory) {
            install(HttpTimeout) {
                requestTimeoutMillis = REQUEST_TIMEOUT_MS
                connectTimeoutMillis = CONNECT_TIMEOUT_MS
                socketTimeoutMillis = SOCKET_TIMEOUT_MS
            }
        }

    private fun HttpClientConfig<*>.configureGitHubClient(environment: ApiEnvironment) {
        expectSuccess = true

        install(ContentNegotiation) {
            json(defaultJson)
        }

        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            socketTimeoutMillis = SOCKET_TIMEOUT_MS
        }

        install(DefaultRequest) {
            url(environment.baseUrl)
            header(HttpHeaders.Accept, GITHUB_ACCEPT_HEADER)
            header(GITHUB_API_VERSION_HEADER, GITHUB_API_VERSION)
            if (supportsEmbeddedApiToken) {
                environment.apiToken?.let { token ->
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
            }
        }

        if (environment.enableHttpLogging) {
            install(Logging) {
                logger = Logger.SIMPLE
                level = LogLevel.HEADERS
                sanitizeHeader { header -> header.equals(HttpHeaders.Authorization, ignoreCase = true) }
            }
        }
    }
}
