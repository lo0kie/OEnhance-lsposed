package com.lookie.oenhance.inject

import android.os.Binder
import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import com.highcapable.yukihookapi.hook.param.HookParam
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 隐藏开发者模式：在 system_server 内拦截普通应用对 SettingsProvider 的读取。
 *
 * Hook 点选在 Binder 分发入口 ContentProviderNative#onTransact：它位于 boot classpath，
 * 由 native Binder 直接调用，普通应用读取 Settings.Global / Settings.Secure /
 * Settings.System 最终都会以 IContentProvider.CALL_TRANSACTION 进入这里。
 *
 * 不再挂 ContentProvider$Transport#call：该虚方法会被 boot-framework 的 AOT/JIT
 * 内联进 onTransact 的编译副本，即使运行期反优化 onTransact，后续升温重编译后
 * 内联副本仍可能绕过 Hook。直接拦截 onTransact 的本体入口不会被调用方内联绕过，
 * 且不向目标应用进程注入任何代码。系统、shell、root 仍读取真实值，开发者选项与
 * USB / 无线调试保持可用。
 */
internal class SystemServerHideDeveloperModeHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.HIDE_DEVELOPER_MODE)
    private val feature = EnhancementFeature.HIDE_DEVELOPER_MODE
    private val appliedLogged = AtomicBoolean(false)
    private val parseFailureLogged = AtomicBoolean(false)

    @Volatile
    private var attributionSourceCreator: Parcelable.Creator<*>? = null

    override fun onHookHost() {
        val nativeClass =
            runCatching {
                    hostLoader.loadClass(CONTENT_PROVIDER_NATIVE_CLASS)
                }
                .onFailure { error ->
                    OEnhanceLog.e(
                        "未找到系统设置读取分发入口 ContentProviderNative",
                        error,
                    )
                }
                .getOrNull()
        val onTransact = nativeClass?.let(::findOnTransact)
        val creator = resolveAttributionSourceCreator()
        if (onTransact == null || creator == null) {
            if (nativeClass != null && onTransact == null) {
                OEnhanceLog.w(
                    "ContentProviderNative 缺少 onTransact 入口，保留原生开发者模式状态",
                )
            }
            if (creator == null) {
                OEnhanceLog.w(
                    "隐藏开发者模式找不到 AttributionSource 解析器，保留原生开发者模式状态",
                )
            }
            return
        }
        attributionSourceCreator = creator
        val callTransaction = resolveCallTransaction()
        runCatching {
                hookMethod(onTransact).intercept { param ->
                    interceptOnTransact(param, callTransaction)
                }
            }
            .onSuccess {
                OEnhanceLog.i(
                    "隐藏开发者模式 Hook 安装完成：ContentProviderNative#onTransact" +
                        "（call=$callTransaction）",
                )
            }
            .onFailure { error ->
                OEnhanceLog.w(
                    "安装 ContentProviderNative#onTransact Hook 失败",
                    error,
                )
            }
    }

    private fun interceptOnTransact(
        param: HookParam,
        callTransaction: Int,
    ): Any? {
        val isCall = (param.args.getOrNull(0) as? Int) == callTransaction
        val data = if (isCall) param.args.getOrNull(1) as? Parcel else null
        val reply = if (isCall) param.args.getOrNull(2) as? Parcel else null
        if (data == null || reply == null) return param.callOriginal()
        return handleCallRequest(param, data, reply)
    }

    private fun handleCallRequest(
        param: HookParam,
        data: Parcel,
        reply: Parcel,
    ): Any? {
        val uid = Binder.getCallingUid()
        val setting =
            if (uid % APP_ID_MODULUS >= FIRST_APPLICATION_UID) {
                parseHiddenSettingName(data)
            } else {
                null
            }
        if (setting == null || !session.isEffective(feature)) {
            return param.callOriginal()
        }
        logApplied(setting, uid)
        reply.writeNoException()
        reply.writeBundle(fakeDisabledBundle())
        return true
    }

    /**
     * 按 IContentProvider.CALL_TRANSACTION 的 Parcel 布局定位读取项：
     * 接口令牌（含 strict mode 头）-> AttributionSource -> authority -> method -> arg。
     * 只读取到 arg，不消费 extras；无论是否命中都把 Parcel 位置恢复到原始偏移，
     * 确保未命中时交还原生 onTransact 可以正常解析同一份数据。
     */
    private fun parseHiddenSettingName(data: Parcel): String? {
        val originalPosition = data.dataPosition()
        return try {
            runCatching { readHiddenSettingName(data) }
                .onFailure(::logParseFailure)
                .getOrNull()
        } finally {
            data.setDataPosition(originalPosition)
        }
    }

    private fun readHiddenSettingName(data: Parcel): String? {
        data.enforceInterface(CONTENT_PROVIDER_DESCRIPTOR)
        val creator = attributionSourceCreator ?: return null
        creator.createFromParcel(data)
        return readHiddenSettingNameAfterAttribution(data)
    }

    private fun readHiddenSettingNameAfterAttribution(data: Parcel): String? {
        if (data.readString() != SETTINGS_AUTHORITY) return null
        val method = data.readString()
        val key = data.readString()
        return key?.takeIf {
            method != null && method in GET_METHODS && it in HIDDEN_SETTING_KEYS
        }
    }

    private fun logParseFailure(error: Throwable) {
        if (parseFailureLogged.compareAndSet(false, true)) {
            OEnhanceLog.w(
                "解析 ContentProviderNative#onTransact 的 call 请求失败，保留原生开发者模式状态",
                error,
            )
        }
    }

    private fun resolveAttributionSourceCreator(): Parcelable.Creator<*>? =
        runCatching {
                hostLoader
                    .loadClass(ATTRIBUTION_SOURCE_CLASS)
                    .getField(ATTRIBUTION_SOURCE_CREATOR_FIELD)
                    .get(null) as? Parcelable.Creator<*>
            }
            .onFailure { error ->
                OEnhanceLog.w(
                    "读取 AttributionSource.CREATOR 失败",
                    error,
                )
            }
            .getOrNull()

    private fun resolveCallTransaction(): Int =
        runCatching {
                hostLoader
                    .loadClass(CONTENT_PROVIDER_INTERFACE_CLASS)
                    .getField(CALL_TRANSACTION_FIELD)
                    .getInt(null)
            }
            .getOrElse { CALL_TRANSACTION_FALLBACK }

    private fun findOnTransact(nativeClass: Class<*>): java.lang.reflect.Method? =
        runCatching {
                nativeClass.declaredMethods.firstOrNull { method ->
                    method.name == "onTransact" &&
                        method.parameterTypes.contentEquals(ON_TRANSACT_PARAMETER_TYPES) &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
            }
            .getOrNull()

    private fun fakeDisabledBundle(): Bundle =
        Bundle().apply {
            putString(SETTINGS_VALUE_KEY, DISABLED_VALUE)
        }

    private fun logApplied(
        setting: String,
        uid: Int,
    ) {
        if (appliedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("隐藏开发者模式已生效：$setting -> $DISABLED_VALUE（调用方 uid $uid）")
        }
    }

    override fun restoreNativeState() {
        appliedLogged.set(false)
        parseFailureLogged.set(false)
        OEnhanceLog.i("隐藏开发者模式已恢复系统原生设置值")
    }

    private companion object {
        const val CONTENT_PROVIDER_NATIVE_CLASS =
            "android.content.ContentProviderNative"
        const val CONTENT_PROVIDER_INTERFACE_CLASS =
            "android.content.IContentProvider"
        const val ATTRIBUTION_SOURCE_CLASS =
            "android.content.AttributionSource"
        const val ATTRIBUTION_SOURCE_CREATOR_FIELD = "CREATOR"
        const val CALL_TRANSACTION_FIELD = "CALL_TRANSACTION"
        const val CALL_TRANSACTION_FALLBACK = 21
        const val CONTENT_PROVIDER_DESCRIPTOR =
            "android.content.IContentProvider"
        const val SETTINGS_AUTHORITY = "settings"
        const val SETTINGS_VALUE_KEY = "value"
        const val DISABLED_VALUE = "0"
        const val APP_ID_MODULUS = 100000
        const val FIRST_APPLICATION_UID = 10000

        val ON_TRANSACT_PARAMETER_TYPES: Array<Class<*>> =
            arrayOf(
                Int::class.javaPrimitiveType!!,
                Parcel::class.java,
                Parcel::class.java,
                Int::class.javaPrimitiveType!!,
            )

        val HIDDEN_SETTING_KEYS =
            setOf(
                "development_settings_enabled",
                "adb_enabled",
                "adb_wifi_enabled",
            )

        val GET_METHODS = setOf("GET_global", "GET_secure", "GET_system")
    }
}
