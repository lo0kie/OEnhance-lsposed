package com.lookie.oenhance.inject.feature.corepatch

import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.inject.HookRuntime
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.OEnhanceHooker
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import com.lookie.oenhance.inject.FeatureSpec

internal object CorePatchSignatureChecks {
    private val suppressed = ThreadLocal<Boolean>()

    fun isSuppressed(): Boolean = suppressed.get() == true

    fun <T> withNativeCapabilityChecks(block: () -> T): T {
        val previous = suppressed.get()
        suppressed.set(true)
        return try {
            block()
        } finally {
            if (previous == null) {
                suppressed.remove()
            } else {
                suppressed.set(previous)
            }
        }
    }
}

internal class CorePatchSharedUserHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.CORE_PATCH)
    private val applied = ConcurrentHashMap<CorePatchOption, AtomicBoolean>()
    private val failures = ConcurrentHashMap<String, AtomicBoolean>()

    override fun onHookHost() {
        val loader = hostLoader
        deoptimizeSharedUserIdCheck(loader)
        installSigningDetailsHook(loader)
        installSharedUserSettingHook(loader)
        installReconcileHook(loader)
    }

    private fun deoptimizeSharedUserIdCheck(loader: ClassLoader) {
        val type =
            loadOptionalClass(
                loader,
                "com.android.server.pm.PackageManagerServiceUtils",
            ) ?: return
        val count =
            methodsNamed(type, "canJoinSharedUserId").count { method ->
                HookRuntime.deoptimize(method)
            }
        if (count == 0) {
            OEnhanceLog.w(
                "共享用户签名调用方未能反优化：canJoinSharedUserId",
            )
        }
    }

    private fun installSigningDetailsHook(loader: ClassLoader) {
        val signingDetails =
            loadOptionalClass(loader, "android.content.pm.SigningDetails")
                ?: return
        val methods =
            methodsNamed(signingDetails, "hasCommonAncestor").filter { method ->
                method.returnType == Boolean::class.javaPrimitiveType &&
                    method.parameterCount == 1 &&
                    method.parameterTypes[0] == signingDetails
            }
        var installed = 0
        methods.forEach { method ->
            if (
                installHook(
                    CorePatchOption.BYPASS_SHARED_USER,
                    "SigningDetails.hasCommonAncestor",
                ) {
                    hookMethod(method).intercept { param ->
                        if (
                            !areSharedUserOptionsEnabled() ||
                                !isVerifySignaturesCaller()
                        ) {
                            return@intercept param.callOriginal()
                        }
                        logApplied(
                            CorePatchOption.BYPASS_SHARED_USER,
                            "hasCommonAncestor",
                        )
                        true
                    }
                }
            ) {
                installed += 1
            }
        }
        logInstallSummary("共享用户签名谱系兼容", methods.size, installed)
    }

    private fun installSharedUserSettingHook(loader: ClassLoader) {
        val type =
            loadOptionalClass(loader, "com.android.server.pm.SharedUserSetting")
                ?: return
        val reconciler =
            SharedUserSignatureReconciler.create(loader)
                ?: return
        var found = 0
        var installed = 0
        listOf("addPackage", "removePackage").forEach { methodName ->
            val methods =
                methodsNamed(type, methodName).filter { method ->
                    method.parameterCount == 1
                }
            found += methods.size
            methods.forEach { method ->
                if (
                    installHook(
                        CorePatchOption.BYPASS_SHARED_USER,
                        "SharedUserSetting.$methodName",
                    ) {
                        hookMethod(method).intercept { param ->
                            val originalResult = param.callOriginal()
                            if (
                                originalResult == false ||
                                    !areSharedUserOptionsEnabled()
                            ) {
                                return@intercept originalResult
                            }
                            val sharedUser = param.instanceOrNull<Any>()
                                ?: return@intercept originalResult
                            runCatching {
                                    if (
                                        reconciler.reconcile(sharedUser) {
                                            logApplied(
                                                CorePatchOption.BYPASS_SHARED_USER,
                                                "SharedUserSetting.$methodName",
                                            )
                                        }
                                    ) {
                                        logApplied(
                                            CorePatchOption.BYPASS_SHARED_USER,
                                            "SharedUserSetting.$methodName",
                                        )
                                    }
                                }
                                .onFailure { error ->
                                    logFailure(
                                        CorePatchOption.BYPASS_SHARED_USER,
                                        "SharedUserSetting.$methodName",
                                        error,
                                    )
                                }
                            originalResult
                        }
                    }
                ) {
                    installed += 1
                }
            }
        }
        logInstallSummary("共享用户签名合并", found, installed)
    }

    private fun installReconcileHook(loader: ClassLoader) {
        val type =
            loadOptionalClass(loader, "com.android.server.pm.ReconcilePackageUtils")
                ?: return
        val field =
            HostReflection.findField(
                type,
                "ALLOW_NON_PRELOADS_SYSTEM_SHAREDUIDS",
            ) ?: return
        val accessor =
            MutableStaticBoolean.create(field)
                ?: run {
                    logFailure(
                        CorePatchOption.BYPASS_SHARED_USER,
                        "ReconcilePackageUtils static flag",
                        IllegalStateException("无法修改共享用户兼容标记"),
                    )
                    return
                }
        val originalValue =
            runCatching { accessor.get() }
                .getOrElse { error ->
                    logFailure(
                        CorePatchOption.BYPASS_SHARED_USER,
                        "读取 ReconcilePackageUtils 原始标记",
                        error,
                    )
                    false
                }
        val methods =
            methodsNamed(type, "reconcilePackages").filter { method ->
                java.lang.reflect.Modifier.isStatic(method.modifiers)
            }
        var installed = 0
        methods.forEach { method ->
            if (
                installHook(
                    CorePatchOption.BYPASS_SHARED_USER,
                    "ReconcilePackageUtils.reconcilePackages",
                ) {
                    hookMethod(method).intercept { param ->
                        val enabled = areSharedUserOptionsEnabled()
                        runCatching {
                                accessor.set(
                                    if (enabled) {
                                        true
                                    } else {
                                        originalValue
                                    },
                                )
                            }
                            .onFailure { error ->
                                logFailure(
                                    CorePatchOption.BYPASS_SHARED_USER,
                                    "更新 ReconcilePackageUtils 标记",
                                    error,
                                )
                            }
                        if (enabled) {
                            logApplied(
                                CorePatchOption.BYPASS_SHARED_USER,
                                "ALLOW_NON_PRELOADS_SYSTEM_SHAREDUIDS",
                            )
                        }
                        param.callOriginal()
                    }
                }
            ) {
                installed += 1
            }
        }
        logInstallSummary(
            "共享用户协调安装",
            methods.size,
            installed,
        )
    }

    private fun areSharedUserOptionsEnabled(): Boolean =
        isEnabled(CorePatchOption.ALLOW_SIGNATURE_MISMATCH) &&
            isEnabled(CorePatchOption.BYPASS_SHARED_USER)

    private fun isEnabled(option: CorePatchOption): Boolean =
        try {
            session.isCorePatchEnabled(option)
        } catch (error: Throwable) {
            logFailure(option, "读取开关", error)
            false
        }

    private fun isVerifySignaturesCaller(): Boolean =
        Thread.currentThread().stackTrace.any { frame ->
            frame.methodName == "verifySignatures"
        }

    private fun installHook(
        option: CorePatchOption,
        label: String,
        block: () -> Unit,
    ): Boolean =
        runCatching(block)
            .onSuccess {
                OEnhanceLog.i("Core Patch Hook 已安装：$label")
            }
            .onFailure { error ->
                logFailure(option, label, error)
            }
            .isSuccess

    private fun logApplied(
        option: CorePatchOption,
        entry: String,
    ) {
        val marker = applied.computeIfAbsent(option) { AtomicBoolean(false) }
        if (marker.compareAndSet(false, true)) {
            OEnhanceLog.i("Core Patch 已生效：option=$option, entry=$entry")
        }
    }

    private fun logFailure(
        option: CorePatchOption,
        entry: String,
        error: Throwable,
    ) {
        reportInstallFailure("$option:$entry", error)
        val key = "$option:$entry:${error.javaClass.name}"
        val marker = failures.computeIfAbsent(key) { AtomicBoolean(false) }
        if (marker.compareAndSet(false, true)) {
            OEnhanceLog.w("Core Patch 失败并保持原生行为：option=$option, entry=$entry", error)
        }
    }

    private fun logInstallSummary(
        label: String,
        found: Int,
        installed: Int,
    ) {
        when {
            found == 0 -> OEnhanceLog.w("$label：未找到可 Hook 的系统入口")
            installed != found -> OEnhanceLog.w("$label：只安装 $installed/$found 个入口")
            else -> OEnhanceLog.i("$label：已安装 $installed 个系统入口")
        }
    }

    private fun loadOptionalClass(
        loader: ClassLoader,
        className: String,
    ): Class<*>? =
        runCatching { loader.loadClass(className) }
            .onFailure {
                OEnhanceLog.d { "Core Patch 当前系统不存在类：$className" }
            }
            .getOrNull()

    private fun methodsNamed(
        type: Class<*>,
        name: String,
    ): List<Method> =
        type.declaredMethods.filter { method -> method.name == name }

    override fun restoreNativeState() {
        OEnhanceLog.i("核心破解共享用户 Hook 已恢复原生签名行为")
    }
}

