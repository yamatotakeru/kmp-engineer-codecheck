package jp.co.yumemi.codecheck.core.network

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.JsonConvertException
import jp.co.yumemi.codecheck.core.model.AppError
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

/**
 * 通信・シリアライズ時に発生した例外をドメイン層の [AppError] へ変換するマッパー。
 */
object NetworkErrorMapper {
    private const val RATE_LIMIT_REMAINING_HEADER = "x-ratelimit-remaining"

    /**
     * [exception] を型安全な [AppError] へ変換する。
     */
    fun toAppError(exception: Exception): AppError =
        when (exception) {
            is HttpRequestTimeoutException,
            is ConnectTimeoutException,
            is SocketTimeoutException,
            -> {
                AppError.Timeout
            }

            is ClientRequestException -> {
                mapClientError(exception)
            }

            is ServerResponseException -> {
                AppError.Http(
                    statusCode = exception.response.status.value,
                    message = exception.response.status.description,
                )
            }

            is ResponseException -> {
                AppError.Http(
                    statusCode = exception.response.status.value,
                    message = exception.response.status.description,
                )
            }

            is SerializationException,
            is JsonConvertException,
            -> {
                AppError.Serialization(detail = exception.message)
            }

            is IOException -> {
                AppError.Network
            }

            else -> {
                AppError.Unknown(message = exception.message)
            }
        }

    private fun mapClientError(exception: ClientRequestException): AppError {
        val response = exception.response
        val status = response.status
        val retryAfter = response.headers[HttpHeaders.RetryAfter]?.toLongOrNull()
        val rateLimitRemaining = response.headers[RATE_LIMIT_REMAINING_HEADER]

        val isRateLimited =
            status == HttpStatusCode.TooManyRequests ||
                (status == HttpStatusCode.Forbidden && (rateLimitRemaining == "0" || retryAfter != null))

        return if (isRateLimited) {
            AppError.RateLimit(retryAfterSeconds = retryAfter)
        } else {
            AppError.Http(
                statusCode = status.value,
                message = status.description,
            )
        }
    }
}
