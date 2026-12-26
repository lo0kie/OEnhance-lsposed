package com.lookie.oenhance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.FLUID_CLOUD_AUTO_HIDE_SECONDS_DEFAULT
import com.lookie.oenhance.contract.FLUID_CLOUD_AUTO_HIDE_SECONDS_MAX
import com.lookie.oenhance.contract.FLUID_CLOUD_AUTO_HIDE_SECONDS_MIN
import com.lookie.oenhance.contract.FLUID_CLOUD_AUTO_HIDE_SECONDS_STEP
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.normalizeFluidCloudAutoHideSeconds
import io.github.suqi8.coui.kmp.basic.Slider
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.InputDialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.math.roundToInt

@Composable
internal fun FluidCloudAutoHideDialog(
    show: Boolean,
    title: String,
    currentSeconds: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var seconds by remember(show) {
        mutableIntStateOf(normalizeFluidCloudAutoHideSeconds(currentSeconds))
    }
    OverlayDialog(
        show = show,
        title = title,
        onDismissRequest = onDismissRequest,
        customContent = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = InputDialogDefaults.FieldMarginHorizontal)
                        .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text =
                        I18n.format(
                            Strings.FLUID_CLOUD_AUTO_HIDE_SECONDS_VALUE,
                            "seconds" to seconds.toString(),
                        ),
                    style = COUITheme.textStyles.headlineXS,
                    color = COUITheme.colorScheme.labelPrimary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = seconds.toFloat(),
                    onValueChange = { raw ->
                        seconds =
                            normalizeFluidCloudAutoHideSeconds(raw.roundToInt())
                    },
                    modifier = Modifier.fillMaxWidth(),
                    valueRange =
                        FLUID_CLOUD_AUTO_HIDE_SECONDS_MIN.toFloat()..
                            FLUID_CLOUD_AUTO_HIDE_SECONDS_MAX.toFloat(),
                    steps =
                        (FLUID_CLOUD_AUTO_HIDE_SECONDS_MAX -
                            FLUID_CLOUD_AUTO_HIDE_SECONDS_MIN) /
                            FLUID_CLOUD_AUTO_HIDE_SECONDS_STEP - 1,
                    showKeyPoints = true,
                    keyPoints = listOf(FLUID_CLOUD_AUTO_HIDE_SECONDS_DEFAULT.toFloat()),
                    magnetThreshold = 0f,
                    material = true,
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text =
                            I18n.format(
                                Strings.FLUID_CLOUD_AUTO_HIDE_SECONDS_VALUE,
                                "seconds" to FLUID_CLOUD_AUTO_HIDE_SECONDS_MIN.toString(),
                            ),
                        style = COUITheme.textStyles.bodyS,
                        color = COUITheme.colorScheme.labelSecondary,
                    )
                    Text(
                        text =
                            I18n.format(
                                Strings.FLUID_CLOUD_AUTO_HIDE_SECONDS_VALUE,
                                "seconds" to FLUID_CLOUD_AUTO_HIDE_SECONDS_MAX.toString(),
                            ),
                        style = COUITheme.textStyles.bodyS,
                        color = COUITheme.colorScheme.labelSecondary,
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
                    onClick = { onConfirm(seconds) },
                ),
        )
    }
}
