package com.lookie.oenhance.contract

data class AppSelectionDescriptor(
    val key: AppSelectionKey,
    val feature: EnhancementFeature,
    val destination: FeatureDestination?,
    val titleKey: String,
)

val APP_SELECTION_DESCRIPTORS: List<AppSelectionDescriptor> =
    listOf(
        AppSelectionDescriptor(
            key = AppSelectionKey.DARK_SPLASH_APPS,
            feature = EnhancementFeature.DARK_SPLASH,
            destination = null,
            titleKey = Strings.FEATURE_DARK_SPLASH_TITLE,
        ),
        AppSelectionDescriptor(
            key = AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS,
            feature = EnhancementFeature.DARK_SPLASH,
            destination = FeatureDestination.DARK_SPLASH_EXCLUDED_APPS,
            titleKey = Strings.FEATURE_DARK_SPLASH_TITLE,
        ),
        AppSelectionDescriptor(
            key = AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW,
            feature = EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW,
            destination = FeatureDestination.ALLOW_ALL_APPS_FLOATING_WINDOW_APPS,
            titleKey = Strings.FEATURE_ALLOW_ALL_APPS_FLOATING_WINDOW_TITLE,
        ),
        AppSelectionDescriptor(
            key = AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN,
            feature = EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN,
            destination = FeatureDestination.ALLOW_ALL_APPS_SPLIT_SCREEN_APPS,
            titleKey = Strings.FEATURE_ALLOW_ALL_APPS_SPLIT_SCREEN_TITLE,
        ),
        AppSelectionDescriptor(
            key = AppSelectionKey.DISABLE_APP_BRIGHTNESS,
            feature = EnhancementFeature.DISABLE_APP_BRIGHTNESS,
            destination = FeatureDestination.DISABLE_APP_BRIGHTNESS_APPS,
            titleKey = Strings.FEATURE_DISABLE_APP_BRIGHTNESS_TITLE,
        ),
        AppSelectionDescriptor(
            key = AppSelectionKey.HIDE_DESKTOP_APPS,
            feature = EnhancementFeature.HIDE_DESKTOP_APPS,
            destination = FeatureDestination.HIDE_DESKTOP_APPS,
            titleKey = Strings.FEATURE_HIDE_DESKTOP_APPS_TITLE,
        ),
    )

private val descriptorsByKey: Map<AppSelectionKey, AppSelectionDescriptor> =
    APP_SELECTION_DESCRIPTORS.associateBy(AppSelectionDescriptor::key)

private val descriptorsByDestination: Map<FeatureDestination, AppSelectionDescriptor> =
    APP_SELECTION_DESCRIPTORS.mapNotNull { descriptor ->
        descriptor.destination?.let { destination -> destination to descriptor }
    }.toMap()

fun AppSelectionKey.descriptor(): AppSelectionDescriptor =
    requireNotNull(descriptorsByKey[this]) {
        "缺少应用选择描述：$this"
    }

fun AppSelectionKey.feature(): EnhancementFeature = descriptor().feature

fun AppSelectionKey.titleKey(): String = descriptor().titleKey

fun FeatureDestination.appSelectionDescriptor(): AppSelectionDescriptor? =
    descriptorsByDestination[this]

fun FeatureDestination.appSelectionKey(): AppSelectionKey? =
    appSelectionDescriptor()?.key
