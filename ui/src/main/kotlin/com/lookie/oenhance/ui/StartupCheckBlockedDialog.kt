package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.StartupCheck
import com.lookie.oenhance.contract.StartupCheckReport
import com.lookie.oenhance.contract.Strings
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog

@Composable
fun StartupCheckBlockedDialog(
    report: StartupCheckReport,
    onExit: () -> Unit,
) {
    val environment = report.environment
    val summary =
        buildString {
            append(I18n.get(Strings.STARTUP_CHECK_SUMMARY))
            report.failedChecks.forEach { check ->
                append("\n\n• ")
                append(
                    when (check) {
                        StartupCheck.DEVICE_MODEL ->
                            I18n.format(
                                Strings.STARTUP_CHECK_MODEL,
                                "actual" to environment.model.ifBlank { unknown() },
                            )
                        StartupCheck.DEVICE_BRAND ->
                            I18n.format(
                                Strings.STARTUP_CHECK_BRAND,
                                "actual" to environment.brand.ifBlank { unknown() },
                            )
                        StartupCheck.DEVICE_MANUFACTURER ->
                            I18n.format(
                                Strings.STARTUP_CHECK_MANUFACTURER,
                                "actual" to environment.manufacturer.ifBlank { unknown() },
                            )
                        StartupCheck.COLOR_OS ->
                            I18n.format(
                                Strings.STARTUP_CHECK_COLOR_OS,
                                "actual" to
                                    (environment.colorOsVersion
                                        ?: environment.displayId.ifBlank { unknown() }),
                            )
                        StartupCheck.ANDROID_API ->
                            I18n.format(
                                Strings.STARTUP_CHECK_ANDROID_API,
                                "actual" to
                                    "Android ${environment.androidVersion.ifBlank { unknown() }}" +
                                        " (API ${environment.sdkInt})",
                            )
                        StartupCheck.CPU_ABI ->
                            I18n.format(
                                Strings.STARTUP_CHECK_ABI,
                                "actual" to
                                    environment.supportedAbis.joinToString().ifBlank { unknown() },
                            )
                    },
                )
            }
        }
    OverlayDialog(
        show = true,
        title = I18n.get(Strings.STARTUP_CHECK_TITLE),
        summary = summary,
        onDismissRequest = {},
    ) {
        DialogButtonBar(
            negative =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_CANCEL),
                    onClick = onExit,
                ),
            positive =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_CONFIRM),
                    recommended = true,
                    onClick = onExit,
                ),
            neutral = null,
        )
    }
}

private fun unknown(): String = I18n.get(Strings.UI_UNKNOWN)
