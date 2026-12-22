package com.lookie.oenhance.platform

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.lookie.oenhance.contract.PlatformInfo
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.domain.PlatformInspector

class AndroidPlatformInspector(
    context: Context,
) : PlatformInspector {
    private val applicationContext = context.applicationContext

    override fun inspect(): PlatformInfo =
        PlatformInfo(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            displayId = Build.DISPLAY.orEmpty(),
            kernelVersion = System.getProperty("os.version").orEmpty(),
            appVersion = readAppVersion(),
        ).also { info ->
            OEnhanceLog.i("设备环境探测完成：${info.manufacturer} ${info.model}, Android ${info.androidVersion}, ROM ${info.displayId}")
        }

    private fun readAppVersion(): String =
        runCatching {
            applicationContext
                .packageManager
                .getPackageInfo(
                    applicationContext.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                ).versionName
                .orEmpty()
        }.onFailure { OEnhanceLog.w("读取应用版本失败", it) }
            .getOrDefault("")
}
