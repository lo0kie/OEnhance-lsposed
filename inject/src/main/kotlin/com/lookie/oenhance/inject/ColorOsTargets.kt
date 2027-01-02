package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.NETWORK_SERVICE_PACKAGE

internal object ColorOsTargets {
    const val SETTINGS_CLOCK_CONTROLLER =
        "com.oplus.settings.feature.notification.controller.ClockSecondsModePreferenceController"
    const val SYSTEM_UI_CLOCK_CONTROLLER =
        "com.oplus.systemui.statusbar.clock.ClockSecondsController"
    const val SYSTEM_UI_BATTERY_VIEW_BINDER =
        "com.oplus.systemui.statusbar.pipeline.battery.ui.binder.BatteryViewBinder"
    const val SYSTEM_UI_UPDATE_CHARGING_VIEW = "bind\$updateChargingView"
    const val PACKAGE_INSTALLER_ACTIVITY =
        "com.android.packageinstaller.oplus.OPlusPackageInstallerActivity"

    const val CLOCK_SECONDS_MODE = "oplus_status_bar_clock_seconds_mode"
    const val CLOCK_SECONDS_DEADLINE = "oplus_status_bar_clock_seconds_deadline"
    const val CLOCK_SECONDS_LEGACY = "clock_seconds"

    const val CLOCK_MODE_OFF = 0
    const val CLOCK_MODE_PERSISTENT = 2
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

    const val INSTALLER_SCAN_ENTRY = "t"
    const val INSTALLER_SHOW_CONFIRM = "B"
    const val INSTALLER_SHOW_DIALOG = "S"
    const val INSTALLER_DOWNGRADE_DIALOG_ID = 8
    const val INSTALLER_CONTINUE_INSTALL = "J"
    const val INSTALLER_SCAN_PANEL_ID = "virus_scan_panel"
    const val INSTALLER_SCAN_PANEL_FIELD = "D0"

    const val VPN_MONITOR_SERVICE =
        "com.oplus.nas.network.vpnmonitor.VpnMonitorService"
    const val VPN_MONITOR_SHOW_DIALOG = "showNoInternetDialog"
    const val VPN_MONITOR_DIALOG_PACKAGE = NETWORK_SERVICE_PACKAGE
    const val VPN_MONITOR_DIALOG_ACTIVITY =
        "com.oplus.nas.network.vpnmonitor.VpnMonitorDialogActivity"
    const val VPN_MONITOR_DIALOG_ON_CREATE = "onCreate"
    const val CONTEXT_IMPL = "android.app.ContextImpl"
    const val CONTEXT_START_ACTIVITY = "startActivity"

