package com.lookie.oenhance.ui

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureCategory
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph

internal fun FeatureCategory.title(): String =
    when (this) {
        FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS ->
            I18n.get(Strings.CATEGORY_STATUS_BAR_AND_NOTIFICATIONS)
        FeatureCategory.LAUNCHER_AND_DISPLAY ->
            I18n.get(Strings.CATEGORY_LAUNCHER_AND_DISPLAY)
        FeatureCategory.MULTITASKING -> I18n.get(Strings.CATEGORY_MULTITASKING)
        FeatureCategory.SYSTEM_BEHAVIOR ->
            I18n.get(Strings.CATEGORY_SYSTEM_BEHAVIOR)
        FeatureCategory.INSTALLER_AND_SECURITY ->
            I18n.get(Strings.CATEGORY_INSTALLER_AND_SECURITY)
    }

internal fun FeatureAvailability.label(): String =
    when (this) {
        FeatureAvailability.PLANNED -> I18n.get(Strings.UI_PLANNED)
        FeatureAvailability.READY -> I18n.get(Strings.UI_READY)
        FeatureAvailability.DISABLED -> I18n.get(Strings.UI_DISABLED)
    }

internal data class FeaturePresentation(
    val title: String,
    val summary: String?,
    val glyph: AppGlyph,
)

