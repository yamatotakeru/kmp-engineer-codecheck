package jp.co.yumemi.codecheck.feature.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.co.yumemi.codecheck.core.designsystem.component.StatusPlaceholder
import jp.co.yumemi.codecheck.core.designsystem.component.rememberShimmerProgress
import jp.co.yumemi.codecheck.core.designsystem.component.shimmerPlaceholder
import jp.co.yumemi.codecheck.core.designsystem.component.toLocalizedMessage
import jp.co.yumemi.codecheck.core.designsystem.resources.Res
import jp.co.yumemi.codecheck.core.designsystem.resources.action_clear
import jp.co.yumemi.codecheck.core.designsystem.resources.action_retry
import jp.co.yumemi.codecheck.core.designsystem.resources.action_search
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_language_unknown
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_stars_label
import jp.co.yumemi.codecheck.core.designsystem.resources.error_title
import jp.co.yumemi.codecheck.core.designsystem.resources.search_empty_description
import jp.co.yumemi.codecheck.core.designsystem.resources.search_empty_title
import jp.co.yumemi.codecheck.core.designsystem.resources.search_initial_description
import jp.co.yumemi.codecheck.core.designsystem.resources.search_initial_title
import jp.co.yumemi.codecheck.core.designsystem.resources.search_loading
import jp.co.yumemi.codecheck.core.designsystem.resources.search_placeholder
import jp.co.yumemi.codecheck.core.designsystem.resources.search_results_count
import jp.co.yumemi.codecheck.core.designsystem.theme.languageAccentColor
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import jp.co.yumemi.codecheck.core.model.RepositoryId
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val SKELETON_ITEM_COUNT = 6
private const val PRESSED_CARD_SCALE = 0.985f

/**
 * Koin から [SearchViewModel] を注入して [SearchScreen] を描画するルート Composable。
 */
@Composable
fun SearchRoute(
    onRepositoryClick: (GitHubRepository) -> Unit,
    modifier: Modifier = Modifier,
    selectedRepositoryId: RepositoryId? = null,
    listState: LazyListState = rememberLazyListState(),
    viewModel: SearchViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        uiState = uiState,
        selectedRepositoryId = selectedRepositoryId,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::onSearch,
        onClearQuery = viewModel::onClearQuery,
        onRetry = viewModel::onRetry,
        onRepositoryClick = onRepositoryClick,
        listState = listState,
        modifier = modifier,
    )
}

/**
 * 状態を外から受け取るステートレスなリポジトリ検索画面。
 * 単体テスト・Compose UI テスト・Preview から独立して描画・検証可能。
 */
