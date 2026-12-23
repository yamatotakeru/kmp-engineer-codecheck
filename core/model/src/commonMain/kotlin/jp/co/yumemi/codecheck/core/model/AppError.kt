package jp.co.yumemi.codecheck.core.model

/**
 * アプリケーション全体で扱う型安全なエラー分類。
 *
 * 例外型を UI 層へ直接漏らさず、`when` 式で網羅的にエラーメッセージやリトライ導線を分岐できる。
 */
sealed interface AppError {
    /** ネットワーク未接続・DNS 解決失敗などの通信エラー。 */
    data object Network : AppError

    /** 接続または応答のタイムアウト。 */
    data object Timeout : AppError

    /**
     * GitHub API のレート制限超過（HTTP 403 / 429）。
     *
     * @property retryAfterSeconds `Retry-After` ヘッダから取得できた場合の待機秒数
     */
    data class RateLimit(
        val retryAfterSeconds: Long? = null,
    ) : AppError

    /**
     * その他の HTTP ステータスエラー（4xx / 5xx）。
     *
     * @property statusCode HTTP ステータスコード
     * @property message サーバーまたはクライアントから取得できた補助メッセージ
     */
    data class Http(
        val statusCode: Int,
        val message: String? = null,
    ) : AppError

    /** JSON パース失敗などレスポンスのデシリアライズエラー。 */
    data class Serialization(
        val detail: String? = null,
    ) : AppError

    /** 分類外の予期しないエラー。 */
    data class Unknown(
        val message: String? = null,
    ) : AppError
}

/**
 * 成功値 [T] または [AppError] を表す結果型。
 */
sealed interface AppResult<out T> {
    data class Success<out T>(
        val data: T,
    ) : AppResult<T>

    data class Failure(
        val error: AppError,
    ) : AppResult<Nothing>
}
