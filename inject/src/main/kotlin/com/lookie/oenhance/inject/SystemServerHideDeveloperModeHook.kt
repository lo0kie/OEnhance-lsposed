package com.lookie.oenhance.inject

import android.os.Binder
import android.os.Bundle
import com.highcapable.yukihookapi.hook.param.HookParam
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val SETTINGS_PROVIDER_PACKAGE = "com.android.providers.settings"
private const val SETTINGS_PROVIDER_CLASS =
    "com.android.providers.settings.SettingsProvider"
private const val SETTINGS_CALL_METHOD = "call"
private const val ACTIVITY_THREAD_CLASS = "android.app.ActivityThread"
private const val CURRENT_ACTIVITY_THREAD_METHOD = "currentActivityThread"
private const val PEEK_PACKAGE_INFO_METHOD = "peekPackageInfo"
private const val GET_CLASS_LOADER_METHOD = "getClassLoader"
private const val LOCAL_PROVIDER_FIELD = "mLocalProvider"
private const val SETTINGS_VALUE_KEY = "value"
private const val TRACK_GENERATION_KEY = "_track_generation"
private const val DISABLED_VALUE = "0"
private const val APP_ID_MODULUS = 100000
private const val FIRST_APPLICATION_UID = 10000
private const val RETRY_INTERVAL_MILLIS = 500L
private const val MAX_RETRY_ATTEMPTS = 120

private val PROVIDER_MAP_FIELDS = listOf("mLocalProviders", "mProviderMap")
private val HIDDEN_SETTING_KEYS =
    setOf(
        "development_settings_enabled",
        "adb_enabled",
        "adb_wifi_enabled",
    )
private val GET_METHODS = setOf("GET_global", "GET_secure", "GET_system")

/**
 * 隐藏开发者模式：在 system_server 内拦截普通应用对 SettingsProvider 的读取。
 *
 * Hook 点选在 SettingsProvider 自身的公开三参入口 call(String, String, Bundle)。该类由
 * SettingsProvider.apk 加载进 system_server，位于独立 ClassLoader 中，不在 boot classpath
 * 的 AOT 内联范围内，因此不会复现 ContentProvider$Transport#call 被内联进
 * ContentProviderNative#onTransact 导致 Hook 被绕过的问题。Hook 常驻在 system_server
 * 进程内，仍然只需要 system 作用域，不向目标应用进程注入代码。
 *
 * Hook 安装时通过 system_server 已加载的 LoadedApk 找到 SettingsProvider 的 ClassLoader；
 * system_server 启动早期 provider 尚未装载时做有限次重试。普通应用读取三个被管理设置键时，
 * 无论功能是否开启都先剥离 Bundle 里的 _track_generation，避免值进入客户端
 * NameValueCache；功能开启时再把返回值改为 0。系统、shell 与 root 调用原样放行，
 * 开发者选项与 USB / 无线调试保持可用。
 */
internal class SystemServerHideDeveloperModeHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(
            feature = EnhancementFeature.HIDE_DEVELOPER_MODE,
            alwaysActive = true,
        )
    private val feature = EnhancementFeature.HIDE_DEVELOPER_MODE
    private val appliedLogged = AtomicBoolean(false)
    private val unavailableLogged = AtomicBoolean(false)
    private val disposed = AtomicBoolean(false)
    private val retryLock = Any()

    private var retryExecutor: ScheduledExecutorService? = null
    private var retryFuture: ScheduledFuture<*>? = null
    private var retryCount = 0

    override fun onHookHost() {
        when (attemptInstallHook()) {
            InstallOutcome.INSTALLED,
            InstallOutcome.UNAVAILABLE -> Unit
            InstallOutcome.NOT_READY -> startRetry()
        }
    }

    private fun startRetry() {
        val executor =
            synchronized(retryLock) {
                if (disposed.get() || retryExecutor != null) return
                retryCount = 0
                Executors.newSingleThreadScheduledExecutor { runnable ->
                        Thread(runnable, "OEnhanceHideDeveloperMode").apply {
                            isDaemon = true
                        }
                    }
                    .also { retryExecutor = it }
            }
        own(executor) { scheduled -> scheduled.shutdownNow() }
        scheduleRetry(executor)
    }

    private fun scheduleRetry(executor: ScheduledExecutorService) {
        synchronized(retryLock) {
            if (disposed.get() || retryExecutor !== executor) return
            retryFuture =
                executor.schedule(
                    { retryInstallHook(executor) },
                    RETRY_INTERVAL_MILLIS,
                    TimeUnit.MILLISECONDS,
                )
        }
    }

    private fun retryInstallHook(executor: ScheduledExecutorService) {
        val isCurrent = synchronized(retryLock) { retryExecutor === executor }
        if (disposed.get() || !isCurrent) return
        when (attemptInstallHook()) {
            InstallOutcome.INSTALLED,
            InstallOutcome.UNAVAILABLE -> stopRetry(executor)
            InstallOutcome.NOT_READY -> {
                val attempts =
                    synchronized(retryLock) {
                        retryCount += 1
                        retryCount
                    }
                if (attempts >= MAX_RETRY_ATTEMPTS) {
                    logUnavailable(
                        "未找到 com.android.providers.settings.SettingsProvider" +
                            "（已重试 $MAX_RETRY_ATTEMPTS 次），保留原生开发者模式状态",
                    )
                    stopRetry(executor)
                } else {
                    scheduleRetry(executor)
                }
            }
        }
    }

    private fun stopRetry(executor: ScheduledExecutorService) {
        synchronized(retryLock) {
            if (retryExecutor !== executor) return
            retryFuture?.cancel(false)
            retryFuture = null
            retryExecutor = null
        }
        executor.shutdown()
    }

    private fun attemptInstallHook(): InstallOutcome {
        if (disposed.get()) return InstallOutcome.UNAVAILABLE
        val providerClass = SettingsProviderLookup.find(hostLoader)
        return if (providerClass == null) {
            InstallOutcome.NOT_READY
        } else {
            installCallHook(providerClass)
        }
    }

    private fun installCallHook(providerClass: Class<*>): InstallOutcome {
        val callMethod = SettingsProviderLookup.findCallMethod(providerClass)
        if (callMethod == null) {
            logUnavailable(
                "SettingsProvider 缺少 call(String, String, Bundle) 入口，保留原生开发者模式状态",
            )
            return InstallOutcome.UNAVAILABLE
        }
        return runCatching {
                hookMethod(callMethod).intercept { param -> interceptSettingsCall(param) }
            }
            .fold(
                onSuccess = {
                    OEnhanceLog.i(
                        "隐藏开发者模式 Hook 安装完成：" +
                            "SettingsProvider#call(String, String, Bundle)",
                    )
                    InstallOutcome.INSTALLED
                },
                onFailure = { error ->
                    logUnavailable(
                        "安装 SettingsProvider#call Hook 失败，保留原生开发者模式状态",
                        error,
                    )
                    InstallOutcome.UNAVAILABLE
                },
            )
    }

    private fun interceptSettingsCall(param: HookParam): Any? {
        val key = managedSettingKey(param)
        return if (key == null) {
            param.callOriginal()
        } else {
            stripTrackingGeneration(param.args.getOrNull(2) as? Bundle)?.let { extras ->
                param.args[2] = extras
            }
            hideManagedSettingResult(param, key)
        }
    }

    private fun hideManagedSettingResult(
        param: HookParam,
        key: String,
    ): Any? {
        val original = param.callOriginal()
        return if (original !is Bundle) {
            original
        } else {
            val result =
                Bundle(original).apply {
                    remove(TRACK_GENERATION_KEY)
                }
            if (session.isEffective(feature)) {
                logApplied(key, Binder.getCallingUid())
                Bundle(result).apply {
                    putString(SETTINGS_VALUE_KEY, DISABLED_VALUE)
                }
            } else {
                result
            }
        }
    }

    private fun logUnavailable(
        message: String,
        error: Throwable? = null,
    ) {
        if (!unavailableLogged.compareAndSet(false, true)) return
        if (error == null) {
            OEnhanceLog.w(message)
        } else {
            OEnhanceLog.w(message, error)
        }
    }

    private fun logApplied(
        setting: String,
        uid: Int,
    ) {
        if (appliedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("隐藏开发者模式已生效：$setting -> $DISABLED_VALUE（调用方 uid $uid）")
        }
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        val previousEnabled = previous?.isFeatureEnabled(feature) == true
        val currentEnabled = current.isFeatureEnabled(feature)
        if (previousEnabled == currentEnabled) return
        if (currentEnabled) {
            OEnhanceLog.i("隐藏开发者模式已开启，普通应用读取立即返回隐藏值")
        } else {
            appliedLogged.set(false)
            OEnhanceLog.i("隐藏开发者模式已关闭，后续读取立即返回系统真实设置值")
        }
    }

    override fun onDispose() {
        disposed.set(true)
        val executor =
            synchronized(retryLock) {
                retryFuture?.cancel(false)
                retryFuture = null
                retryExecutor.also { retryExecutor = null }
            }
        executor?.shutdownNow()
    }

    override fun restoreNativeState() {
        appliedLogged.set(false)
        OEnhanceLog.i("隐藏开发者模式已停止拦截 SettingsProvider 读取")
    }

    private enum class InstallOutcome {
        INSTALLED,
        NOT_READY,
        UNAVAILABLE,
    }
}