@Composable
fun SearchScreen(
    uiState: SearchUiState,
    selectedRepositoryId: RepositoryId?,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClearQuery: () -> Unit,
    onRetry: () -> Unit,
    onRepositoryClick: (GitHubRepository) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val submitSearch =
        remember(keyboardController, focusManager, onSearch) {
            {
                keyboardController?.hide()
                focusManager.clearFocus()
                onSearch()
            }
        }

    Column(modifier = modifier.fillMaxSize()) {
        SearchInputBar(
            query = uiState.query,
            onQueryChange = onQueryChange,
            onSearch = submitSearch,
            onClear = onClearQuery,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
        )

        AnimatedContent(
            targetState = uiState.content,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "searchContent",
        ) { content ->
            when (content) {
                SearchContent.Initial -> {
                    ScrollablePlaceholderContainer {
                        StatusPlaceholder(
                            icon = Icons.Rounded.Explore,
                            title = stringResource(Res.string.search_initial_title),
                            description = stringResource(Res.string.search_initial_description),
                            modifier = Modifier.testTag("search_initial_state"),
                        )
                    }
                }

                SearchContent.Loading -> {
                    SearchLoadingSkeleton(modifier = Modifier.fillMaxSize())
                }

                SearchContent.Empty -> {
                    ScrollablePlaceholderContainer {
                        StatusPlaceholder(
                            icon = Icons.Rounded.SearchOff,
                            title = stringResource(Res.string.search_empty_title),
                            description = stringResource(Res.string.search_empty_description),
                            iconTint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("search_empty_state"),
                        )
                    }
                }

                is SearchContent.Error -> {
                    ScrollablePlaceholderContainer {
                        StatusPlaceholder(
                            icon = Icons.Rounded.ErrorOutline,
                            title = stringResource(Res.string.error_title),
                            description = content.error.toLocalizedMessage(),
                            iconTint = MaterialTheme.colorScheme.error,
                            actionLabel = stringResource(Res.string.action_retry),
                            onActionClick = onRetry,
                            modifier = Modifier.testTag("search_error_state"),
                        )
                    }
                }

                is SearchContent.Success -> {
                    SearchResultsList(
                        totalCount = content.totalCount,
                        items = content.items,
                        selectedRepositoryId = selectedRepositoryId,
                        onRepositoryClick = onRepositoryClick,
                        listState = listState,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScrollablePlaceholderContainer(content: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun SearchInputBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier =
            modifier
                .onKeyEvent { event ->
                    val isPlainEnter =
                        event.type == KeyEventType.KeyDown &&
                            (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                            !event.isShiftPressed &&
                            !event.isCtrlPressed &&
                            !event.isAltPressed &&
                            !event.isMetaPressed
                    if (isPlainEnter) {
                        onSearch()
                        true
                    } else {
                        false
                    }
                }.testTag("search_input"),
        placeholder = {
            Text(
                text = stringResource(Res.string.search_placeholder),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                ) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("search_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(Res.string.action_clear),
                        )
                    }
                }
                IconButton(
                    onClick = onSearch,
                    enabled = query.isNotBlank(),
                    modifier = Modifier.testTag("search_submit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(Res.string.action_search),
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions =
            KeyboardActions(
                onSearch = { onSearch() },
                onDone = { onSearch() },
            ),
    )
}

@Composable
private fun SearchResultsList(
    totalCount: Int,
    items: List<GitHubRepository>,
    selectedRepositoryId: RepositoryId?,
    onRepositoryClick: (GitHubRepository) -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier.testTag("search_results_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "results_count_header") {
            Text(
                text = stringResource(Res.string.search_results_count, totalCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }

        items(
            items = items,
            key = { it.id.value },
        ) { repository ->
            RepositoryListCard(
                repository = repository,
                isSelected = repository.id == selectedRepositoryId,
                onClick = { onRepositoryClick(repository) },
            )
        }
    }
}

@Composable
private fun RepositoryListCard(
    repository: GitHubRepository,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESSED_CARD_SCALE else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cardPressScale",
    )

    val containerColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }

    val starsLabel = stringResource(Res.string.detail_stars_label)

    ElevatedCard(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.semantics { selected = isSelected }
                .testTag("repo_item_${repository.id.value}"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = repository.ownerName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = repository.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            repository.description?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    languageAccentColor(
                                        language = repository.language,
                                        fallback = MaterialTheme.colorScheme.outline,
                                    ),
                                ),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = repository.language ?: stringResource(Res.string.detail_language_unknown),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier.semantics(mergeDescendants = true) {
                            contentDescription = "$starsLabel ${repository.stargazersCount}"
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = repository.stargazersCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchLoadingSkeleton(modifier: Modifier = Modifier) {
    val shimmerProgress = rememberShimmerProgress()
    val loadingDescription = stringResource(Res.string.search_loading)

    LazyColumn(
        modifier =
            modifier
                .clearAndSetSemantics {
                    contentDescription = loadingDescription
                    liveRegion = LiveRegionMode.Polite
                }.testTag("search_loading_skeleton"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false,
    ) {
        items(count = SKELETON_ITEM_COUNT) {
            ElevatedCard(
                shape = MaterialTheme.shapes.medium,
                colors =
                    CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(0.32f)
                                .height(12.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerPlaceholder(shimmerProgress),
                    )
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(0.65f)
                                .height(18.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerPlaceholder(shimmerProgress),
                    )
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(0.92f)
                                .height(14.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmerPlaceholder(shimmerProgress),
                    )
                }
            }
        }
    }
}
