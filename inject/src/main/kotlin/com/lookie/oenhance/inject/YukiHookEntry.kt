package com.lookie.oenhance.inject

import android.util.Log
import com.highcapable.yukihookapi.YukiHook
import com.highcapable.yukihookapi.annotation.xposed.YukiHookLibXposedEntry
import com.highcapable.yukihookapi.hook.core.YukiHookCreator
import com.highcapable.yukihookapi.hook.entity.YukiBaseHooker
import com.highcapable.yukihookapi.hook.factory.dataChannel
import com.highcapable.yukihookapi.hook.factory.encase
import com.highcapable.yukihookapi.hook.factory.prefs
import com.highcapable.yukihookapi.hook.factory.configure
import com.highcapable.yukihookapi.hook.param.HookParam
import com.highcapable.yukihookapi.hook.xposed.YukiHookXposedModule
import com.highcapable.yukihookapi.hook.xposed.channel.data.ChannelData
import com.highcapable.yukihookapi.hook.xposed.reload.lifecycle.registerModuleLifecycle
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.LogWire
import com.lookie.oenhance.contract.LAUNCHER_PACKAGE
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.NETWORK_SERVICE_PACKAGE
import com.lookie.oenhance.contract.OPLUS_APP_PLATFORM_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREEN_RECORDER_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREENSHOT_PACKAGE
import com.lookie.oenhance.contract.REMOTE_PREFERENCES_GROUP
import com.lookie.oenhance.contract.PACKAGE_INSTALLER_PACKAGE
import com.lookie.oenhance.contract.SETTINGS_PACKAGE
import com.lookie.oenhance.contract.SUBSYSTEM_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_SCOPE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.contract.XIAOBU_KEYBOARD_PACKAGE

@YukiHookLibXposedEntry(
    entryClassName = "OEnhanceYukiHookEntry",
    minApiVersion = 101,
    targetApiVersion = 102,
    scope = [
        SYSTEM_FRAMEWORK_SCOPE,
        SYSTEM_UI_PACKAGE,
        LAUNCHER_PACKAGE,
        SETTINGS_PACKAGE,
        PACKAGE_INSTALLER_PACKAGE,
        SUBSYSTEM_PACKAGE,
        NETWORK_SERVICE_PACKAGE,
        OPLUS_SCREENSHOT_PACKAGE,
        OPLUS_APP_PLATFORM_PACKAGE,
        OPLUS_SCREEN_RECORDER_PACKAGE,
        XIAOBU_KEYBOARD_PACKAGE,
    ],
    staticScope = true,
    hotReload = YukiHookLibXposedEntry.HotReload.AUTO,
)
object YukiHookEntry : YukiHookXposedModule {
    override fun onInit() {
        configure {
            debug = BuildConfig.DEBUG
        }
        registerModuleLifecycle {
            onDispose { HotReloadResources.disposeAll() }
        }
    }