private class SharedUserSignatureReconciler private constructor(
    private val signingDetailsClass: Class<*>,
    private val checkCapability: Method,
    private val mergeLineageWith: Method,
    private val mergeRuleIndex: Int?,
) {
    fun reconcile(
        sharedUser: Any,
        onChanged: () -> Unit,
    ): Boolean {
        if (isSystemSharedUser(sharedUser)) {
            return false
        }
        val current = signingDetailsOf(sharedUser) ?: return false
        val memberSignatures =
            packageSettings(sharedUser)
                .mapNotNull(::signingDetailsOf)
        if (memberSignatures.isEmpty()) {
            return false
        }
        val compatible =
            CorePatchSignatureChecks.withNativeCapabilityChecks {
                memberSignatures.any { member ->
                    capabilityMatches(member, current) ||
                        capabilityMatches(current, member)
                }
            }
        if (compatible) {
            return false
        }
        var merged = memberSignatures.first()
        memberSignatures.drop(1).forEach { member ->
            merged = merge(merged, member) ?: merged
        }
        if (merged === current) {
            return false
        }
        val signatures =
            HostReflection.readField(sharedUser, "signatures")
                ?: return false
        if (
            !HostReflection.writeField(
                signatures,
                "mSigningDetails",
                merged,
            )
        ) {
            return false
        }
        onChanged()
        return true
    }

    private fun capabilityMatches(
        first: Any,
        second: Any,
    ): Boolean =
        runCatching {
                HostReflection.invoke(
                    first,
                    checkCapability,
                    second,
                    0,
                ) as? Boolean == true
            }
            .getOrDefault(false)

    private fun merge(
        first: Any,
        second: Any,
    ): Any? =
        runCatching {
                if (mergeRuleIndex == null) {
                    HostReflection.invoke(first, mergeLineageWith, second)
                } else {
                    HostReflection.invoke(
                        first,
                        mergeLineageWith,
                        second,
                        2,
                    )
                }
            }
            .getOrNull()

    private fun isSystemSharedUser(sharedUser: Any): Boolean {
        val flags =
            HostReflection.readField(sharedUser, "uidFlags") as? Int
                ?: HostReflection.readField(sharedUser, "mPkgFlags") as? Int
                ?: return false
        return flags and SYSTEM_APP_FLAG != 0
    }

    private fun signingDetailsOf(owner: Any): Any? {
        val signatures =
            HostReflection.readField(owner, "signatures")
                ?: return null
        return HostReflection.readField(signatures, "mSigningDetails")
            ?.takeIf(signingDetailsClass::isInstance)
    }

    private fun packageSettings(sharedUser: Any): List<Any> {
        val packages =
            HostReflection.readField(sharedUser, "mPackages")
                ?: HostReflection.readField(sharedUser, "packages")
                ?: return emptyList()
        val storage = packages.javaClass.declaredFields
            .firstOrNull { field -> field.name == "mStorage" }
            ?.let { field ->
                runCatching {
                        field.isAccessible = true
                        field.get(packages)
                    }
                    .getOrNull()
            } ?: packages
        return valuesOf(storage)
    }

    private fun valuesOf(storage: Any): List<Any> {
        (storage as? Map<*, *>)?.let { values ->
            return values.values.filterNotNull()
        }
        (storage as? Iterable<*>)?.let { values ->
            return values.filterNotNull()
        }
        val sizeMethod =
            HostReflection.findMethod(
                storage.javaClass,
                "size",
                parameterCount = 0,
            ) ?: return emptyList()
        val valueAtMethod =
            HostReflection.findMethod(
                storage.javaClass,
                "valueAt",
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType
            } ?: return emptyList()
        val size =
            runCatching {
                    HostReflection.invoke(storage, sizeMethod) as? Int
                }
                .getOrNull() ?: return emptyList()
        return (0 until size).mapNotNull { index ->
            runCatching {
                    HostReflection.invoke(storage, valueAtMethod, index)
                }
                .getOrNull()
        }
    }

    companion object {
        private const val SYSTEM_APP_FLAG = 0x00000001
        private const val MERGE_RESTRICTED_CAPABILITY = 2

        fun create(loader: ClassLoader): SharedUserSignatureReconciler? {
            val signingClass =
                runCatching {
                        loader.loadClass("android.content.pm.SigningDetails")
                    }
                    .getOrNull() ?: return null
            val checkCapability =
                signingClass.declaredMethods.firstOrNull { method ->
                    method.name == "checkCapability" &&
                        method.returnType == Boolean::class.javaPrimitiveType &&
                        method.parameterCount == 2 &&
                        method.parameterTypes[0] == signingClass &&
                        method.parameterTypes[1] == Int::class.javaPrimitiveType
                } ?: return null
            checkCapability.isAccessible = true
            val mergeMethods =
                signingClass.declaredMethods.filter { method ->
                    method.name == "mergeLineageWith" &&
                        method.returnType == signingClass &&
                        method.parameterTypes.firstOrNull() == signingClass
                }
            val twoArgumentMerge =
                mergeMethods.firstOrNull { method ->
                    method.parameterCount == 2 &&
                        method.parameterTypes[1] == Int::class.javaPrimitiveType
                }
            val oneArgumentMerge =
                mergeMethods.firstOrNull { method ->
                    method.parameterCount == 1
                }
            val mergeMethod = twoArgumentMerge ?: oneArgumentMerge ?: return null
            mergeMethod.isAccessible = true
            return SharedUserSignatureReconciler(
                signingDetailsClass = signingClass,
                checkCapability = checkCapability,
                mergeLineageWith = mergeMethod,
                mergeRuleIndex =
                    if (twoArgumentMerge != null) {
                        MERGE_RESTRICTED_CAPABILITY
                    } else {
                        null
                    },
            )
        }
    }
}

