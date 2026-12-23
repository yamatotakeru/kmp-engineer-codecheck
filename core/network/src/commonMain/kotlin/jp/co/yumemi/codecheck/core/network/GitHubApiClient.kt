package jp.co.yumemi.codecheck.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.appendPathSegments
import jp.co.yumemi.codecheck.core.network.dto.GitHubRepositoryDto
import jp.co.yumemi.codecheck.core.network.dto.GitHubSearchResponseDto

/**
 * GitHub REST API への通信インターフェース。
 */
interface GitHubApiClient {
    /**
     * キーワードで GitHub リポジトリを検索する（`GET /search/repositories`）。
     *
     * @param query 検索キーワード
     * @param page ページ番号（1 始まり）
     * @param perPage 1 ページあたりの取得件数（最大 100）
     */
    suspend fun searchRepositories(
        query: String,
        page: Int = DEFAULT_PAGE,
        perPage: Int = DEFAULT_PER_PAGE,
    ): GitHubSearchResponseDto

    /**
     * 特定リポジトリの詳細情報を取得する（`GET /repos/{owner}/{repo}`）。
     *
     * Search API では取得できない正確な Watcher 数（`subscribers_count`）を補完するために使用する。
     */
    suspend fun getRepositoryDetail(
        owner: String,
        repo: String,
    ): GitHubRepositoryDto

    companion object {
        const val DEFAULT_PAGE = 1
        const val DEFAULT_PER_PAGE = 30
    }
}

/**
 * Ktor [HttpClient] を用いた [GitHubApiClient] の標準実装。
 */
class KtorGitHubApiClient(
    private val httpClient: HttpClient,
) : GitHubApiClient {
    override suspend fun searchRepositories(
        query: String,
        page: Int,
        perPage: Int,
    ): GitHubSearchResponseDto =
        httpClient
            .get {
                url {
                    appendPathSegments("search", "repositories")
                }
                parameter("q", query)
                parameter("page", page)
                parameter("per_page", perPage)
            }.body()

    override suspend fun getRepositoryDetail(
        owner: String,
        repo: String,
    ): GitHubRepositoryDto =
        httpClient
            .get {
                url {
                    appendPathSegments("repos", owner, repo)
                }
            }.body()
}
