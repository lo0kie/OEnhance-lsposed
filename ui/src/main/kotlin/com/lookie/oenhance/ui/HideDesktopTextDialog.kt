package com.lookie.oenhance.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.ListDialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun HideDesktopTextDialog(
    show: Boolean,
    initialHidden: Set<HideDesktopTextTarget>,
    onDismissRequest: () -> Unit,
    onConfirm: (Set<HideDesktopTextTarget>) -> Unit,
) {
    var hidden by remember(show) { mutableStateOf(initialHidden) }
    OverlayDialog(
        show = show,
        title = I18n.get(Strings.HIDE_DESKTOP_TEXT_DIALOG_TITLE),
        onDismissRequest = onDismissRequest,
        customContent = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HideDesktopTextTarget.entries.forEachIndexed { index, surface ->
                    HideDesktopTextRow(
                        label = surface.label(),
                        checked = surface in hidden,
                        onCheckedChange = { checked ->
                            hidden =
                                if (checked) {
                                    hidden + surface
                                } else {
                                    hidden - surface
                                }
                        },
                        showDivider = index != HideDesktopTextTarget.entries.lastIndex,
                    )
                }
            }
        },
    ) {
        DialogButtonBar(
            negative =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_CANCEL),
                    onClick = onDismissRequest,
                ),
            positive =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_CONFIRM),
                    recommended = true,
                    onClick = { onConfirm(hidden) },
                ),
        )
    }
}

@Composable
private fun HideDesktopTextRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = ListDialogDefaults.ChoiceItemMinHeight)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        role = Role.Checkbox,
                        onClick = { onCheckedChange(!checked) },
                    )
                    .padding(horizontal = ListDialogDefaults.ChoiceItemPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(
                            end = ListDialogDefaults.ChoiceItemTextMarginEnd,
                            top = ListDialogDefaults.ChoiceItemPaddingVertical,
                            bottom = ListDialogDefaults.ChoiceItemPaddingVertical,
                        ),
                text = label,
                style = COUITheme.textStyles.headlineXS,
                color = COUITheme.colorScheme.labelPrimary,
            )
            Checkbox(
                state = if (checked) ToggleableState.On else ToggleableState.Off,
                onClick = null,
                modifier = Modifier.padding(vertical = ListDialogDefaults.ChoiceItemPaddingVertical),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier =
                    Modifier.padding(
                        horizontal = ListDialogDefaults.ChoiceItemPaddingHorizontal,
                    ),
                color = COUITheme.colorScheme.divider,
            )
        }
    }
}

private fun HideDesktopTextTarget.label(): String =
    when (this) {
        HideDesktopTextTarget.APP ->
            I18n.get(Strings.HIDE_DESKTOP_TEXT_TARGET_APP)
        HideDesktopTextTarget.FOLDER ->
            I18n.get(Strings.HIDE_DESKTOP_TEXT_TARGET_FOLDER)
        HideDesktopTextTarget.FOLDER_APP ->
            I18n.get(Strings.HIDE_DESKTOP_TEXT_TARGET_FOLDER_APP)
        HideDesktopTextTarget.WIDGET ->
            I18n.get(Strings.HIDE_DESKTOP_TEXT_TARGET_WIDGET)
    }