private class MutableStaticBoolean private constructor(
    private val unsafe: Any,
    private val fieldBase: Any?,
    private val fieldOffset: Long,
    private val getBoolean: Method,
    private val putBoolean: Method,
) {
    fun get(): Boolean =
        getBoolean.invoke(unsafe, fieldBase, fieldOffset) as Boolean

    fun set(value: Boolean) {
        putBoolean.invoke(unsafe, fieldBase, fieldOffset, value)
    }

    companion object {
        fun create(field: Field): MutableStaticBoolean? =
            runCatching {
                field.isAccessible = true
                val unsafeClass = Class.forName("sun.misc.Unsafe")
                val unsafe =
                    requireNotNull(
                        unsafeClass.getDeclaredField("theUnsafe").let { instanceField ->
                            instanceField.isAccessible = true
                            instanceField.get(null)
                        },
                    )
                val fieldOffsetMethod =
                    Field::class.java.getDeclaredMethod("getOffset").also {
                        it.isAccessible = true
                    }
                val getBoolean =
                    unsafeClass.getMethod(
                        "getBoolean",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                    )
                val putBoolean =
                    unsafeClass.getMethod(
                        "putBoolean",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Boolean::class.javaPrimitiveType,
                    )
                MutableStaticBoolean(
                    unsafe = unsafe,
                    fieldBase = field.declaringClass,
                    fieldOffset =
                        (fieldOffsetMethod.invoke(field) as Number).toLong(),
                    getBoolean = getBoolean,
                    putBoolean = putBoolean,
                )
            }
                .getOrNull()
    }
}
