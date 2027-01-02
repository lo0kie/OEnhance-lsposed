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
import io.github.lyxnx.compose.ui.tablericons.filled.Square as FilledSquare
import io.github.lyxnx.compose.ui.tablericons.outline.AlertTriangleOff
import io.github.lyxnx.compose.ui.tablericons.outline.AppWindow
import io.github.lyxnx.compose.ui.tablericons.outline.Apps
import io.github.lyxnx.compose.ui.tablericons.outline.AppsOff
import io.github.lyxnx.compose.ui.tablericons.outline.ArrowDown
import io.github.lyxnx.compose.ui.tablericons.outline.ArrowLeft
import io.github.lyxnx.compose.ui.tablericons.outline.ArrowUp
import io.github.lyxnx.compose.ui.tablericons.outline.ArrowsExchange
import io.github.lyxnx.compose.ui.tablericons.outline.ArrowsSort
import io.github.lyxnx.compose.ui.tablericons.outline.BatteryOff
import io.github.lyxnx.compose.ui.tablericons.outline.BellOff
import io.github.lyxnx.compose.ui.tablericons.outline.BrandGithub
import io.github.lyxnx.compose.ui.tablericons.outline.BugOff
import io.github.lyxnx.compose.ui.tablericons.outline.CircleCheck
import io.github.lyxnx.compose.ui.tablericons.outline.Checklist
import io.github.lyxnx.compose.ui.tablericons.outline.Clock
import io.github.lyxnx.compose.ui.tablericons.outline.CloudOff
import io.github.lyxnx.compose.ui.tablericons.outline.Code
import io.github.lyxnx.compose.ui.tablericons.outline.CopyPlus
import io.github.lyxnx.compose.ui.tablericons.outline.Cpu
import io.github.lyxnx.compose.ui.tablericons.outline.DeviceMobile
import io.github.lyxnx.compose.ui.tablericons.outline.EarOff
import io.github.lyxnx.compose.ui.tablericons.outline.FileExport
import io.github.lyxnx.compose.ui.tablericons.outline.FileImport
import io.github.lyxnx.compose.ui.tablericons.outline.FileSearch
import io.github.lyxnx.compose.ui.tablericons.outline.Folder
import io.github.lyxnx.compose.ui.tablericons.outline.CellSignalOff
import io.github.lyxnx.compose.ui.tablericons.outline.CalendarEvent
import io.github.lyxnx.compose.ui.tablericons.outline.Gauge
import io.github.lyxnx.compose.ui.tablericons.outline.HandThreeFingers
import io.github.lyxnx.compose.ui.tablericons.outline.HistoryOff
import io.github.lyxnx.compose.ui.tablericons.outline.Home
import io.github.lyxnx.compose.ui.tablericons.outline.HomeOff
import io.github.lyxnx.compose.ui.tablericons.outline.HourglassOff
import io.github.lyxnx.compose.ui.tablericons.outline.LayoutColumns
import io.github.lyxnx.compose.ui.tablericons.outline.LayoutBoardSplit
import io.github.lyxnx.compose.ui.tablericons.outline.LayoutGrid
import io.github.lyxnx.compose.ui.tablericons.outline.Icons
import io.github.lyxnx.compose.ui.tablericons.outline.InfoCircle
import io.github.lyxnx.compose.ui.tablericons.outline.InfoSquare
import io.github.lyxnx.compose.ui.tablericons.outline.Keyboard
import io.github.lyxnx.compose.ui.tablericons.outline.Language
import io.github.lyxnx.compose.ui.tablericons.outline.ListDetails
import io.github.lyxnx.compose.ui.tablericons.outline.Moon
import io.github.lyxnx.compose.ui.tablericons.outline.Packages
import io.github.lyxnx.compose.ui.tablericons.outline.Palette
import io.github.lyxnx.compose.ui.tablericons.outline.PackageImport
import io.github.lyxnx.compose.ui.tablericons.outline.PictureInPicture
import io.github.lyxnx.compose.ui.tablericons.outline.Refresh
import io.github.lyxnx.compose.ui.tablericons.outline.Restore
import io.github.lyxnx.compose.ui.tablericons.outline.Router
import io.github.lyxnx.compose.ui.tablericons.outline.ScanEye
import io.github.lyxnx.compose.ui.tablericons.outline.Screenshot
import io.github.lyxnx.compose.ui.tablericons.outline.SearchOff
import io.github.lyxnx.compose.ui.tablericons.outline.SelectAll
import io.github.lyxnx.compose.ui.tablericons.outline.Settings
import io.github.lyxnx.compose.ui.tablericons.outline.ShieldCheck
import io.github.lyxnx.compose.ui.tablericons.outline.ShieldOff
import io.github.lyxnx.compose.ui.tablericons.outline.SunMoon
import io.github.lyxnx.compose.ui.tablericons.outline.Typography
import io.github.lyxnx.compose.ui.tablericons.outline.TextColor
import io.github.lyxnx.compose.ui.tablericons.outline.Versions
import io.github.lyxnx.compose.ui.tablericons.outline.ZoomIn

