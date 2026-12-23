package jp.co.yumemi.codecheck.composeapp.di

import io.ktor.client.HttpClient
import jp.co.yumemi.codecheck.core.data.repository.GitHubRepoRepository
import jp.co.yumemi.codecheck.core.model.AppResult
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.SearchResult
import jp.co.yumemi.codecheck.core.network.ApiEnvironment
import jp.co.yumemi.codecheck.core.network.GitHubApiClient
import kotlinx.coroutines.isActive
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.get
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AppDiTest : KoinTest {
    @BeforeTest
    fun setUp() {
        stopKoin()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun initKoinResolvesCoreBindingsClosesHttpClientAndIsIdempotent() {
        val started = initKoin()
        assertNotNull(started)

        // 二重呼び出し時は例外にならず null を返す
        assertNull(initKoin())

        assertNotNull(get<ApiEnvironment>())
        val httpClient = get<HttpClient>()
        assertTrue(httpClient.isActive)
        assertNotNull(get<GitHubApiClient>())
        assertNotNull(get<GitHubRepoRepository>())

        // Koin 停止時に onClose で HttpClient が確実にクローズされることを検証
        stopKoin()
        assertFalse(httpClient.isActive)
    }

    @Test
    fun additionalModulesCanOverrideRepositoryWithFake() {
        val fakeRepo =
            object : GitHubRepoRepository {
                override suspend fun searchRepositories(
                    query: String,
                    page: Int,
                ): AppResult<SearchResult> = AppResult.Success(SearchResult(0, false, emptyList()))

                override suspend fun getRepositoryDetail(
                    owner: String,
                    name: String,
                ): AppResult<GitHubRepository> = error("Not used in DI override test")
            }

        assertNotNull(
            initKoin(
                additionalModules =
                    listOf(
                        module {
                            single<GitHubRepoRepository> { fakeRepo }
                        },
                    ),
            ),
        )

        val resolved = get<GitHubRepoRepository>()
        assertSame(fakeRepo, resolved)
        assertEquals(4, appModules().size)
    }
}
