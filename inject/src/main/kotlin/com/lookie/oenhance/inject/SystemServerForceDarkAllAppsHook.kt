package com.lookie.oenhance.inject

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_PACKAGE
import java.lang.reflect.Field
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemServerForceDarkAllAppsHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.FORCE_DARK_ALL_APPS)
    private val feature = EnhancementFeature.FORCE_DARK_ALL_APPS
    private val packageDecisions = ConcurrentHashMap<String, Boolean>()
    private val firstAvailableLogged = AtomicBoolean(false)
    @Volatile private var cachedPackageManager: PackageManager? = null
    @Volatile private var cachedSystemContext: Context? = null

    override fun onHookHost() {
        val managerClass =
            runCatching { hostLoader.loadClass(ColorOsTargets.DARK_MODE_SERVICE_MANAGER) }
                .onFailure { error ->
                    OEnhanceLog.w("未找到 ColorOS 暗色模式管理服务", error)
                }
                .getOrNull()
                ?: return
        val getDataEntityMethod =
            HostReflection.findMethod(
                managerClass,
                ColorOsTargets.GET_DARK_MODE_DATA_ENTITY,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == String::class.java &&
                    method.returnType.name == ColorOsTargets.DARK_MODE_DATA_CLASS
            }
        val isForceDarkMethod =
            HostReflection.findMethod(
                managerClass,
                ColorOsTargets.IS_FORCE_DARK_BY_SYSTEM,
                parameterCount = 2,
            ) { method ->
                method.parameterTypes[0] == String::class.java &&
                    method.parameterTypes[1] == Long::class.javaPrimitiveType &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        if (getDataEntityMethod == null) {
            OEnhanceLog.w(
                "暗色模式服务缺少 ${ColorOsTargets.GET_DARK_MODE_DATA_ENTITY} 入口",
            )
        }
        if (isForceDarkMethod == null) {
            OEnhanceLog.w(
                "暗色模式服务缺少 ${ColorOsTargets.IS_FORCE_DARK_BY_SYSTEM} 入口",
            )
        }
        if (getDataEntityMethod == null && isForceDarkMethod == null) return

        val fields =
            getDataEntityMethod?.returnType?.let { dataClass ->
                resolveDataFields(dataClass)
            }
        val userSelections = resolveUserSelections(managerClass)
        if (getDataEntityMethod != null && fields == null) {
            OEnhanceLog.w("OplusDarkModeData 字段布局不匹配，跳过暗色数据覆盖")
        }
        if (userSelections == null) {
            OEnhanceLog.w("暗色模式用户名单字段不可用，默认保持全部开启")
        }

        if (getDataEntityMethod != null && fields != null) {
            hookMethod(getDataEntityMethod).intercept { param ->
                try {
                    val original = param.callOriginal()
                    val packageName = param.args.getOrNull(0) as? String
                    val instance = param.instanceOrNull<Any>()
                    if (
                        original != null &&
                            packageName != null &&
                            featureActive() &&
                            fields.isNightMode(original) &&
                            !isExcludedPackage(packageName, instance) &&
                            !fields.isRusApp(original) &&
                            fields.configureAsAvailable(
                                original,
                                selectedState(instance, packageName, userSelections),
                            )
                    ) {
                        if (firstAvailableLogged.compareAndSet(false, true)) {
                            OEnhanceLog.i("已为第三方应用补充系统暗色选项：$packageName")
                        }
                    }
                    original
                } catch (error: Throwable) {
                    OEnhanceLog.e("暗色模式数据 Hook 失败，保持原生行为", error)
                    null
                }
            }
        }

        if (isForceDarkMethod != null) {
            hookMethod(isForceDarkMethod).intercept { param ->
                try {
                    val original = param.callOriginal() as? Boolean ?: false
                    if (original) return@intercept true
                    val packageName = param.args.getOrNull(0) as? String
                        ?: return@intercept original
                    val instance = param.instanceOrNull<Any>()
                    if (
                        !featureActive() ||
                            !systemNightMode() ||
                            isExcludedPackage(packageName, instance)
                    ) {
                        return@intercept original
                    }
                    val selection = selectedState(instance, packageName, userSelections)
                    DarkModeInstalledAppPolicy.shouldUseDark(
                        openByUser = selection.openByUser,
                    )
                } catch (error: Throwable) {
                    OEnhanceLog.e("强制暗色 Hook 失败，保持原生行为", error)
                    false
                }
            }
        }
        OEnhanceLog.i("所有第三方应用暗色 Hook 安装完成")
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("所有第三方应用暗色已恢复系统原生名单判断")
    }

    private fun featureActive(): Boolean =
        runCatching { session.isEffective(feature) }.getOrDefault(false)

    private fun systemNightMode(): Boolean {
        val uiMode =
            runCatching { Resources.getSystem().configuration.uiMode }
                .getOrNull()
                ?: return false
        return (uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }

    private fun isExcludedPackage(
        packageName: String,
        instance: Any?,
    ): Boolean {
        if (
            packageName == MODULE_PACKAGE ||
            packageName == SYSTEM_FRAMEWORK_PACKAGE
        ) {
            return true
        }
        packageDecisions[packageName]?.let { return it }
        val packageManager = resolvePackageManager(instance) ?: return true
        val info =
            runCatching {
                    packageManager.getApplicationInfo(packageName, 0)
                }
                .getOrNull()
                ?: return true
        val excluded =
            !DarkModeInstalledAppPolicy.isEligible(
                packageName = packageName,
                flags = info.flags,
            )
        packageDecisions[packageName] = excluded
        return excluded
    }

    private fun resolvePackageManager(instance: Any?): PackageManager? {
        cachedPackageManager?.let { return it }
        synchronized(this) {
            cachedPackageManager?.let { return it }
            val context =
                instance?.let { target ->
                        HostReflection.readField(
                            target,
                            ColorOsTargets.DARK_MODE_SERVER_CONTEXT_FIELD,
                        ) as? Context
                    }
                    ?: systemContext()
            val manager = context?.packageManager
            if (manager != null) cachedPackageManager = manager
            return manager
        }
    }

    private fun systemContext(): Context? {
        cachedSystemContext?.let { return it }
        val context =
            runCatching {
                    val activityThreadClass =
                        Class.forName("android.app.ActivityThread")
                    val thread =
                        activityThreadClass
                            .getMethod("currentActivityThread")
                            .invoke(null)
                            ?: activityThreadClass
                                .getMethod("systemMain")
                                .invoke(null)
                    thread?.javaClass
                        ?.getMethod("getSystemContext")
                        ?.invoke(thread) as? Context
                }
                .getOrNull()
        if (context != null) cachedSystemContext = context
        return context
    }

    private fun resolveDataFields(type: Class<*>): DarkModeDataFields? {
        fun required(name: String): Field? =
            HostReflection.findField(type, name)?.also { field ->
                field.isAccessible = true
            }

        val isNightMode = required("isNightMode") ?: return null
        val isRusApp = required("isRusApp") ?: return null
        val openByUser = required("mOpenByUser") ?: return null
        val alreadyClickByUser = required("mAlreadyClickByUser") ?: return null
        val curType = required("mCurType") ?: return null
        val oldType = required("mOldType") ?: return null
        val recommend = required("mIsRecommend") ?: return null
        val versionCode = required("mVersionCode") ?: return null
        val relayoutAsync = required("isRelayoutAsync")
        return DarkModeDataFields(
            isNightMode = isNightMode,
            isRusApp = isRusApp,
            openByUser = openByUser,
            alreadyClickByUser = alreadyClickByUser,
            curType = curType,
            oldType = oldType,
            recommend = recommend,
            versionCode = versionCode,
            relayoutAsync = relayoutAsync,
        )
    }

    private fun resolveUserSelections(managerClass: Class<*>): DarkModeUserSelections? {
        val openApps =
            HostReflection.findField(managerClass, ColorOsTargets.DARK_MODE_OPEN_APPS_FIELD)
                ?: return null
        val clickedApps =
            HostReflection.findField(managerClass, ColorOsTargets.DARK_MODE_CLICKED_APPS_FIELD)
                ?: return null
        return DarkModeUserSelections(
            openApps = openApps,
            clickedApps = clickedApps,
        )
    }

    private fun selectedState(
        instance: Any?,
        packageName: String,
        userSelections: DarkModeUserSelections?,
    ): DarkModeUserSelection =
        if (instance == null || userSelections == null) {
            DarkModeUserSelection(
                openByUser = false,
                alreadyClickByUser = false,
            )
        } else {
            userSelections.read(instance, packageName)
        }

    private class DarkModeDataFields(
        private val isNightMode: Field,
        private val isRusApp: Field,
        private val openByUser: Field,
        private val alreadyClickByUser: Field,
        private val curType: Field,
        private val oldType: Field,
        private val recommend: Field,
        private val versionCode: Field,
        private val relayoutAsync: Field?,
    ) {
        private val writeFailureLogged = AtomicBoolean(false)

        fun isNightMode(data: Any): Boolean =
            runCatching { isNightMode.getBoolean(data) }.getOrDefault(false)

        fun isRusApp(data: Any): Boolean =
            runCatching { isRusApp.getBoolean(data) }.getOrDefault(false)

        fun configureAsAvailable(
            data: Any,
            selection: DarkModeUserSelection,
        ): Boolean =
            runCatching {
                    isRusApp.setBoolean(data, true)
                    openByUser.setBoolean(data, selection.openByUser)
                    alreadyClickByUser.setBoolean(data, selection.alreadyClickByUser)
                    curType.setInt(data, 0)
                    oldType.setInt(data, 0)
                    recommend.setInt(data, 0)
                    versionCode.setLong(data, -1L)
                    relayoutAsync?.setBoolean(data, false)
                    true
                }
                .onFailure { error ->
                    if (writeFailureLogged.compareAndSet(false, true)) {
                        OEnhanceLog.w("写入系统暗色状态失败", error)
                    }
                }
                .getOrDefault(false)
    }

    private data class DarkModeUserSelection(
        val openByUser: Boolean,
        val alreadyClickByUser: Boolean,
    )

    private class DarkModeUserSelections(
        private val openApps: Field,
        private val clickedApps: Field,
    ) {
        fun read(
            instance: Any,
            packageName: String,
        ): DarkModeUserSelection =
            DarkModeUserSelection(
                openByUser = contains(openApps, instance, packageName),
                alreadyClickByUser = contains(clickedApps, instance, packageName),
            )

        private fun contains(
            field: Field,
            instance: Any,
            packageName: String,
        ): Boolean =
            runCatching {
                    val apps = field.get(instance) as? Set<*>
                    apps?.contains(packageName) == true
                }
                .getOrDefault(false)
    }
}
