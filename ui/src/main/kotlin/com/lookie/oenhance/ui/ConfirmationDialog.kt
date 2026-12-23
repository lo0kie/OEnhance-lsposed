package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog

@Composable
internal fun ConfirmationDialog(
    show: Boolean,
    title: String,
    summary: String,
    confirmText: String,
    destructive: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
    ) {
        DialogButtonBar(
            negative =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_CANCEL),
                    onClick = onDismissRequest,
                ),
            positive =
                if (destructive) {
                    null
                } else {
                    DialogButtonBarAction(
                        text = confirmText,
                        recommended = true,
                        onClick = onConfirm,
                    )
                },
            neutral =
                if (destructive) {
                    DialogButtonBarAction(
                        text = confirmText,
                        onClick = onConfirm,
                    )
                } else {
                    null
                },
        )
    }
}
