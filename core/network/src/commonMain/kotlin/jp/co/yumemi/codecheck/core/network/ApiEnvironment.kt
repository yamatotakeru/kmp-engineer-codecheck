package jp.co.yumemi.codecheck.core.network

/**
 * ビルドバリアント（BuildKonfig）から生成される API 接続設定を表す不変モデル。
 *
 * `dev` フレーバーは `-Pbuildkonfig.flavor=dev` で切り替え可能。
 * 機密情報である GitHub トークンは環境変数 `GITHUB_TOKEN` または `.gitignore` 対象の
 * `local.properties`（`github.token`）から安全に注入される。
 *
 * @property environment 実行環境識別子（`"dev"` / `"prod"`）
 * @property baseUrl GitHub REST API のベース URL
 * @property enableHttpLogging HTTP リクエスト/レスポンスのログ出力を有効にするか
 * @property apiToken 任意の GitHub Personal Access Token（未設定時は `null`）
 */
data class ApiEnvironment(
    val environment: String,
    val baseUrl: String,
    val enableHttpLogging: Boolean,
    val apiToken: String?,
) {
    companion object {
        /**
         * 現在のビルドバリアントに基づくデフォルトの [ApiEnvironment] を生成する。
         */
        fun fromBuildConfig(): ApiEnvironment =
            ApiEnvironment(
                environment = NetworkBuildConfig.APP_ENV,
                baseUrl = NetworkBuildConfig.GITHUB_API_BASE_URL,
                enableHttpLogging = NetworkBuildConfig.ENABLE_HTTP_LOGGING,
                apiToken = NetworkBuildConfig.GITHUB_API_TOKEN.takeIf { it.isNotBlank() },
            )
    }
}
