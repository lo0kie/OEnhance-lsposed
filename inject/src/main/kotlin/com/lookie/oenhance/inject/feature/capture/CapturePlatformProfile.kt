package com.lookie.oenhance.inject.feature.capture

import android.os.Build

internal data class CapturePlatformProfile(
    val androidApi: Int,
) {
    val isAndroid13: Boolean
        get() = androidApi == 33

    val isAndroid14OrNewer: Boolean
        get() = androidApi >= 34

    val isAndroid15OrNewer: Boolean
        get() = androidApi >= 35

    val isAndroid17OrNewer: Boolean
        get() = androidApi >= 37

    val usesDisplayControl: Boolean
        get() = isAndroid14OrNewer

    val virtualDisplayMethodName: String
        get() = if (isAndroid15OrNewer) "createVirtualDisplay" else "createDisplay"

    val captureArgsClass: String
        get() =
            when {
                isAndroid17OrNewer -> "android.window.ScreenCaptureInternal"
                isAndroid14OrNewer -> "android.window.ScreenCapture"
                else -> "android.view.SurfaceControl"
            }

    val usesWindowCapturePolicyField: Boolean
        get() = isAndroid17OrNewer

    val secureContentPolicyClassNames: List<String>
        get() = SECURE_POLICY_BUILDER_CLASSES

    companion object {
        fun current(): CapturePlatformProfile =
            CapturePlatformProfile(Build.VERSION.SDK_INT)

        private val SECURE_POLICY_BUILDER_CLASSES =
            listOf(
                "android.window.ScreenCaptureInternal\$DisplayCaptureArgs\$Builder",
                "android.window.ScreenCaptureInternal\$CaptureArgs\$Builder",
                "android.window.ScreenCapture\$DisplayCaptureArgs\$Builder",
                "android.window.ScreenCapture\$ScreenCaptureParams\$Builder",
                "android.view.SurfaceControl\$CaptureArgs\$Builder",
            )
    }
}
