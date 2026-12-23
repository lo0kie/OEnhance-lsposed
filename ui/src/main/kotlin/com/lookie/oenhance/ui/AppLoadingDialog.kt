package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import io.github.suqi8.coui.kmp.overlay.OverlayLoadingDialog

@Composable
fun AppLoadingDialog(
    show: Boolean,
    text: String,
) {
    OverlayLoadingDialog(
        show = show,
        text = text,
    )
}
