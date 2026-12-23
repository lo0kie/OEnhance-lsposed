package com.lookie.oenhance

import com.highcapable.yukihookapi.YukiHook
import com.highcapable.yukihookapi.hook.xposed.application.ModuleApplication
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.StartupCheckReport
import com.lookie.oenhance.domain.StartupEnvironmentChecker
import com.lookie.oenhance.platform.AndroidStartupEnvironmentProbe

class OEnhanceApplication : ModuleApplication() {
    val container: AppContainer by lazy { AppContainer(this) }
    val startupCheckReport: StartupCheckReport by lazy {
        StartupEnvironmentChecker()
            .check(AndroidStartupEnvironmentProbe().inspect())
            .also { report ->
                if (report.passed) {
                    OEnhanceLog.i("启动自检通过")
                } else {
                    OEnhanceLog.e(
                        "启动自检未通过：${report.failedChecks.joinToString { it.name }}",
                    )
                }
            }
    }

    override fun onCreate() {
        super.onCreate()
        YukiHook.configure {
            debug = BuildConfig.DEBUG
            dataChannel = true
        }
        AndroidLogBridge.install()
        OEnhanceLog.i("设置应用已启动：${packageName}")
        startupCheckReport
    }
}
