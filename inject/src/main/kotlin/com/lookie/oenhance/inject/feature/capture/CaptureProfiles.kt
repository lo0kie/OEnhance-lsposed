package com.lookie.oenhance.inject.feature.capture

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OPLUS_APP_PLATFORM_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREEN_RECORDER_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREENSHOT_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.inject.host.ComponentVersionRange
import com.lookie.oenhance.inject.host.HookAdapterSpec
import com.lookie.oenhance.inject.host.HookCompatibility
import com.lookie.oenhance.inject.host.HostProfile

internal data class CaptureHostProfile(
    val platform: CapturePlatformProfile,
    val compatibility: HookCompatibility,
)

internal object CaptureProfiles {
    private val profiles =
        listOf(
            CaptureHostProfile(
                platform = CapturePlatformProfile(33),
                compatibility = HookCompatibility(androidApi = 33..33),
            ),
            CaptureHostProfile(
                platform = CapturePlatformProfile(34),
                compatibility = HookCompatibility(androidApi = 34..36),
            ),
            CaptureHostProfile(
                platform = CapturePlatformProfile(37),
                compatibility =
                    HookCompatibility(
                        androidApi = 37..Int.MAX_VALUE,
                    ),
            ),
        )

    fun select(profile: HostProfile): CaptureHostProfile? =
        profiles.firstOrNull { candidate ->
            candidate.compatibility.assess(profile).supported
        }

    fun systemSpec(profile: CaptureHostProfile): HookAdapterSpec =
        HookAdapterSpec(
            featureId = "allow_screen_capture",
            adapterId =
                "capture-system-api${profile.platform.androidApi}",
            compatibility = profile.compatibility,
            activationFeature = EnhancementFeature.ALLOW_SCREEN_CAPTURE,
        )

    fun clientSpec(
        profile: CaptureHostProfile,
        packageName: String,
    ): HookAdapterSpec {
        val component =
            when (packageName) {
                OPLUS_SCREENSHOT_PACKAGE,
                OPLUS_APP_PLATFORM_PACKAGE,
                OPLUS_SCREEN_RECORDER_PACKAGE,
                SYSTEM_UI_PACKAGE,
                -> ComponentVersionRange(packageName)
                else -> null
            }
        return HookAdapterSpec(
            featureId = "allow_screen_capture",
            adapterId =
                "capture-client-api${profile.platform.androidApi}",
            compatibility =
                profile.compatibility.copy(
                    components = listOfNotNull(component),
                ),
            activationFeature = EnhancementFeature.ALLOW_SCREEN_CAPTURE,
        )
    }
}
