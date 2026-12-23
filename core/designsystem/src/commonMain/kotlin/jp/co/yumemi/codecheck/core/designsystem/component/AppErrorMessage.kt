package jp.co.yumemi.codecheck.core.designsystem.component

import androidx.compose.runtime.Composable
import jp.co.yumemi.codecheck.core.designsystem.resources.Res
import jp.co.yumemi.codecheck.core.designsystem.resources.error_http
import jp.co.yumemi.codecheck.core.designsystem.resources.error_network
import jp.co.yumemi.codecheck.core.designsystem.resources.error_rate_limit
import jp.co.yumemi.codecheck.core.designsystem.resources.error_rate_limit_retry_after
import jp.co.yumemi.codecheck.core.designsystem.resources.error_serialization
import jp.co.yumemi.codecheck.core.designsystem.resources.error_timeout
import jp.co.yumemi.codecheck.core.designsystem.resources.error_unknown
import jp.co.yumemi.codecheck.core.model.AppError
import org.jetbrains.compose.resources.stringResource

/**
 * [AppError] を現在のロケール（英語 / 日本語）に応じたユーザー向けメッセージへ変換する。
 */
@Composable
fun AppError.toLocalizedMessage(): String =
    when (this) {
        AppError.Network -> {
            stringResource(Res.string.error_network)
        }

        AppError.Timeout -> {
            stringResource(Res.string.error_timeout)
        }

        is AppError.RateLimit -> {
            val seconds = retryAfterSeconds
            if (seconds != null && seconds > 0L) {
                stringResource(Res.string.error_rate_limit_retry_after, seconds)
            } else {
                stringResource(Res.string.error_rate_limit)
            }
        }

        is AppError.Http -> {
            stringResource(Res.string.error_http, statusCode)
        }

        is AppError.Serialization -> {
            stringResource(Res.string.error_serialization)
        }

        is AppError.Unknown -> {
            stringResource(Res.string.error_unknown)
        }
    }
