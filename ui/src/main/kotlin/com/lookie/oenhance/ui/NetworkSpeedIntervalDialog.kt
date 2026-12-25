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
import com.lookie.oenhance.contract.NETWORK_SPEED_REFRESH_INTERVAL_DEFAULT_MS
import com.lookie.oenhance.contract.NETWORK_SPEED_REFRESH_INTERVAL_MAX_MS
import com.lookie.oenhance.contract.NETWORK_SPEED_REFRESH_INTERVAL_MIN_MS
import com.lookie.oenhance.contract.NETWORK_SPEED_REFRESH_INTERVAL_STEP_MS
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.normalizeNetworkSpeedRefreshIntervalMs
import io.github.suqi8.coui.kmp.basic.Slider
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.InputDialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.math.roundToInt

@Composable
internal fun NetworkSpeedIntervalDialog(
    show: Boolean,
    title: String,
    currentIntervalMs: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var intervalMs by remember(show) {
        mutableIntStateOf(normalizeNetworkSpeedRefreshIntervalMs(currentIntervalMs))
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
                            Strings.NETWORK_SPEED_INTERVAL_VALUE,
                            "ms" to intervalMs.toString(),
                        ),
                    style = COUITheme.textStyles.headlineXS,
                    color = COUITheme.colorScheme.labelPrimary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = intervalMs.toFloat(),
                    onValueChange = { raw ->
                        intervalMs =
                            normalizeNetworkSpeedRefreshIntervalMs(raw.roundToInt())
                    },
                    modifier = Modifier.fillMaxWidth(),
                    valueRange =
                        NETWORK_SPEED_REFRESH_INTERVAL_MIN_MS.toFloat()..
                            NETWORK_SPEED_REFRESH_INTERVAL_MAX_MS.toFloat(),
                    steps =
                        (NETWORK_SPEED_REFRESH_INTERVAL_MAX_MS -
                            NETWORK_SPEED_REFRESH_INTERVAL_MIN_MS) /
                            NETWORK_SPEED_REFRESH_INTERVAL_STEP_MS - 1,
                    showKeyPoints = true,
                    keyPoints = listOf(NETWORK_SPEED_REFRESH_INTERVAL_DEFAULT_MS.toFloat()),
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
                                Strings.NETWORK_SPEED_INTERVAL_VALUE,
                                "ms" to NETWORK_SPEED_REFRESH_INTERVAL_MIN_MS.toString(),
                            ),
                        style = COUITheme.textStyles.bodyS,
                        color = COUITheme.colorScheme.labelSecondary,
                    )
                    Text(
                        text =
                            I18n.format(
                                Strings.NETWORK_SPEED_INTERVAL_VALUE,
                                "ms" to NETWORK_SPEED_REFRESH_INTERVAL_MAX_MS.toString(),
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
                    onClick = { onConfirm(intervalMs) },
                ),
        )
    }
}
