package jp.co.yumemi.codecheck.composeapp

import androidx.compose.runtime.Composable

@Composable
internal actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // iOS では TopAppBar の戻るボタンで一覧へ復帰する。
}