    const val SYSTEM_UI_NETWORK_SPEED_CONTROLLER =
        "com.oplus.systemui.statusbar.phone.netspeed.OplusNetworkSpeedControllerExImpl"
    const val POST_UPDATE_NETWORK_SPEED_DELAY = "postUpdateNetworkSpeedDelay"
    const val SYSTEM_UI_LIVE_ALERT_REPOSITORY =
        "com.oplus.systemui.statusbar.notification.livealert.data.repository.OplusLiveAlertNotificationsRepository"
    const val SYSTEM_UI_LIVE_ALERT_ADD = "addLiveAlert"
    const val SYSTEM_UI_LIVE_ALERT_REMOVE = "access\$removeLiveAlert"
    const val SYSTEM_UI_SEEDLING_CAPSULE_CONTAINER =
        "com.oplus.systemui.plugins.seedling.capsule.ui.view.CapsuleContainer"
    const val SYSTEM_UI_SEEDLING_PLUGIN_MANAGER =
        "com.oplus.systemui.statusbar.seeding.SeedlingPluginManager"
    const val SYSTEM_UI_SEEDLING_CAPSULE_UPDATE = "h"
    const val SYSTEM_UI_SPLASH_VIEW_BUILDER =
        "com.android.wm.shell.startingsurface.SplashscreenContentDrawer\$SplashViewBuilder"
    const val SYSTEM_UI_SET_WINDOW_BG_COLOR = "setWindowBGColor"
    const val SYSTEM_UI_SPLASH_WINDOW_ATTRS =
        "com.android.wm.shell.startingsurface.SplashscreenContentDrawer\$SplashScreenWindowAttrs"
    const val SYSTEM_UI_GET_WINDOW_BG_IMAGE = "getWindowBgImage"
    const val SYSTEM_UI_WIFI_ACTIVITY_COLLECTOR =
        "com.oplus.systemui.statusbar.pipeline.OplusWifiSignalExImpl\$bindEx\$1\$1"
    const val SYSTEM_UI_AOSP_WIFI_ACTIVITY_COLLECTOR =
        "com.android.systemui.statusbar.pipeline.wifi.ui.binder.WifiViewBinder\$bind\$1\$1\$5\$1"
    const val SYSTEM_UI_OPLUS_MOBILE_BINDING =
        "com.oplus.systemui.statusbar.pipeline.mobile.ui.view.AbstractOplusStatusBarMobileViewBinder\$Binding"
    const val SYSTEM_UI_OPLUS_MOBILE_UPDATE_DATA_ACTIVITY = "updateDataActivity"
    const val SYSTEM_UI_OPLUS_MOBILE_BIG_TYPE_BINDER =
        "com.oplus.systemui.statusbar.pipeline.mobile.ui.view.BigTypeStatusBarMobileViewBinderLegacy"
    const val SYSTEM_UI_OPLUS_MOBILE_BIG_TYPE_UPDATE_ICON =
        "bindCustEx\$updateCustIconFully"
    const val SYSTEM_UI_AOSP_MOBILE_ACTIVITY_COLLECTOR =
        "com.android.systemui.statusbar.pipeline.mobile.ui.binder.MobileIconBinder\$bind\$2\$2\$1\$3\$1"
    const val SYSTEM_UI_STACKED_MOBILE_ICON_VIEW_MODEL =
        "com.oplus.systemui.statusbar.pipeline.ui.viewmodel.OplusStackedMobileIconViewModelImpl"
    const val SYSTEM_UI_GET_ACTIVITY_INDICATOR_ICON =
        "getActivityIndicatorIconResId"
    const val SYSTEM_UI_GET_ACTIVITY_CONTAINER_VISIBLE =
        "getActivityContainerVisible"
    const val SYSTEM_UI_PHONE_STATUS_BAR_POLICY =
        "com.oplus.systemui.statusbar.phone.OplusPhoneStatusBarPolicyExImpl"
    const val SYSTEM_UI_GET_BLUETOOTH_ICON_RES = "getBluetoothIconRes"
    const val SYSTEM_UI_UPDATE_BLUETOOTH = "updateBluetooth\$1"
    const val SYSTEM_UI_BLUETOOTH_TRANSFER_ICON = "stat_sys_bluetooth_acquiring_anim"
    const val SYSTEM_UI_BLUETOOTH_CONNECTED_ICON =
        "stat_sys_data_bluetooth_connected_ing"
    const val SYSTEM_UI_BLUETOOTH_DISCONNECTED_ICON = "stat_sys_data_bluetooth"
    const val SYSTEM_UI_BLUETOOTH_TRANSFER_ICON_ID = 0x7f081858
    const val SYSTEM_UI_BLUETOOTH_CONNECTED_ICON_ID = 0x7f08185f
    const val SYSTEM_UI_BLUETOOTH_DISCONNECTED_ICON_ID = 0x7f08185d
    const val SYSTEM_UI_QS_DATE_VIEW =
        "com.oplus.systemui.qs.widget.OplusQSDateView"
    const val SYSTEM_UI_QS_DATE_VIEW_UPDATE_CLOCK = "updateClock"
    const val SYSTEM_UI_SIMPLE_QS_HEADER =
        "com.oplus.systemui.separate.OplusQSSimpleHeader"

