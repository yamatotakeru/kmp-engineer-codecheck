package jp.co.yumemi.codecheck.composeapp.di

import jp.co.yumemi.codecheck.core.data.repository.GitHubRepoRepository
import jp.co.yumemi.codecheck.core.model.AppResult
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.SearchResult
import jp.co.yumemi.codecheck.core.network.ApiEnvironment
import jp.co.yumemi.codecheck.core.network.GitHubApiClient
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class AppDiTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun initKoinResolvesCoreBindingsAndIsIdempotent() {
        val started = initKoin()
        assertNotNull(started)

        // 二重呼び出し時は例外にならず null を返す
        assertNull(initKoin())

        val koin = KoinPlatformTools.defaultContext().get()
        assertNotNull(koin.get<ApiEnvironment>())
        assertNotNull(koin.get<GitHubApiClient>())
        assertNotNull(koin.get<GitHubRepoRepository>())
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

        initKoin(
            additionalModules =
                listOf(
                    module {
                        single<GitHubRepoRepository> { fakeRepo }
                    },
                ),
        )

        val resolved = KoinPlatformTools.defaultContext().get().get<GitHubRepoRepository>()
        assertSame(fakeRepo, resolved)
        assertEquals(4, appModules().size)
    }
}