private fun managedSettingKey(param: HookParam): String? {
    val method = param.args.getOrNull(0) as? String
    val key = param.args.getOrNull(1) as? String
    return when {
        method == null || key == null -> null
        method !in GET_METHODS -> null
        key !in HIDDEN_SETTING_KEYS -> null
        isApplicationUid(Binder.getCallingUid()) -> key
        else -> null
    }
}

private fun isApplicationUid(uid: Int): Boolean =
    uid % APP_ID_MODULUS >= FIRST_APPLICATION_UID

private fun stripTrackingGeneration(extras: Bundle?): Bundle? =
    if (extras == null || !extras.containsKey(TRACK_GENERATION_KEY)) {
        extras
    } else {
        Bundle(extras).apply {
            remove(TRACK_GENERATION_KEY)
        }
    }

private object SettingsProviderLookup {
    fun find(hostLoader: ClassLoader): Class<*>? =
        load(hostLoader) ?: findThroughActivityThread(hostLoader)

    fun findCallMethod(providerClass: Class<*>): Method? =
        runCatching {
                providerClass.getDeclaredMethod(
                    SETTINGS_CALL_METHOD,
                    String::class.java,
                    String::class.java,
                    Bundle::class.java,
                )
            }
            .getOrNull()

    private fun load(loader: ClassLoader): Class<*>? =
        runCatching { Class.forName(SETTINGS_PROVIDER_CLASS, false, loader) }.getOrNull()

    private fun findThroughActivityThread(hostLoader: ClassLoader): Class<*>? =
        currentActivityThread(hostLoader)?.let { activityThread ->
            val type = activityThread.javaClass
            fromLoadedApk(type, activityThread) ?: fromLocalProviders(type, activityThread)
        }

    private fun currentActivityThread(hostLoader: ClassLoader): Any? =
        runCatching {
                val type = hostLoader.loadClass(ACTIVITY_THREAD_CLASS)
                HostReflection.findMethod(
                    type,
                    CURRENT_ACTIVITY_THREAD_METHOD,
                    parameterCount = 0,
                )?.invoke(null)
            }
            .getOrNull()

    private fun fromLoadedApk(
        type: Class<*>,
        activityThread: Any,
    ): Class<*>? =
        HostReflection.findMethod(
            type,
            PEEK_PACKAGE_INFO_METHOD,
            parameterCount = 2,
        ) { method ->
            method.parameterTypes[0] == String::class.java &&
                method.parameterTypes[1] == Boolean::class.javaPrimitiveType
        }?.let { peekPackageInfo ->
            runCatching {
                    HostReflection.invoke(
                        activityThread,
                        peekPackageInfo,
                        SETTINGS_PROVIDER_PACKAGE,
                        true,
                    )
                }
                .getOrNull()
        }?.let { loadedApk ->
            loadedApkClassLoader(loadedApk)?.let { loader -> load(loader) }
        }

    private fun loadedApkClassLoader(loadedApk: Any): ClassLoader? =
        HostReflection.findMethod(
            loadedApk.javaClass,
            GET_CLASS_LOADER_METHOD,
            parameterCount = 0,
        )?.let { getClassLoader ->
            runCatching {
                    HostReflection.invoke(loadedApk, getClassLoader) as? ClassLoader
                }
                .getOrNull()
        }

    private fun fromLocalProviders(
        type: Class<*>,
        activityThread: Any,
    ): Class<*>? =
        PROVIDER_MAP_FIELDS.asSequence()
            .mapNotNull { fieldName -> HostReflection.findField(type, fieldName) }
            .mapNotNull { field -> runCatching { field.get(activityThread) }.getOrNull() }
            .flatMap { value -> mapValues(value).asSequence() }
            .mapNotNull { record -> HostReflection.readField(record, LOCAL_PROVIDER_FIELD) }
            .map { provider -> provider.javaClass }
            .firstOrNull { providerClass -> providerClass.name == SETTINGS_PROVIDER_CLASS }

    private fun mapValues(value: Any?): List<Any> =
        when {
            value == null -> emptyList()
            value is Map<*, *> -> value.values.filterNotNull()
            else -> arrayMapValues(value)
        }

    private fun arrayMapValues(value: Any): List<Any> =
        runCatching {
                val type = value.javaClass
                val size = type.getMethod("size").invoke(value) as Int
                val valueAt = type.getMethod("valueAt", Int::class.javaPrimitiveType)
                (0 until size).mapNotNull { index -> valueAt.invoke(value, index) }
            }
            .getOrDefault(emptyList())
}
