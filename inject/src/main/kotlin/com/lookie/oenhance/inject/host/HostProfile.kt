package com.lookie.oenhance.inject.host

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import com.lookie.oenhance.contract.LAUNCHER_PACKAGE
import com.lookie.oenhance.contract.FILE_MANAGER_PACKAGE
import com.lookie.oenhance.contract.GALLERY_PACKAGE
import com.lookie.oenhance.contract.PHONE_MANAGER_PACKAGE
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
    val userId: Int? = null,
    val uid: Int? = null,
    val componentResolutionAvailable: Boolean = true,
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
            append(", user=").append(userId ?: "unknown")
            append(", uid=").append(uid ?: "unknown")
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
            } else if (!componentResolutionAvailable) {
                append(", components=unavailable")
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
                GALLERY_PACKAGE,
                PHONE_MANAGER_PACKAGE,
                FILE_MANAGER_PACKAGE,
            )

        fun detect(
            packageName: String,
            processName: String,
            systemContext: Context? = null,
            appInfo: ApplicationInfo? = null,
            userId: Int? = null,
        ): HostProfile {
            val romVersion =
                SystemPropertyReader.read("ro.build.version.oplusrom.display")
                    ?: SystemPropertyReader.read("ro.build.version.oplusrom")
                            ?.removePrefix("V")
                    ?: SystemPropertyReader.read("ro.build.version.ota")
            val componentResolution = resolveComponents(systemContext)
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
                components = componentResolution.versions,
                userId = userId,
                uid = appInfo?.uid,
                componentResolutionAvailable = componentResolution.available,
            )
        }

        private fun resolveComponents(systemContext: Context?): ComponentResolution {
            val packageManager =
                runCatching { systemContext?.packageManager }
                    .getOrNull()
                    ?: runCatching {
                        val activityThread =
                            Class.forName("android.app.ActivityThread")
                        val application =
                            activityThread
                                .getMethod("currentApplication")
                                .invoke(null)
                        val context =
                            application
                                as? Context
                                ?: activityThread
                                    .getMethod("currentActivityThread")
                                    .invoke(null)
                                    ?.let { currentThread ->
                                        currentThread.javaClass
                                            .getMethod("getSystemContext")
                                            .invoke(currentThread)
                                            as? Context
                                    }
                        context?.packageManager
                    }
                    .getOrNull()
            val versions =
                componentPackages.associateWith { packageName ->
                    val info =
                        packageManager?.let { manager ->
                            runCatching {
                                    manager.getPackageInfo(packageName, 0)
                                }
                                .getOrNull()
                        }
                    ComponentVersion(
                        packageName = packageName,
                        versionCode = info?.longVersionCode,
                        versionName = info?.versionName,
                    )
                }
            return ComponentResolution(
                available = packageManager != null,
                versions = versions,
            )
        }

        private data class ComponentResolution(
            val available: Boolean,
            val versions: Map<String, ComponentVersion>,
        )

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
