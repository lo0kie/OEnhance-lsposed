package com.lookie.oenhance.inject.host

import android.content.pm.PackageManager
import android.os.Build
import com.lookie.oenhance.contract.LAUNCHER_PACKAGE
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.OPLUS_APP_PLATFORM_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREEN_RECORDER_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREENSHOT_PACKAGE
import com.lookie.oenhance.contract.SETTINGS_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.contract.XIAOBU_KEYBOARD_PACKAGE

internal data class ComponentVersion(
    val packageName: String,
    val versionCode: Long?,
    val versionName: String?,
)

internal data class HostProfile(
    val packageName: String,
    val processName: String,
    val androidApi: Int,
    val manufacturer: String,
    val model: String,
    val oplusRomVersion: String?,
    val oplusRomMajor: Int?,
    val buildDisplay: String,
    val buildIncremental: String,
    val components: Map<String, ComponentVersion>,
) {
    val isSystemServer: Boolean
        get() =
            packageName == "android" ||
                processName == "system" ||
                processName == "system_server"

    val isModuleProcess: Boolean
        get() = packageName == MODULE_PACKAGE

    fun componentVersion(packageName: String): Long? =
        components[packageName]?.versionCode

    fun summary(): String =
        buildString {
            append("package=").append(packageName)
            append(", process=").append(processName)
            append(", android=").append(androidApi)
            append(", rom=").append(oplusRomVersion ?: "unknown")
            append(", model=").append(model)
            append(", build=").append(buildIncremental)
            val knownComponents =
                components.values.filter { component ->
                    component.versionCode != null ||
                        component.versionName != null
                }
            if (knownComponents.isNotEmpty()) {
                append(", components=")
                append(
                    knownComponents.joinToString(";") { component ->
                        "${component.packageName}:${component.versionName ?: "?"}" +
                            "(${component.versionCode ?: "?"})"
                    },
                )
            }
        }

    companion object {
        private val componentPackages =
            setOf(
                LAUNCHER_PACKAGE,
                SETTINGS_PACKAGE,
                SYSTEM_UI_PACKAGE,
                OPLUS_SCREENSHOT_PACKAGE,
                OPLUS_APP_PLATFORM_PACKAGE,
                OPLUS_SCREEN_RECORDER_PACKAGE,
                XIAOBU_KEYBOARD_PACKAGE,
            )

        fun detect(
            packageName: String,
            processName: String,
        ): HostProfile {
            val romVersion =
                SystemPropertyReader.read("ro.build.version.oplusrom.display")
                    ?: SystemPropertyReader.read("ro.build.version.oplusrom")
                            ?.removePrefix("V")
                    ?: SystemPropertyReader.read("ro.build.version.ota")
            return HostProfile(
                packageName = packageName,
                processName = processName,
                androidApi = Build.VERSION.SDK_INT,
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                oplusRomVersion = romVersion,
                oplusRomMajor =
                    romVersion
                        ?.let(::firstVersionNumber),
                buildDisplay = Build.DISPLAY.orEmpty(),
                buildIncremental = Build.VERSION.INCREMENTAL.orEmpty(),
                components = resolveComponents(),
            )
        }

        private fun resolveComponents(): Map<String, ComponentVersion> {
            val packageManager =
                runCatching {
                        val activityThread =
                            Class.forName("android.app.ActivityThread")
                        val application =
                            activityThread
                                .getMethod("currentApplication")
                                .invoke(null)
                        val context =
                            application
                                ?: activityThread
                                    .getMethod("currentActivityThread")
                                    .invoke(null)
                                    ?.let { currentThread ->
                                        currentThread.javaClass
                                            .getMethod("getSystemContext")
                                            .invoke(currentThread)
                                    }
                        context?.javaClass
                            ?.getMethod("getPackageManager")
                            ?.invoke(context) as? PackageManager
                    }
                    .getOrNull()
                    ?: return emptyMap()
            return componentPackages.associateWith { packageName ->
                val info =
                    runCatching {
                            packageManager.getPackageInfo(packageName, 0)
                        }
                        .getOrNull()
                ComponentVersion(
                    packageName = packageName,
                    versionCode = info?.longVersionCode,
                    versionName = info?.versionName,
                )
            }
        }

        private fun firstVersionNumber(value: String): Int? =
            Regex("\\d+")
                .find(value)
                ?.value
                ?.toIntOrNull()
    }
}

private object SystemPropertyReader {
    private val getMethod =
        runCatching {
                Class.forName("android.os.SystemProperties")
                    .getMethod(
                        "get",
                        String::class.java,
                        String::class.java,
                    )
            }
            .getOrNull()

    fun read(key: String): String? =
        runCatching {
                (getMethod?.invoke(null, key, null) as? String)
                    ?.takeIf(String::isNotBlank)
            }
            .getOrNull()
}
