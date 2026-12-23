package com.lookie.oenhance.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownDefaults
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.FloatingAccessoryNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingAccessoryNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarAccessory
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarScrim
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.More
import io.github.suqi8.coui.kmp.popup.OverlayDropdownPopup
import io.github.suqi8.coui.kmp.theme.COUITheme

internal enum class AppTab {
    FEATURES,
    HOME,
    SETTINGS,
}

internal val LocalAppBottomInset = compositionLocalOf { 0.dp }

@Composable
internal fun rememberFloatingBottomBarHeight(): Dp {
    val density = LocalDensity.current
    val bottomInsetPx =
        maxOf(
            WindowInsets.navigationBars.getBottom(density),
            WindowInsets.captionBar.getBottom(density),
        )
    val bottomInset = with(density) { bottomInsetPx.toDp() }
    val containerHeight =
        FloatingNavigationBarDefaults.VerticalOutSidePadding * 2 +
            FloatingNavigationBarDefaults.Height
    val insetTrim =
        FloatingNavigationBarDefaults.VerticalOutSidePadding -
            FloatingNavigationBarDefaults.NavigationBarDistance
    return containerHeight + (bottomInset - insetTrim).coerceAtLeast(0.dp)
}

@Composable
internal fun AppBottomBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    moduleActive: Boolean?,
    hasPendingChanges: Boolean,
    onRequestReset: () -> Unit,
    onRequestRestartScopeApps: () -> Unit,
    onExportLogs: () -> Unit,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(BAR_FADE_MILLIS)),
            exit = fadeOut(animationSpec = tween(BAR_FADE_MILLIS)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FloatingNavigationBarScrim(
                modifier = Modifier.fillMaxWidth(),
                color = COUITheme.colorScheme.backgroundWithCard,
            )
        }
        FloatingAccessoryNavigationBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            visible = visible,
            endAccessoryVisible = visible,
            endAccessory =
                if (selectedTab == AppTab.FEATURES) {
                    {
                        FeatureMoreAccessory(
                            enabled = moduleActive == true,
                            hasPendingChanges = hasPendingChanges,
                            onRequestReset = onRequestReset,
                            onRequestRestartScopeApps = onRequestRestartScopeApps,
                            onExportLogs = onExportLogs,
                        )
                    }
                } else {
                    null
                },
        ) {
            FloatingNavigationBarItem(
                selected = selectedTab == AppTab.FEATURES,
                onClick = { onTabSelected(AppTab.FEATURES) },
                icon = AppGlyph.FEATURES.imageVector(),
                selectedIcon = AppGlyph.FEATURES_SELECTED.imageVector(),
                label = I18n.get(Strings.UI_FEATURES),
            )
            FloatingNavigationBarItem(
                selected = selectedTab == AppTab.HOME,
                onClick = { onTabSelected(AppTab.HOME) },
                icon = AppGlyph.HOME.imageVector(),
                selectedIcon = AppGlyph.HOME_SELECTED.imageVector(),
                label = I18n.get(Strings.UI_HOME),
            )
            FloatingNavigationBarItem(
                selected = selectedTab == AppTab.SETTINGS,
                onClick = { onTabSelected(AppTab.SETTINGS) },
                icon = AppGlyph.SETTINGS.imageVector(),
                selectedIcon = AppGlyph.SETTINGS_SELECTED.imageVector(),
                label = I18n.get(Strings.UI_SETTINGS),
            )
        }
    }
}

private const val BAR_FADE_MILLIS = 180

@Composable
private fun FeatureMoreAccessory(
    enabled: Boolean,
    hasPendingChanges: Boolean,
    onRequestReset: () -> Unit,
    onRequestRestartScopeApps: () -> Unit,
    onExportLogs: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) {
        if (!enabled) {
            menuExpanded = false
        }
    }
    val iconTint =
        if (enabled) {
            FloatingAccessoryNavigationBarDefaults.iconTint()
        } else {
            COUITheme.colorScheme.disabledNeutral
        }
    val menuEntry =
        DropdownEntry(
            items =
                listOf(
                    DropdownItem(
                        text = I18n.get(Strings.UI_RESET),
                        enabled = hasPendingChanges,
                        onClick = onRequestReset,
                    ),
                    DropdownItem(
                        text = I18n.get(Strings.UI_RESTART_SCOPE_APPS),
                        onClick = onRequestRestartScopeApps,
                    ),
                    DropdownItem(
                        text = I18n.get(Strings.UI_EXPORT_LOGS),
                        onClick = onExportLogs,
                    ),
                ),
        )

    Box {
        FloatingNavigationBarAccessory(
            onClick = {
                if (enabled) {
                    menuExpanded = true
                }
            },
            icon = COUIIcons.Basic.More,
            contentDescription = I18n.get(Strings.UI_MORE_OPTIONS),
            enabled = enabled,
            iconTint = iconTint,
        )
        OverlayDropdownPopup(
            entry = menuEntry,
            show = menuExpanded && enabled,
            onDismiss = { menuExpanded = false },
            onDismissFinished = { menuExpanded = false },
            maxHeight = null,
            dropdownColors = DropdownDefaults.dropdownColors(),
            renderInRootScaffold = true,
            collapseOnSelection = true,
        )
    }
}
