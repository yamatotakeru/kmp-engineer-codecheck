package jp.co.yumemi.codecheck.composeapp

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import jp.co.yumemi.codecheck.core.designsystem.component.ThemeToggleButton
import jp.co.yumemi.codecheck.core.designsystem.resources.Res
import jp.co.yumemi.codecheck.core.designsystem.resources.action_back
import jp.co.yumemi.codecheck.core.designsystem.resources.app_title
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_title
import jp.co.yumemi.codecheck.core.designsystem.theme.CodeCheckTheme
import jp.co.yumemi.codecheck.core.designsystem.theme.ThemeMode
import jp.co.yumemi.codecheck.core.network.ApiEnvironment
import jp.co.yumemi.codecheck.core.network.GitHubHttpClientFactory
import jp.co.yumemi.codecheck.feature.detail.DetailRoute
import jp.co.yumemi.codecheck.feature.detail.DetailViewModel
import jp.co.yumemi.codecheck.feature.search.SearchRoute
import jp.co.yumemi.codecheck.feature.search.SearchViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TWO_PANE_MIN_WIDTH = 840.dp
private const val LIST_PANE_WEIGHT = 0.42f
private const val DETAIL_PANE_WEIGHT = 0.58f
private const val COMPACT_ENTER_SLIDE_DIVISOR = 4
private const val COMPACT_EXIT_SLIDE_DIVISOR = 6

/**
 * 全プラットフォーム（Android / iOS / Web）共通のルート Composable。
 *
 * - Coil 3 の共通 `ImageLoader`（明示プラットフォームエンジン＋タイムアウト付き画像専用 Ktor Client）を初期化する。
 * - `ThemeMode`（システム / ライト / ダーク）を `rememberSaveable` で保持し、画面回転時も維持する。
 * - 画面幅 `840.dp`（Material 3 Expanded ブレークポイント）を境界に、
 *   1ペイン遷移と2ペイン Adaptive List-Detail レイアウトをスクロール位置・検索状態を保ったまま切り替える。
 */
@Composable
fun App(
    onDarkThemeChanged: (Boolean) -> Unit = {},
    configureImageLoader: Boolean = true,
) {
    if (configureImageLoader) {
        setSingletonImageLoaderFactory { context ->
            ImageLoader
                .Builder(context)
                .components {
                    add(
                        KtorNetworkFetcherFactory(
                            httpClient = { GitHubHttpClientFactory.createImageClient() },
                        ),
                    )
                }.crossfade(true)
                .build()
        }
    }

    var themeModeName by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM.name) }
    val themeMode =
        remember(themeModeName) {
            ThemeMode.entries.firstOrNull { it.name == themeModeName } ?: ThemeMode.SYSTEM
        }

    val isSystemDark = isSystemInDarkTheme()
    val useDarkTheme =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val currentOnDarkThemeChanged by rememberUpdatedState(onDarkThemeChanged)
    DisposableEffect(useDarkTheme) {
        currentOnDarkThemeChanged(useDarkTheme)
        onDispose {}
    }

    val isDevEnvironment = remember { ApiEnvironment.fromBuildConfig().environment == "dev" }

    CodeCheckTheme(themeMode = themeMode) {
        val searchViewModel: SearchViewModel = koinViewModel()
        val detailViewModel: DetailViewModel = koinViewModel()
        val detailUiState by detailViewModel.uiState.collectAsStateWithLifecycle()

        val searchListState = rememberLazyListState()
        var isDetailOpenInCompact by rememberSaveable { mutableStateOf(false) }

        val onToggleTheme =
            remember(themeMode) {
                { themeModeName = themeMode.next().name }
            }
        val onBackFromDetail =
            remember {
                { isDetailOpenInCompact = false }
            }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= TWO_PANE_MIN_WIDTH
            val showDetailInCompact =
                !isExpanded && isDetailOpenInCompact && detailUiState.repository != null

            AdaptiveCodeCheckScaffold(
                isExpanded = isExpanded,
                showDetailInCompact = showDetailInCompact,
                selectedRepositoryName = detailUiState.repository?.name,
                themeMode = themeMode,
                isDevEnvironment = isDevEnvironment,
                onToggleTheme = onToggleTheme,
                onBackFromDetail = onBackFromDetail,
                searchPane = {
                    SearchRoute(
                        selectedRepositoryId = if (isExpanded) detailUiState.repository?.id else null,
                        listState = searchListState,
                        onRepositoryClick = { repository ->
                            detailViewModel.selectRepository(repository)
                            isDetailOpenInCompact = true
                        },
                        viewModel = searchViewModel,
                    )
                },
                detailPane = {
                    DetailRoute(
                        showBackButton = false,
                        onBackClick = onBackFromDetail,
                        viewModel = detailViewModel,
                    )
                },
            )
        }
    }
}

