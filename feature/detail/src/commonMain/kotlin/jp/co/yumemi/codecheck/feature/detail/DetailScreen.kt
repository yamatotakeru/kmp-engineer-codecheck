package jp.co.yumemi.codecheck.feature.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import jp.co.yumemi.codecheck.core.designsystem.component.StatusPlaceholder
import jp.co.yumemi.codecheck.core.designsystem.component.rememberShimmerProgress
import jp.co.yumemi.codecheck.core.designsystem.component.shimmerPlaceholder
import jp.co.yumemi.codecheck.core.designsystem.component.toLocalizedMessage
import jp.co.yumemi.codecheck.core.designsystem.resources.Res
import jp.co.yumemi.codecheck.core.designsystem.resources.action_back
import jp.co.yumemi.codecheck.core.designsystem.resources.action_retry
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_description_empty
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_forks_label
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_issues_label
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_language_label
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_language_unknown
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_owner_avatar_cd
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_placeholder_description
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_placeholder_title
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_refresh_failed_notice
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_refreshing_stats
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_stars_label
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_title
import jp.co.yumemi.codecheck.core.designsystem.resources.detail_watchers_label
import jp.co.yumemi.codecheck.core.designsystem.theme.languageAccentColor
import jp.co.yumemi.codecheck.core.model.AppError
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Koin から [DetailViewModel] を注入して [DetailScreen] を描画するルート Composable。
 */
@Composable
fun DetailRoute(
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DetailScreen(
        uiState = uiState,
        showBackButton = showBackButton,
        onBackClick = onBackClick,
        onRetryRefresh = viewModel::retryRefresh,
        modifier = modifier,
    )
}

/**
 * 状態を外から受け取るステートレスなリポジトリ詳細画面。
 *
 * 必須7項目（リポジトリ名、オーナーアイコン、プロジェクト言語、Star 数、Watcher 数、Fork 数、Issue 数）を
 * 画面サイズに応じて視認性高く表示する。
 */
