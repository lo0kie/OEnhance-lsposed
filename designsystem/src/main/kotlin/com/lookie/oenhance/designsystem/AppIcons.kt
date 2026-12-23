package com.lookie.oenhance.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.lyxnx.compose.ui.tablericons.TablerIcons
import io.github.lyxnx.compose.ui.tablericons.filled.Home as FilledHome
import io.github.lyxnx.compose.ui.tablericons.filled.LayoutGrid as FilledLayoutGrid
import io.github.lyxnx.compose.ui.tablericons.filled.Settings as FilledSettings
import io.github.lyxnx.compose.ui.tablericons.outline.AlertTriangleOff
import io.github.lyxnx.compose.ui.tablericons.outline.AppWindow
import io.github.lyxnx.compose.ui.tablericons.outline.ArrowLeft
import io.github.lyxnx.compose.ui.tablericons.outline.BrandGithub
import io.github.lyxnx.compose.ui.tablericons.outline.Clock
import io.github.lyxnx.compose.ui.tablericons.outline.Cpu
import io.github.lyxnx.compose.ui.tablericons.outline.DeviceMobile
import io.github.lyxnx.compose.ui.tablericons.outline.EarOff
import io.github.lyxnx.compose.ui.tablericons.outline.Gauge
import io.github.lyxnx.compose.ui.tablericons.outline.HandThreeFingers
import io.github.lyxnx.compose.ui.tablericons.outline.Home
import io.github.lyxnx.compose.ui.tablericons.outline.LayoutColumns
import io.github.lyxnx.compose.ui.tablericons.outline.LayoutBoardSplit
import io.github.lyxnx.compose.ui.tablericons.outline.LayoutGrid
import io.github.lyxnx.compose.ui.tablericons.outline.Icons
import io.github.lyxnx.compose.ui.tablericons.outline.InfoCircle
import io.github.lyxnx.compose.ui.tablericons.outline.Keyboard
import io.github.lyxnx.compose.ui.tablericons.outline.Language
import io.github.lyxnx.compose.ui.tablericons.outline.Packages
import io.github.lyxnx.compose.ui.tablericons.outline.Palette
import io.github.lyxnx.compose.ui.tablericons.outline.PackageImport
import io.github.lyxnx.compose.ui.tablericons.outline.PictureInPicture
import io.github.lyxnx.compose.ui.tablericons.outline.Screenshot
import io.github.lyxnx.compose.ui.tablericons.outline.SearchOff
import io.github.lyxnx.compose.ui.tablericons.outline.Settings
import io.github.lyxnx.compose.ui.tablericons.outline.ShieldCheck
import io.github.lyxnx.compose.ui.tablericons.outline.ShieldOff
import io.github.lyxnx.compose.ui.tablericons.outline.SunMoon
import io.github.lyxnx.compose.ui.tablericons.outline.Typography
import io.github.lyxnx.compose.ui.tablericons.outline.ZoomIn

enum class AppGlyph {
    BACK,
    HOME,
    HOME_SELECTED,
    FEATURES,
    FEATURES_SELECTED,
    SETTINGS,
    SETTINGS_SELECTED,
    APPEARANCE,
    UI_SCALE,
    FONT_SIZE,
    THEME_MODE,
    LANGUAGE,
    DEVICE,
    VERSION,
    REPOSITORY,
    DARK_SPLASH,
    ICON_STYLE,
    CLOCK_SECONDS,
    INSTALLER_SCAN_OFF,
    INSTALLER_DOWNGRADE_OFF,
    VPN_WARNING_OFF,
    NETWORK_SPEED,
    HEARING_SAFETY_OFF,
    THREE_FINGER_MEMORY,
    FLOATING_WINDOW,
    ALL_APPS_SPLIT_SCREEN,
    RECENT_SPLIT_SCREEN_OFF,
    RECENT_MEMORY_INFO,
    CORE_PATCH,
    SCREEN_CAPTURE,
    XIAOBU_MATERIAL,
    MODULE_STATUS,
    MODULE_STATUS_OFF,
    SEARCH_EMPTY,
}

