package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import io.github.suqi8.coui.kmp.basic.SnackbarHostState

@Stable
class AppSnackbarState internal constructor(
    internal val hostState: SnackbarHostState,
) {
    suspend fun showMessage(message: String) {
        hostState.showSnackbar(message)
    }
}

@Composable
fun rememberAppSnackbarState(): AppSnackbarState {
    val hostState = remember { SnackbarHostState() }
    return remember(hostState) {
        AppSnackbarState(hostState)
    }
}