    override fun onHook() {
        OEnhanceLog.bindModuleSink { priority, tag, message, error ->
            val text =
                if (error == null) {
                    message
                } else {
                    "$message\n${Log.getStackTraceString(error)}"
                }
            when (priority) {
                OEnhanceLog.WARN -> Log.w(tag, text)
                OEnhanceLog.ERROR -> Log.e(tag, text)
                else -> Log.i(tag, text)
            }
        }
        OEnhanceLog.i("YukiHook 模块已初始化")
        encase {
            if (
                packageName == SYSTEM_FRAMEWORK_PACKAGE ||
                    processName == SYSTEM_FRAMEWORK_SCOPE ||
                    processName == "system_server"
            ) {
                OEnhanceLog.w(
                    "YukiHook 系统框架入口已进入：package=$packageName, process=$processName",
                )
            }
            loadSystem(SystemServerThreeFingerMemoryHook())
            loadSystem(SystemServerFlexibleWindowSupportHook())
            loadSystem(SystemServerSplitScreenSupportHook())
            loadSystem(SystemServerHearingSafetyHook())
            loadSystem(SystemServerScopeRestartHook())
            loadSystem(CorePatchSystemServerHook())
            loadSystem(CorePatchSharedUserHook())
            loadSystem(ScreenCaptureSystemServerHook())
            loadApp(LAUNCHER_PACKAGE, LauncherRecentTasksHook())
            loadApp(LAUNCHER_PACKAGE, LauncherMultiTriggerPanelHook())
            loadApp(SETTINGS_PACKAGE, SettingsClockSecondsHook())
            loadApp(SYSTEM_UI_PACKAGE, SystemUiClockSecondsHook())
            loadApp(SYSTEM_UI_PACKAGE, SystemUiNetworkSpeedRefreshHook())
            loadApp(SYSTEM_UI_PACKAGE, SystemUiHearingSafetyHook())
            loadApp(PACKAGE_INSTALLER_PACKAGE, InstallerScanHook())
            loadApp(PACKAGE_INSTALLER_PACKAGE, InstallerDowngradeHook())
            loadApp(SUBSYSTEM_PACKAGE, VpnNetworkWarningHook())
            loadApp(NETWORK_SERVICE_PACKAGE, VpnWarningDialogHook())
            loadApp(XIAOBU_KEYBOARD_PACKAGE, XiaobuMaterialHook())
            val isSystemServer =
                packageName == SYSTEM_FRAMEWORK_PACKAGE ||
                    processName == SYSTEM_FRAMEWORK_SCOPE ||
                    processName == "system_server"
            if (!isSystemServer && packageName != MODULE_PACKAGE) {
                loadHooker(ScreenCaptureClientHook())
            }
        }
    }
}

internal abstract class OEnhanceHooker : YukiBaseHooker() {
    protected val reader: RemoteSettingsReader
        get() = RemoteSettingsReader(preferences(REMOTE_PREFERENCES_GROUP))

    protected val hostLoader: ClassLoader
        get() = hostClassLoader ?: error("宿主 ClassLoader 不可用")

    protected fun hookMethod(method: java.lang.reflect.Method): HookParamHooker =
        hookExecutable(method)

    protected fun hookConstructor(
        constructor: java.lang.reflect.Constructor<*>,
    ): HookParamHooker = hookExecutable(constructor)

    private fun hookExecutable(
        executable: java.lang.reflect.Executable,
    ): HookParamHooker {
        HookRuntime.deoptimize(executable)
        return HookParamHooker(
            (executable as java.lang.reflect.Member).hook(),
        )
    }

    override fun onHook() {
        OEnhanceLog.i("Hook 已装载：${javaClass.simpleName}, package=$packageName, process=$processName")
        OEnhanceLog.guard(
            what = "安装 ${javaClass.simpleName}",
            note = "保持宿主原生行为",
        ) {
            onHookHost()
        }
        val isSystemServer =
            processName == SYSTEM_FRAMEWORK_SCOPE || packageName == SYSTEM_FRAMEWORK_PACKAGE
        if (isSystemServer) {
            OEnhanceLog.i("system_server 进程不注册 YukiHook 数据通道日志收集")
        } else {
            runCatching { installLogResponder() }
                .onFailure { OEnhanceLog.w("日志收集通道注册失败", it) }
        }
        if (BuildConfig.DEBUG && packageName == SUBSYSTEM_PACKAGE) {
            VpnWarningSelfTest.schedule { hostApplication }
        }
    }

    protected abstract fun onHookHost()

    private fun installLogResponder() {
        dataChannel.wait<String>(LogWire.ACTION_COLLECT) { requestId ->
            if (requestId.isBlank()) return@wait
            val safeProcess = processName.replace(Regex("[^A-Za-z0-9_.-]"), "_")
            val fileName = LogWire.remoteFileName(requestId, safeProcess)
            dataChannel.put(ChannelData(LOG_RESPONSE_KEY, LogWire.encodeLines(OEnhanceLog.lines())))
            OEnhanceLog.i("日志收集响应已写入：$fileName")
        }
        OEnhanceLog.i("日志收集响应已注册：$processName")
    }

    private companion object {
        const val LOG_RESPONSE_KEY = "oenhance_log_response"
    }
}

internal class HookParamHooker(
    private val creator: YukiHookCreator.ClassicMemberHooker,
) {
    fun intercept(callback: (param: HookParam) -> Any?): Unit {
        creator.intercept(callback)
    }
}
