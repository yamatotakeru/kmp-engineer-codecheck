package jp.co.yumemi.codecheck.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `GET /search/repositories` のレスポンス DTO。
 */
@Serializable
data class GitHubSearchResponseDto(
    @SerialName("total_count")
    val totalCount: Int,
    @SerialName("incomplete_results")
    val incompleteResults: Boolean = false,
    @SerialName("items")
    val items: List<GitHubRepositoryDto> = emptyList(),
)

/**
 * GitHub リポジトリ DTO。
 *
 * `GET /search/repositories` では [subscribersCount] が含まれず、[watchersCount] には
 * GitHub API 仕様上 [stargazersCount] と同じ値が返却される。
 * 一方、`GET /repos/{owner}/{repo}` では実際の Watcher 数が [subscribersCount] として返却される。
 * また GitHub OpenAPI スキーマに従い、[owner] は削除済みアカウント等に備えて Nullable として扱う。
 */
@Serializable
data class GitHubRepositoryDto(
    @SerialName("id")
    val id: Long,
    @SerialName("name")
    val name: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("owner")
    val owner: GitHubOwnerDto? = null,
    @SerialName("description")
    val description: String? = null,
    @SerialName("language")
    val language: String? = null,
    @SerialName("stargazers_count")
    val stargazersCount: Int = 0,
    @SerialName("watchers_count")
    val watchersCount: Int = 0,
    @SerialName("subscribers_count")
    val subscribersCount: Int? = null,
    @SerialName("forks_count")
    val forksCount: Int = 0,
    @SerialName("open_issues_count")
    val openIssuesCount: Int = 0,
    @SerialName("html_url")
    val htmlUrl: String = "",
)

/**
 * リポジトリオーナー情報の DTO。
 */
@Serializable
data class GitHubOwnerDto(
    @SerialName("login")
    val login: String,
    @SerialName("avatar_url")
    val avatarUrl: String,
)
