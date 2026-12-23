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
import com.lookie.oenhance.inject.host.HookAdapterSpec
import com.lookie.oenhance.inject.host.HookInstallReportCollector
import com.lookie.oenhance.inject.host.HostProfile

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
            val profile =
                HostProfile.detect(
                    packageName = packageName,
                    processName = processName,
                )
            OEnhanceLog.i("宿主档案：${profile.summary()}")
            val plan = HookRegistry.plan(profile)
            plan.rejected.forEach { rejection ->
                OEnhanceLog.w(
                    "安装报告：feature=${rejection.featureId}, " +
                        "adapter=${rejection.adapterId}, " +
                        "outcome=UNSUPPORTED, " +
                        "reasons=${rejection.reasons.joinToString("; ")}",
                )
            }
            plan.registrations.forEach { registration ->
                val hooker = registration.instantiate(profile)
                when (val scope = registration.processScope) {
                    HookProcessScope.System -> loadSystem(hooker)
                    is HookProcessScope.App ->
                        loadApp(scope.packageName, hooker)
                    HookProcessScope.AnyScopedApp -> loadHooker(hooker)
                }
            }
        }
    }
}

internal abstract class OEnhanceHooker : YukiBaseHooker() {
    private var adapterSpec: HookAdapterSpec? = null
    private var hostProfile: HostProfile? = null
    private var reportCollector: HookInstallReportCollector? = null

    protected val reader: RemoteSettingsReader by lazy(LazyThreadSafetyMode.NONE) {
        RemoteSettingsReader(preferences(REMOTE_PREFERENCES_GROUP))
    }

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
        reportCollector?.targetDiscovered(executable.name)
        HookRuntime.deoptimize(executable)
        return HookParamHooker(
            creator = (executable as java.lang.reflect.Member).hook(),
            onInstalled = {
                reportCollector?.hookInstalled(executable.name)
            },
        )
    }

    internal fun bindAdapter(
        specification: HookAdapterSpec,
        profile: HostProfile,
    ) {
        adapterSpec = specification
        hostProfile = profile
    }

    protected fun reportInstallFailure(
        stage: String,
        error: Throwable?,
    ) {
        reportCollector?.failure(stage, error)
    }

    override fun onHook() {
        val specification =
            adapterSpec
                ?: HookAdapterSpec(
                    featureId = javaClass.simpleName.removeSuffix("Hook"),
                    adapterId = javaClass.simpleName,
                )
        val profile =
            hostProfile
                ?: HostProfile.detect(
                    packageName = packageName,
                    processName = processName,
                )
        val collector = HookInstallReportCollector(specification)
        reportCollector = collector
        OEnhanceLog.i(
            "Hook 已装载：${javaClass.simpleName}, " +
                "feature=${specification.featureId}, " +
                "adapter=${specification.adapterId}, " +
                "package=$packageName, process=$processName",
        )
        try {
            onHookHost()
        } catch (error: Throwable) {
            collector.failure("install", error)
            OEnhanceLog.e(
                "「安装 ${javaClass.simpleName}」失败（已忽略，保持宿主原生行为）：" +
                    error.javaClass.simpleName,
                error,
            )
        }
        OEnhanceLog.i(collector.finish().summary(profile))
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
    private val onInstalled: () -> Unit = {},
) {
    fun intercept(callback: (param: HookParam) -> Any?): Unit {
        creator.intercept(callback)
        onInstalled()
    }
}
