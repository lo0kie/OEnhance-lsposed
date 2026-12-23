package com.lookie.oenhance.platform

import android.os.Build
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.StartupEnvironment

class AndroidStartupEnvironmentProbe {
    fun inspect(): StartupEnvironment {
        val displayId = Build.DISPLAY.orEmpty()
        return StartupEnvironment(
            model = Build.MODEL.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            colorOsVersion = parseColorOsVersion(displayId),
            displayId = displayId,
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty(),
        ).also { environment ->
            OEnhanceLog.i(
                "启动环境探测完成：brand=${environment.brand}, " +
                    "manufacturer=${environment.manufacturer}, " +
                    "model=${environment.model}, " +
                    "ColorOS=${environment.colorOsVersion ?: "unknown"}, " +
                    "Android=${environment.androidVersion}(${environment.sdkInt}), " +
                    "ABI=${environment.supportedAbis.joinToString()}",
            )
        }
    }

    companion object {
        internal fun parseColorOsVersion(displayId: String): String? {
            val versionPart =
                displayId
                    .substringBefore('(')
                    .trim()
                    .let { display ->
                        if ('_' in display) {
                            display.substringAfter('_')
                        } else {
                            display
                        }
                    }
                    .removePrefix("V")
                    .removePrefix("v")
                    .trim()
            val segments = versionPart.split('.')
            if (segments.size < 2 || segments.firstOrNull()?.all(Char::isDigit) != true) {
                return null
            }
            return versionPart
        }
    }
}
