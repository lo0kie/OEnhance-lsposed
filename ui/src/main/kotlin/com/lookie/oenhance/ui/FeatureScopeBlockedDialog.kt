package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.domain.FeatureMutationResult
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog

@Composable
internal fun FeatureScopeBlockedDialog(
    result: FeatureMutationResult?,
    onDismissRequest: () -> Unit,
) {
    val missingScopes = (result as? FeatureMutationResult.MissingScopes)?.scopes
    val unavailable = result == FeatureMutationResult.ScopeQueryUnavailable
    val title =
        when {
            missingScopes != null -> I18n.get(Strings.UI_SCOPE_BLOCKED_TITLE)
            unavailable -> I18n.get(Strings.UI_SCOPE_QUERY_UNAVAILABLE_TITLE)
            else -> ""
        }
    val summary =
        when {
            missingScopes != null -> {
                I18n.format(
                    Strings.UI_SCOPE_BLOCKED_SUMMARY,
                    "scopes" to
                        missingScopes.joinToString("\n") { scope ->
                            "• ${scope.label()} (${scope.identifier})"
                        },
                )
            }
            unavailable -> I18n.get(Strings.UI_SCOPE_QUERY_UNAVAILABLE_SUMMARY)
            else -> ""
        }
    OverlayDialog(
        show = result != null,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
    ) {
        DialogButtonBar(
            negative = null,
            positive =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_SCOPE_BLOCKED_ACTION),
                    recommended = true,
                    onClick = onDismissRequest,
                ),
            neutral = null,
        )
    }
}

private fun LsposedScope.label(): String =
    I18n.get(
        when (this) {
            LsposedScope.SYSTEM_FRAMEWORK -> Strings.SCOPE_SYSTEM_FRAMEWORK
            LsposedScope.SYSTEM_UI -> Strings.SCOPE_SYSTEM_UI
            LsposedScope.LAUNCHER -> Strings.SCOPE_LAUNCHER
            LsposedScope.SETTINGS -> Strings.SCOPE_SETTINGS
            LsposedScope.PACKAGE_INSTALLER -> Strings.SCOPE_PACKAGE_INSTALLER
            LsposedScope.SUBSYSTEM -> Strings.SCOPE_SUBSYSTEM
            LsposedScope.NETWORK_SERVICE -> Strings.SCOPE_NETWORK_SERVICE
            LsposedScope.SCREENSHOT -> Strings.SCOPE_SCREENSHOT
            LsposedScope.APP_PLATFORM -> Strings.SCOPE_APP_PLATFORM
            LsposedScope.SCREEN_RECORDER -> Strings.SCOPE_SCREEN_RECORDER
            LsposedScope.XIAOBU_KEYBOARD -> Strings.SCOPE_XIAOBU_KEYBOARD
            LsposedScope.GALLERY -> Strings.SCOPE_GALLERY
            LsposedScope.PHONE_MANAGER -> Strings.SCOPE_PHONE_MANAGER
            LsposedScope.FILE_MANAGER -> Strings.SCOPE_FILE_MANAGER
            LsposedScope.SCREEN_RECOGNITION -> Strings.SCOPE_SCREEN_RECOGNITION
            LsposedScope.TETHERING -> Strings.SCOPE_TETHERING
        },
    )
