package jp.co.yumemi.codecheck.feature.detail

import app.cash.turbine.test
import jp.co.yumemi.codecheck.core.data.repository.GitHubRepoRepository
import jp.co.yumemi.codecheck.core.model.AppError
import jp.co.yumemi.codecheck.core.model.AppResult
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.RepositoryId
import jp.co.yumemi.codecheck.core.model.SearchResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    private lateinit var testDispatcher: TestDispatcher

    @BeforeTest
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectRepository_immediatelyDisplaysSearchItemThenUpdatesWatchersCount() =
        runTest(testDispatcher) {
            val searchItem = createSampleRepository(id = 1L, name = "kotlin", watchersCount = 50_000)
            val detailedItem = searchItem.copy(watchersCount = 1_450)
            val fakeRepository =
                FakeGitHubRepoRepository(
                    detailHandler = { _, _ -> AppResult.Success(detailedItem) },
                )
            val viewModel = DetailViewModel(fakeRepository)

            viewModel.uiState.test {
                assertEquals(DetailUiState(), awaitItem())

                viewModel.selectRepository(searchItem)
                val loadingState = awaitItem()
                assertEquals(searchItem, loadingState.repository)
                assertTrue(loadingState.isRefreshingDetail)
                assertNull(loadingState.refreshError)

                val enrichedState = awaitItem()
                assertEquals(detailedItem, enrichedState.repository)
                assertEquals(1_450, enrichedState.repository?.watchersCount)
                assertFalse(enrichedState.isRefreshingDetail)
                assertNull(enrichedState.refreshError)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun selectRepository_whenSameRepoSelectedWhileRefreshingOrLoaded_skipsDuplicateFetch() =
        runTest(testDispatcher) {
            val deferred = CompletableDeferred<AppResult<GitHubRepository>>()
            val searchItem = createSampleRepository(id = 1L, name = "kotlin", watchersCount = 50_000)
            val fakeRepository =
                FakeGitHubRepoRepository(
                    detailHandler = { _, _ -> deferred.await() },
                )
            val viewModel = DetailViewModel(fakeRepository)

            viewModel.selectRepository(searchItem)
            testScheduler.runCurrent()
            // 通信中に同一リポジトリを再選択しても重複 API コールしない
            viewModel.selectRepository(searchItem)
            testScheduler.runCurrent()
            assertEquals(1, fakeRepository.detailRequests.size)

            deferred.complete(AppResult.Success(searchItem.copy(watchersCount = 1_450)))
            advanceUntilIdle()

            // 取得成功後に同一リポジトリを再選択しても重複 API コールしない
            viewModel.selectRepository(searchItem)
            advanceUntilIdle()
            assertEquals(1, fakeRepository.detailRequests.size)
        }

    @Test
    fun selectRepository_whenSameRepoSelectedInErrorState_allowsRefetchAndRecovers() =
        runTest(testDispatcher) {
            var shouldFail = true
            val searchItem = createSampleRepository(id = 7L, name = "coroutines", watchersCount = 13_000)
            val detailedItem = searchItem.copy(watchersCount = 340)
            val fakeRepository =
                FakeGitHubRepoRepository(
                    detailHandler = { _, _ ->
                        if (shouldFail) {
                            AppResult.Failure(AppError.Timeout)
                        } else {
                            AppResult.Success(detailedItem)
                        }
                    },
                )
            val viewModel = DetailViewModel(fakeRepository)

            viewModel.selectRepository(searchItem)
            advanceUntilIdle()
            assertEquals(AppError.Timeout, viewModel.uiState.value.refreshError)

            // エラー状態から同一リポジトリを再選択した場合は再取得を許可する
            shouldFail = false
            viewModel.selectRepository(searchItem)
            advanceUntilIdle()

            assertEquals(2, fakeRepository.detailRequests.size)
            assertEquals(detailedItem, viewModel.uiState.value.repository)
            assertFalse(viewModel.uiState.value.isRefreshingDetail)
            assertNull(viewModel.uiState.value.refreshError)
        }

    @Test
    fun selectRepository_failureRetainsSearchItemAndAllowsRetry() =
        runTest(testDispatcher) {
            var shouldFail = true
            val searchItem = createSampleRepository(id = 2L, name = "ktor", watchersCount = 13_000)
            val detailedItem = searchItem.copy(watchersCount = 310)
            val fakeRepository =
                FakeGitHubRepoRepository(
                    detailHandler = { _, _ ->
                        if (shouldFail) {
                            AppResult.Failure(AppError.Network)
                        } else {
                            AppResult.Success(detailedItem)
                        }
                    },
                )
            val viewModel = DetailViewModel(fakeRepository)

            viewModel.selectRepository(searchItem)
            advanceUntilIdle()

            assertEquals(searchItem, viewModel.uiState.value.repository)
            assertFalse(viewModel.uiState.value.isRefreshingDetail)
            assertEquals(AppError.Network, viewModel.uiState.value.refreshError)

            shouldFail = false
            viewModel.retryRefresh()
            advanceUntilIdle()

            assertEquals(detailedItem, viewModel.uiState.value.repository)
            assertFalse(viewModel.uiState.value.isRefreshingDetail)
            assertNull(viewModel.uiState.value.refreshError)
            assertEquals(2, fakeRepository.detailRequests.size)
        }

    @Test
    fun retryRefresh_whenUnselectedOrAlreadyRefreshing_ignoresCall() =
        runTest(testDispatcher) {
            val deferred = CompletableDeferred<AppResult<GitHubRepository>>()
            val searchItem = createSampleRepository(id = 3L, name = "compose", watchersCount = 10_000)
            val fakeRepository =
                FakeGitHubRepoRepository(
                    detailHandler = { _, _ -> deferred.await() },
                )
            val viewModel = DetailViewModel(fakeRepository)

            // 未選択時はノーオペレーション
            viewModel.retryRefresh()
            advanceUntilIdle()
            assertEquals(emptyList(), fakeRepository.detailRequests)

            // 通信中の再試行連打は無視される
            viewModel.selectRepository(searchItem)
            testScheduler.runCurrent()
            viewModel.retryRefresh()
            testScheduler.runCurrent()
            assertEquals(1, fakeRepository.detailRequests.size)

            deferred.complete(AppResult.Success(searchItem.copy(watchersCount = 500)))
            advanceUntilIdle()

            assertEquals(
                500,
                viewModel.uiState.value.repository
                    ?.watchersCount,
            )
            assertFalse(viewModel.uiState.value.isRefreshingDetail)
            assertNull(viewModel.uiState.value.refreshError)
        }

    @Test
    fun selectRepository_switchingRapidly_ignoresStaleFirstResponse() =
        runTest(testDispatcher) {
            val firstDeferred = CompletableDeferred<AppResult<GitHubRepository>>()
            val secondDeferred = CompletableDeferred<AppResult<GitHubRepository>>()
            val repoA = createSampleRepository(id = 10L, name = "repo-a", watchersCount = 100)
            val repoB = createSampleRepository(id = 20L, name = "repo-b", watchersCount = 200)

            val fakeRepository =
                FakeGitHubRepoRepository(
                    detailHandler = { _, name ->
                        if (name == "repo-a") firstDeferred.await() else secondDeferred.await()
                    },
                )
            val viewModel = DetailViewModel(fakeRepository)

            viewModel.selectRepository(repoA)
            testScheduler.runCurrent()

            viewModel.selectRepository(repoB)
            testScheduler.runCurrent()
            assertEquals(2, fakeRepository.detailRequests.size)

            // repoB がまだ取得中の間に古い repoA のレスポンスが到着しても無視される
            firstDeferred.complete(AppResult.Success(repoA.copy(watchersCount = 999)))
            testScheduler.runCurrent()
            assertEquals(repoB, viewModel.uiState.value.repository)
            assertTrue(viewModel.uiState.value.isRefreshingDetail)

            val detailedB = repoB.copy(watchersCount = 42)
            secondDeferred.complete(AppResult.Success(detailedB))
            advanceUntilIdle()

            assertEquals(detailedB, viewModel.uiState.value.repository)
            assertFalse(viewModel.uiState.value.isRefreshingDetail)
        }

    @Test
    fun selectRepository_withBlankOwnerOrName_skipsDetailApiCall() =
        runTest(testDispatcher) {
            val fakeRepository = FakeGitHubRepoRepository()
            val viewModel = DetailViewModel(fakeRepository)

            val repoWithoutOwner =
                createSampleRepository(id = 99L, name = "orphan", watchersCount = 10)
                    .copy(ownerName = "")
            viewModel.selectRepository(repoWithoutOwner)
            advanceUntilIdle()
            assertEquals(repoWithoutOwner, viewModel.uiState.value.repository)
            assertFalse(viewModel.uiState.value.isRefreshingDetail)
            assertEquals(emptyList(), fakeRepository.detailRequests)

            val repoWithoutName =
                createSampleRepository(id = 100L, name = "", watchersCount = 10)
            viewModel.selectRepository(repoWithoutName)
            advanceUntilIdle()
            assertEquals(repoWithoutName, viewModel.uiState.value.repository)
            assertFalse(viewModel.uiState.value.isRefreshingDetail)
            assertEquals(emptyList(), fakeRepository.detailRequests)
        }

    @Test
    fun clearSelection_resetsStateAndCancelsInFlightFetch() =
        runTest(testDispatcher) {
            val deferred = CompletableDeferred<AppResult<GitHubRepository>>()
            val repo = createSampleRepository(id = 5L, name = "koin", watchersCount = 9_000)
            val fakeRepository =
                FakeGitHubRepoRepository(
                    detailHandler = { _, _ -> deferred.await() },
                )
            val viewModel = DetailViewModel(fakeRepository)

            viewModel.selectRepository(repo)
            testScheduler.runCurrent()
            viewModel.clearSelection()
            deferred.complete(AppResult.Success(repo.copy(watchersCount = 123)))
            advanceUntilIdle()

            assertEquals(DetailUiState(), viewModel.uiState.value)
        }

    @Test
    fun formatWithCommas_formatsZeroLargeNegativeAndMinIntSafely() {
        assertEquals("0", 0.formatWithCommas())
        assertEquals("999", 999.formatWithCommas())
        assertEquals("1,000", 1_000.formatWithCommas())
        assertEquals("405,123", 405_123.formatWithCommas())
        assertEquals("1,234,567", 1_234_567.formatWithCommas())
        assertEquals("-12,345", (-12_345).formatWithCommas())
        assertEquals("-2,147,483,648", Int.MIN_VALUE.formatWithCommas())
    }

    private class FakeGitHubRepoRepository(
        private val detailHandler: suspend (String, String) -> AppResult<GitHubRepository> = { _, _ ->
            AppResult.Failure(AppError.Unknown("Unexpected call"))
        },
    ) : GitHubRepoRepository {
        val detailRequests = mutableListOf<Pair<String, String>>()

        override suspend fun searchRepositories(
            query: String,
            page: Int,
        ): AppResult<SearchResult> = AppResult.Failure(AppError.Unknown("Not used in DetailViewModelTest"))

        override suspend fun getRepositoryDetail(
            owner: String,
            name: String,
        ): AppResult<GitHubRepository> {
            detailRequests += owner to name
            return detailHandler(owner, name)
        }
    }

    private fun createSampleRepository(
        id: Long,
        name: String,
        watchersCount: Int,
    ): GitHubRepository =
        GitHubRepository(
            id = RepositoryId(id),
            name = name,
            fullName = "JetBrains/$name",
            ownerName = "JetBrains",
            ownerAvatarUrl = "",
            description = "Sample repository",
            language = "Kotlin",
            stargazersCount = 50_000,
            watchersCount = watchersCount,
            forksCount = 6_000,
            openIssuesCount = 120,
            htmlUrl = "https://github.com/JetBrains/$name",
        )
}
