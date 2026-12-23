package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import jp.co.yumemi.codecheck.core.model.AppError
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class NetworkErrorMapperTest {
    private val env =
        ApiEnvironment(
            environment = "test",
            baseUrl = "https://api.github.com",
            enableHttpLogging = false,
            apiToken = null,
        )

    @Test
    fun mapsHttp429WithRetryAfterToRateLimit() =
        runTest {
            val error =
                executeAndMapError(
                    status = HttpStatusCode.TooManyRequests,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                            HttpHeaders.RetryAfter to listOf("60"),
                        ),
                )
            val rateLimit = assertIs<AppError.RateLimit>(error)
            assertEquals(60L, rateLimit.retryAfterSeconds)
        }

    @Test
    fun mapsHttp403WithZeroRemainingHeaderToRateLimit() =
        runTest {
            val error =
                executeAndMapError(
                    status = HttpStatusCode.Forbidden,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                            "x-ratelimit-remaining" to listOf("0"),
                        ),
                )
            val rateLimit = assertIs<AppError.RateLimit>(error)
            assertEquals(null, rateLimit.retryAfterSeconds)
        }

    @Test
    fun mapsHttp403WithoutRateLimitHeaderToHttpError() =
        runTest {
            val error =
                executeAndMapError(
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            val httpError = assertIs<AppError.Http>(error)
            assertEquals(403, httpError.statusCode)
        }

    @Test
    fun mapsHttp500ToHttpError() =
        runTest {
            val error =
                executeAndMapError(
                    status = HttpStatusCode.InternalServerError,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            val httpError = assertIs<AppError.Http>(error)
            assertEquals(500, httpError.statusCode)
        }

    @Test
    fun mapsMalformedJsonToSerializationError() =
        runTest {
            val error =
                executeAndMapError(
                    status = HttpStatusCode.OK,
                    body = "{invalid-json",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            assertIs<AppError.Serialization>(error)
        }

    @Test
    fun mapsNonJsonHtml200ResponseToSerializationError() =
        runTest {
            val error =
                executeAndMapError(
                    status = HttpStatusCode.OK,
                    body = "<html><body>Captive Portal</body></html>",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
                )
            assertIs<AppError.Serialization>(error)
        }

    @Test
    fun mapsHttp403WithRetryAfterSecondaryRateLimitAndNonNumericRetryAfter() =
        runTest {
            val secondaryError =
                executeAndMapError(
                    status = HttpStatusCode.Forbidden,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                            HttpHeaders.RetryAfter to listOf("120"),
                        ),
                )
            val secondaryRateLimit = assertIs<AppError.RateLimit>(secondaryError)
            assertEquals(120L, secondaryRateLimit.retryAfterSeconds)

            val dateHeaderError =
                executeAndMapError(
                    status = HttpStatusCode.TooManyRequests,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                            HttpHeaders.RetryAfter to listOf("Wed, 21 Oct 2026 07:28:00 GMT"),
                        ),
                )
            val dateRateLimit = assertIs<AppError.RateLimit>(dateHeaderError)
            assertNull(dateRateLimit.retryAfterSeconds)
        }

    @Test
    fun mapsIoTimeoutAndUnknownExceptionsDirectly() {
        assertEquals(AppError.Network, NetworkErrorMapper.toAppError(IOException("offline")))
        assertEquals(
            AppError.Timeout,
            NetworkErrorMapper.toAppError(HttpRequestTimeoutException("https://api.github.com", 15_000L)),
        )
        assertEquals(
            AppError.Timeout,
            NetworkErrorMapper.toAppError(ConnectTimeoutException("connect timed out")),
        )
        assertEquals(
            AppError.Timeout,
            NetworkErrorMapper.toAppError(SocketTimeoutException("socket timed out")),
        )
        val unknown = assertIs<AppError.Unknown>(NetworkErrorMapper.toAppError(IllegalStateException("boom")))
        assertEquals("boom", unknown.message)
    }

    private suspend fun executeAndMapError(
        status: HttpStatusCode,
        headers: io.ktor.http.Headers,
        body: String = """{"message":"error"}""",
    ): AppError {
        val engine = MockEngine { respond(content = body, status = status, headers = headers) }
        val client = GitHubHttpClientFactory.createWithEngine(engine = engine, environment = env)
        val exception =
            try {
                assertFailsWith<Exception> {
                    KtorGitHubApiClient(client).searchRepositories(query = "kotlin")
                }
            } finally {
                client.close()
            }
        return NetworkErrorMapper.toAppError(exception)
    }
}
