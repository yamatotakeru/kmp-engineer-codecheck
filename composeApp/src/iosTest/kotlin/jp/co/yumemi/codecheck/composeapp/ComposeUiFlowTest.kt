package jp.co.yumemi.codecheck.composeapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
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
    fun compactFlow_searchToDetailAndBack_displaysAllSevenRequiredFields() =
        runComposeUiTest {
            setContent {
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

            onNodeWithTag("adaptive_single_pane").assertIsDisplayed()
            onNodeWithTag("search_initial_state").assertIsDisplayed()

            onNodeWithTag("search_input").performTextInput("compose")
            onNodeWithTag("search_submit_button").performClick()

            onNodeWithTag("search_results_list").assertIsDisplayed()
            onNodeWithTag("repo_item_42").assertIsDisplayed().performClick()

            // 詳細画面で必須7項目すべてが表示されることを検証
            onNodeWithTag("detail_repo_name").assertIsDisplayed().assertTextContains("compose-multiplatform")
            onNodeWithTag("detail_owner_avatar").assertIsDisplayed()
            onNodeWithTag("detail_language").assertIsDisplayed()
            onNodeWithText("Kotlin").assertIsDisplayed()
            onNodeWithTag("detail_stars").assertIsDisplayed()
            onNodeWithText("18,500").assertIsDisplayed()
            onNodeWithTag("detail_watchers").assertIsDisplayed()
            onNodeWithText("420").assertIsDisplayed()
            onNodeWithTag("detail_forks").assertIsDisplayed()
            onNodeWithText("1,320").assertIsDisplayed()
            onNodeWithTag("detail_issues").assertIsDisplayed()
            onNodeWithText("512").assertIsDisplayed()

            // トップバーの戻るボタンで検索一覧へ復帰し、結果が保持されていることを検証
            onNodeWithTag("app_bar_back_button").assertIsDisplayed().performClick()
            onNodeWithTag("search_results_list").assertIsDisplayed()
            onNodeWithTag("repo_item_42").assertIsDisplayed()
        }

    @Test
    fun expandedTwoPane_displaysSearchAndDetailSimultaneouslyAndUpdatesSelection() =
        runComposeUiTest {
            var currentTheme by mutableStateOf(ThemeMode.SYSTEM)
            setContent {
                var selectedRepo by remember { mutableStateOf<GitHubRepository?>(null) }

                CodeCheckTheme(themeMode = currentTheme) {
                    AdaptiveCodeCheckScaffold(
                        isExpanded = true,
                        showDetailInCompact = false,
                        selectedRepositoryName = selectedRepo?.name,
                        themeMode = currentTheme,
                        isDevEnvironment = true,
                        onToggleTheme = { currentTheme = currentTheme.next() },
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

            onNodeWithTag("adaptive_two_pane").assertIsDisplayed()
            onNodeWithTag("adaptive_search_pane").assertIsDisplayed()
            onNodeWithTag("adaptive_detail_pane").assertIsDisplayed()
            onNodeWithTag("detail_empty_placeholder").assertIsDisplayed()
            onNodeWithText("DEV").assertIsDisplayed()

            onNodeWithTag("repo_item_42").performClick()
            onNodeWithTag("detail_repo_name").assertIsDisplayed()
            onNodeWithText("18,500").assertIsDisplayed()

            // テーマ切替ボタンの動作検証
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
                                onRetry = { searchRetryCount++ },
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
                                onRetryRefresh = { detailRetryCount++ },
                            )
                        },
                    )
                }
            }

            onNodeWithTag("search_error_state").assertIsDisplayed()
            onNodeWithTag("status_placeholder_action").performClick()
            assertEquals(1, searchRetryCount)

            onNodeWithTag("detail_refresh_error_banner").assertIsDisplayed()
            onNodeWithTag("detail_retry_button").performClick()
            assertEquals(1, detailRetryCount)
        }
}
