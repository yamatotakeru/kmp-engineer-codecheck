package jp.co.yumemi.codecheck.feature.search

import jp.co.yumemi.codecheck.core.model.AppError
import jp.co.yumemi.codecheck.core.model.GitHubRepository

/**
 * リポジトリ検索画面の UI 状態。
 *
 * @property query 検索入力欄の現在テキスト
 * @property submittedQuery 最後に検索実行されたキーワード（リトライ時に使用）
 * @property content 検索結果領域の表示状態
 */
data class SearchUiState(
    val query: String = "",
    val submittedQuery: String = "",
    val content: SearchContent = SearchContent.Initial,
)

/**
 * 検索画面のコンテンツ領域の排他的な状態表現。
 */
sealed interface SearchContent {
    /** 初期状態（未検索）。 */
    data object Initial : SearchContent

    /** 検索 API リクエスト実行中。 */
    data object Loading : SearchContent

    /** 検索結果が 0 件。 */
    data object Empty : SearchContent

    /** 検索結果あり。 */
    data class Success(
        val totalCount: Int,
        val items: List<GitHubRepository>,
    ) : SearchContent

    /** エラー発生時。 */
    data class Error(
        val error: AppError,
    ) : SearchContent
}
