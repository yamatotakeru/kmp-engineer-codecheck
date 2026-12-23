package jp.co.yumemi.codecheck.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import jp.co.yumemi.codecheck.core.designsystem.resources.Res
import jp.co.yumemi.codecheck.core.designsystem.resources.theme_mode_dark
import jp.co.yumemi.codecheck.core.designsystem.resources.theme_mode_light
import jp.co.yumemi.codecheck.core.designsystem.resources.theme_mode_system
import jp.co.yumemi.codecheck.core.designsystem.theme.ThemeMode
import org.jetbrains.compose.resources.stringResource

/**
 * テーマモード（システム / ライト / ダーク）をアニメーション付きで切り替えるトグルボタン。
 */
@Composable
fun ThemeToggleButton(
    themeMode: ThemeMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentDescription =
        when (themeMode) {
            ThemeMode.SYSTEM -> stringResource(Res.string.theme_mode_system)
            ThemeMode.LIGHT -> stringResource(Res.string.theme_mode_light)
            ThemeMode.DARK -> stringResource(Res.string.theme_mode_dark)
        }

    IconButton(
        onClick = onToggle,
        modifier = modifier,
    ) {
        AnimatedContent(
            targetState = themeMode,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith
                    (fadeOut() + scaleOut(targetScale = 0.8f))
            },
            label = "themeModeIcon",
        ) { mode ->
            val icon =
                when (mode) {
                    ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                }
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
            )
        }
    }
}
