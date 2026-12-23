package jp.co.yumemi.codecheck.composeapp

import androidx.compose.runtime.Composable

/**
 * プラットフォーム固有の戻る操作（Android システムバック／ジェスチャーバック等）をハンドリングする。
 */
@Composable
internal expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)
