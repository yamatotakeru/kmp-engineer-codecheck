package jp.co.yumemi.codecheck.core.model

/**
 * GitHub リポジトリ検索のレスポンスを表すドメインモデル。
 *
 * @property totalCount ヒットした総件数
 * @property incompleteResults タイムアウト等により結果が不完全かどうか
 * @property items 取得されたリポジトリ一覧
 */
data class SearchResult(
    val totalCount: Int,
    val incompleteResults: Boolean,
    val items: List<GitHubRepository>,
)
