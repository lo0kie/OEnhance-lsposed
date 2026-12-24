package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.domain.UpdateCheckFailure
import com.lookie.oenhance.domain.UpdateCheckResult
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog

@Composable
internal fun UpdateCheckDialog(
    result: UpdateCheckResult?,
    onDismissRequest: () -> Unit,
    onOpenRelease: (String) -> Unit,
) {
    val available = result as? UpdateCheckResult.UpdateAvailable
    val title =
        when (result) {
            is UpdateCheckResult.UpdateAvailable ->
                I18n.get(Strings.UI_UPDATE_AVAILABLE_TITLE)
            is UpdateCheckResult.UpToDate ->
                I18n.get(Strings.UI_UPDATE_UP_TO_DATE_TITLE)
            is UpdateCheckResult.Failed ->
                I18n.get(Strings.UI_UPDATE_FAILED_TITLE)
            null -> ""
        }
    val summary =
        when (result) {
            is UpdateCheckResult.UpdateAvailable -> {
                val notes =
                    result.release.releaseNotes
                        .trim()
                        .ifBlank { I18n.get(Strings.UI_UPDATE_NO_NOTES) }
                I18n.format(
                    Strings.UI_UPDATE_AVAILABLE_SUMMARY,
                    "current" to result.currentVersionName,
                    "latest" to result.release.versionName,
                    "notes" to notes,
                )
            }
            is UpdateCheckResult.UpToDate ->
                I18n.format(
                    Strings.UI_UPDATE_UP_TO_DATE_SUMMARY,
                    "version" to result.currentVersionName,
                )
            is UpdateCheckResult.Failed -> result.failure.message()
            null -> ""
        }
    val releaseUrl = available?.release?.releaseUrl
    OverlayDialog(
        show = result != null,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
    ) {
        DialogButtonBar(
            negative =
                if (available != null) {
                    DialogButtonBarAction(
                        text = I18n.get(Strings.UI_UPDATE_LATER),
                        onClick = onDismissRequest,
                    )
                } else {
                    null
                },
            positive =
                DialogButtonBarAction(
                    text =
                        I18n.get(
                            if (available != null) {
                                Strings.UI_UPDATE_OPEN_RELEASE
                            } else {
                                Strings.UI_UPDATE_ACKNOWLEDGE
                            },
                        ),
                    recommended = true,
                    onClick = {
                        if (releaseUrl != null) {
                            onOpenRelease(releaseUrl)
                        }
                        onDismissRequest()
                    },
                ),
            neutral = null,
        )
    }
}

private fun UpdateCheckFailure.message(): String =
    I18n.get(
        when (this) {
            UpdateCheckFailure.NO_RELEASE -> Strings.UI_UPDATE_FAILED_NO_RELEASE
            UpdateCheckFailure.RATE_LIMITED -> Strings.UI_UPDATE_FAILED_RATE_LIMITED
            UpdateCheckFailure.NETWORK -> Strings.UI_UPDATE_FAILED_NETWORK
            UpdateCheckFailure.INVALID_RESPONSE ->
                Strings.UI_UPDATE_FAILED_INVALID_RESPONSE
            UpdateCheckFailure.UNKNOWN -> Strings.UI_UPDATE_FAILED_UNKNOWN
        },
    )
