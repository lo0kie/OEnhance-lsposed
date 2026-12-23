package com.lookie.oenhance

import com.highcapable.yukihookapi.YukiHook
import com.lookie.oenhance.contract.ModuleRuntimeInfo
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.domain.ModuleRuntimeSource
import java.util.concurrent.atomic.AtomicBoolean

class YukiHookModuleRuntimeSource(
    private val mismatchedPackages: () -> Set<String>,
) : ModuleRuntimeSource {
    private val failureLogged = AtomicBoolean(false)

    override fun read(): ModuleRuntimeInfo {
        val compiledTimestamp =
            readValue("compiledTimestamp", 0L) {
                YukiHook.Status.compiledTimestamp
            }
        val frameworkApiVersion =
            readValue("frameworkApiVersion", -1) {
                YukiHook.Status.Executor.apiVersion
            }
        val moduleActive =
            readValue("moduleActive", false) {
                YukiHook.Status.isModuleActive
            }
        return ModuleRuntimeInfo(
            available =
                compiledTimestamp > 0L ||
                    frameworkApiVersion >= 0 ||
                    moduleActive,
            frameworkName =
                readValue("frameworkName", "") {
                    YukiHook.Status.Executor.name
                },
            frameworkApiVersion = frameworkApiVersion,
            frameworkVersion =
                readValue("frameworkVersion", "") {
                    YukiHook.Status.Executor.version
                },
            frameworkVersionCode =
                readValue("frameworkVersionCode", -1L) {
                    YukiHook.Status.Executor.versionCode
                },
            runtimeName =
                readValue("runtimeName", "") {
                    YukiHook.Status.runtime.name
                },
            compiledTimestampMillis = compiledTimestamp,
            moduleActive = moduleActive,
            hostEnvironment =
                readValue("hostEnvironment", false) {
                    YukiHook.Status.isHostEnvironment
                },
            channelVersionMismatchPackages = mismatchedPackages(),
        )
    }

    private inline fun <T> readValue(
        field: String,
        fallback: T,
        block: () -> T,
    ): T =
        runCatching(block).getOrElse { error ->
            if (failureLogged.compareAndSet(false, true)) {
                OEnhanceLog.w("读取 YukiHook 运行环境字段失败：$field", error)
            }
            fallback
        }
}
