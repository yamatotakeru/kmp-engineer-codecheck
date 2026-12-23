package jp.co.yumemi.codecheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import jp.co.yumemi.codecheck.composeapp.App

/**
 * Android プラットフォームのエントリポイント Activity。
 * Edge-to-Edge を有効化し、Compose Multiplatform 共通の [App] コンポーザブルを描画する。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            App()
        }
    }
}