@Composable
fun DetailScreen(
    uiState: DetailUiState,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onRetryRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (showBackButton) {
            DetailInlineHeader(onBackClick = onBackClick)
        }

        AnimatedVisibility(
            visible = uiState.isRefreshingDetail,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val refreshingDesc = stringResource(Res.string.detail_refreshing_stats)
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = refreshingDesc
                            liveRegion = LiveRegionMode.Polite
                        }.testTag("detail_refresh_indicator"),
            )
        }

        AnimatedContent(
            targetState = uiState.repository,
            contentKey = { it?.id?.value },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "detailContent",
        ) { repository ->
            if (repository == null) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    StatusPlaceholder(
                        icon = Icons.Rounded.TouchApp,
                        title = stringResource(Res.string.detail_placeholder_title),
                        description = stringResource(Res.string.detail_placeholder_description),
                        iconTint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.testTag("detail_empty_placeholder"),
                    )
                }
            } else {
                DetailBody(
                    repository = repository,
                    refreshError = uiState.refreshError,
                    isRefreshing = uiState.isRefreshingDetail,
                    onRetryRefresh = onRetryRefresh,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun DetailInlineHeader(onBackClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("detail_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(Res.string.detail_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DetailBody(
    repository: GitHubRepository,
    refreshError: AppError?,
    isRefreshing: Boolean,
    onRetryRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastRefreshError by remember { mutableStateOf<AppError?>(null) }
    if (refreshError != null) {
        lastRefreshError = refreshError
    }

    Box(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedVisibility(
                visible = refreshError != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val displayedError = refreshError ?: lastRefreshError
                if (displayedError != null) {
                    RefreshFallbackBanner(
                        error = displayedError,
                        isRefreshing = isRefreshing,
                        onRetryRefresh = onRetryRefresh,
                    )
                }
            }

            RepositoryHeaderCard(repository = repository)
            LanguageBadgeCard(language = repository.language)
            MetricsGrid(repository = repository)
        }
    }
}

@Composable
private fun RefreshFallbackBanner(
    error: AppError,
    isRefreshing: Boolean,
    onRetryRefresh: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("detail_refresh_error_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.detail_refresh_failed_notice),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = error.toLocalizedMessage(),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(
                onClick = onRetryRefresh,
                enabled = !isRefreshing,
                modifier = Modifier.testTag("detail_retry_button"),
            ) {
                Text(
                    text = stringResource(Res.string.action_retry),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
private fun RepositoryHeaderCard(repository: GitHubRepository) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OwnerAvatar(
                    avatarUrl = repository.ownerAvatarUrl,
                    ownerLabel = repository.ownerName.ifBlank { repository.name },
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = repository.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("detail_repo_name"),
                    )
                    Text(
                        text = repository.fullName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("detail_repo_full_name"),
                    )
                }
            }

            val normalizedDescription = repository.description?.takeIf { it.isNotBlank() }
            Text(
                text = normalizedDescription ?: stringResource(Res.string.detail_description_empty),
                style = MaterialTheme.typography.bodyLarge,
                color =
                    if (normalizedDescription != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}

@Composable
private fun OwnerAvatar(
    avatarUrl: String,
    ownerLabel: String,
    modifier: Modifier = Modifier,
) {
    val contentDesc = stringResource(Res.string.detail_owner_avatar_cd, ownerLabel)
    val avatarShape = CircleShape

    if (avatarUrl.isBlank()) {
        AvatarFallback(
            contentDescription = contentDesc,
            modifier = modifier.size(72.dp).clip(avatarShape).testTag("detail_owner_avatar"),
        )
    } else {
        SubcomposeAsyncImage(
            model = avatarUrl,
            contentDescription = contentDesc,
            contentScale = ContentScale.Crop,
            modifier =
                modifier
                    .size(72.dp)
                    .clip(avatarShape)
                    .testTag("detail_owner_avatar"),
            loading = {
                val shimmer = rememberShimmerProgress()
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .shimmerPlaceholder(shimmer),
                )
            },
            error = {
                AvatarFallback(
                    contentDescription = contentDesc,
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }
}

@Composable
private fun AvatarFallback(
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
        )
    }
}

@Composable
private fun LanguageBadgeCard(language: String?) {
    val languageLabel = stringResource(Res.string.detail_language_label)
    val normalizedLanguage = language?.takeIf { it.isNotBlank() }
    val languageValue = normalizedLanguage ?: stringResource(Res.string.detail_language_unknown)

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("detail_language"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = languageLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Row(
                modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                languageAccentColor(
                                    language = normalizedLanguage,
                                    fallback = MaterialTheme.colorScheme.outline,
                                ),
                            ),
                )
                Text(
                    text = languageValue,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MetricsGrid(repository: GitHubRepository) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                icon = Icons.Rounded.Star,
                iconTint = MaterialTheme.colorScheme.tertiary,
                label = stringResource(Res.string.detail_stars_label),
                value = repository.stargazersCount.formatWithCommas(),
                modifier = Modifier.weight(1f).testTag("detail_stars"),
            )
            MetricCard(
                icon = Icons.Rounded.Visibility,
                iconTint = MaterialTheme.colorScheme.primary,
                label = stringResource(Res.string.detail_watchers_label),
                value = repository.watchersCount.formatWithCommas(),
                modifier = Modifier.weight(1f).testTag("detail_watchers"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                icon = Icons.Rounded.AccountTree,
                iconTint = MaterialTheme.colorScheme.secondary,
                label = stringResource(Res.string.detail_forks_label),
                value = repository.forksCount.formatWithCommas(),
                modifier = Modifier.weight(1f).testTag("detail_forks"),
            )
            MetricCard(
                icon = Icons.Rounded.BugReport,
                iconTint = MaterialTheme.colorScheme.error,
                label = stringResource(Res.string.detail_issues_label),
                value = repository.openIssuesCount.formatWithCommas(),
                modifier = Modifier.weight(1f).testTag("detail_issues"),
            )
        }
    }
}

@Composable
private fun MetricCard(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = iconTint.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.padding(8.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val THOUSANDS_GROUP_SIZE = 3

/**
 * プラットフォーム非依存で整数を3桁カンマ区切り文字列へ整形する。
 */
internal fun Int.formatWithCommas(): String {
    val raw = toString()
    val isNegative = raw.startsWith('-')
    val digits = if (isNegative) raw.substring(1) else raw
    if (digits.length <= THOUSANDS_GROUP_SIZE) return raw

    return buildString(raw.length + digits.length / THOUSANDS_GROUP_SIZE) {
        if (isNegative) append('-')
        val firstGroupLength = digits.length % THOUSANDS_GROUP_SIZE
        if (firstGroupLength > 0) {
            append(digits, 0, firstGroupLength)
            append(',')
        }
        var index = firstGroupLength
        while (index < digits.length) {
            if (index > firstGroupLength) append(',')
            append(digits, index, index + THOUSANDS_GROUP_SIZE)
            index += THOUSANDS_GROUP_SIZE
        }
    }
}
