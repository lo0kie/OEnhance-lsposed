package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureCategory
import com.lookie.oenhance.contract.FeatureDefinition

class FeatureCatalog {
    fun all(): List<FeatureDefinition> =
        listOf(
            FeatureDefinition(
                feature = EnhancementFeature.STATUS_BAR_SECONDS,
                category = FeatureCategory.STATUS_BAR,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.NETWORK_SPEED_REFRESH_1S,
                category = FeatureCategory.STATUS_BAR,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.CORE_PATCH,
                category = FeatureCategory.INSTALLER,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.SKIP_INSTALLER_SCAN,
                category = FeatureCategory.INSTALLER,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
                category = FeatureCategory.INSTALLER,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.SHOW_RECENT_MEMORY_INFO,
                category = FeatureCategory.MULTITASKING,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER,
                category = FeatureCategory.REMINDERS,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.REMOVE_VPN_NETWORK_WARNING,
                category = FeatureCategory.REMINDERS,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY,
                category = FeatureCategory.GESTURES,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ALLOW_SCREEN_CAPTURE,
                category = FeatureCategory.CAPTURE,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.XIAOBU_MATERIAL,
                category = FeatureCategory.INPUT_METHOD,
                availability = FeatureAvailability.READY,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.DARK_SPLASH,
                category = FeatureCategory.APPEARANCE,
            ),
            FeatureDefinition(
                feature = EnhancementFeature.ICON_STYLE,
                category = FeatureCategory.APPEARANCE,
            ),
        )

    fun availability(feature: EnhancementFeature): FeatureAvailability =
        all().first { it.feature == feature }.availability
}
