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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.RadioButton
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.ListDialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun AppScopeModeDialog(
    show: Boolean,
    title: String,
    currentMode: AppSelectionMode,
    onDismissRequest: () -> Unit,
    onModeSelected: (AppSelectionMode) -> Unit,
) {
    OverlayDialog(
        show = show,
        title = title,
        onDismissRequest = onDismissRequest,
        customContent = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AppScopeModeRow(
                    label = I18n.get(Strings.UI_APP_SCOPE_ALL_TITLE),
                    summary = I18n.get(Strings.UI_APP_SCOPE_ALL_SUMMARY),
                    selected = currentMode == AppSelectionMode.ALL_APPS,
                    showDivider = true,
                    onClick = { onModeSelected(AppSelectionMode.ALL_APPS) },
                )
                AppScopeModeRow(
                    label = I18n.get(Strings.UI_APP_SCOPE_SELECTED_TITLE),
                    summary = I18n.get(Strings.UI_APP_SCOPE_SELECTED_SUMMARY),
                    selected = currentMode == AppSelectionMode.SELECTED_APPS,
                    showDivider = false,
                    onClick = { onModeSelected(AppSelectionMode.SELECTED_APPS) },
                )
            }
        },
    ) {
        DialogButtonBar(
            negative =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_CANCEL),
                    onClick = onDismissRequest,
                ),
            positive = null,
        )
    }
}

@Composable
private fun AppScopeModeRow(
    label: String,
    summary: String,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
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
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                    .padding(horizontal = ListDialogDefaults.ChoiceItemPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(
                            end = ListDialogDefaults.ChoiceItemTextMarginEnd,
                            top = ListDialogDefaults.ChoiceItemPaddingVertical,
                            bottom = ListDialogDefaults.ChoiceItemPaddingVertical,
                        ),
            ) {
                Text(
                    text = label,
                    style = COUITheme.textStyles.headlineXS,
                    color = COUITheme.colorScheme.labelPrimary,
                )
                Text(
                    text = summary,
                    style = COUITheme.textStyles.bodyM,
                    color = COUITheme.colorScheme.labelSecondary,
                )
            }
            RadioButton(
                selected = selected,
                onClick = null,
                modifier =
                    Modifier.padding(vertical = ListDialogDefaults.ChoiceItemPaddingVertical),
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
