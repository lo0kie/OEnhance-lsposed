package com.lookie.oenhance

import com.highcapable.yukihookapi.YukiHook
import com.highcapable.yukihookapi.hook.xposed.application.ModuleApplication
import com.lookie.oenhance.contract.OEnhanceLog

class OEnhanceApplication : ModuleApplication() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        YukiHook.configure {
            debug = BuildConfig.DEBUG
            dataChannel = true
        }
        AndroidLogBridge.install()
        OEnhanceLog.i("设置应用已启动：${packageName}")
        container
    }
}
