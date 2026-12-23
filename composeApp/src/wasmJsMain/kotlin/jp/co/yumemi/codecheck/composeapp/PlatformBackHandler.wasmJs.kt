package jp.co.yumemi.codecheck.composeapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.window
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

@Composable
internal actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose {}
        }
        val listener: (Event) -> Unit = { event ->
            val keyEvent = event as? KeyboardEvent
            if (keyEvent?.key == "Escape") {
                keyEvent.preventDefault()
                currentOnBack()
            }
        }
        window.addEventListener("keydown", listener)
        onDispose {
            window.removeEventListener("keydown", listener)
        }
    }
}
