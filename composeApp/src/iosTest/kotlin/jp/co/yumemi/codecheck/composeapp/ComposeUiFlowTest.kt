package jp.co.yumemi.codecheck.composeapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import jp.co.yumemi.codecheck.core.designsystem.theme.CodeCheckTheme
import jp.co.yumemi.codecheck.core.designsystem.theme.ThemeMode
import jp.co.yumemi.codecheck.core.model.AppError
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.RepositoryId
import jp.co.yumemi.codecheck.feature.detail.DetailScreen
import jp.co.yumemi.codecheck.feature.detail.DetailUiState
import jp.co.yumemi.codecheck.feature.search.SearchContent
import jp.co.yumemi.codecheck.feature.search.SearchScreen
import jp.co.yumemi.codecheck.feature.search.SearchUiState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ComposeUiFlowTest {
    private val sampleRepository =
        GitHubRepository(
            id = RepositoryId(42L),
            name = "compose-multiplatform",
            fullName = "JetBrains/compose-multiplatform",
            ownerName = "JetBrains",
            ownerAvatarUrl = "",
            description = "Declarative UI framework for Kotlin Multiplatform",
            language = "Kotlin",
            stargazersCount = 18_500,
            watchersCount = 420,
            forksCount = 1_320,
            openIssuesCount = 512,
            htmlUrl = "https://github.com/JetBrains/compose-multiplatform",
        )

    @Test
    fun compactFlow_searchToDetailAndBack_verifiesAllSevenMetricCards() =
        runComposeUiTest {
            setContent {
                CompactFlowHarness(sampleRepository = sampleRepository)
            }

            onNodeWithTag("adaptive_single_pane").assertIsDisplayed()
            onNodeWithTag("search_initial_state").assertIsDisplayed()
            onNodeWithTag("app_bar_back_button").assertDoesNotExist()

            onNodeWithTag("search_input").performTextInput("compose")
            onNodeWithTag("search_submit_button").performClick()

            onNodeWithTag("search_results_list").assertIsDisplayed()
            onNodeWithTag("repo_item_42").assertIsDisplayed().performClick()

            // 各タグノードと値の対応を直接チェーンして必須7項目すべてを厳密に検証
            onNodeWithTag("detail_repo_name").assertIsDisplayed().assertTextContains("compose-multiplatform")
            onNodeWithTag("detail_owner_avatar").assertIsDisplayed()
            onNodeWithTag("detail_language").assertIsDisplayed().assertTextContains("Kotlin")
            onNodeWithTag("detail_stars").assertIsDisplayed().assertTextContains("18,500")
            onNodeWithTag("detail_watchers").assertIsDisplayed().assertTextContains("420")
            onNodeWithTag("detail_forks").assertIsDisplayed().assertTextContains("1,320")
            onNodeWithTag("detail_issues").assertIsDisplayed().assertTextContains("512")

            // 戻る操作で検索一覧へ復帰し、戻るボタン消去・結果維持を検証
            onNodeWithTag("app_bar_back_button").assertIsDisplayed().performClick()
            onNodeWithTag("app_bar_back_button").assertDoesNotExist()
            onNodeWithTag("search_results_list").assertIsDisplayed()
            onNodeWithTag("repo_item_42").assertIsDisplayed()
        }

    @Test
    fun expandedTwoPane_displaysBothPanesHighlightsSelectionAndTogglesTheme() =
        runComposeUiTest {
            var currentTheme by mutableStateOf(ThemeMode.SYSTEM)
            setContent {
                ExpandedTwoPaneHarness(
                    sampleRepository = sampleRepository,
                    themeMode = currentTheme,
                    onToggleTheme = { currentTheme = currentTheme.next() },
                )
            }

            onNodeWithTag("adaptive_two_pane").assertIsDisplayed()
            onNodeWithTag("adaptive_search_pane").assertIsDisplayed()
            onNodeWithTag("adaptive_detail_pane").assertIsDisplayed()
            onNodeWithTag("app_bar_back_button").assertDoesNotExist()
            onNodeWithTag("detail_empty_placeholder").assertIsDisplayed()
            onNodeWithText("DEV").assertIsDisplayed()

            onNodeWithTag("repo_item_42").performClick()
            onNodeWithTag("repo_item_42").assertIsSelected()
            onNodeWithTag("app_bar_back_button").assertDoesNotExist()
            onNodeWithTag("detail_repo_name").assertIsDisplayed().assertTextContains("compose-multiplatform")
            onNodeWithTag("detail_stars").assertIsDisplayed().assertTextContains("18,500")

            onNodeWithTag("theme_toggle_button").performClick()
            assertEquals(ThemeMode.LIGHT, currentTheme)
            onNodeWithTag("theme_toggle_button").performClick()
            assertEquals(ThemeMode.DARK, currentTheme)
        }

    @Test
    fun errorStates_searchRetryAndDetailFallbackBannerRetryInvokeCallbacks() =
        runComposeUiTest {
            var searchRetryCount = 0
            var detailRetryCount = 0

            setContent {
                ErrorStatesHarness(
                    sampleRepository = sampleRepository,
                    onSearchRetry = { searchRetryCount++ },
                    onDetailRetry = { detailRetryCount++ },
                )
            }

            onNodeWithTag("search_error_state").assertIsDisplayed()
            onNodeWithTag("status_placeholder_action").performClick()
            assertEquals(1, searchRetryCount)

            onNodeWithTag("detail_refresh_error_banner").assertIsDisplayed()
            onNodeWithTag("detail_retry_button").performClick()
            assertEquals(1, detailRetryCount)
        }

    @Test
    fun emptySearchAndNullLanguageDetail_renderFallbacksSafely() =
        runComposeUiTest {
            val repoWithoutOptionalFields =
                sampleRepository.copy(
                    description = null,
                    language = null,
                    stargazersCount = 0,
                    watchersCount = 0,
                    forksCount = 0,
                    openIssuesCount = 0,
                )

            setContent {
                CodeCheckTheme {
                    AdaptiveCodeCheckScaffold(
                        isExpanded = true,
                        showDetailInCompact = false,
                        selectedRepositoryName = repoWithoutOptionalFields.name,
                        themeMode = ThemeMode.DARK,
                        isDevEnvironment = false,
                        onToggleTheme = {},
                        onBackFromDetail = {},
                        searchPane = {
                            SearchScreen(
                                uiState =
                                    SearchUiState(
                                        query = "no-match",
                                        submittedQuery = "no-match",
                                        content = SearchContent.Empty,
                                    ),
                                selectedRepositoryId = null,
                                onQueryChange = {},
                                onSearch = {},
                                onClearQuery = {},
                                onRetry = {},
                                onRepositoryClick = {},
                            )
                        },
                        detailPane = {
                            DetailScreen(
                                uiState = DetailUiState(repository = repoWithoutOptionalFields),
                                showBackButton = false,
                                onBackClick = {},
                                onRetryRefresh = {},
                            )
                        },
                    )
                }
            }

            onNodeWithTag("search_empty_state").assertIsDisplayed()
            onNodeWithTag("detail_repo_name").assertIsDisplayed().assertTextContains("compose-multiplatform")
            onNodeWithTag("detail_language").assertIsDisplayed()
            onNodeWithTag("detail_stars").assertIsDisplayed().assertTextContains("0")
        }
}

