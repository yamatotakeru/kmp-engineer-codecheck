package jp.co.yumemi.codecheck.core.data.repository

import jp.co.yumemi.codecheck.core.data.mapper.toDomain
import jp.co.yumemi.codecheck.core.model.AppResult
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.SearchResult
import jp.co.yumemi.codecheck.core.network.GitHubApiClient
import jp.co.yumemi.codecheck.core.network.NetworkErrorMapper
import kotlinx.coroutines.CancellationException

/**
 * GitHub リポジトリ検索および詳細取得を担うリポジトリインターフェース。
 */
interface GitHubRepoRepository {
    /**
     * 指定したキーワードで GitHub リポジトリを検索する。
     *
     * 空白のみのクエリが渡された場合は API 通信を行わず空の [SearchResult] を返す。
     */
    suspend fun searchRepositories(
        query: String,
        page: Int = GitHubApiClient.DEFAULT_PAGE,
    ): AppResult<SearchResult>

    /**
     * オーナー名とリポジトリ名を指定して最新のリポジトリ詳細を取得する。
     *
     * Search API の `watchers_count` 仕様を補完し、正確な Watcher 数（`subscribers_count`）を取得する。
     */
    suspend fun getRepositoryDetail(
        owner: String,
        name: String,
    ): AppResult<GitHubRepository>
}

/**
 * [GitHubApiClient] を利用した [GitHubRepoRepository] の標準実装。
 */
class DefaultGitHubRepoRepository(
    private val apiClient: GitHubApiClient,
) : GitHubRepoRepository {
    override suspend fun searchRepositories(
        query: String,
        page: Int,
    ): AppResult<SearchResult> {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            return AppResult.Success(
                SearchResult(
                    totalCount = 0,
                    incompleteResults = false,
                    items = emptyList(),
                ),
            )
        }
        return runSafeApiCall {
            apiClient.searchRepositories(query = trimmedQuery, page = page).toDomain()
        }
    }

    override suspend fun getRepositoryDetail(
        owner: String,
        name: String,
    ): AppResult<GitHubRepository> =
        runSafeApiCall {
            apiClient.getRepositoryDetail(owner = owner, repo = name).toDomain()
        }

    private suspend inline fun <T> runSafeApiCall(block: suspend () -> T): AppResult<T> =
        try {
            AppResult.Success(block())
        } catch (cancellation: CancellationException) {
            // Coroutine の構造化並行性を壊さないためキャンセル例外は必ず再送出する
            throw cancellation
        } catch (exception: Exception) {
            AppResult.Failure(NetworkErrorMapper.toAppError(exception))
        }
}
