package com.lookie.oenhance.inject

import android.os.Handler
import android.os.Looper
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.normalizeFluidCloudAutoHideSeconds

/**
 * 流体云（Live Alert）显示后按设置秒数自动隐藏。
 *
 * 两条显示路径：
 * 1. 通知转流体云：addLiveAlert(entry, ...) 是活警告被加入 LiveAlert 列表的入口；
 *    超时后调用 repository 的 access$removeLiveAlert(repository, entry) 只把该条从
 *    liveAlertList 移除并发出 RemoveAction（UI 收起），不会 dismiss 通知本身。
 * 2. 系统计时器、录屏等 SystemUIPlugin seedling 流体云：由 CapsuleContainer 管理；
 *    h(ck, boolean) 每次更新展示状态后，超时调用 CapsuleView.setHidden(true)。
 */
internal class SystemUiFluidCloudAutoHideHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.FLUID_CLOUD_AUTO_HIDE)
    private val feature = EnhancementFeature.FLUID_CLOUD_AUTO_HIDE
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val pending = HashMap<String, Runnable>()
    private var capsuleTask: Runnable? = null
    private val hiddenCapsuleViews = ArrayList<Any>()
    private val hookedCapsuleClasses =
        java.util.concurrent.ConcurrentHashMap<Class<*>, Boolean>()
    @Volatile private var capsuleCallbackLogged = false

    override fun onHookHost() {
        installLiveAlertHook()
        installPluginManagerHook()
        OEnhanceLog.i("流体云自动隐藏 Hook 已装载")
    }

    private fun installLiveAlertHook() {
        val repositoryClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.SYSTEM_UI_LIVE_ALERT_REPOSITORY)
                }
                .onFailure { OEnhanceLog.e("未找到 SystemUI 流体云 LiveAlert 仓库", it) }
                .getOrNull()
                ?: return
        val addLiveAlert =
            HostReflection.findMethod(
                repositoryClass,
                ColorOsTargets.SYSTEM_UI_LIVE_ALERT_ADD,
                parameterCount = 4,
            ) { method -> method.returnType == Void.TYPE }
        val removeLiveAlert =
            HostReflection.findMethod(
                repositoryClass,
                ColorOsTargets.SYSTEM_UI_LIVE_ALERT_REMOVE,
                parameterCount = 2,
            ) { method -> method.returnType == Void.TYPE }
        if (addLiveAlert == null || removeLiveAlert == null) {
            OEnhanceLog.w(
                "流体云自动隐藏缺少 LiveAlert 入口：add=$addLiveAlert remove=$removeLiveAlert",
            )
            return
        }
        hookMethod(addLiveAlert).intercept { param ->
            val original = param.callOriginal()
            if (!session.isEffective(feature)) {
                return@intercept original
            }
            val repository = param.instanceOrNull<Any>() ?: return@intercept original
            val entry = param.args.getOrNull(0) ?: return@intercept original
            val key =
                runCatching {
                        entry.javaClass.getMethod("getKey").invoke(entry) as? String
                    }
                    .getOrNull() ?: return@intercept original
            val seconds =
                normalizeFluidCloudAutoHideSeconds(
                    session.snapshot().fluidCloudAutoHideSeconds,
                )
            pending.remove(key)?.let(mainHandler::removeCallbacks)
            val dismiss =
                Runnable {
                    pending.remove(key)
                    if (!session.isEffective(feature)) {
                        return@Runnable
                    }
                    runCatching {
                            removeLiveAlert.invoke(null, repository, entry)
                        }
                        .onSuccess {
                            OEnhanceLog.i(
                                "流体云自动隐藏：key=$key seconds=$seconds",
                            )
                        }
                        .onFailure {
                            OEnhanceLog.w("流体云自动隐藏失败：key=$key", it)
                        }
                }
            pending[key] = dismiss
            mainHandler.postDelayed(dismiss, seconds * 1000L)
            original
        }
    }

    /**
     * SystemUIPlugin 由独立 ClassLoader 加载，hostLoader.loadClass 看不到。
     * SeedlingPluginManager.onPluginConnected(plugin, pluginContext) 的第二个参数
     * 是插件 Context，其 classLoader 能加载 com.oplus.systemui.plugins.seedling.*。
     */
    private fun installPluginManagerHook() {
        val managerClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.SYSTEM_UI_SEEDLING_PLUGIN_MANAGER)
                }
                .onFailure { OEnhanceLog.e("未找到 SystemUI SeedlingPluginManager", it) }
                .getOrNull()
                ?: return
        val candidates =
            runCatching {
                    managerClass.declaredMethods.filter { method ->
                        method.name == "onPluginConnected" &&
                            method.parameterTypes.size == 2 &&
                            method.parameterTypes[1] == android.content.Context::class.java
                    }
                }
                .getOrDefault(emptyList())
        if (candidates.isEmpty()) {
            OEnhanceLog.w("未找到 SeedlingPluginManager.onPluginConnected")
            return
        }
        candidates.forEach { method ->
            hookMethod(method).intercept { param ->
                val original = param.callOriginal()
                val pluginContext = param.args.getOrNull(1) as? android.content.Context
                val pluginObject = param.args.getOrNull(0)
                val loaders =
                    listOfNotNull(
                            pluginContext?.classLoader,
                            pluginObject?.javaClass?.classLoader,
                        )
                        .distinct()
                var capsuleClass: Class<*>? = null
                for (loader in loaders) {
                    capsuleClass =
                        runCatching {
                                loader.loadClass(ColorOsTargets.SYSTEM_UI_SEEDLING_CAPSULE_CONTAINER)
                            }
                            .getOrNull()
                    if (capsuleClass != null) break
                }
                if (capsuleClass != null) {
                    installCapsuleHook(capsuleClass)
                }
                original
            }
        }
        OEnhanceLog.i("流体云自动隐藏 SeedlingPluginManager Hook 已装载")
    }

    private fun installCapsuleHook(capsuleClass: Class<*>) {
        if (hookedCapsuleClasses.containsKey(capsuleClass)) {
            return
        }
        val update =
            HostReflection.findMethod(
                capsuleClass,
                ColorOsTargets.SYSTEM_UI_SEEDLING_CAPSULE_UPDATE,
                parameterCount = 2,
            ) { method -> method.parameterTypes[1] == Boolean::class.javaPrimitiveType }
        if (update == null) {
            OEnhanceLog.w("流体云自动隐藏缺少 CapsuleContainer.h 入口")
            return
        }
        hookMethod(update).intercept { param ->
            val original = param.callOriginal()
            if (!capsuleCallbackLogged) {
                capsuleCallbackLogged = true
                OEnhanceLog.i(
                    "流体云自动隐藏 CapsuleContainer.h 回调：effective=${session.isEffective(feature)}",
                )
            }
            if (!session.isEffective(feature)) {
                return@intercept original
            }
            val container = param.instanceOrNull<Any>() ?: return@intercept original
            OEnhanceLog.i("流体云自动隐藏 CapsuleContainer.h keys=${showingCapsuleKeys(container)}")
            scheduleCapsuleAutoHide(container)
            original
        }
        hookedCapsuleClasses[capsuleClass] = true
        OEnhanceLog.i("流体云自动隐藏 CapsuleContainer Hook 已装载")
    }

    private fun scheduleCapsuleAutoHide(container: Any) {
        if (capsuleContentStateName(container) == "HIDE") {
            return
        }
        val keys = showingCapsuleKeys(container)
        if (keys.isEmpty()) {
            return
        }
        capsuleTask?.let(mainHandler::removeCallbacks)
        val seconds =
            normalizeFluidCloudAutoHideSeconds(
                session.snapshot().fluidCloudAutoHideSeconds,
            )
        OEnhanceLog.i("流体云自动隐藏 CapsuleContainer 已排期：keys=$keys seconds=$seconds")
        val task =
            Runnable {
                capsuleTask = null
                if (!session.isEffective(feature)) {
                    return@Runnable
                }
                if (capsuleContentStateName(container) == "HIDE") {
                    return@Runnable
                }
                val current = showingCapsuleKeys(container)
                OEnhanceLog.i("流体云自动隐藏 CapsuleContainer 到点：keys=$current")
                if (current.isEmpty()) {
                    return@Runnable
                }
                // 走系统原生手动滑动路径：CapsuleContainer.onSwipeRight() -> tb.w(zj.V0)
                // -> 状态机 CAPSULE_DISAPPEAR 场景（原生 300ms 消失动画）。
                runCatching {
                        container.javaClass.getMethod("m").invoke(container)
                    }
                    .onSuccess {
                        OEnhanceLog.i(
                            "流体云自动隐藏：已调用系统 CapsuleContainer.onSwipeRight 原生消失动画",
                        )
                    }
                    .onFailure {
                        OEnhanceLog.w("流体云自动隐藏调用 CapsuleContainer.onSwipeRight 失败", it)
                    }
            }
        capsuleTask = task
        mainHandler.postDelayed(task, seconds * 1000L)
    }

    private fun showingCapsuleKeys(container: Any): List<String> =
        runCatching {
                (container.javaClass.getMethod("getShowingKeyList").invoke(container) as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()
            }
            .getOrElse { emptyList() }

    private fun capsuleContentStateName(container: Any): String =
        runCatching {
                val field = container.javaClass.getDeclaredField("n")
                field.isAccessible = true
                field.get(container)?.toString().orEmpty()
            }
            .getOrDefault("")

    private fun restoreHiddenCapsuleViews() {
        hiddenCapsuleViews.forEach { view ->
            val restored =
                runCatching {
                    view.javaClass
                        .getMethod("setHidden", Boolean::class.javaPrimitiveType)
                        .invoke(view, false)
                }
            restored.exceptionOrNull()?.let { error ->
                OEnhanceLog.w("恢复流体云 CapsuleView 显示失败", error)
            }
        }
        hiddenCapsuleViews.clear()
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        if (!current.isFeatureEnabled(feature)) {
            cancelPending()
            restoreHiddenCapsuleViews()
        }
    }

    private fun cancelPending() {
        pending.values.forEach(mainHandler::removeCallbacks)
        pending.clear()
        capsuleTask?.let(mainHandler::removeCallbacks)
        capsuleTask = null
    }

    override fun restoreNativeState() {
        cancelPending()
        restoreHiddenCapsuleViews()
    }
}
