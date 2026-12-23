package com.lookie.oenhance.inject.host

import com.lookie.oenhance.contract.EnhancementFeature

internal data class ComponentVersionRange(
    val packageName: String,
    val versionCode: LongRange = 0L..Long.MAX_VALUE,
)

internal data class HookCompatibility(
    val androidApi: IntRange = MIN_ANDROID_API..Int.MAX_VALUE,
    val oplusRomMajor: IntRange? = null,
    val components: List<ComponentVersionRange> = emptyList(),
) {
    fun assess(profile: HostProfile): SupportAssessment {
        val reasons = mutableListOf<String>()
        val deferredReasons = mutableListOf<String>()
        if (profile.androidApi !in androidApi) {
            reasons +=
                "Android API ${profile.androidApi} 不在 " +
                    "${androidApi.first}..${androidApi.last}"
        }
        val romRange = oplusRomMajor
        if (
            romRange != null &&
                (profile.oplusRomMajor == null ||
                    profile.oplusRomMajor !in romRange)
        ) {
            reasons +=
                "ColorOS ${profile.oplusRomMajor ?: "未知"} 不在 " +
                    "${romRange.first}..${romRange.last}"
        }
        components.forEach { requirement ->
            val versionCode =
                profile.componentVersion(requirement.packageName)
            if (versionCode == null && !profile.componentResolutionAvailable) {
                deferredReasons +=
                    "${requirement.packageName} 的版本信息尚未就绪"
            } else if (versionCode == null || versionCode !in requirement.versionCode) {
                reasons +=
                    "${requirement.packageName}(${versionCode ?: "未知"}) " +
                    "不在 ${requirement.versionCode.first}.." +
                    requirement.versionCode.last
            }
        }
        return SupportAssessment(
            reasons = reasons,
            deferredReasons = deferredReasons,
        )
    }

    companion object {
        const val MIN_ANDROID_API = 33
    }
}

internal data class SupportAssessment(
    val reasons: List<String>,
    val deferredReasons: List<String> = emptyList(),
) {
    val supported: Boolean
        get() = reasons.isEmpty() && deferredReasons.isEmpty()

    val shouldDefer: Boolean
        get() = reasons.isEmpty() && deferredReasons.isNotEmpty()
}

internal data class HookAdapterSpec(
    val featureId: String,
    val adapterId: String,
    val compatibility: HookCompatibility = HookCompatibility(),
    val activationFeature: EnhancementFeature? = null,
    val alwaysActive: Boolean = false,
)