    const val SOUND_DOSE_HELPER = "com.android.server.audio.SoundDoseHelper"
    const val CHECK_SAFE_MEDIA_VOLUME = "checkSafeMediaVolume"
    const val WILL_DISPLAY_SAFE_VOLUME_WARNING = "willDisplayWarningAfterCheckVolume"
    const val RAISE_VOLUME_DISPLAY_SAFE_MEDIA_VOLUME =
        "raiseVolumeDisplaySafeMediaVolume"
    const val ENFORCE_SAFE_MEDIA_VOLUME_IF_ACTIVE =
        "enforceSafeMediaVolumeIfActive"
    const val ENFORCE_SAFE_MEDIA_VOLUME = "enforceSafeMediaVolume"
    const val GET_SAFE_MEDIA_VOLUME_INDEX = "getSafeMediaVolumeIndex"
    const val AUDIO_SERVICE_EXT_IMPL = "com.android.server.audio.AudioServiceExtImpl"
    const val GET_A2DP_VOLUME = "getA2dpVolume"
    const val GET_BLE_VOLUME = "getBleVolume"
    const val AUDIO_SERVICE_VOLUME_CONTROLLER =
        "com.android.server.audio.AudioService\$VolumeController"
    const val POST_DISPLAY_SAFE_VOLUME_WARNING = "postDisplaySafeVolumeWarning"
    const val SYSTEM_UI_SAFETY_WARNING_REPOSITORY =
        "com.oplus.systemui.volume.repository.SafetyWarningRepository"
    const val SYSTEM_UI_SHOW_SAFETY_WARNING = "showSafetyWarningH"
    const val SYSTEM_UI_VOLUME_CONTROLLER =
        "com.android.systemui.volume.VolumeDialogControllerImpl\$VC"
    const val SYSTEM_UI_DISPLAY_SAFE_VOLUME_WARNING = "displaySafeVolumeWarning"

    const val SYSTEM_SERVER_THREE_FINGER_STRATEGY =
        "com.android.server.oplus.input.exinputservice.globalgesture.OplusMultiGestureThreeStrategy"
    const val HANDLE_THREE_SWIPE_UP = "handleThreeSwipeUp"
    const val AIMEMORY_SUPPORT_FIELD = "mIsSupportAimemory"
    const val FINGER_NOTE_FEATURE_FIELD = "mHasFingerNoteFeature"

    const val LAUNCHER_RECENT_MEMORY_MANAGER_PJD110 = "fp.g"
    const val LAUNCHER_RECENT_MEMORY_MANAGER_PLK110 = "defpackage.hi6"
    const val LAUNCHER_RECENT_MEMORY_MANAGER_PLK110_TOP = "hi6"
    const val LAUNCHER_RECENT_MEMORY_UPDATE_METHOD_PJD110 = "i"
    const val LAUNCHER_RECENT_MEMORY_UPDATE_METHOD_PLK110 = "h"
    const val LAUNCHER_RECENT_MEMORY_ALLOW_FIELD_PJD110 = "f33310m"
    const val LAUNCHER_RECENT_MEMORY_ALLOW_FIELD_PLK110 = "m"
    const val LAUNCHER_RECENT_MEMORY_DETAIL_FIELD_PJD110 = "f33301d"
    const val LAUNCHER_RECENT_MEMORY_DETAIL_FIELD_PLK110 = "d"
    const val LAUNCHER_RECENT_MEMORY_SETTINGS_FIELD_PJD110 = "f33299b"
    const val LAUNCHER_RECENT_MEMORY_SETTINGS_FIELD_PLK110 = "b"

    const val LAUNCHER_TASK_HEADER_VIEW =
        "com.oplus.quickstep.views.OplusTaskHeaderView"
    const val LAUNCHER_TASK_ICON_VIEW =
        "com.android.quickstep.views.OplusIconView"
    const val LAUNCHER_DOCK_ICON_VIEW =
        "com.oplus.quickstep.dock.DockIconView"
    const val RECENT_TASK_CLASS =
        "com.android.systemui.shared.recents.model.Task"
    const val LAUNCHER_TASK_HEADER_SET_TITLE = "setTitle"
    const val LAUNCHER_TASK_HEADER_GET_ICON = "getTaskIcon"
    const val RECENT_TASK_GET_PACKAGE = "getPackageName"
    const val RECENT_TASK_GET_TASK = "getTask"

