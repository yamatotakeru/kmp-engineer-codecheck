package jp.co.yumemi.codecheck.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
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
 * テスト時は [engine] に Ktor `MockEngine` を注入することでネットワーク通信なしに検証可能。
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
     * [environment] と [engine] に基づいて設定済み [HttpClient] を生成する。
     */
    fun create(
        environment: ApiEnvironment = ApiEnvironment.fromBuildConfig(),
        engine: HttpClientEngine = createPlatformHttpClientEngine(),
    ): HttpClient =
        HttpClient(engine) {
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
                environment.apiToken?.let { token ->
                    header(HttpHeaders.Authorization, "Bearer $token")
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
