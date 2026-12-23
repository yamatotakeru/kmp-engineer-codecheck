package jp.co.yumemi.codecheck.core.data.repository

import jp.co.yumemi.codecheck.core.model.AppError
import jp.co.yumemi.codecheck.core.model.AppResult
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.SearchResult
import jp.co.yumemi.codecheck.core.network.GitHubApiClient
import jp.co.yumemi.codecheck.core.network.dto.GitHubOwnerDto
import jp.co.yumemi.codecheck.core.network.dto.GitHubRepositoryDto
import jp.co.yumemi.codecheck.core.network.dto.GitHubSearchResponseDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DefaultGitHubRepoRepositoryTest {
    @Test
    fun blankQueryReturnsEmptySuccessWithoutCallingApi() =
        runTest {
            val fakeClient = FakeGitHubApiClient()
            val repository = DefaultGitHubRepoRepository(fakeClient)

            val result = repository.searchRepositories("   ")

            val success = assertIs<AppResult.Success<SearchResult>>(result)
            assertEquals(0, fakeClient.searchCallCount)
            assertTrue(success.data.items.isEmpty())
        }

    @Test
    fun searchRepositoriesTrimsQueryAndReturnsMappedResult() =
        runTest {
            val fakeClient =
                FakeGitHubApiClient(
                    searchHandler = { query, page, _ ->
                        assertEquals("compose", query)
                        assertEquals(2, page)
                        GitHubSearchResponseDto(
                            totalCount = 1,
                            incompleteResults = false,
                            items =
                                listOf(
                                    GitHubRepositoryDto(
                                        id = 42L,
                                        name = "compose-multiplatform",
                                        fullName = "JetBrains/compose-multiplatform",
                                        owner = GitHubOwnerDto("JetBrains", "https://example.com/jb.png"),
                                        language = "Kotlin",
                                        stargazersCount = 18000,
                                        watchersCount = 18000,
                                        forksCount = 1300,
                                        openIssuesCount = 500,
                                    ),
                                ),
                        )
                    },
                )
            val repository = DefaultGitHubRepoRepository(fakeClient)

            val result = repository.searchRepositories(query = "  compose  ", page = 2)

            val success = assertIs<AppResult.Success<SearchResult>>(result)
            assertEquals(1, fakeClient.searchCallCount)
            assertEquals(
                "compose-multiplatform",
                success.data.items
                    .first()
                    .name,
            )
        }

    @Test
    fun getRepositoryDetailEnrichesSubscribersCount() =
        runTest {
            val fakeClient =
                FakeGitHubApiClient(
                    detailHandler = { owner, repo ->
                        assertEquals("JetBrains", owner)
                        assertEquals("kotlin", repo)
                        GitHubRepositoryDto(
                            id = 1L,
                            name = "kotlin",
                            fullName = "JetBrains/kotlin",
                            owner = GitHubOwnerDto("JetBrains", "https://example.com/jb.png"),
                            stargazersCount = 50000,
                            watchersCount = 50000,
                            subscribersCount = 1500,
                        )
                    },
                )
            val repository = DefaultGitHubRepoRepository(fakeClient)

            val result = repository.getRepositoryDetail(owner = "JetBrains", name = "kotlin")

            val success = assertIs<AppResult.Success<GitHubRepository>>(result)
            assertEquals(1500, success.data.watchersCount)
        }

    @Test
    fun mapsIoExceptionToNetworkFailureAndSerializationExceptionToSerializationFailure() =
        runTest {
            val ioRepo =
                DefaultGitHubRepoRepository(
                    FakeGitHubApiClient(searchHandler = { _, _, _ -> throw IOException("No internet") }),
                )
            val ioResult = ioRepo.searchRepositories("kotlin")
            assertEquals(AppResult.Failure(AppError.Network), ioResult)

            val serializationRepo =
                DefaultGitHubRepoRepository(
                    FakeGitHubApiClient(detailHandler = { _, _ -> throw SerializationException("bad json") }),
                )
            val serializationResult = serializationRepo.getRepositoryDetail("JetBrains", "kotlin")
            val failure = assertIs<AppResult.Failure>(serializationResult)
            assertIs<AppError.Serialization>(failure.error)
        }

    @Test
    fun rethrowsCancellationExceptionWithoutSwallowing() =
        runTest {
            val cancellingRepo =
                DefaultGitHubRepoRepository(
                    FakeGitHubApiClient(searchHandler = { _, _, _ -> throw CancellationException("cancelled") }),
                )

            assertFailsWith<CancellationException> {
                cancellingRepo.searchRepositories("kotlin")
            }
        }
}

private class FakeGitHubApiClient(
    private val searchHandler: suspend (String, Int, Int) -> GitHubSearchResponseDto = { _, _, _ ->
        GitHubSearchResponseDto(totalCount = 0)
    },
    private val detailHandler: suspend (String, String) -> GitHubRepositoryDto = { owner, repo ->
        GitHubRepositoryDto(
            id = 0L,
            name = repo,
            fullName = "$owner/$repo",
            owner = GitHubOwnerDto(owner, ""),
        )
    },
) : GitHubApiClient {
    var searchCallCount: Int = 0
        private set

    override suspend fun searchRepositories(
        query: String,
        page: Int,
        perPage: Int,
    ): GitHubSearchResponseDto {
        searchCallCount++
        return searchHandler(query, page, perPage)
    }

    override suspend fun getRepositoryDetail(
        owner: String,
        repo: String,
    ): GitHubRepositoryDto = detailHandler(owner, repo)
}
