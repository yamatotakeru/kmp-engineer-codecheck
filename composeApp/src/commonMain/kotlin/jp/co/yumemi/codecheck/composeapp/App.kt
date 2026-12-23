package jp.co.yumemi.codecheck.composeapp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * 全プラットフォーム（Android / iOS / Web）共通のルート Composable。
 * Issue #8〜#11 で Theme・Navigation・Adaptive List-Detail レイアウトを組み込む。
 */
@Composable
fun App() {
    MaterialTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "GitHub Repository Search (KMP + CMP)",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
