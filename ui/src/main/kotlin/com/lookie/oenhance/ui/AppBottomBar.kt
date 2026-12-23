package com.lookie.oenhance.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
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
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarScrim
import io.github.suqi8.coui.kmp.theme.COUITheme

internal enum class AppTab {
    FEATURES,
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
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        FloatingNavigationBarScrim(
            modifier = Modifier.align(Alignment.BottomCenter),
            color = COUITheme.colorScheme.backgroundWithCard,
        )
        FloatingNavigationBar(
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FloatingNavigationBarItem(
                selected = selectedTab == AppTab.FEATURES,
                onClick = { onTabSelected(AppTab.FEATURES) },
                icon = AppGlyph.FEATURES.imageVector(),
                selectedIcon = AppGlyph.FEATURES_SELECTED.imageVector(),
                label = I18n.get(Strings.UI_FEATURES),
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
