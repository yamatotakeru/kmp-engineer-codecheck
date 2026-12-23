package jp.co.yumemi.codecheck.core.data.mapper

import jp.co.yumemi.codecheck.core.model.RepositoryId
import jp.co.yumemi.codecheck.core.network.dto.GitHubOwnerDto
import jp.co.yumemi.codecheck.core.network.dto.GitHubRepositoryDto
import jp.co.yumemi.codecheck.core.network.dto.GitHubSearchResponseDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GitHubRepositoryMapperTest {
    @Test
    fun prefersSubscribersCountOverWatchersCountWhenPresent() {
        val dto =
            GitHubRepositoryDto(
                id = 100L,
                name = "kotlin",
                fullName = "JetBrains/kotlin",
                owner = GitHubOwnerDto(login = "JetBrains", avatarUrl = "https://example.com/a.png"),
                description = "Kotlin language",
                language = "Kotlin",
                stargazersCount = 50000,
                watchersCount = 50000,
                subscribersCount = 1420,
                forksCount = 6000,
                openIssuesCount = 180,
                htmlUrl = "https://github.com/JetBrains/kotlin",
            )

        val domain = dto.toDomain()

        assertEquals(RepositoryId(100L), domain.id)
        assertEquals("kotlin", domain.name)
        assertEquals("JetBrains/kotlin", domain.fullName)
        assertEquals("JetBrains", domain.ownerName)
        assertEquals("https://example.com/a.png", domain.ownerAvatarUrl)
        assertEquals("Kotlin language", domain.description)
        assertEquals("Kotlin", domain.language)
        assertEquals(50000, domain.stargazersCount)
        assertEquals(1420, domain.watchersCount)
        assertEquals(6000, domain.forksCount)
        assertEquals(180, domain.openIssuesCount)
        assertEquals("https://github.com/JetBrains/kotlin", domain.htmlUrl)
    }

    @Test
    fun fallsBackToWatchersCountAndHandlesNullOwnerAndBlankFields() {
        val dto =
            GitHubRepositoryDto(
                id = 200L,
                name = "minimal",
                fullName = "ghost/minimal",
                owner = null,
                description = "   ",
                language = "",
                stargazersCount = 12,
                watchersCount = 12,
                subscribersCount = null,
                forksCount = 0,
                openIssuesCount = 0,
            )

        val domain = dto.toDomain()

        assertEquals("", domain.ownerName)
        assertEquals("", domain.ownerAvatarUrl)
        assertNull(domain.description)
        assertNull(domain.language)
        assertEquals(12, domain.watchersCount)
    }

    @Test
    fun mapsSearchResponseDtoToSearchResult() {
        val response =
            GitHubSearchResponseDto(
                totalCount = 1,
                incompleteResults = true,
                items =
                    listOf(
                        GitHubRepositoryDto(
                            id = 1L,
                            name = "sample",
                            fullName = "org/sample",
                            owner = GitHubOwnerDto("org", "https://example.com/org.png"),
                        ),
                    ),
            )

        val result = response.toDomain()

        assertEquals(1, result.totalCount)
        assertTrue(result.incompleteResults)
        assertEquals(1, result.items.size)
        assertEquals("sample", result.items.first().name)
    }
}
