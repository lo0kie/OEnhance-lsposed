package com.lookie.oenhance.inject

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.drawable.Drawable
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemUiDarkSplashHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.DARK_SPLASH)
    private val colorApplied = AtomicBoolean(false)
    private val imageApplied = AtomicBoolean(false)
    private val deferredPackages = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var currentSettings = EnhancementSettings()

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        currentSettings = current
    }

    override fun onHookHost() {
        currentSettings = session.snapshot()
        var discovered = 0
        var installed = 0

        val builderClass =
            loadHostClass(ColorOsTargets.SYSTEM_UI_SPLASH_VIEW_BUILDER)
        val colorMethod =
            builderClass?.let { type ->
                HostReflection.findMethod(
                    type = type,
                    name = ColorOsTargets.SYSTEM_UI_SET_WINDOW_BG_COLOR,
                    parameterCount = 1,
                ) { candidate ->
                    isSplashWindowBackgroundColorMethod(candidate)
                }
            }
        if (colorMethod != null) {
            discovered += 1
            if (installWindowColorHook(colorMethod)) installed += 1
        }

        val attrsClass =
            loadHostClass(ColorOsTargets.SYSTEM_UI_SPLASH_WINDOW_ATTRS)
        val imageMethod =
            attrsClass?.let { type ->
                HostReflection.findMethod(
                    type = type,
                    name = ColorOsTargets.SYSTEM_UI_GET_WINDOW_BG_IMAGE,
                    parameterCount = 1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Context::class.java &&
                        Drawable::class.java.isAssignableFrom(candidate.returnType)
                }
            }
        if (imageMethod != null) {
            discovered += 1
            if (installWindowImageHook(imageMethod)) installed += 1
        }

        when {
            discovered == 0 ->
                OEnhanceLog.w("未找到 SystemUI 启动画面入口，启动画面保持原生行为")
            installed != discovered ->
                OEnhanceLog.w("SystemUI 启动画面 Hook 只安装 $installed/$discovered 个")
            else ->
                OEnhanceLog.i("SystemUI 启动画面深色 Hook 安装完成：$installed 个入口")
        }
    }

    private fun installWindowColorHook(method: Method): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    val original = param.args.getOrNull(0) as? Int
                    val builder = param.instanceOrNull<Any>()
                    val context =
                        builder?.let { instance ->
                            HostReflection.readField(instance, "mContext") as? Context
                        }
                    val activityInfo =
                        builder?.let { instance ->
                            HostReflection.readField(instance, "mActivityInfo") as? ActivityInfo
                        }
                    if (shouldSkip(context, activityInfo)) {
                        return@intercept param.callOriginal()
                    }
                    val dark = original?.let(DarkSplashColorPolicy::darken)
                    if (original != null && dark != null) {
                        param.args[0] = dark
                        if (colorApplied.compareAndSet(false, true)) {
                            OEnhanceLog.i(
                                "SystemUI 启动窗口底色已强制暗色化：" +
                                    "0x${Integer.toHexString(original)} → " +
                                    "0x${Integer.toHexString(dark)}",
                            )
                        }
                    }
                    param.callOriginal()
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装 SystemUI 启动画面底色 Hook 失败", error)
            }
            .getOrDefault(false)

    private fun installWindowImageHook(method: Method): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    val original = param.callOriginal()
                    if (original !is Drawable) return@intercept original
                    val context = param.args.getOrNull(0) as? Context
                    if (shouldSkip(context)) return@intercept original
                    val dark =
                        runCatching { SplashSurfaceDarkener.darken(original) }
                            .onFailure { error ->
                                OEnhanceLog.w("处理 SystemUI 启动画面背景失败", error)
                            }
                            .getOrNull()
                    if (dark == null) {
                        original
                    } else {
                        if (imageApplied.compareAndSet(false, true)) {
                            OEnhanceLog.i("SystemUI 启动画面背景图已强制暗色化")
                        }
                        dark
                    }
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装 SystemUI 启动画面背景 Hook 失败", error)
            }
            .getOrDefault(false)

    private fun shouldSkip(
        context: Context?,
        activityInfo: ActivityInfo? = null,
    ): Boolean {
        val uiMode =
            context?.resources?.configuration?.uiMode
                ?: return true
        if (!DarkSplashTargetPolicy.isNightMode(uiMode)) return true
        val applicationInfo =
            activityInfo?.applicationInfo ?: context.applicationInfo ?: return true
        val excluded =
            DarkSplashTargetPolicy.isExcluded(
                settings = currentSettings,
                context = context,
                activityInfo = activityInfo,
            )
        val handle =
            DarkSplashTargetPolicy.shouldHandle(
                uiMode = uiMode,
                applicationFlags = applicationInfo.flags,
                packageName = applicationInfo.packageName,
                excluded = excluded,
            )
        if (
            !handle &&
                !excluded &&
                DarkSplashTargetPolicy.isNightMode(uiMode) &&
                deferredPackages.add(applicationInfo.packageName)
        ) {
            OEnhanceLog.i(
                "SystemUI 启动画面由 ColorOS 原生深色流程处理，跳过重复改写：" +
                    applicationInfo.packageName,
            )
        }
        return !handle
    }

    private fun loadHostClass(name: String): Class<*>? =
        runCatching { hostLoader.loadClass(name) }
            .onFailure { error ->
                OEnhanceLog.w("未找到 SystemUI 启动画面类：$name", error)
            }
            .getOrNull()

    override fun restoreNativeState() {
        OEnhanceLog.i("SystemUI 启动画面已恢复系统原生外观")
    }
}
