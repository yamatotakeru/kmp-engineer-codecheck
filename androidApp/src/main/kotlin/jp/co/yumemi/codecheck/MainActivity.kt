package jp.co.yumemi.codecheck

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import jp.co.yumemi.codecheck.composeapp.App

private const val LEGACY_NAV_SCRIM_ALPHA = 0x80
private const val LEGACY_NAV_SCRIM_GRAY = 0x1B

/**
 * Android プラットフォームのエントリポイント Activity。
 *
 * Edge-to-Edge を有効化し、アプリ内のテーマ切り替え（ライト / ダーク / システム追従）に合わせて
 * ステータスバー・ナビゲーションバーのアイコンコントラストを動的に同期する。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val legacyDarkScrim =
            Color.argb(
                LEGACY_NAV_SCRIM_ALPHA,
                LEGACY_NAV_SCRIM_GRAY,
                LEGACY_NAV_SCRIM_GRAY,
                LEGACY_NAV_SCRIM_GRAY,
            )
        setContent {
            App(
                onDarkThemeChanged = { isDarkTheme ->
                    val statusBarStyle =
                        if (isDarkTheme) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                    val navigationBarStyle =
                        if (isDarkTheme) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, legacyDarkScrim)
                        }
                    enableEdgeToEdge(
                        statusBarStyle = statusBarStyle,
                        navigationBarStyle = navigationBarStyle,
                    )
                },
            )
        }
    }
}