    const val LAUNCHER_MULTI_TRIGGER_PANEL =
        "com.oplus.quickstep.rapidreaction.widget.MultiTriggerPanelView"
    const val LAUNCHER_MULTI_TRIGGER_PANEL_REFRESH = "o"
    const val LAUNCHER_MULTI_TRIGGER_ENTRIES_FIELD = "t"
    const val LAUNCHER_MULTI_TRIGGER_CONTROLLER_FIELD = "U"
    const val LAUNCHER_MULTI_TRIGGER_BACKGROUND_FIELD = "w"
    const val LAUNCHER_MULTI_TRIGGER_BUILD_ENTRY = "e"
    const val LAUNCHER_SELECTION_OPTIONS =
        "com.oplus.quickstep.rapidreaction.panelparams.TriggerPanelParams\$SelectionOptions"
    const val LAUNCHER_SELECTION_SPLIT_FIELD = "q"
    const val LAUNCHER_SELECTION_FLOAT_FIELD = "r"
    const val LAUNCHER_SELECTION_CAPSULE_FIELD = "s"
    const val LAUNCHER_CONTROLLER_IS_SUPPORTED = "g"
    const val LAUNCHER_CONTROLLER_SET_SUPPORTED = "i"
    const val LAUNCHER_CONTROLLER_GEOMETRY_FIELD = "c"
    const val LAUNCHER_CONTROLLER_RECT_UPDATE = "k"
    const val LAUNCHER_GEOMETRY_SELECT_AREA = "a"
    const val LAUNCHER_GEOMETRY_UPDATE_RECTS = "e"
    const val LAUNCHER_GEOMETRY_OPTION_AXIS = "c"
    const val LAUNCHER_GEOMETRY_RECT = "b"
    const val LAUNCHER_RECT_NORMAL_FIELD = "a"
    const val LAUNCHER_RECT_EXPAND_FIELD = "b"
    const val LAUNCHER_RECT_ZOOM_OUT_FIELD = "c"
    const val LAUNCHER_ENTRY_SELECTION_FIELD = "a"
    const val LAUNCHER_ENTRY_NORMAL_VIEW_FIELD = "b"
    const val LAUNCHER_ENTRY_SELECTED_VIEW_FIELD = "e"
    const val LAUNCHER_BACKGROUND_ON_DRAW = "onDraw"
    const val LAUNCHER_BACKGROUND_RECTS_FIELD = "r"
    const val LAUNCHER_BACKGROUND_SELECTION_FIELD = "b"
    const val LAUNCHER_BACKGROUND_PAINT_FIELD = "a"

