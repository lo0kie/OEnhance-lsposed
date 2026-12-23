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
            if (
                versionCode == null ||
                    versionCode !in requirement.versionCode
            ) {
                reasons +=
                    "${requirement.packageName}(${versionCode ?: "未知"}) " +
                    "不在 ${requirement.versionCode.first}.." +
                    requirement.versionCode.last
            }
        }
        return SupportAssessment(
            supported = reasons.isEmpty(),
            reasons = reasons,
        )
    }

    companion object {
        const val MIN_ANDROID_API = 33
    }
}

internal data class SupportAssessment(
    val supported: Boolean,
    val reasons: List<String>,
)

internal data class HookAdapterSpec(
    val featureId: String,
    val adapterId: String,
    val compatibility: HookCompatibility = HookCompatibility(),
    val activationFeature: EnhancementFeature? = null,
    val alwaysActive: Boolean = false,
)
