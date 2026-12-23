package jp.co.yumemi.codecheck.feature.detail

import jp.co.yumemi.codecheck.core.model.AppError
import jp.co.yumemi.codecheck.core.model.GitHubRepository

/**
 * リポジトリ詳細画面の UI 状態。
 *
 * @property repository 表示中のリポジトリ情報（未選択時は `null`）
 * @property isRefreshingDetail `GET /repos/{owner}/{repo}` による最新メトリクス（正確な Watcher 数等）取得中か
 * @property refreshError 詳細補完 API が失敗した場合のエラー（画面は検索時データで継続表示）
 */
data class DetailUiState(
    val repository: GitHubRepository? = null,
    val isRefreshingDetail: Boolean = false,
    val refreshError: AppError? = null,
)