enum class AppGlyph {
    BACK,
    HOME,
    HOME_SELECTED,
    FEATURES,
    FEATURES_SELECTED,
    SETTINGS,
    SETTINGS_SELECTED,
    SETTINGS_EXPORT,
    SETTINGS_IMPORT,
    APPEARANCE,
    UI_SCALE,
    FONT_SIZE,
    THEME_MODE,
    LANGUAGE,
    DEVICE,
    HOOK_FRAMEWORK,
    VERSION,
    UPDATE,
    REPOSITORY,
    DARK_SPLASH,
    ICON_STYLE,
    CLOCK_SECONDS,
    INSTALLER_SCAN_OFF,
    INSTALLER_DOWNGRADE_OFF,
    VPN_WARNING_OFF,
    VPN_TETHERING,
    NETWORK_SPEED,
    FORCE_DARK,
    HEARING_SAFETY_OFF,
    COUNTDOWN_OFF,
    FILE_PICKER_DEFAULT_FILES,
    THREE_FINGER_MEMORY,
    APP_CLONE_LIMIT,
    ALL_APPS_CLONE,
    FLUID_CLOUD_AUTO_HIDE,
    FLOATING_WINDOW,
    ALL_APPS_SPLIT_SCREEN,
    RECENT_SPLIT_SCREEN_OFF,
    RECENT_MEMORY_INFO,
    RECENT_APP_ICON_DETAILS,
    CORE_PATCH,
    SCREEN_CAPTURE,
    XIAOBU_MATERIAL,
    MODULE_STATUS,
    MODULE_STATUS_OFF,
    FEATURE_ENABLED,
    SCOPE_COUNT,
    SEARCH_EMPTY,
    SELECT_ALL,
    HIDE_FROM_RECENTS,
    HIDE_LAUNCHER_ICON,
    VERBOSE_LOG,
    STATUS_BAR_ICON_SORT,
    HIDE_STATUS_BAR_CARRIER,
    HIDE_DATA_ACTIVITY_INDICATOR,
    HIDE_DESKTOP_TEXT,
    HIDE_DESKTOP_APPS,
    HIDE_SELECTED_NOTIFICATIONS,
    NOTIFICATION_CENTER_DATE_FORMAT,
    REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
    HIDE_DEVELOPER_MODE,
    HIDE_BATTERY_CHARGING_ICON,
    ARROW_UP,
    ARROW_DOWN,
    UPSTREAM_REFERENCE,
    RESTORE,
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

@Composable
fun OEnhanceColorSwatch(
    color: Color,
    modifier: Modifier = Modifier.size(22.dp),
) {
    Icon(
        imageVector = TablerIcons.Filled.FilledSquare,
        contentDescription = null,
        modifier = modifier,
        tint = color,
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
        AppGlyph.SETTINGS_EXPORT -> TablerIcons.Outline.FileExport
        AppGlyph.SETTINGS_IMPORT -> TablerIcons.Outline.FileImport
        AppGlyph.APPEARANCE -> TablerIcons.Outline.Palette
        AppGlyph.UI_SCALE -> TablerIcons.Outline.ZoomIn
        AppGlyph.FONT_SIZE -> TablerIcons.Outline.Typography
        AppGlyph.THEME_MODE -> TablerIcons.Outline.SunMoon
        AppGlyph.LANGUAGE -> TablerIcons.Outline.Language
        AppGlyph.DEVICE -> TablerIcons.Outline.DeviceMobile
        AppGlyph.HOOK_FRAMEWORK -> TablerIcons.Outline.Code
        AppGlyph.VERSION -> TablerIcons.Outline.Versions
        AppGlyph.UPDATE -> TablerIcons.Outline.Refresh
        AppGlyph.REPOSITORY -> TablerIcons.Outline.BrandGithub
        AppGlyph.DARK_SPLASH -> TablerIcons.Outline.AppWindow
        AppGlyph.ICON_STYLE -> TablerIcons.Outline.Icons
        AppGlyph.CLOCK_SECONDS -> TablerIcons.Outline.Clock
        AppGlyph.INSTALLER_SCAN_OFF -> TablerIcons.Outline.FileSearch
        AppGlyph.INSTALLER_DOWNGRADE_OFF -> TablerIcons.Outline.PackageImport
        AppGlyph.VPN_WARNING_OFF -> TablerIcons.Outline.AlertTriangleOff
        AppGlyph.VPN_TETHERING -> TablerIcons.Outline.Router
        AppGlyph.NETWORK_SPEED -> TablerIcons.Outline.Gauge
        AppGlyph.FORCE_DARK -> TablerIcons.Outline.Moon
        AppGlyph.HEARING_SAFETY_OFF -> TablerIcons.Outline.EarOff
        AppGlyph.COUNTDOWN_OFF -> TablerIcons.Outline.HourglassOff
        AppGlyph.FILE_PICKER_DEFAULT_FILES -> TablerIcons.Outline.Folder
        AppGlyph.THREE_FINGER_MEMORY -> TablerIcons.Outline.HandThreeFingers
        AppGlyph.APP_CLONE_LIMIT -> TablerIcons.Outline.CopyPlus
        AppGlyph.ALL_APPS_CLONE -> TablerIcons.Outline.Apps
        AppGlyph.FLUID_CLOUD_AUTO_HIDE -> TablerIcons.Outline.CloudOff
        AppGlyph.FLOATING_WINDOW -> TablerIcons.Outline.PictureInPicture
        AppGlyph.ALL_APPS_SPLIT_SCREEN -> TablerIcons.Outline.LayoutBoardSplit
        AppGlyph.RECENT_SPLIT_SCREEN_OFF -> TablerIcons.Outline.LayoutColumns
        AppGlyph.RECENT_MEMORY_INFO -> TablerIcons.Outline.Cpu
        AppGlyph.RECENT_APP_ICON_DETAILS -> TablerIcons.Outline.InfoSquare
        AppGlyph.CORE_PATCH -> TablerIcons.Outline.Packages
        AppGlyph.SCREEN_CAPTURE -> TablerIcons.Outline.Screenshot
        AppGlyph.XIAOBU_MATERIAL -> TablerIcons.Outline.Keyboard
        AppGlyph.MODULE_STATUS -> TablerIcons.Outline.ShieldCheck
        AppGlyph.MODULE_STATUS_OFF -> TablerIcons.Outline.ShieldOff
        AppGlyph.FEATURE_ENABLED -> TablerIcons.Outline.CircleCheck
        AppGlyph.SCOPE_COUNT -> TablerIcons.Outline.Checklist
        AppGlyph.SEARCH_EMPTY -> TablerIcons.Outline.SearchOff
        AppGlyph.SELECT_ALL -> TablerIcons.Outline.SelectAll
        AppGlyph.HIDE_FROM_RECENTS -> TablerIcons.Outline.HistoryOff
        AppGlyph.HIDE_LAUNCHER_ICON -> TablerIcons.Outline.HomeOff
        AppGlyph.VERBOSE_LOG -> TablerIcons.Outline.ListDetails
        AppGlyph.HIDE_STATUS_BAR_CARRIER -> TablerIcons.Outline.CellSignalOff
        AppGlyph.HIDE_DATA_ACTIVITY_INDICATOR -> TablerIcons.Outline.ArrowsExchange
        AppGlyph.HIDE_DESKTOP_TEXT -> TablerIcons.Outline.TextColor
        AppGlyph.HIDE_DESKTOP_APPS -> TablerIcons.Outline.AppsOff
        AppGlyph.HIDE_SELECTED_NOTIFICATIONS -> TablerIcons.Outline.BellOff
        AppGlyph.NOTIFICATION_CENTER_DATE_FORMAT ->
            TablerIcons.Outline.CalendarEvent
        AppGlyph.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT ->
            TablerIcons.Outline.ScanEye
        AppGlyph.HIDE_DEVELOPER_MODE -> TablerIcons.Outline.BugOff
        AppGlyph.HIDE_BATTERY_CHARGING_ICON -> TablerIcons.Outline.BatteryOff
        AppGlyph.STATUS_BAR_ICON_SORT -> TablerIcons.Outline.ArrowsSort
        AppGlyph.ARROW_UP -> TablerIcons.Outline.ArrowUp
        AppGlyph.ARROW_DOWN -> TablerIcons.Outline.ArrowDown
        AppGlyph.UPSTREAM_REFERENCE -> TablerIcons.Outline.InfoCircle
        AppGlyph.RESTORE -> TablerIcons.Outline.Restore
    }
