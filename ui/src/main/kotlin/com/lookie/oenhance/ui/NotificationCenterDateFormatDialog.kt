package com.lookie.oenhance.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.NOTIFICATION_CENTER_DATE_FORMAT_MAX_LENGTH
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.formatNotificationCenterDate
import com.lookie.oenhance.contract.normalizeNotificationCenterDateFormat
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayInputDialog

@Composable
internal fun NotificationCenterDateFormatDialog(
    show: Boolean,
    title: String,
    currentFormat: String,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(show) {
        mutableStateOf(normalizeNotificationCenterDateFormat(currentFormat))
    }
    val normalizedInput = value.trim()
    val preview = formatNotificationCenterDate(normalizedInput)
    val summary =
        when {
            normalizedInput.isEmpty() ->
                I18n.get(Strings.NOTIFICATION_CENTER_DATE_FORMAT_HINT)
            preview != null ->
                I18n.format(
                    Strings.NOTIFICATION_CENTER_DATE_FORMAT_PREVIEW,
                    "preview" to preview,
                ) +
                    "\n" +
                    I18n.get(Strings.NOTIFICATION_CENTER_DATE_FORMAT_HINT)
            else -> I18n.get(Strings.NOTIFICATION_CENTER_DATE_FORMAT_INVALID)
        }
    OverlayInputDialog(
        show = show,
        value = value,
        onValueChange = { raw ->
            value =
                raw.filterNot(Char::isISOControl)
                    .take(NOTIFICATION_CENTER_DATE_FORMAT_MAX_LENGTH)
        },
        title = title,
        summary = summary,
        label = I18n.get(Strings.NOTIFICATION_CENTER_DATE_FORMAT_LABEL),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
        negative =
            DialogButtonBarAction(
                text = I18n.get(Strings.UI_CANCEL),
                onClick = onDismissRequest,
            ),
        positive =
            DialogButtonBarAction(
                text = I18n.get(Strings.UI_CONFIRM),
                enabled = preview != null,
                recommended = true,
                onClick = { onConfirm(normalizedInput) },
            ),
        onDismissRequest = onDismissRequest,
    )
}