@Composable
private fun CompactFlowHarness(sampleRepository: GitHubRepository) {
    var themeMode by remember { mutableStateOf(ThemeMode.LIGHT) }
    var searchState by remember { mutableStateOf(SearchUiState()) }
    var selectedRepo by remember { mutableStateOf<GitHubRepository?>(null) }
    var showDetail by remember { mutableStateOf(false) }

    CodeCheckTheme(themeMode = themeMode) {
        AdaptiveCodeCheckScaffold(
            isExpanded = false,
            showDetailInCompact = showDetail && selectedRepo != null,
            selectedRepositoryName = selectedRepo?.name,
            themeMode = themeMode,
            isDevEnvironment = false,
            onToggleTheme = { themeMode = themeMode.next() },
            onBackFromDetail = { showDetail = false },
            searchPane = {
                SearchScreen(
                    uiState = searchState,
                    selectedRepositoryId = null,
                    onQueryChange = { searchState = searchState.copy(query = it) },
                    onSearch = {
                        searchState =
                            searchState.copy(
                                submittedQuery = searchState.query,
                                content =
                                    SearchContent.Success(
                                        totalCount = 1,
                                        items = listOf(sampleRepository),
                                    ),
                            )
                    },
                    onClearQuery = { searchState = SearchUiState() },
                    onRetry = {},
                    onRepositoryClick = { repo ->
                        selectedRepo = repo
                        showDetail = true
                    },
                )
            },
            detailPane = {
                DetailScreen(
                    uiState = DetailUiState(repository = selectedRepo),
                    showBackButton = false,
                    onBackClick = { showDetail = false },
                    onRetryRefresh = {},
                )
            },
        )
    }
}

