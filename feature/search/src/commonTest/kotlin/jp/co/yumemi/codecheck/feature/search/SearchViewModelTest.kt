package jp.co.yumemi.codecheck.feature.search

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
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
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
    fun initialState_isEmptyAndInitialContent() {
        val fakeRepository = FakeGitHubRepoRepository()
        val viewModel = SearchViewModel(fakeRepository)

        assertEquals(SearchUiState(), viewModel.uiState.value)
        assertEquals(emptyList(), fakeRepository.searchedQueries)
    }

    @Test
    fun onSearch_withBlankQuery_cancelsInFlightSearchAndResetsSubmittedStateToInitial() =
        runTest(testDispatcher) {
            val pendingDeferred = CompletableDeferred<AppResult<SearchResult>>()
            val fakeRepository =
                FakeGitHubRepoRepository(
                    searchHandler = { pendingDeferred.await() },
                )
            val viewModel = SearchViewModel(fakeRepository)

            // 先に通信中（Loading）状態を作ってから空白検索でリセットされることを検証
            viewModel.onQueryChange("kotlin")
            viewModel.onSearch()
            testScheduler.runCurrent()
            assertEquals("kotlin", viewModel.uiState.value.submittedQuery)
            assertEquals(SearchContent.Loading, viewModel.uiState.value.content)

            viewModel.onQueryChange("   ")
            viewModel.onSearch()

            pendingDeferred.complete(
                AppResult.Success(
                    SearchResult(
                        totalCount = 1,
                        incompleteResults = false,
                        items = listOf(createSampleRepository(id = 1L, name = "kotlin")),
                    ),
                ),
            )
            advanceUntilIdle()

            assertEquals(listOf("kotlin"), fakeRepository.searchedQueries)
            assertEquals("", viewModel.uiState.value.submittedQuery)
            assertEquals(SearchContent.Initial, viewModel.uiState.value.content)
        }

    @Test
    fun onSearch_successWithItems_emitsLoadingThenSuccess() =
        runTest(testDispatcher) {
            val sampleRepo = createSampleRepository(id = 1L, name = "kotlin")
            val fakeRepository =
                FakeGitHubRepoRepository(
                    searchHandler = {
                        AppResult.Success(
                            SearchResult(
                                totalCount = 120,
                                incompleteResults = false,
                                items = listOf(sampleRepo),
                            ),
                        )
                    },
                )
            val viewModel = SearchViewModel(fakeRepository)

            viewModel.uiState.test {
                assertEquals(SearchContent.Initial, awaitItem().content)

                viewModel.onQueryChange("  kotlin  ")
                assertEquals("  kotlin  ", awaitItem().query)

                viewModel.onSearch()
                val loadingState = awaitItem()
                assertEquals("kotlin", loadingState.submittedQuery)
                assertEquals(SearchContent.Loading, loadingState.content)

                val successState = awaitItem()
                val content = assertIs<SearchContent.Success>(successState.content)
                assertEquals(120, content.totalCount)
                assertEquals(listOf(sampleRepo), content.items)
                assertEquals(listOf("kotlin"), fakeRepository.searchedQueries)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun onSearch_successWithNoItems_emitsEmpty() =
        runTest(testDispatcher) {
            val fakeRepository =
                FakeGitHubRepoRepository(
                    searchHandler = {
                        AppResult.Success(
                            SearchResult(
                                totalCount = 0,
                                incompleteResults = false,
                                items = emptyList(),
                            ),
                        )
                    },
                )
            val viewModel = SearchViewModel(fakeRepository)

            viewModel.onQueryChange("nonexistent-repo-xyz")
            viewModel.onSearch()
            advanceUntilIdle()

            assertEquals(SearchContent.Empty, viewModel.uiState.value.content)
        }

    @Test
    fun onSearch_failure_emitsErrorAndRetrySyncsSubmittedQuery() =
        runTest(testDispatcher) {
            var shouldFail = true
            val recoveredRepo = createSampleRepository(id = 2L, name = "compose-multiplatform")
            val fakeRepository =
                FakeGitHubRepoRepository(
                    searchHandler = {
                        if (shouldFail) {
                            AppResult.Failure(AppError.RateLimit(retryAfterSeconds = 30L))
                        } else {
                            AppResult.Success(
                                SearchResult(
                                    totalCount = 1,
                                    incompleteResults = false,
                                    items = listOf(recoveredRepo),
                                ),
                            )
                        }
                    },
                )
            val viewModel = SearchViewModel(fakeRepository)

            viewModel.onQueryChange("compose")
            viewModel.onSearch()
            advanceUntilIdle()

            val errorContent = assertIs<SearchContent.Error>(viewModel.uiState.value.content)
            assertEquals(AppError.RateLimit(retryAfterSeconds = 30L), errorContent.error)

            // ユーザーがエラー中に入力欄を書き換えてからリトライしても submittedQuery に同期される
            viewModel.onQueryChange("unfinished-draft")
            shouldFail = false
            viewModel.onRetry()
            advanceUntilIdle()

            assertEquals("compose", viewModel.uiState.value.query)
            assertEquals("compose", viewModel.uiState.value.submittedQuery)
            val successContent = assertIs<SearchContent.Success>(viewModel.uiState.value.content)
            assertEquals(listOf(recoveredRepo), successContent.items)
            assertEquals(listOf("compose", "compose"), fakeRepository.searchedQueries)
        }

    @Test
    fun onRetry_whenSubmittedQueryIsBlank_fallsBackToTrimmedQueryOrNoOpsIfBlank() =
        runTest(testDispatcher) {
            val repo = createSampleRepository(id = 4L, name = "kotlin")
            val fakeRepository =
                FakeGitHubRepoRepository(
                    searchHandler = {
                        AppResult.Success(
                            SearchResult(
                                totalCount = 1,
                                incompleteResults = false,
                                items = listOf(repo),
                            ),
                        )
                    },
                )
            val viewModel = SearchViewModel(fakeRepository)

            // 両方ブランクのときは API を呼ばず初期状態のまま
            viewModel.onQueryChange("   ")
            viewModel.onRetry()
            advanceUntilIdle()
            assertEquals(emptyList(), fakeRepository.searchedQueries)
            assertEquals(SearchContent.Initial, viewModel.uiState.value.content)

            // submittedQuery が空でも query に値があればトリムして検索する
            viewModel.onQueryChange("  kotlin  ")
            viewModel.onRetry()
            advanceUntilIdle()
            assertEquals(listOf("kotlin"), fakeRepository.searchedQueries)
            assertEquals("kotlin", viewModel.uiState.value.query)
            assertEquals("kotlin", viewModel.uiState.value.submittedQuery)
            assertIs<SearchContent.Success>(viewModel.uiState.value.content)
        }

    @Test
    fun onSearch_rapidSecondSearch_ignoresStaleFirstResponseWhileLoadingAndAfterSuccess() =
        runTest(testDispatcher) {
            val firstDeferred = CompletableDeferred<AppResult<SearchResult>>()
            val secondDeferred = CompletableDeferred<AppResult<SearchResult>>()
            val firstRepo = createSampleRepository(id = 10L, name = "stale-first")
            val secondRepo = createSampleRepository(id = 20L, name = "fresh-second")

            val fakeRepository =
                FakeGitHubRepoRepository(
                    searchHandler = { query ->
                        if (query == "first") firstDeferred.await() else secondDeferred.await()
                    },
                )
            val viewModel = SearchViewModel(fakeRepository)

            viewModel.onQueryChange("first")
            viewModel.onSearch()
            testScheduler.runCurrent()

            viewModel.onQueryChange("second")
            viewModel.onSearch()
            testScheduler.runCurrent()
            assertEquals(listOf("first", "second"), fakeRepository.searchedQueries)

            // 2件目がまだ Loading の間に1件目が完了しても状態を上書きしない
            firstDeferred.complete(
                AppResult.Success(
                    SearchResult(totalCount = 1, incompleteResults = false, items = listOf(firstRepo)),
                ),
            )
            testScheduler.runCurrent()
            assertEquals(SearchContent.Loading, viewModel.uiState.value.content)

            // 2件目の完了で正しく最新結果へ遷移する
            secondDeferred.complete(
                AppResult.Success(
                    SearchResult(totalCount = 1, incompleteResults = false, items = listOf(secondRepo)),
                ),
            )
            advanceUntilIdle()

            val successContent = assertIs<SearchContent.Success>(viewModel.uiState.value.content)
            assertEquals("second", viewModel.uiState.value.submittedQuery)
            assertEquals(listOf(secondRepo), successContent.items)
        }

    @Test
    fun onClearQuery_cancelsInFlightSearchAndResetsState() =
        runTest(testDispatcher) {
            val pendingDeferred = CompletableDeferred<AppResult<SearchResult>>()
            val fakeRepository =
                FakeGitHubRepoRepository(
                    searchHandler = { pendingDeferred.await() },
                )
            val viewModel = SearchViewModel(fakeRepository)

            viewModel.onQueryChange("ktor")
            viewModel.onSearch()
            testScheduler.runCurrent()
            assertEquals(SearchContent.Loading, viewModel.uiState.value.content)

            viewModel.onClearQuery()
            pendingDeferred.complete(
                AppResult.Success(
                    SearchResult(
                        totalCount = 1,
                        incompleteResults = false,
                        items = listOf(createSampleRepository(id = 3L, name = "ktor")),
                    ),
                ),
            )
            advanceUntilIdle()

            assertEquals(SearchUiState(), viewModel.uiState.value)
        }

    private class FakeGitHubRepoRepository(
        private val searchHandler: suspend (String) -> AppResult<SearchResult> = {
            AppResult.Success(SearchResult(totalCount = 0, incompleteResults = false, items = emptyList()))
        },
    ) : GitHubRepoRepository {
        val searchedQueries = mutableListOf<String>()

        override suspend fun searchRepositories(
            query: String,
            page: Int,
        ): AppResult<SearchResult> {
            searchedQueries += query
            return searchHandler(query)
        }

        override suspend fun getRepositoryDetail(
            owner: String,
            name: String,
        ): AppResult<GitHubRepository> = AppResult.Failure(AppError.Unknown("Not used in SearchViewModelTest"))
    }

    private fun createSampleRepository(
        id: Long,
        name: String,
    ): GitHubRepository =
        GitHubRepository(
            id = RepositoryId(id),
            name = name,
            fullName = "JetBrains/$name",
            ownerName = "JetBrains",
            ownerAvatarUrl = "https://avatars.githubusercontent.com/u/878437?v=4",
            description = "Sample repository",
            language = "Kotlin",
            stargazersCount = 50_000,
            watchersCount = 2_000,
            forksCount = 6_000,
            openIssuesCount = 120,
            htmlUrl = "https://github.com/JetBrains/$name",
        )
}
