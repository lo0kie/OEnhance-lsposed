package com.lookie.oenhance.contract

enum class StartupCheck {
    DEVICE_MODEL,
    DEVICE_BRAND,
    DEVICE_MANUFACTURER,
    COLOR_OS,
    ANDROID_API,
    CPU_ABI,
}

data class StartupEnvironment(
    val model: String,
    val brand: String,
    val manufacturer: String,
    val colorOsVersion: String?,
    val displayId: String,
    val androidVersion: String,
    val sdkInt: Int,
    val supportedAbis: List<String>,
)

data class StartupCheckReport(
    val environment: StartupEnvironment,
    val failedChecks: List<StartupCheck>,
) {
    val passed: Boolean
        get() = failedChecks.isEmpty()
}