@Composable
fun OEnhanceIcon(
    glyph: AppGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    enabled: Boolean = true,
    tint: Color =
        if (enabled) {
            COUITheme.colorScheme.labelPrimary
        } else {
            COUITheme.colorScheme.disabledNeutral
        },
) {
    Icon(
        imageVector = glyph.imageVector(),
        contentDescription = null,
        modifier = modifier.size(size),
        tint = tint,
    )
}

fun AppGlyph.imageVector(): ImageVector =
    when (this) {
        AppGlyph.BACK -> TablerIcons.Outline.ArrowLeft
        AppGlyph.HOME -> TablerIcons.Outline.Home
        AppGlyph.HOME_SELECTED -> TablerIcons.Filled.FilledHome
        AppGlyph.FEATURES -> TablerIcons.Outline.LayoutGrid
        AppGlyph.FEATURES_SELECTED -> TablerIcons.Filled.FilledLayoutGrid
        AppGlyph.SETTINGS -> TablerIcons.Outline.Settings
        AppGlyph.SETTINGS_SELECTED -> TablerIcons.Filled.FilledSettings
        AppGlyph.APPEARANCE -> TablerIcons.Outline.Palette
        AppGlyph.UI_SCALE -> TablerIcons.Outline.ZoomIn
        AppGlyph.FONT_SIZE -> TablerIcons.Outline.Typography
        AppGlyph.THEME_MODE -> TablerIcons.Outline.SunMoon
        AppGlyph.LANGUAGE -> TablerIcons.Outline.Language
        AppGlyph.DEVICE -> TablerIcons.Outline.DeviceMobile
        AppGlyph.VERSION -> TablerIcons.Outline.InfoCircle
        AppGlyph.REPOSITORY -> TablerIcons.Outline.BrandGithub
        AppGlyph.DARK_SPLASH -> TablerIcons.Outline.AppWindow
        AppGlyph.ICON_STYLE -> TablerIcons.Outline.Icons
        AppGlyph.CLOCK_SECONDS -> TablerIcons.Outline.Clock
        AppGlyph.INSTALLER_SCAN_OFF -> TablerIcons.Outline.ShieldOff
        AppGlyph.INSTALLER_DOWNGRADE_OFF -> TablerIcons.Outline.PackageImport
        AppGlyph.VPN_WARNING_OFF -> TablerIcons.Outline.AlertTriangleOff
        AppGlyph.NETWORK_SPEED -> TablerIcons.Outline.Gauge
        AppGlyph.HEARING_SAFETY_OFF -> TablerIcons.Outline.EarOff
        AppGlyph.THREE_FINGER_MEMORY -> TablerIcons.Outline.HandThreeFingers
        AppGlyph.FLOATING_WINDOW -> TablerIcons.Outline.PictureInPicture
        AppGlyph.ALL_APPS_SPLIT_SCREEN -> TablerIcons.Outline.LayoutBoardSplit
        AppGlyph.RECENT_SPLIT_SCREEN_OFF -> TablerIcons.Outline.LayoutColumns
        AppGlyph.RECENT_MEMORY_INFO -> TablerIcons.Outline.Cpu
        AppGlyph.CORE_PATCH -> TablerIcons.Outline.Packages
        AppGlyph.SCREEN_CAPTURE -> TablerIcons.Outline.Screenshot
        AppGlyph.XIAOBU_MATERIAL -> TablerIcons.Outline.Keyboard
        AppGlyph.MODULE_STATUS -> TablerIcons.Outline.ShieldCheck
        AppGlyph.MODULE_STATUS_OFF -> TablerIcons.Outline.ShieldOff
        AppGlyph.SEARCH_EMPTY -> TablerIcons.Outline.SearchOff
    }
