package com.lookie.oenhance.contract

data class PlatformInfo(
    val manufacturer: String = "",
    val model: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = -1,
    val displayId: String = "",
    val kernelVersion: String = "",
    val appVersion: String = "",
)

data class ModuleRuntimeInfo(
    val available: Boolean = false,
    val frameworkName: String = "",
    val frameworkApiVersion: Int = -1,
    val frameworkVersion: String = "",
    val frameworkVersionCode: Long = -1L,
    val runtimeName: String = "",
    val compiledTimestampMillis: Long = 0L,
    val moduleActive: Boolean = false,
    val hostEnvironment: Boolean = false,
    val channelVersionMismatchPackages: Set<String> = emptySet(),
)

data class DashboardSnapshot(
    val settings: EnhancementSettings,
    val features: List<FeatureDefinition>,
    val platform: PlatformInfo,
    val moduleRuntime: ModuleRuntimeInfo = ModuleRuntimeInfo(),
    val scopePackages: Set<String> = emptySet(),
) {
    val availableFeatureCount: Int
        get() =
            features.count { definition ->
                definition.availability == FeatureAvailability.READY
            }

    val enabledFeatureCount: Int
        get() =
            features.count { definition ->
                definition.availability == FeatureAvailability.READY &&
                    when (definition.feature) {
                        EnhancementFeature.CORE_PATCH ->
                            settings.corePatchEnabled &&
                                settings.corePatchOptions.isNotEmpty()
                        else -> settings.isFeatureEnabled(definition.feature)
                    }
            }
}
