package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog

@Composable
internal fun UpstreamReferenceDialog(
    show: Boolean,
    repository: String,
    onDismissRequest: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = I18n.get(Strings.UPSTREAM_REFERENCE_TITLE),
        summary =
            I18n.format(
                Strings.UPSTREAM_REFERENCE_SUMMARY,
                "repository" to repository,
            ),
        onDismissRequest = onDismissRequest,
    ) {
        DialogButtonBar(
            negative = null,
            positive =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UPSTREAM_REFERENCE_ACTION),
                    recommended = true,
                    onClick = onDismissRequest,
                ),
            neutral = null,
        )
    }
}

@Suppress("FunctionNaming")
@Composable
internal fun UpstreamReferencesDialog(
    show: Boolean,
    repositories: List<String>,
    onDismissRequest: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = I18n.get(Strings.UPSTREAM_REFERENCE_TITLE),
        summary =
            I18n.format(
                Strings.UPSTREAM_REFERENCE_MULTIPLE_SUMMARY,
                "repositories" to
                    repositories.joinToString(separator = "\n") { repository ->
                        "· $repository"
                    },
            ),
        onDismissRequest = onDismissRequest,
    ) {
        DialogButtonBar(
            negative = null,
            positive =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UPSTREAM_REFERENCE_ACTION),
                    recommended = true,
                    onClick = onDismissRequest,
                ),
            neutral = null,
        )
    }
}
