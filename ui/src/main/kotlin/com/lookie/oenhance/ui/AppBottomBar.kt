package com.lookie.oenhance.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.FloatingAccessoryNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarScrim
import io.github.suqi8.coui.kmp.basic.NavigationBar
import io.github.suqi8.coui.kmp.basic.NavigationBarItem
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
    useFloatingBottomBar: Boolean = true,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (useFloatingBottomBar) {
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
                endAccessoryVisible = false,
            ) {
                FloatingBottomBarItems(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                )
            }
        }
    } else {
        NavigationBar(
            modifier = modifier,
            visible = visible,
            color = COUITheme.colorScheme.backgroundWithCard,
            showDivider = true,
            defaultWindowInsetsPadding = true,
        ) {
            StandardBottomBarItems(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
            )
        }
    }
}

@Composable
private fun FloatingBottomBarItems(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
) {
    BottomBarTabs.forEach { item ->
        FloatingNavigationBarItem(
            selected = selectedTab == item.tab,
            onClick = { onTabSelected(item.tab) },
            icon = item.icon.imageVector(),
            selectedIcon = item.selectedIcon.imageVector(),
            label = I18n.get(item.labelKey),
        )
    }
}

@Composable
private fun RowScope.StandardBottomBarItems(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
) {
    BottomBarTabs.forEach { item ->
        val selected = selectedTab == item.tab
        NavigationBarItem(
            selected = selected,
            onClick = { onTabSelected(item.tab) },
            icon =
                if (selected) {
                    item.selectedIcon.imageVector()
                } else {
                    item.icon.imageVector()
                },
            label = I18n.get(item.labelKey),
        )
    }
}

private val BottomBarTabs =
    listOf(
        BottomBarTabItem(
            AppTab.FEATURES,
            AppGlyph.FEATURES,
            AppGlyph.FEATURES_SELECTED,
            Strings.UI_FEATURES,
        ),
        BottomBarTabItem(
            AppTab.HOME,
            AppGlyph.HOME,
            AppGlyph.HOME_SELECTED,
            Strings.UI_HOME,
        ),
        BottomBarTabItem(
            AppTab.SETTINGS,
            AppGlyph.SETTINGS,
            AppGlyph.SETTINGS_SELECTED,
            Strings.UI_SETTINGS,
        ),
    )

private data class BottomBarTabItem(
    val tab: AppTab,
    val icon: AppGlyph,
    val selectedIcon: AppGlyph,
    val labelKey: String,
)

private const val BAR_FADE_MILLIS = 180