internal fun EnhancementFeature.presentation(): FeaturePresentation =
    when (this) {
        EnhancementFeature.STATUS_BAR_ICON_SORT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_STATUS_BAR_ICON_SORT_TITLE),
                summary = null,
                glyph = AppGlyph.STATUS_BAR_ICON_SORT,
            )

        EnhancementFeature.STATUS_BAR_SECONDS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_STATUS_BAR_SECONDS_TITLE),
                summary = null,
                glyph = AppGlyph.CLOCK_SECONDS,
            )

        EnhancementFeature.SKIP_INSTALLER_SCAN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_SKIP_INSTALLER_SCAN_TITLE),
                summary = null,
                glyph = AppGlyph.INSTALLER_SCAN_OFF,
            )

        EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_TITLE,
                    ),
                summary = null,
                glyph = AppGlyph.INSTALLER_DOWNGRADE_OFF,
            )

        EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_NETWORK_SPEED_REFRESH_1S_TITLE),
                summary = null,
                glyph = AppGlyph.NETWORK_SPEED,
            )

        EnhancementFeature.FLUID_CLOUD_AUTO_HIDE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_FLUID_CLOUD_AUTO_HIDE_TITLE),
                summary = null,
                glyph = AppGlyph.FLUID_CLOUD_AUTO_HIDE,
            )

        EnhancementFeature.HIDE_STATUS_BAR_CARRIER ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_STATUS_BAR_CARRIER_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_STATUS_BAR_CARRIER,
            )

        EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_HIDE_DATA_ACTIVITY_INDICATOR_TITLE,
                    ),
                summary = null,
                glyph = AppGlyph.HIDE_DATA_ACTIVITY_INDICATOR,
            )

        EnhancementFeature.HIDE_DESKTOP_TEXT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_DESKTOP_TEXT_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_DESKTOP_TEXT,
            )

        EnhancementFeature.HIDE_DESKTOP_APPS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_DESKTOP_APPS_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_DESKTOP_APPS,
            )

        EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_SELECTED_NOTIFICATIONS_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_SELECTED_NOTIFICATIONS,
            )

        EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_NOTIFICATION_CENTER_DATE_FORMAT_TITLE,
                    ),
                summary = null,
                glyph = AppGlyph.NOTIFICATION_CENTER_DATE_FORMAT,
            )

        EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_TITLE,
                    ),
                summary =
                    I18n.get(
                        Strings.FEATURE_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_SUMMARY,
                    ),
                glyph = AppGlyph.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
            )

        EnhancementFeature.HIDE_DEVELOPER_MODE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_DEVELOPER_MODE_TITLE),
                summary = I18n.get(Strings.FEATURE_HIDE_DEVELOPER_MODE_SUMMARY),
                glyph = AppGlyph.HIDE_DEVELOPER_MODE,
            )

        EnhancementFeature.HIDE_BATTERY_CHARGING_ICON ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_BATTERY_CHARGING_ICON_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_BATTERY_CHARGING_ICON,
            )

        EnhancementFeature.FORCE_DARK_ALL_APPS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_FORCE_DARK_ALL_APPS_TITLE),
                summary = null,
                glyph = AppGlyph.FORCE_DARK,
            )

        EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_HEARING_SAFETY_REMINDER_TITLE),
                summary = null,
                glyph = AppGlyph.HEARING_SAFETY_OFF,
            )

        EnhancementFeature.REMOVE_COUNTDOWN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_COUNTDOWN_TITLE),
                summary = null,
                glyph = AppGlyph.COUNTDOWN_OFF,
            )

        EnhancementFeature.FILE_PICKER_DEFAULT_FILES ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_FILE_PICKER_DEFAULT_FILES_TITLE),
                summary = null,
                glyph = AppGlyph.FILE_PICKER_DEFAULT_FILES,
            )

        EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_VPN_NETWORK_WARNING_TITLE),
                summary = null,
                glyph = AppGlyph.VPN_WARNING_OFF,
            )

        EnhancementFeature.VPN_TETHERING ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_VPN_TETHERING_TITLE),
                summary = I18n.get(Strings.FEATURE_VPN_TETHERING_SUMMARY),
                glyph = AppGlyph.VPN_TETHERING,
            )

        EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_DISABLE_THREE_FINGER_AI_MEMORY_TITLE,
                    ),
                summary = null,
                glyph = AppGlyph.THREE_FINGER_MEMORY,
            )

        EnhancementFeature.REMOVE_APP_CLONE_LIMIT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_APP_CLONE_LIMIT_TITLE),
                summary = I18n.get(Strings.FEATURE_REMOVE_APP_CLONE_LIMIT_SUMMARY),
                glyph = AppGlyph.APP_CLONE_LIMIT,
            )

        EnhancementFeature.ALLOW_ALL_APPS_CLONE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_CLONE_TITLE),
                summary = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_CLONE_SUMMARY),
                glyph = AppGlyph.ALL_APPS_CLONE,
            )

        EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_FLOATING_WINDOW_TITLE),
                summary = null,
                glyph = AppGlyph.FLOATING_WINDOW,
            )

        EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_SPLIT_SCREEN_TITLE),
                summary = null,
                glyph = AppGlyph.ALL_APPS_SPLIT_SCREEN,
            )

        EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_RECENT_SPLIT_SCREEN_TITLE),
                summary = null,
                glyph = AppGlyph.RECENT_SPLIT_SCREEN_OFF,
            )

        EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_SHOW_RECENT_MEMORY_INFO_TITLE),
                summary = null,
                glyph = AppGlyph.RECENT_MEMORY_INFO,
            )

        EnhancementFeature.RECENT_APP_ICON_DETAILS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_RECENT_APP_ICON_DETAILS_TITLE),
                summary = null,
                glyph = AppGlyph.RECENT_APP_ICON_DETAILS,
            )

        EnhancementFeature.CORE_PATCH ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_CORE_PATCH_TITLE),
                summary = null,
                glyph = AppGlyph.CORE_PATCH,
            )

        EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_SCREEN_CAPTURE_TITLE),
                summary = null,
                glyph = AppGlyph.SCREEN_CAPTURE,
            )

        EnhancementFeature.XIAOBU_MATERIAL,
        EnhancementFeature.XIAOBU_FONT_WEIGHT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_XIAOBU_MATERIAL_TITLE),
                summary = null,
                glyph = AppGlyph.XIAOBU_MATERIAL,
            )

        EnhancementFeature.DARK_SPLASH ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_DARK_SPLASH_TITLE),
                summary = null,
                glyph = AppGlyph.DARK_SPLASH,
            )

        EnhancementFeature.DISABLE_APP_BRIGHTNESS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_DISABLE_APP_BRIGHTNESS_TITLE),
                summary = null,
                glyph = AppGlyph.THEME_MODE,
            )

        EnhancementFeature.ICON_STYLE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ICON_TITLE),
                summary = I18n.get(Strings.FEATURE_ICON_SUMMARY),
                glyph = AppGlyph.ICON_STYLE,
            )
    }