@Composable
private fun ExpandedTwoPaneHarness(
    sampleRepository: GitHubRepository,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
) {
    var selectedRepo by remember { mutableStateOf<GitHubRepository?>(null) }

    CodeCheckTheme(themeMode = themeMode) {
        AdaptiveCodeCheckScaffold(
            isExpanded = true,
            showDetailInCompact = false,
            selectedRepositoryName = selectedRepo?.name,
            themeMode = themeMode,
            isDevEnvironment = true,
            onToggleTheme = onToggleTheme,
            onBackFromDetail = {},
            searchPane = {
                SearchScreen(
                    uiState =
                        SearchUiState(
                            query = "compose",
                            submittedQuery = "compose",
                            content =
                                SearchContent.Success(
                                    totalCount = 1,
                                    items = listOf(sampleRepository),
                                ),
                        ),
                    selectedRepositoryId = selectedRepo?.id,
                    onQueryChange = {},
                    onSearch = {},
                    onClearQuery = {},
                    onRetry = {},
                    onRepositoryClick = { selectedRepo = it },
                )
            },
            detailPane = {
                DetailScreen(
                    uiState = DetailUiState(repository = selectedRepo),
                    showBackButton = false,
                    onBackClick = {},
                    onRetryRefresh = {},
                )
            },
        )
    }
}

@Composable
private fun ErrorStatesHarness(
    sampleRepository: GitHubRepository,
    onSearchRetry: () -> Unit,
    onDetailRetry: () -> Unit,
) {
    CodeCheckTheme {
        AdaptiveCodeCheckScaffold(
            isExpanded = true,
            showDetailInCompact = false,
            selectedRepositoryName = sampleRepository.name,
            themeMode = ThemeMode.LIGHT,
            isDevEnvironment = false,
            onToggleTheme = {},
            onBackFromDetail = {},
            searchPane = {
                SearchScreen(
                    uiState =
                        SearchUiState(
                            query = "kotlin",
                            submittedQuery = "kotlin",
                            content = SearchContent.Error(AppError.Network),
                        ),
                    selectedRepositoryId = null,
                    onQueryChange = {},
                    onSearch = {},
                    onClearQuery = {},
                    onRetry = onSearchRetry,
                    onRepositoryClick = {},
                )
            },
            detailPane = {
                DetailScreen(
                    uiState =
                        DetailUiState(
                            repository = sampleRepository,
                            isRefreshingDetail = false,
                            refreshError = AppError.RateLimit(retryAfterSeconds = 45L),
                        ),
                    showBackButton = false,
                    onBackClick = {},
                    onRetryRefresh = onDetailRetry,
                )
            },
        )
    }
}
