package jp.co.yumemi.codecheck.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KtorGitHubApiClientTest {
    private val testEnvironment =
        ApiEnvironment(
            environment = "test",
            baseUrl = "https://api.github.com",
            enableHttpLogging = false,
            apiToken = "test-secret-token",
        )

    @Test
    fun searchRepositoriesSendsExpectedRequestAndParsesResponse() =
        runTest {
            var capturedPath = ""
            var capturedQuery: String? = null
            var capturedPage: String? = null
            var capturedPerPage: String? = null
            var capturedAccept: String? = null
            var capturedApiVersion: String? = null
            var capturedAuth: String? = null

            val engine =
                MockEngine { request ->
                    capturedPath = request.url.encodedPath
                    capturedQuery = request.url.parameters["q"]
                    capturedPage = request.url.parameters["page"]
                    capturedPerPage = request.url.parameters["per_page"]
                    capturedAccept = request.headers[HttpHeaders.Accept]
                    capturedApiVersion = request.headers["X-GitHub-Api-Version"]
                    capturedAuth = request.headers[HttpHeaders.Authorization]
                    respond(
                        content = SEARCH_SUCCESS_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

            val client = GitHubHttpClientFactory.createWithEngine(engine = engine, environment = testEnvironment)
            try {
                val apiClient = KtorGitHubApiClient(client)
                val response = apiClient.searchRepositories(query = "kotlin", page = 2, perPage = 20)

                assertEquals("/search/repositories", capturedPath)
                assertEquals("kotlin", capturedQuery)
                assertEquals("2", capturedPage)
                assertEquals("20", capturedPerPage)
                assertEquals("application/vnd.github+json", capturedAccept)
                assertEquals("2022-11-28", capturedApiVersion)
                if (supportsEmbeddedApiToken) {
                    assertEquals("Bearer test-secret-token", capturedAuth)
                } else {
                    assertNull(capturedAuth)
                }

                assertEquals(2, response.totalCount)
                assertEquals(2, response.items.size)
                assertEquals("kotlin", response.items[0].name)
                assertEquals("JetBrains", response.items[0].owner?.login)
                assertEquals("Kotlin", response.items[0].language)
                assertNull(response.items[1].language)
                assertNull(response.items[1].owner)
            } finally {
                client.close()
            }
        }

    @Test
    fun searchRepositoriesHandlesEmptyItems() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content = """{"total_count": 0, "incomplete_results": false, "items": []}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

            val client = GitHubHttpClientFactory.createWithEngine(engine = engine, environment = testEnvironment)
            try {
                val response = KtorGitHubApiClient(client).searchRepositories(query = "no-such-repo-xyz")
                assertEquals(0, response.totalCount)
                assertTrue(response.items.isEmpty())
            } finally {
                client.close()
            }
        }

    @Test
    fun getRepositoryDetailParsesSubscribersCount() =
        runTest {
            var capturedPath = ""
            val engine =
                MockEngine { request ->
                    capturedPath = request.url.encodedPath
                    respond(
                        content = REPO_DETAIL_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

            val client = GitHubHttpClientFactory.createWithEngine(engine = engine, environment = testEnvironment)
            try {
                val dto = KtorGitHubApiClient(client).getRepositoryDetail(owner = "JetBrains", repo = "kotlin")
                assertEquals("/repos/JetBrains/kotlin", capturedPath)
                assertEquals(50000, dto.stargazersCount)
                assertEquals(50000, dto.watchersCount)
                assertEquals(1450, dto.subscribersCount)
                assertEquals(6000, dto.forksCount)
                assertEquals(180, dto.openIssuesCount)
            } finally {
                client.close()
            }
        }

    @Test
    fun invalidPaginationAndBlankDetailArgumentsThrowIllegalArgumentException() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content = "{}",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            val client = GitHubHttpClientFactory.createWithEngine(engine = engine, environment = testEnvironment)
            try {
                val apiClient = KtorGitHubApiClient(client)
                assertFailsWith<IllegalArgumentException> {
                    apiClient.searchRepositories(query = "kotlin", page = 0)
                }
                assertFailsWith<IllegalArgumentException> {
                    apiClient.searchRepositories(query = "kotlin", perPage = 0)
                }
                assertFailsWith<IllegalArgumentException> {
                    apiClient.searchRepositories(query = "kotlin", perPage = 101)
                }
                assertFailsWith<IllegalArgumentException> {
                    apiClient.getRepositoryDetail(owner = " ", repo = "kotlin")
                }
                assertFailsWith<IllegalArgumentException> {
                    apiClient.getRepositoryDetail(owner = "JetBrains", repo = "")
                }
            } finally {
                client.close()
            }
        }

    companion object {
        private val SEARCH_SUCCESS_JSON =
            """
            {
              "total_count": 2,
              "incomplete_results": false,
              "items": [
                {
                  "id": 3432266,
                  "name": "kotlin",
                  "full_name": "JetBrains/kotlin",
                  "owner": {
                    "login": "JetBrains",
                    "avatar_url": "https://avatars.githubusercontent.com/u/878437?v=4"
                  },
                  "description": "The Kotlin Programming Language.",
                  "language": "Kotlin",
                  "stargazers_count": 50000,
                  "watchers_count": 50000,
                  "forks_count": 6000,
                  "open_issues_count": 180,
                  "html_url": "https://github.com/JetBrains/kotlin"
                },
                {
                  "id": 999999,
                  "name": "ghost-repo",
                  "full_name": "ghost/ghost-repo",
                  "owner": null,
                  "description": null,
                  "language": null,
                  "stargazers_count": 10,
                  "watchers_count": 10,
                  "forks_count": 1,
                  "open_issues_count": 0,
                  "html_url": "https://github.com/ghost/ghost-repo"
                }
              ]
            }
            """.trimIndent()

        private val REPO_DETAIL_JSON =
            """
            {
              "id": 3432266,
              "name": "kotlin",
              "full_name": "JetBrains/kotlin",
              "owner": {
                "login": "JetBrains",
                "avatar_url": "https://avatars.githubusercontent.com/u/878437?v=4"
              },
              "description": "The Kotlin Programming Language.",
              "language": "Kotlin",
              "stargazers_count": 50000,
              "watchers_count": 50000,
              "subscribers_count": 1450,
              "forks_count": 6000,
              "open_issues_count": 180,
              "html_url": "https://github.com/JetBrains/kotlin"
            }
            """.trimIndent()
    }
}
