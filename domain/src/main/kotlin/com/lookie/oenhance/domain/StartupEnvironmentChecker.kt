package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.StartupCheck
import com.lookie.oenhance.contract.StartupCheckReport
import com.lookie.oenhance.contract.StartupEnvironment

class StartupEnvironmentChecker {
    fun check(environment: StartupEnvironment): StartupCheckReport {
        val colorOsMajor = colorOsMajor(environment.colorOsVersion)
        val failedChecks =
            buildList {
                if (environment.model.isBlank()) {
                    add(StartupCheck.DEVICE_MODEL)
                }
                if (!environment.brand.isOnePlus()) {
                    add(StartupCheck.DEVICE_BRAND)
                }
                if (!environment.manufacturer.isOnePlus()) {
                    add(StartupCheck.DEVICE_MANUFACTURER)
                }
                if (colorOsMajor == null || colorOsMajor < MIN_COLOR_OS_MAJOR) {
                    add(StartupCheck.COLOR_OS)
                }
                if (environment.sdkInt < MIN_ANDROID_API) {
                    add(StartupCheck.ANDROID_API)
                }
                if (environment.supportedAbis.none { abi -> abi.equals(REQUIRED_ABI, true) }) {
                    add(StartupCheck.CPU_ABI)
                }
            }
        return StartupCheckReport(
            environment = environment,
            failedChecks = failedChecks,
        )
    }

    private fun String.isOnePlus(): Boolean =
        trim().equals(ONEPLUS, ignoreCase = true)

    private fun colorOsMajor(version: String?): Int? {
        val normalized =
            version
                ?.trim()
                ?.substringAfter('_', missingDelimiterValue = version.trim())
                ?.substringBefore('(')
                ?.removePrefix("V")
                ?.removePrefix("v")
                ?: return null
        return normalized.substringBefore('.').toIntOrNull()
    }

    private companion object {
        const val ONEPLUS = "OnePlus"
        const val REQUIRED_ABI = "arm64-v8a"
        const val MIN_ANDROID_API = 33
        const val MIN_COLOR_OS_MAJOR = 13
    }
}