    const val FLEXIBLE_WINDOW_UTILS = "com.android.server.wm.FlexibleWindowUtils"
    const val MULTI_APP_CONFIG_MANAGER =
        "com.android.server.am.OplusMultiAppConfigManager"
    const val MULTI_APP_MANAGER_SERVICE =
        "com.android.server.am.OplusMultiAppManagerService"
    const val MULTI_APP_DATA_MANAGER =
        "com.android.server.pm.OplusMultiAppDataManager"
    const val MULTI_APP_USER_SERVICE_ENHANCE =
        "com.android.server.pm.OplusUserManagerServiceEnhance"
    const val MULTI_APP_INFO_CLASS = "com.oplus.multiapp.MultiAppInfo"
    const val MULTI_APP_INFO_COMPARATOR_CLASS =
        "com.oplus.multiapp.MultiAppInfo\$MultiAppInfoComparator"
    const val MULTI_APP_GET_INFOS = "getMultiAppInfos"
    const val MULTI_APP_IS_ALLOWED = "isAllowed"
    const val MULTI_APP_IS_RELATED = "isRelated"
    const val MULTI_APP_INSTALL_EXISTING_AS_USER = "installExistingPackageAsUser"
    const val MULTI_APP_ADD_CREATED = "addCreated"
    const val MULTI_APP_UPDATE_MULTI_INFO_TO_LIST = "updateMultiInfoToList"
    const val MULTI_APP_SYNC_OPS = "syncOpsForMultiApp"
    const val MULTI_APP_START_USER = "startMultiAppUser"
    const val MULTI_APP_REPORT_INSTALL_START_RESULT = "reportInstallStartResult"
    const val MULTI_APP_IS_CLONE_USER_ID = "isCloneUserId"
    const val MULTI_APP_HAS_FEATURE_FIELD = "mHasMultiAppFeature"
    const val MULTI_APP_CONFIG_MANAGER_FIELD = "mConfigManager"
    const val MULTI_APP_DEPENDENCIES_FIELD = "mDependencies"
    const val MULTI_APP_GET_MAX_CLONE_USER_NUM = "getMaxCloneUserNum"
    const val MULTI_APP_IS_VALID_USER = "isValidMultiAppUserId"
    const val MULTI_APP_CLONE_USER_MIN = 990
    const val MULTI_APP_CLONE_USER_MAX = 999
    const val MULTI_APP_MAX_CLONE_USER_NUM = 10
    const val FLEXIBLE_TASK_CONTROLLER = "com.android.server.wm.FlexibleTaskController"
    const val FLEXIBLE_WINDOW_MANAGER_SERVICE =
        "com.android.server.wm.FlexibleWindowManagerService"
    const val FLEXIBLE_WINDOW_SUPPORT_METHOD = "isSupportFlexibleWindow"
    const val FLEXIBLE_WINDOW_GET_INSTANCE_METHOD = "getInstance"
    const val FLEXIBLE_WINDOW_IS_SPLIT_SCREEN_ENABLED_METHOD = "isSplitScreenEnabled"
    const val WINDOW_TASK_CLASS = "com.android.server.wm.Task"
    const val WINDOW_TASK_FRAGMENT_CLASS = "com.android.server.wm.TaskFragment"
    const val WINDOW_ACTIVITY_RECORD_CLASS = "com.android.server.wm.ActivityRecord"
    const val WINDOW_TASK_BASE_INTENT_METHOD = "getBaseIntent"
    const val WINDOW_TASK_REAL_ACTIVITY_FIELD = "realActivity"
    const val WINDOW_TASK_TOP_VISIBLE_ACTIVITY = "getTopVisibleActivity"
    const val WINDOW_ACTIVITY_RECORD_PACKAGE_FIELD = "packageName"
    const val DARK_MODE_SERVICE_MANAGER =
        "com.android.server.OplusDarkModeServiceManager"
    const val DARK_MODE_DATA_CLASS = "com.oplus.darkmode.OplusDarkModeData"
    const val DARK_MODE_SERVER_CONTEXT_FIELD = "mServerContext"
    const val GET_DARK_MODE_DATA_ENTITY = "getDarkModeDataEntity"
    const val IS_FORCE_DARK_BY_SYSTEM = "isForceDarkBySystem"
    const val DARK_MODE_FILE_UTILS =
        "com.oplus.settings.feature.display.darkmode.utils.DarkModeFileUtils"
    const val DARK_MODE_APP_ENTITY_CLASS =
        "com.oplus.settings.feature.display.darkmode.utils.DarkModeFileUtils\$AppEntity"
    const val GET_DARK_MODE_APP_MAP = "getAppMap"
    const val DARK_MODE_OPEN_APPS_FIELD = "mOpenApp"
    const val DARK_MODE_CLICKED_APPS_FIELD = "mClickApp"
    const val ACTIVITY_TASK_MANAGER_SERVICE_CLASS =
        "com.android.server.wm.ActivityTaskManagerService"
    const val ATM_SERVICE_FIELD = "mAtmService"
    const val ATM_SUPPORTS_MULTI_WINDOW_FIELD = "mSupportsMultiWindow"
    const val ATM_SUPPORTS_SPLIT_SCREEN_FIELD = "mSupportsSplitScreenMultiWindow"
    const val SUPPORTS_MULTI_WINDOW_IN_DISPLAY_AREA = "supportsMultiWindowInDisplayArea"
    const val SUPPORTS_SPLIT_SCREEN_WINDOWING_MODE =
        "supportsSplitScreenWindowingModeInDisplayArea"
    const val SPLIT_SCREEN_MANAGER_SERVICE_CLASS =
        "com.android.server.wm.OplusSplitScreenManagerService"
    const val SPLIT_SCREEN_ATMS_FIELD = "mAtms"
    const val SPLIT_SCREEN_APP_READER_CLASS =
        "com.android.server.wm.OplusSplitScreenAppReader"
    const val SPLIT_SCREEN_IS_IN_POCKET_STUDIO_BLACK_LIST = "isInPocketStudioBlackList"
    const val SPLIT_SCREEN_IS_IN_POCKET_STUDIO_MULTI_WINDOW_BLACK_LIST =
        "isInPocketStudioMultiWindowModeBlackList"
    const val SPLIT_SCREEN_IS_IN_PS_FORCE_TO_UNRESIZABLE_LIST =
        "isInPsForceToUnResizableList"
    const val SPLIT_SCREEN_IS_IN_FORBID_ACTIVITY_LIST = "isInForbidActivityList"
    const val INTENT_RESOLVER_PACKAGE = "com.android.intentresolver"
    const val GOOGLE_INTENT_RESOLVER_PACKAGE = "com.google.android.intentresolver"
}
