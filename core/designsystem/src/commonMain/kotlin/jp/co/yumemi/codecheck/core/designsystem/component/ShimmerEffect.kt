package jp.co.yumemi.codecheck.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private const val SHIMMER_DURATION_MS = 1100
private const val SHIMMER_BAND_WIDTH_RATIO = 0.45f
private const val SHIMMER_HIGHLIGHT_ALPHA = 0.14f

/**
 * スケルトンローディングのシマー進行度（`-1f` 〜 `2f`）を保持する [State] を返す。
 *
 * Composition フェーズではなく Draw フェーズ（[shimmerBackground]）で遅延読み取りすることで、
 * アニメーション中の不要な再コンポーズを防ぐ。
 */
@Composable
fun rememberShimmerProgress(): State<Float> {
    val transition = rememberInfiniteTransition(label = "shimmer")
    return transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = SHIMMER_DURATION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "shimmerProgress",
    )
}

/**
 * Draw フェーズで [progressState] と描画領域幅（`size.width`）を読み取ってシマー背景を描画する Modifier。
 *
 * 画面幅・解像度密度に依存せず、ライト／ダーク双方のテーマで自然な明度ハイライトを表示する。
 */
fun Modifier.shimmerBackground(
    progressState: State<Float>,
    baseColor: Color,
    highlightColor: Color,
): Modifier =
    drawBehind {
        val progress = progressState.value
        val width = size.width.coerceAtLeast(1f)
        val bandWidth = width * SHIMMER_BAND_WIDTH_RATIO
        val startX = progress * width
        val brush =
            Brush.linearGradient(
                colors = listOf(baseColor, highlightColor, baseColor),
                start = Offset(x = startX, y = 0f),
                end = Offset(x = startX + bandWidth, y = size.height),
            )
        drawRect(brush = brush)
    }

/**
 * 現在の [MaterialTheme] に適応したシマー背景（ベース＋ハイライト）を返すヘルパー。
 */
@Composable
fun Modifier.shimmerPlaceholder(progressState: State<Float> = rememberShimmerProgress()): Modifier {
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightColor =
        MaterialTheme.colorScheme.onSurface.copy(alpha = SHIMMER_HIGHLIGHT_ALPHA)
    return shimmerBackground(
        progressState = progressState,
        baseColor = baseColor,
        highlightColor = highlightColor,
    )
}
