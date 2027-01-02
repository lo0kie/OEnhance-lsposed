package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.DEFAULT_STATUS_BAR_ICON_ORDER
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureDefinition
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.appSelectionKey
import com.lookie.oenhance.designsystem.OEnhanceIcon
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.preference.SwitchWithDividerPreference
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun FeatureRow(
    definition: FeatureDefinition,
    settings: EnhancementSettings,
    controlsEnabled: Boolean,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onHideCarrierSurfacesChange: (Set<HideCarrierSurface>) -> Unit,
    onHideDataActivityIndicatorTargetsChange: (Set<DataActivityIndicatorTarget>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    onNotificationCenterDateFormatChange: (String) -> Unit,
    supportedDestinations: Set<FeatureDestination>,
    onOpenFeatureDestination: (FeatureDestination) -> Unit,
) {
    val presentation = definition.feature.presentation()
    var showHideCarrierSurfaceDialog by rememberSaveable { mutableStateOf(false) }
    var showHideDataActivityIndicatorDialog by rememberSaveable { mutableStateOf(false) }
    var showHideDesktopTextDialog by rememberSaveable { mutableStateOf(false) }
    var showHideNotificationDialog by rememberSaveable { mutableStateOf(false) }
    var showRemoveCountdownDialog by rememberSaveable { mutableStateOf(false) }
    var showNetworkSpeedIntervalDialog by rememberSaveable { mutableStateOf(false) }
    var showFluidCloudAutoHideDialog by rememberSaveable { mutableStateOf(false) }
    var showNotificationCenterDateFormatDialog by rememberSaveable { mutableStateOf(false) }
    var showUpstreamReferenceDialog by rememberSaveable { mutableStateOf(false) }
    if (definition.availability == FeatureAvailability.READY) {
        val destination =
            definition.destination?.takeIf { target ->
                target in supportedDestinations
            }
        if (definition.hasInlineSwitch && destination != null) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary =
                    buildString {
                    presentation.summary?.let { summary ->
                        append(summary)
                        append(' ')
                    }
                    if (definition.feature == EnhancementFeature.STATUS_BAR_ICON_SORT) {
                        val adjustedCount =
                            settings.statusBarIconMovedSlots.count { slot ->
                                val index = settings.statusBarIconOrder.indexOf(slot)
                                index >= 0 &&
                                    DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot) != index
                            }
                        append(
                            I18n.format(
                                Strings.FEATURE_STATUS_BAR_ICON_SORT_SUMMARY,
                                "count" to adjustedCount.toString(),
                            ),
                        )
                    }
                    definition.destination?.appSelectionKey()?.let { key ->
                            append(
                                when (settings.selectionMode(key)) {
                                    AppSelectionMode.ALL_APPS ->
                                        I18n.get(Strings.UI_APP_SCOPE_SUMMARY_ALL)
                                    AppSelectionMode.SELECTED_APPS ->
                                        I18n.format(
                                            Strings.UI_APP_SCOPE_SUMMARY_SELECTED,
                                            "count" to
                                                settings.appSelections(key).size.toString(),
                                        )
                                },
                            )
                        }
                    }.ifEmpty { null },
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        onOpenFeatureDestination(destination)
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.NETWORK_SPEED_REFRESH_1S) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.NETWORK_SPEED_INTERVAL_ROW_SUMMARY,
                        "ms" to settings.networkSpeedRefreshIntervalMs.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showNetworkSpeedIntervalDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showNetworkSpeedIntervalDialog = false
                }
            }
            NetworkSpeedIntervalDialog(
                show = showNetworkSpeedIntervalDialog,
                title = presentation.title,
                currentIntervalMs = settings.networkSpeedRefreshIntervalMs,
                onDismissRequest = {
                    showNetworkSpeedIntervalDialog = false
                },
                onConfirm = { intervalMs ->
                    showNetworkSpeedIntervalDialog = false
                    if (controlsEnabled) {
                        onNetworkSpeedIntervalChange(intervalMs)
                        if (!settings.isFeatureEnabled(definition.feature)) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.FLUID_CLOUD_AUTO_HIDE) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.FLUID_CLOUD_AUTO_HIDE_SECONDS_ROW_SUMMARY,
                        "seconds" to settings.fluidCloudAutoHideSeconds.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showFluidCloudAutoHideDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showFluidCloudAutoHideDialog = false
                }
            }
            FluidCloudAutoHideDialog(
                show = showFluidCloudAutoHideDialog,
                title = presentation.title,
                currentSeconds = settings.fluidCloudAutoHideSeconds,
                onDismissRequest = {
                    showFluidCloudAutoHideDialog = false
                },
                onConfirm = { seconds ->
                    showFluidCloudAutoHideDialog = false
                    if (controlsEnabled) {
                        onFluidCloudAutoHideSecondsChange(seconds)
                        if (!settings.isFeatureEnabled(definition.feature)) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.NOTIFICATION_CENTER_DATE_FORMAT_ROW_SUMMARY,
                        "format" to settings.notificationCenterDateFormat,
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showNotificationCenterDateFormatDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showNotificationCenterDateFormatDialog = false
                }
            }
            NotificationCenterDateFormatDialog(
                show = showNotificationCenterDateFormatDialog,
                title = presentation.title,
                currentFormat = settings.notificationCenterDateFormat,
                onDismissRequest = {
                    showNotificationCenterDateFormatDialog = false
                },
                onConfirm = { format ->
                    showNotificationCenterDateFormatDialog = false
                    if (controlsEnabled) {
                        onNotificationCenterDateFormatChange(format)
                        if (!settings.isFeatureEnabled(definition.feature)) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_STATUS_BAR_CARRIER) {
            val selectedSurfaces =
                HideCarrierSurface.entries
                    .filter { surface ->
                        settings.isHideCarrierSurfaceEnabled(surface)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedSurfaces.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showHideCarrierSurfaceDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.HIDE_CARRIER_SELECTION_SUMMARY,
                        "count" to selectedSurfaces.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showHideCarrierSurfaceDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showHideCarrierSurfaceDialog = false
                }
            }
            HideCarrierSurfaceDialog(
                show = showHideCarrierSurfaceDialog,
                initialHidden = selectedSurfaces,
                onDismissRequest = {
                    showHideCarrierSurfaceDialog = false
                },
                onConfirm = { hidden ->
                    showHideCarrierSurfaceDialog = false
                    if (controlsEnabled) {
                        onHideCarrierSurfacesChange(hidden)
                        if (
                            hidden.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR) {
            val selectedTargets =
                DataActivityIndicatorTarget.entries
                    .filter { target ->
                        settings.isDataActivityIndicatorTargetEnabled(target)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedTargets.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showHideDataActivityIndicatorDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.HIDE_DATA_ACTIVITY_INDICATOR_SELECTION_SUMMARY,
                        "count" to selectedTargets.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showHideDataActivityIndicatorDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showHideDataActivityIndicatorDialog = false
                }
            }
            HideDataActivityIndicatorDialog(
                show = showHideDataActivityIndicatorDialog,
                initialTargets = selectedTargets,
                onDismissRequest = {
                    showHideDataActivityIndicatorDialog = false
                },
                onConfirm = { targets ->
                    showHideDataActivityIndicatorDialog = false
                    if (controlsEnabled) {
                        onHideDataActivityIndicatorTargetsChange(targets)
                        if (
                            targets.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_DESKTOP_TEXT) {
            val selectedTargets =
                HideDesktopTextTarget.entries
                    .filter { target ->
                        settings.isHideDesktopTextTargetEnabled(target)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedTargets.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showHideDesktopTextDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.HIDE_DESKTOP_TEXT_SELECTION_SUMMARY,
                        "count" to selectedTargets.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showHideDesktopTextDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showHideDesktopTextDialog = false
                }
            }
            HideDesktopTextDialog(
                show = showHideDesktopTextDialog,
                initialHidden = selectedTargets,
                onDismissRequest = {
                    showHideDesktopTextDialog = false
                },
                onConfirm = { hidden ->
                    showHideDesktopTextDialog = false
                    if (controlsEnabled) {
                        onHideDesktopTextTargetsChange(hidden)
                        if (
                            hidden.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS) {
            val selectedTargets =
                HideNotificationTarget.entries
                    .filter { target ->
                        settings.isHideNotificationTargetEnabled(target)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedTargets.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showHideNotificationDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.HIDE_SELECTED_NOTIFICATIONS_SELECTION_SUMMARY,
                        "count" to selectedTargets.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showHideNotificationDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showHideNotificationDialog = false
                }
            }
            HideNotificationDialog(
                show = showHideNotificationDialog,
                initialTargets = selectedTargets,
                onDismissRequest = {
                    showHideNotificationDialog = false
                },
                onConfirm = { targets ->
                    showHideNotificationDialog = false
                    if (controlsEnabled) {
                        onHideNotificationTargetsChange(targets)
                        if (
                            targets.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.REMOVE_COUNTDOWN) {
            val selectedTargets =
                RemoveCountdownTarget.entries
                    .filter { target ->
                        settings.isRemoveCountdownTargetEnabled(target)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedTargets.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showRemoveCountdownDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.REMOVE_COUNTDOWN_SELECTION_SUMMARY,
                        "count" to selectedTargets.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showRemoveCountdownDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showRemoveCountdownDialog = false
                }
            }
            RemoveCountdownDialog(
                show = showRemoveCountdownDialog,
                initialTargets = selectedTargets,
                onDismissRequest = {
                    showRemoveCountdownDialog = false
                },
                onConfirm = { targets ->
                    showRemoveCountdownDialog = false
                    if (controlsEnabled) {
                        onRemoveCountdownTargetsChange(targets)
                        if (
                            targets.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_DEVELOPER_MODE) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showUpstreamReferenceDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showUpstreamReferenceDialog = false
                }
            }
            UpstreamReferencesDialog(
                show = showUpstreamReferenceDialog,
                repositories =
                    listOf(
                        "dongdevcom/HideDevMode",
                        "enchantedglycerin/AdbHide",
                        "xfqwdsj/IAmNotADeveloper",
                    ),
                onDismissRequest = {
                    showUpstreamReferenceDialog = false
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.ALLOW_SCREEN_CAPTURE) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showUpstreamReferenceDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showUpstreamReferenceDialog = false
                }
            }
            OverlayDialog(
                show = showUpstreamReferenceDialog,
                title = I18n.get(Strings.UPSTREAM_REFERENCE_TITLE),
                summary =
                    I18n.format(
                        Strings.UPSTREAM_REFERENCE_SUMMARY,
                        "repository" to "muort521/screenshot",
                    ),
                onDismissRequest = {
                    showUpstreamReferenceDialog = false
                },
            ) {
                DialogButtonBar(
                    negative = null,
                    positive =
                        DialogButtonBarAction(
                            text = I18n.get(Strings.UPSTREAM_REFERENCE_ACTION),
                            recommended = true,
                            onClick = {
                                showUpstreamReferenceDialog = false
                            },
                        ),
                    neutral = null,
                )
            }
            return
        }
        if (definition.hasInlineSwitch) {
            SwitchPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
            )
            return
        }
        if (destination != null) {
            ArrowPreference(
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        onOpenFeatureDestination(destination)
                    }
                },
            )
            return
        }
        BasicComponent(
            title = presentation.title,
            summary = presentation.summary,
            startAction = {
                OEnhanceIcon(
                    glyph = presentation.glyph,
                    enabled = controlsEnabled,
                )
            },
        )
        return
    }
    BasicComponent(
        title = presentation.title,
        summary = presentation.summary,
        startAction = {
            OEnhanceIcon(presentation.glyph)
        },
        endActions = {
            Text(
                text = definition.availability.label(),
                style = COUITheme.textStyles.bodyM,
                color = COUITheme.colorScheme.labelSecondary,
            )
        },
    )
}
