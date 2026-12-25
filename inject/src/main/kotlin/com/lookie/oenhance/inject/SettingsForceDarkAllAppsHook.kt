package com.lookie.oenhance.inject

import android.content.Context
import android.content.pm.PackageManager
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Constructor
import java.util.concurrent.atomic.AtomicBoolean

internal class SettingsForceDarkAllAppsHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.FORCE_DARK_ALL_APPS)
    private val feature = EnhancementFeature.FORCE_DARK_ALL_APPS
    private val populationFailureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val fileUtilsClass =
            runCatching { hostLoader.loadClass(ColorOsTargets.DARK_MODE_FILE_UTILS) }
                .onFailure { error ->
                    OEnhanceLog.w("未找到系统暗色应用名单工具", error)
                }
                .getOrNull()
                ?: return
        val getAppMap =
            HostReflection.findMethod(
                fileUtilsClass,
                ColorOsTargets.GET_DARK_MODE_APP_MAP,
                parameterCount = 2,
            ) { method ->
                method.parameterTypes[0] == Context::class.java &&
                    Map::class.java.isAssignableFrom(method.parameterTypes[1]) &&
                    method.returnType == Void.TYPE
            }
        if (getAppMap == null) {
            OEnhanceLog.w("系统暗色应用名单工具缺少 getAppMap 入口")
            return
        }
        val entityConstructor = resolveEntityConstructor()
        if (entityConstructor == null) {
            OEnhanceLog.w("系统暗色名单实体缺少兼容构造器")
            return
        }

        hookMethod(getAppMap).intercept { param ->
            val original = param.callOriginal()
            if (!session.isEffective(feature)) return@intercept original
            val context = param.args.getOrNull(0) as? Context
            val appMap = param.args.getOrNull(1)
            if (context != null && appMap != null) {
                runCatching {
                        appendInstalledThirdPartyApps(
                            context = context,
                            appMap = appMap,
                            entityConstructor = entityConstructor,
                        )
                    }
                    .onFailure { error ->
                        if (populationFailureLogged.compareAndSet(false, true)) {
                            OEnhanceLog.w("补充暗色三方应用列表失败", error)
                        }
                    }
            }
            original
        }
        OEnhanceLog.i("系统暗色三方应用列表 Hook 安装完成")
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("系统暗色三方应用列表已恢复原生名单")
    }

    private fun resolveEntityConstructor(): Constructor<*>? {
        val entityClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.DARK_MODE_APP_ENTITY_CLASS)
                }
                .onFailure { error ->
                    OEnhanceLog.w("未找到系统暗色名单实体", error)
                }
                .getOrNull()
                ?: return null
        return runCatching {
                entityClass.getDeclaredConstructor(
                    java.lang.Long.TYPE,
                    java.lang.Integer.TYPE,
                    java.lang.Integer.TYPE,
                    java.lang.Integer.TYPE,
                )
            }
            .getOrNull()
            ?.also { constructor ->
                constructor.isAccessible = true
            }
    }

    @Suppress("UNCHECKED_CAST")
    private fun appendInstalledThirdPartyApps(
        context: Context,
        appMap: Any,
        entityConstructor: Constructor<*>,
    ) {
        val mutableMap = appMap as? MutableMap<String, Any?> ?: return
        val packages =
            context.packageManager.getInstalledPackages(
                PackageManager.MATCH_UNINSTALLED_PACKAGES,
            )
        var added = 0
        packages.forEach { packageInfo ->
            try {
                val packageName = packageInfo.packageName
                if (packageName.isEmpty()) return@forEach
                val applicationInfo = packageInfo.applicationInfo ?: return@forEach
                if (
                    !DarkModeInstalledAppPolicy.isEligible(
                        packageName = packageName,
                        flags = applicationInfo.flags,
                    )
                ) {
                    return@forEach
                }
                if (mutableMap.containsKey(packageName)) return@forEach
                val entity =
                    entityConstructor.newInstance(
                        0L,
                        0,
                        0,
                        0,
                    )
                mutableMap[packageName] = entity
                added += 1
            } catch (error: Throwable) {
                OEnhanceLog.w("补充暗色名单项失败：${packageInfo.packageName}", error)
            }
        }
        OEnhanceLog.i("系统暗色列表已补充 $added 个三方应用，共 ${mutableMap.size} 项")
    }
}
