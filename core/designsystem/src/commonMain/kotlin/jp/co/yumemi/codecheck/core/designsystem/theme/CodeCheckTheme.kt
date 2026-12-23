package jp.co.yumemi.codecheck.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * アプリ全体で共通利用する Material 3 テーマ。
 *
 * [themeMode] が [ThemeMode.SYSTEM] の場合は OS のダークモード設定に自動追従し、
 * [ThemeMode.LIGHT] / [ThemeMode.DARK] 指定時はユーザー選択を優先適用する。
 */
@Composable
fun CodeCheckTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDarkTheme =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        typography = CodeCheckTypography,
        shapes = CodeCheckShapes,
        content = content,
    )
}
