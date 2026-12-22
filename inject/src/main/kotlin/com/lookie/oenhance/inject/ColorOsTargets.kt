package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.NETWORK_SERVICE_PACKAGE

internal object ColorOsTargets {
    const val SETTINGS_CLOCK_CONTROLLER =
        "com.oplus.settings.feature.notification.controller.ClockSecondsModePreferenceController"
    const val SYSTEM_UI_CLOCK_CONTROLLER =
        "com.oplus.systemui.statusbar.clock.ClockSecondsController"

    const val CLOCK_SECONDS_MODE = "oplus_status_bar_clock_seconds_mode"
    const val CLOCK_SECONDS_DEADLINE = "oplus_status_bar_clock_seconds_deadline"
    const val CLOCK_SECONDS_LEGACY = "clock_seconds"

    const val CLOCK_MODE_OFF = 0
    const val CLOCK_MODE_PERSISTENT = 2
    const val CLOCK_PERSISTENT_INDEX = 2
    const val CLOCK_PERSISTENT_DEADLINE = Long.MAX_VALUE

    const val GET_ITEMS = "getItems"
    const val GET_CHECKED_ITEM = "getCheckedItem"
    const val ON_MENU_SELECTION = "onMenuSelection"
    const val UPDATE_PARENT_PREFERENCE = "updateParentPreference"
    const val STATUS_ICON_TITLE_FIELD = "mTitle"
    const val STATUS_ICON_DIALOG_ITEM_FIELD = "mStatusIconDialogItem"
    const val SET_ASSIGNMENT = "setAssignment"
    const val GET_CONTEXT = "getContext"
    const val CONTEXT_FIELD = "mContext"

    const val ON_USER_OR_MODE_CHANGED = "onUserOrModeChanged"
    const val TOGGLE_BY_LONG_PRESS = "toggleByLongPress"
    const val REPOSITORY_FIELD = "repository"
    const val CANCEL_EXPIRY = "cancelExpiryLocked"
    const val LAST_APPLIED_USER_FIELD = "lastAppliedUserId"
    const val LAST_APPLIED_MODE_FIELD = "lastAppliedMode"
    const val SYNC_LEGACY_CLOCK_SECONDS = "syncLegacyClockSeconds"
    const val CURRENT_USER_ID = "currentUserId"
    const val GET_MODE = "getMode"

    const val PACKAGE_INSTALLER_ACTIVITY =
        "com.android.packageinstaller.oplus.OPlusPackageInstallerActivity"
    const val INSTALLER_SCAN_ENTRY = "t"
    const val INSTALLER_SHOW_CONFIRM = "B"
    const val INSTALLER_SCAN_PANEL_ID = "virus_scan_panel"
    const val INSTALLER_SCAN_PANEL_FIELD = "D0"

    const val SYSTEM_UI_NETWORK_SPEED_CONTROLLER =
        "com.oplus.systemui.statusbar.phone.netspeed.OplusNetworkSpeedControllerExImpl"
    const val POST_UPDATE_NETWORK_SPEED_DELAY = "postUpdateNetworkSpeedDelay"

    const val VPN_MONITOR_SERVICE =
        "com.oplus.nas.network.vpnmonitor.VpnMonitorService"
    const val VPN_MONITOR_SHOW_DIALOG = "showNoInternetDialog"
    const val VPN_MONITOR_DIALOG_PACKAGE = NETWORK_SERVICE_PACKAGE
    const val VPN_MONITOR_DIALOG_ACTIVITY =
        "com.oplus.nas.network.vpnmonitor.VpnMonitorDialogActivity"
    const val VPN_MONITOR_DIALOG_ON_CREATE = "onCreate"
    const val CONTEXT_IMPL = "android.app.ContextImpl"
    const val CONTEXT_START_ACTIVITY = "startActivity"

    const val SYSTEM_SERVER_THREE_FINGER_STRATEGY =
        "com.android.server.oplus.input.exinputservice.globalgesture.OplusMultiGestureThreeStrategy"
    const val HANDLE_THREE_SWIPE_UP = "handleThreeSwipeUp"
    const val AIMEMORY_SUPPORT_FIELD = "mIsSupportAimemory"
    const val FINGER_NOTE_FEATURE_FIELD = "mHasFingerNoteFeature"
}
