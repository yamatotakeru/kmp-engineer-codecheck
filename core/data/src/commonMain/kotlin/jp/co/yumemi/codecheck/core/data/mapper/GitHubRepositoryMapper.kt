package jp.co.yumemi.codecheck.core.data.mapper

import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.RepositoryId
import jp.co.yumemi.codecheck.core.model.SearchResult
import jp.co.yumemi.codecheck.core.network.dto.GitHubRepositoryDto
import jp.co.yumemi.codecheck.core.network.dto.GitHubSearchResponseDto

/**
 * [GitHubSearchResponseDto] をドメインモデル [SearchResult] へ変換する。
 */
fun GitHubSearchResponseDto.toDomain(): SearchResult =
    SearchResult(
        totalCount = totalCount,
        incompleteResults = incompleteResults,
        items = items.map { it.toDomain() },
    )

/**
 * [GitHubRepositoryDto] をドメインモデル [GitHubRepository] へ変換する。
 *
 * `GET /repos/{owner}/{repo}` レスポンスに含まれる `subscribers_count` が存在する場合は
 * それを正確な Watcher 数として優先し、存在しない検索レスポンスでは `watchers_count` へフォールバックする。
 */
fun GitHubRepositoryDto.toDomain(): GitHubRepository =
    GitHubRepository(
        id = RepositoryId(id),
        name = name,
        fullName = fullName,
        ownerName = owner?.login.orEmpty(),
        ownerAvatarUrl = owner?.avatarUrl.orEmpty(),
        description = description?.takeIf { it.isNotBlank() },
        language = language?.takeIf { it.isNotBlank() },
        stargazersCount = stargazersCount,
        watchersCount = subscribersCount ?: watchersCount,
        forksCount = forksCount,
        openIssuesCount = openIssuesCount,
        htmlUrl = htmlUrl,
    )
