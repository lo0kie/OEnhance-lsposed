package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureCategory
import com.lookie.oenhance.contract.FeatureDefinition
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.LsposedScope

class FeatureCatalog {
    fun all(): List<FeatureDefinition> =
        listOf(
            // 状态栏与通知
            FeatureDefinition(
                feature = EnhancementFeature.STATUS_BAR_SECONDS,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.STATUS_BAR_TIME_DISPLAY,
                requiredScopes =
                    setOf(
                        LsposedScope.SETTINGS,
                        LsposedScope.SYSTEM_UI,
                    ),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.STATUS_BAR_ICON_SORT,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.STATUS_BAR_ICON_ORDER,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.NETWORK_SPEED_REFRESH_1S,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.FLUID_CLOUD_AUTO_HIDE,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.HIDE_STATUS_BAR_CARRIER,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.HIDE_BATTERY_CHARGING_ICON,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT,
                category = FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),

            // 桌面与显示
            FeatureDefinition(
                feature = EnhancementFeature.HIDE_DESKTOP_TEXT,
                category = FeatureCategory.LAUNCHER_AND_DISPLAY,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.LAUNCHER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.HIDE_DESKTOP_APPS,
                category = FeatureCategory.LAUNCHER_AND_DISPLAY,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.HIDE_DESKTOP_APPS,
                requiredScopes = setOf(LsposedScope.LAUNCHER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.FORCE_DARK_ALL_APPS,
                category = FeatureCategory.LAUNCHER_AND_DISPLAY,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.THIRD_PARTY_DARK_MODE,
                requiredScopes =
                    setOf(
                        LsposedScope.SYSTEM_FRAMEWORK,
                        LsposedScope.SETTINGS,
                    ),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.DARK_SPLASH,
                category = FeatureCategory.LAUNCHER_AND_DISPLAY,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.DARK_SPLASH_EXCLUDED_APPS,
                requiredScopes = setOf(LsposedScope.SYSTEM_UI),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.DISABLE_APP_BRIGHTNESS,
                category = FeatureCategory.LAUNCHER_AND_DISPLAY,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.DISABLE_APP_BRIGHTNESS_APPS,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ICON_STYLE,
                category = FeatureCategory.LAUNCHER_AND_DISPLAY,
            ),

            // 多任务
            FeatureDefinition(
                feature = EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.ALLOW_ALL_APPS_FLOATING_WINDOW_APPS,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.ALLOW_ALL_APPS_SPLIT_SCREEN_APPS,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.LAUNCHER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.RECENT_APP_ICON_DETAILS,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.LAUNCHER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.SHOW_RECENT_MEMORY_INFO,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.RECENT_TASK_MANAGEMENT,
                requiredScopes = setOf(LsposedScope.LAUNCHER),
            ),

            // 系统行为
            FeatureDefinition(
                feature = EnhancementFeature.HIDE_DEVELOPER_MODE,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SCREEN_RECOGNITION),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes =
                    setOf(
                        LsposedScope.SYSTEM_FRAMEWORK,
                        LsposedScope.SYSTEM_UI,
                    ),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_COUNTDOWN,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.GALLERY, LsposedScope.PHONE_MANAGER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.FILE_PICKER_DEFAULT_FILES,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.FILE_MANAGER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_VPN_NETWORK_WARNING,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes =
                    setOf(
                        LsposedScope.SUBSYSTEM,
                        LsposedScope.NETWORK_SERVICE,
                    ),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.VPN_TETHERING,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.TETHERING),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_APP_CLONE_LIMIT,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ALLOW_ALL_APPS_CLONE,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.XIAOBU_MATERIAL,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.READY,
                hasInlineSwitch = false,
                destination = FeatureDestination.XIAOBU_MATERIAL_PAGE,
                requiredScopes = setOf(LsposedScope.XIAOBU_KEYBOARD),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.XIAOBU_FONT_WEIGHT,
                category = FeatureCategory.SYSTEM_BEHAVIOR,
                availability = FeatureAvailability.PLANNED,
                requiredScopes = setOf(LsposedScope.XIAOBU_KEYBOARD),
            ),

            // 安装与安全
            FeatureDefinition(
                feature = EnhancementFeature.CORE_PATCH,
                category = FeatureCategory.INSTALLER_AND_SECURITY,
                availability = FeatureAvailability.READY,
                destination = FeatureDestination.CORE_PATCH_PAGE,
                requiredScopes = setOf(LsposedScope.SYSTEM_FRAMEWORK),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.SKIP_INSTALLER_SCAN,
                category = FeatureCategory.INSTALLER_AND_SECURITY,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.PACKAGE_INSTALLER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
                category = FeatureCategory.INSTALLER_AND_SECURITY,
                availability = FeatureAvailability.READY,
                requiredScopes = setOf(LsposedScope.PACKAGE_INSTALLER),
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ALLOW_SCREEN_CAPTURE,
                category = FeatureCategory.INSTALLER_AND_SECURITY,
                availability = FeatureAvailability.READY,
                requiredScopes =
                    setOf(
                        LsposedScope.SYSTEM_FRAMEWORK,
                        LsposedScope.SYSTEM_UI,
                        LsposedScope.SCREENSHOT,
                        LsposedScope.APP_PLATFORM,
                        LsposedScope.SCREEN_RECORDER,
                    ),
            ),
        )
}