/**
 * 1ペイン（スマートフォン縦等）および 2ペイン（タブレット・デスクトップ Web）を切り替える
 * ステートレスな Adaptive List-Detail スキャフォールド。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveCodeCheckScaffold(
    isExpanded: Boolean,
    showDetailInCompact: Boolean,
    selectedRepositoryName: String?,
    themeMode: ThemeMode,
    isDevEnvironment: Boolean,
    onToggleTheme: () -> Unit,
    onBackFromDetail: () -> Unit,
    searchPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlatformBackHandler(
        enabled = showDetailInCompact,
        onBack = onBackFromDetail,
    )

    val layoutDirection = LocalLayoutDirection.current
    val slideDirectionSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (showDetailInCompact) {
                        IconButton(
                            onClick = onBackFromDetail,
                            modifier = Modifier.testTag("app_bar_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(Res.string.action_back),
                            )
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val titleText =
                            if (showDetailInCompact) {
                                selectedRepositoryName?.takeIf { it.isNotBlank() }
                                    ?: stringResource(Res.string.detail_title)
                            } else {
                                stringResource(Res.string.app_title)
                            }
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isDevEnvironment) {
                            EnvironmentBadge(label = "DEV")
                        }
                    }
                },
                actions = {
                    ThemeToggleButton(
                        themeMode = themeMode,
                        onToggle = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button"),
                    )
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
        ) {
            if (isExpanded) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .testTag("adaptive_two_pane"),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .weight(LIST_PANE_WEIGHT)
                                .fillMaxHeight()
                                .testTag("adaptive_search_pane"),
                    ) {
                        searchPane()
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(
                        modifier =
                            Modifier
                                .weight(DETAIL_PANE_WEIGHT)
                                .fillMaxHeight()
                                .testTag("adaptive_detail_pane"),
                    ) {
                        detailPane()
                    }
                }
            } else {
                AnimatedContent(
                    targetState = showDetailInCompact,
                    transitionSpec = {
                        if (targetState) {
                            (
                                slideInHorizontally { slideDirectionSign * (it / COMPACT_ENTER_SLIDE_DIVISOR) } +
                                    fadeIn()
                            ) togetherWith
                                (
                                    slideOutHorizontally { -slideDirectionSign * (it / COMPACT_EXIT_SLIDE_DIVISOR) } +
                                        fadeOut()
                                )
                        } else {
                            (
                                slideInHorizontally { -slideDirectionSign * (it / COMPACT_ENTER_SLIDE_DIVISOR) } +
                                    fadeIn()
                            ) togetherWith
                                (
                                    slideOutHorizontally { slideDirectionSign * (it / COMPACT_EXIT_SLIDE_DIVISOR) } +
                                        fadeOut()
                                )
                        }
                    },
                    modifier = Modifier.fillMaxSize().testTag("adaptive_single_pane"),
                    label = "compactNavigation",
                ) { isShowingDetail ->
                    if (isShowingDetail) {
                        detailPane()
                    } else {
                        searchPane()
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvironmentBadge(label: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
