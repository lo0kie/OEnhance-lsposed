package com.lookie.oenhance.inject.feature.corepatch

import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.inject.HookRuntime
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.OEnhanceHooker
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.security.MessageDigest
import java.security.cert.Certificate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import com.lookie.oenhance.inject.FeatureSpec

internal class CorePatchSystemServerHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.CORE_PATCH)
    private val applied = ConcurrentHashMap<CorePatchOption, AtomicBoolean>()
    private val failures = ConcurrentHashMap<String, AtomicBoolean>()
    private val permissionSignatureReentry = ThreadLocal<Boolean>()
    private val keySetBypass = ThreadLocal<Boolean>()
    private val signingSupport by lazy {
        CorePatchSigningSupport(
            hostLoader = hostLoader,
            isEnabled = ::isEnabled,
            logApplied = ::logApplied,
            logFailure = ::logFailure,
        )
    }

    override fun onHookHost() {
        val loader = hostLoader
        installDowngradeBypass(loader)
        installMinSdkBypass(loader)
        installSignatureVerificationBypass(loader)
        installResourceTableBypass(loader)
        installSignatureCompatibilityBypass(loader)
        installHiddenApiBypass(loader)
        installVerificationAgentBypass(loader)
        installDeveloperVerificationBypass(loader)
        installPreviousSignaturePermissionBypass(loader)
    }

    private fun installDowngradeBypass(loader: ClassLoader) {
        val type =
            loadOptionalClass(loader, PACKAGE_MANAGER_SERVICE_UTILS)
                ?: return
        val methods =
            methodsNamed(type, "checkDowngrade").filter { method ->
                method.returnType == Void.TYPE &&
                    method.parameterTypes.lastOrNull()?.name == PACKAGE_INFO_LITE
            }
        val installed =
            installVoidReturn(
                methods = methods,
                option = CorePatchOption.ALLOW_DOWNGRADE,
                label = "PackageManagerServiceUtils.checkDowngrade",
            )
        logInstallSummary(
            "允许降级安装",
            methods.size,
            installed,
        )
    }

    private fun installMinSdkBypass(loader: ClassLoader) {
        var found = 0
        var installed = 0
        LEGACY_MIN_SDK_CLASSES.forEach { className ->
            val type = loadOptionalClass(loader, className) ?: return@forEach
            val methods =
                methodsNamed(type, "computeMinSdkVersion").filter { method ->
                    method.parameterTypes.size >= 3 &&
                        method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                        method.parameterTypes[1] == String::class.java &&
                        method.parameterTypes[2] == Int::class.javaPrimitiveType
                }
            methods.forEach { method ->
                found += 1
                if (
                    installHook(
                        option = CorePatchOption.BYPASS_MIN_SDK,
                        label = "$className.computeMinSdkVersion",
                    ) {
                        hookMethod(method).intercept { param ->
                            if (!isEnabled(CorePatchOption.BYPASS_MIN_SDK)) {
                                return@intercept param.callOriginal()
                            }
                            val requestedSdk = param.args.getOrNull(0) as? Int
                            val requestedCodename = param.args.getOrNull(1) as? String
                            val platformSdk = param.args.getOrNull(2) as? Int
                            if (
                                requestedSdk != null &&
                                    platformSdk != null &&
                                    requestedCodename == null &&
                                    requestedSdk > platformSdk
                            ) {
                                param.args[0] = platformSdk
                                logApplied(
                                    CorePatchOption.BYPASS_MIN_SDK,
                                    "computeMinSdkVersion($requestedSdk -> $platformSdk)",
                                )
                            }
                            param.callOriginal()
                        }
                    }
                ) {
                    installed += 1
                }
            }
        }
        logInstallSummary("绕过最低 SDK 限制", found, installed)
    }

    private fun installSignatureVerificationBypass(loader: ClassLoader) {
        var found = 0
        var installed = 0
        val option = CorePatchOption.BYPASS_SIGNATURE_VERIFICATION

        loadOptionalClass(loader, PACKAGE_MANAGER_SERVICE_UTILS)?.let { type ->
            val methods =
                methodsNamed(type, "verifySignatures").filter { method ->
                    method.returnType == Boolean::class.javaPrimitiveType
                }
            found += methods.size
            installed +=
                installBooleanReturn(
                    methods,
                    option,
                    false,
                    "PackageManagerServiceUtils.verifySignatures",
                )
        }

        loadOptionalClass(loader, "com.android.server.pm.ScanPackageUtils")?.let { type ->
            val methods =
                methodsNamed(type, "assertMinSignatureSchemeIsValid")
            found += methods.size
            installed +=
                installVoidReturn(
                    methods,
                    option,
                    "ScanPackageUtils.assertMinSignatureSchemeIsValid",
                )
        }

        loadOptionalClass(loader, "android.util.apk.ApkSigningBlockUtils")?.let { type ->
            methodsNamed(type, "parseVerityDigestAndVerifySourceLength").forEach { method ->
                found += 1
                if (
                    installHook(option, "ApkSigningBlockUtils.parseVerityDigest") {
                        hookMethod(method).intercept { param ->
                            if (!isEnabled(option)) {
                                return@intercept param.callOriginal()
                            }
                            val digest =
                                param.args.firstOrNull { it is ByteArray } as? ByteArray
                            if (digest == null || digest.size < DIGEST_LENGTH_BYTES) {
                                return@intercept param.callOriginal()
                            }
                            logApplied(option, "parseVerityDigestAndVerifySourceLength")
                            digest.copyOfRange(0, DIGEST_LENGTH_BYTES)
                        }
                    }
                ) {
                    installed += 1
                }
            }
            val integrityMethods =
                methodsNamed(type, "verifyIntegrityForVerityBasedAlgorithm")
            found += integrityMethods.size
            installed +=
                installVoidReturn(
                    integrityMethods,
                    option,
                    "ApkSigningBlockUtils.verifyIntegrityForVerityBasedAlgorithm",
                )
        }

        loadOptionalClass(loader, "android.util.apk.ApkSignatureVerifier")?.let { type ->
            methodsNamed(type, "getMinimumSignatureSchemeVersionForTargetSdk")
                .filter { method ->
                    method.returnType == Int::class.javaPrimitiveType
                }
                .forEach { method ->
                    found += 1
                    if (
                        installHook(option, "ApkSignatureVerifier.getMinimumSignatureSchemeVersionForTargetSdk") {
                            hookMethod(method).intercept { param ->
                                if (!isEnabled(option)) {
                                    return@intercept param.callOriginal()
                                }
                                logApplied(
                                    option,
                                    "getMinimumSignatureSchemeVersionForTargetSdk",
                                )
                                0
                            }
                        }
                    ) {
                        installed += 1
                    }
                }

            methodsNamed(type, "verifyV1Signature").forEach { method ->
                found += 1
                if (installV1VerificationHook(method)) {
                    installed += 1
                }
            }
        }

        loadOptionalClass(loader, "android.util.jar.StrictJarVerifier")?.let { type ->
            val methods =
                methodsNamed(type, "verifyMessageDigest").filter { method ->
                    method.returnType == Boolean::class.javaPrimitiveType
                } +
                    methodsNamed(type, "verify").filter { method ->
                        method.returnType == Boolean::class.javaPrimitiveType
                    }
            found += methods.size
            installed +=
                installBooleanReturn(
                    methods,
                    option,
                    true,
                    "StrictJarVerifier.verify",
                )

            val constructor =
                type.declaredConstructors.firstOrNull { candidate ->
                    candidate.parameterCount == 4 &&
                        candidate.parameterTypes[3] ==
                        Boolean::class.javaPrimitiveType &&
                        Map::class.java.isAssignableFrom(
                            candidate.parameterTypes[2],
                        )
                }
            if (constructor == null) {
                logFailure(
                    option,
                    "StrictJarVerifier.constructor",
                    IllegalStateException("无法定位签名回滚保护入口"),
                )
            } else {
                found += 1
                if (
                    installHook(
                        option,
                        "StrictJarVerifier.constructor",
                    ) {
                        hookConstructor(constructor).intercept { param ->
                            val bypass = isEnabled(option)
                            if (bypass) {
                                param.args[3] = false
                                logApplied(
                                    option,
                                    "signatureSchemeRollbackProtectionsEnforced",
                                )
                            }
                            param.callOriginal()
                        }
                    }
                ) {
                    installed += 1
                }
            }

            val verifyBytes =
                HostReflection.findMethod(
                    type,
                    "verifyBytes",
                    parameterCount = 2,
                ) { method ->
                    method.returnType.isArray &&
                        method.parameterTypes[0] == ByteArray::class.java &&
                        method.parameterTypes[1] == ByteArray::class.java
                }
            if (verifyBytes != null) {
                found += 1
                val recovery =
                    StrictJarCertificateRecovery.create(loader)
                if (recovery == null) {
                    logFailure(
                        CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                        "StrictJarVerifier.verifyBytes",
                        IllegalStateException("无法读取待恢复的 PKCS#7 证书链"),
                    )
                } else if (
                    installHook(
                        CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                        "StrictJarVerifier.verifyBytes",
                    ) {
                        hookMethod(verifyBytes).intercept { param ->
                            val recover =
                                isEnabled(
                                    CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                                ) &&
                                    !isEnabled(
                                        CorePatchOption.USE_PREVIOUS_SIGNATURES,
                                    )
                            val blockBytes =
                                param.args.getOrNull(0) as? ByteArray
                            if (!recover || blockBytes == null) {
                                return@intercept param.callOriginal()
                            }
                            try {
                                val original = param.callOriginal()
                                val certificates =
                                    recovery.recover(blockBytes)
                                        ?: return@intercept original
                                logApplied(
                                    CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                                    "StrictJarVerifier.verifyBytes",
                                )
                                certificates
                            } catch (error: Throwable) {
                                val certificates =
                                    recovery.recover(blockBytes)
                                        ?: throw error
                                logApplied(
                                    CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                                    "StrictJarVerifier.verifyBytes",
                                )
                                certificates
                            }
                        }
                    }
                ) {
                    installed += 1
                }
            }
        }

        val digestIsEqual =
            HostReflection.findMethod(
                MessageDigest::class.java,
                "isEqual",
                parameterCount = 2,
            ) { method ->
                method.returnType == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes[0] == ByteArray::class.java &&
                    method.parameterTypes[1] == ByteArray::class.java
            }
        if (digestIsEqual != null) {
            found += 1
            if (installHook(option, "MessageDigest.isEqual") {
                    hookMethod(digestIsEqual).intercept { param ->
                        if (!isEnabled(option) || !isPackageInstallCaller()) {
                            return@intercept param.callOriginal()
                        }
                        logApplied(option, "MessageDigest.isEqual")
                        true
                    }
                }
            ) {
                installed += 1
            }
        }

        logInstallSummary("禁用 APK 签名验证", found, installed)
    }

    private fun installV1VerificationHook(method: Method): Boolean =
        installHook(
            CorePatchOption.BYPASS_SIGNATURE_VERIFICATION,
            "ApkSignatureVerifier.verifyV1Signature",
        ) {
            hookMethod(method).intercept { param ->
                val option = CorePatchOption.BYPASS_SIGNATURE_VERIFICATION
                if (!isEnabled(option)) {
                    return@intercept param.callOriginal()
                }
                try {
                    val result = param.callOriginal()
                    if (!isNoCertificateParseError(result)) {
                        return@intercept result
                    }
                    val replacement = signingSupport.buildV1RecoveryResult(method, param.args)
                    if (replacement == null) {
                        logFailure(
                            option,
                            "verifyV1Signature:return",
                            IllegalStateException("无法构造签名恢复结果"),
                        )
                        result
                    } else {
                        logApplied(option, "verifyV1Signature(ParseResult)")
                        replacement
                    }
                } catch (error: Throwable) {
                    if (
                        errorCode(error) != INSTALL_PARSE_FAILED_NO_CERTIFICATES
                    ) {
                        throw error
                    }
                    val replacement = signingSupport.buildV1RecoveryResult(method, param.args)
                    if (replacement == null) {
                        logFailure(option, "verifyV1Signature:throw", error)
                        throw error
                    }
                    logApplied(option, "verifyV1Signature(exception)")
                    replacement
                }
            }
        }

    private fun installResourceTableBypass(loader: ClassLoader) {
        val option = CorePatchOption.BYPASS_RESOURCE_ARSC_RESTRICTIONS
        val type =
            loadOptionalClass(loader, "android.content.res.AssetManager")
                ?: return
        val methods =
            methodsNamed(type, "containsAllocatedTable").filter { method ->
                method.parameterCount == 0 &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        val installed =
            installBooleanReturn(
                methods,
                option,
                false,
                "AssetManager.containsAllocatedTable",
            )
        logInstallSummary("绕过 resources.arsc 限制", methods.size, installed)
    }

    private fun installSignatureCompatibilityBypass(loader: ClassLoader) {
        val type =
            loadOptionalClass(loader, "android.content.pm.SigningDetails")
                ?: return
        val mismatchOption = CorePatchOption.ALLOW_SIGNATURE_MISMATCH
        val compatibilityMethods =
            listOf("checkCapability", "checkCapabilityRecover").flatMap { name ->
                methodsNamed(type, name).filter { method ->
                    method.parameterCount == 2 &&
                        method.parameterTypes[0] == type &&
                        method.parameterTypes[1] == Int::class.javaPrimitiveType &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
            }
        var installed = 0
        compatibilityMethods.forEach { method ->
            if (
                installHook(mismatchOption, "SigningDetails.${method.name}") {
                    hookMethod(method).intercept { param ->
                        if (CorePatchSignatureChecks.isSuppressed()) {
                            return@intercept param.callOriginal()
                        }
                        if (!isEnabled(mismatchOption)) {
                            return@intercept param.callOriginal()
                        }
                        val capabilityFlags = param.args.getOrNull(1) as? Int
                        if (
                            capabilityFlags == null ||
                                capabilityFlags and
                                    (
                                        CAPABILITY_PERMISSION or
                                            CAPABILITY_AUTH or
                                            CAPABILITY_SHARED_USER_ID
                                    ) != 0
                        ) {
                            return@intercept param.callOriginal()
                        }
                        logApplied(mismatchOption, method.name)
                        true
                    }
                }
            ) {
                installed += 1
            }
        }

        val exactMethods =
            methodsNamed(type, "signaturesMatchExactly").filter { method ->
                method.parameterCount == 1 &&
                    method.parameterTypes[0] == type &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        installed +=
            installBooleanReturn(
                exactMethods,
                CorePatchOption.BYPASS_EXACT_SIGNATURE_MATCH,
                true,
                "SigningDetails.signaturesMatchExactly",
            )

        val keySetType =
            loadOptionalClass(
                loader,
                "com.android.server.pm.KeySetManagerService",
            )
        val shouldCheckKeySetMethods =
            keySetType
                ?.let { type ->
                    methodsNamed(type, "shouldCheckUpgradeKeySetLocked").filter { method ->
                        method.returnType == Boolean::class.javaPrimitiveType
                    }
                }.orEmpty()
        val checkKeySetMethods =
            keySetType
                ?.let { type ->
                    methodsNamed(type, "checkUpgradeKeySetLocked").filter { method ->
                        method.returnType == Boolean::class.javaPrimitiveType
                    }
                }.orEmpty()
        shouldCheckKeySetMethods.forEach { method ->
            if (
                installHook(
                    mismatchOption,
                    "KeySetManagerService.shouldCheckUpgradeKeySetLocked",
                ) {
                    hookMethod(method).intercept { param ->
                        val bypass =
                            isEnabled(mismatchOption) &&
                                isPackageInstallCaller()
                        keySetBypass.set(bypass)
                        if (!bypass) {
                            keySetBypass.remove()
                            return@intercept param.callOriginal()
                        }
                        logApplied(
                            mismatchOption,
                            "KeySetManagerService.shouldCheckUpgradeKeySetLocked",
                        )
                        true
                    }
                }
            ) {
                installed += 1
            }
        }
        checkKeySetMethods.forEach { method ->
            if (
                installHook(
                    mismatchOption,
                    "KeySetManagerService.checkUpgradeKeySetLocked",
                ) {
                    hookMethod(method).intercept { param ->
                        val shouldBypass = keySetBypass.get() == true
                        keySetBypass.remove()
                        if (!isEnabled(mismatchOption)) {
                            return@intercept param.callOriginal()
                        }
                        if (!shouldBypass && !isPackageInstallCaller()) {
                            return@intercept param.callOriginal()
                        }
                        logApplied(
                            mismatchOption,
                            "KeySetManagerService.checkUpgradeKeySetLocked",
                        )
                        true
                    }
                }
            ) {
                installed += 1
            }
        }
        logInstallSummary(
            "签名兼容与唯一匹配",
            compatibilityMethods.size +
                exactMethods.size +
                shouldCheckKeySetMethods.size +
                checkKeySetMethods.size,
            installed,
        )
    }

    private fun installHiddenApiBypass(loader: ClassLoader) {
        val option = CorePatchOption.ALLOW_SYSTEM_APP_HIDDEN_APIS
        val type =
            loadOptionalClass(loader, "android.content.pm.ApplicationInfo")
                ?: return
        val methods =
            methodsNamed(type, "isPackageWhitelistedForHiddenApis").filter { method ->
                method.parameterCount == 0 &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        var installed = 0
        methods.forEach { method ->
            if (
                installHook(option, "ApplicationInfo.isPackageWhitelistedForHiddenApis") {
                    hookMethod(method).intercept { param ->
                        if (!isEnabled(option)) {
                            return@intercept param.callOriginal()
                        }
                        val applicationInfo =
                            param.instanceOrNull<Any>()
                                ?: return@intercept param.callOriginal()
                        val flags =
                            HostReflection.readField(
                                applicationInfo,
                                "flags",
                            ) as? Int
                                ?: return@intercept param.callOriginal()
                        if (
                            flags and SYSTEM_APPLICATION_FLAGS == 0
                        ) {
                            return@intercept param.callOriginal()
                        }
                        logApplied(option, "isPackageWhitelistedForHiddenApis")
                        true
                    }
                }
            ) {
                installed += 1
            }
        }
        logInstallSummary("系统应用隐藏 API", methods.size, installed)
    }

    private fun installVerificationAgentBypass(loader: ClassLoader) {
        val option = CorePatchOption.DISABLE_VERIFICATION_AGENT
        var found = 0
        var installed = 0

        loadOptionalClass(loader, "com.android.server.pm.VerifyingSession")?.let { type ->
            val installFlagsField =
                HostReflection.findField(type, "mInstallFlags")
            val startVerifyMethods = methodsNamed(type, "handleStartVerify")
            found += startVerifyMethods.size
            if (installFlagsField != null) {
                startVerifyMethods.forEach { method ->
                    if (
                        installHook(option, "VerifyingSession.handleStartVerify") {
                            hookMethod(method).intercept { param ->
                                if (isEnabled(option)) {
                                    val session = param.instanceOrNull<Any>()
                                    val flags =
                                        session?.let(installFlagsField::getInt)
                                    if (session != null && flags != null) {
                                        installFlagsField.setInt(
                                            session,
                                            flags or INSTALL_DISABLE_VERIFICATION,
                                        )
                                        logApplied(
                                            option,
                                            "handleStartVerify",
                                        )
                                    }
                                }
                                param.callOriginal()
                            }
                        }
                    ) {
                        installed += 1
                    }
                }
            } else {
                OEnhanceLog.w(
                    "VerifyingSession.mInstallFlags 不存在，禁用安装验证代理的启动验证入口未安装",
                )
            }

            val adbVerificationMethods =
                methodsNamed(type, "isAdbVerificationEnabled").filter { method ->
                    method.parameterCount == 0 &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
            found += adbVerificationMethods.size
            installed +=
                installBooleanReturn(
                    adbVerificationMethods,
                    option,
                    false,
                    "VerifyingSession.isAdbVerificationEnabled",
                )
        }

        listOf(
            "com.android.server.pm.PackageManagerService",
            "com.android.server.pm.VerificationParams",
        ).forEach { className ->
            val type = loadOptionalClass(loader, className) ?: return@forEach
            val methods =
                methodsNamed(type, "isVerificationEnabled").filter { method ->
                    method.returnType == Boolean::class.javaPrimitiveType
                }
            found += methods.size
            installed +=
                installBooleanReturn(
                    methods,
                    option,
                    false,
                    "$className.isVerificationEnabled",
                )
        }
        logInstallSummary("禁用安装验证代理", found, installed)
    }

    private fun installDeveloperVerificationBypass(loader: ClassLoader) {
        val option = CorePatchOption.DISABLE_DEVELOPER_VERIFICATION
        val type =
            loadOptionalClass(
                loader,
                "com.android.server.pm.PackageInstallerSession",
            ) ?: return
        val methods =
            methodsNamed(type, "shouldUseVerificationService").filter { method ->
                method.parameterCount == 0 &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        type.declaredMethods
            .filter { method ->
                method.name == "startDeveloperVerificationSession"
            }
            .forEach { method ->
                HookRuntime.deoptimize(method)
            }
        val installed =
            installBooleanReturn(
                methods,
                option,
                false,
                "PackageInstallerSession.shouldUseVerificationService",
            )
        logInstallSummary("禁用 Android 开发者验证", methods.size, installed)
    }

    private fun installPreviousSignaturePermissionBypass(loader: ClassLoader) {
        val type =
            loadOptionalClass(loader, "com.android.server.pm.InstallPackageHelper")
                ?: return
        val methods =
            methodsNamed(type, "doesSignatureMatchForPermissions").filter { method ->
                method.returnType == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes.size >= 3 &&
                    method.parameterTypes[0] == String::class.java
            }
        var installed = 0
        methods.forEach { method ->
            val parsedPackageType = method.parameterTypes[1]
            val packageNameMethod =
                HostReflection.findMethod(
                    parsedPackageType,
                    "getPackageName",
                    parameterCount = 0,
                )
            if (
                packageNameMethod == null ||
                    packageNameMethod.returnType != String::class.java
            ) {
                logFailure(
                    CorePatchOption.USE_PREVIOUS_SIGNATURES,
                    "InstallPackageHelper.doesSignatureMatchForPermissions:getPackageName",
                    IllegalStateException("解析包缺少 getPackageName()"),
                )
                return@forEach
            }
            if (
                installHook(
                    CorePatchOption.USE_PREVIOUS_SIGNATURES,
                    "InstallPackageHelper.doesSignatureMatchForPermissions",
                ) {
                    hookMethod(method).intercept { param ->
                        val nextOption = CorePatchOption.USE_PREVIOUS_SIGNATURES
                        if (
                            permissionSignatureReentry.get() == true ||
                                !isEnabled(CorePatchOption.ALLOW_SIGNATURE_MISMATCH) ||
                                !isEnabled(nextOption)
                        ) {
                            return@intercept param.callOriginal()
                        }
                        val originalResult = param.callOriginal() as? Boolean
                        if (originalResult != false) {
                            return@intercept originalResult
                        }
                        val sourcePackageName = param.args.getOrNull(0) as? String
                        val parsedPackage = param.args.getOrNull(1)
                        if (sourcePackageName == null || parsedPackage == null) {
                            return@intercept false
                        }
                        val packageName =
                            runCatching {
                                    HostReflection.invoke(
                                        parsedPackage,
                                        packageNameMethod,
                                    ) as? String
                                }
                                .getOrNull()
                                ?: return@intercept false
                        if (packageName == sourcePackageName) {
                            logApplied(nextOption, "same-package permissions")
                            return@intercept true
                        }
                        val helper = param.instanceOrNull<Any>()
                            ?: return@intercept false
                        val installedPackage =
                            findInstalledParsedPackage(helper, packageName)
                                ?: return@intercept false
                        if (!parsedPackageType.isInstance(installedPackage)) {
                            return@intercept false
                        }
                        val previousParsedPackage = param.args[1]
                        permissionSignatureReentry.set(true)
                        val matchesInstalled =
                            try {
                                param.args[1] = installedPackage
                                param.callOriginal() as? Boolean == true
                            } catch (error: Throwable) {
                                logFailure(
                                    nextOption,
                                    "installed-package permission signature",
                                    error,
                                )
                                false
                            } finally {
                                param.args[1] = previousParsedPackage
                                permissionSignatureReentry.remove()
                            }
                        if (matchesInstalled) {
                            logApplied(nextOption, "installed-package permissions")
                        }
                        matchesInstalled
                    }
                }
            ) {
                installed += 1
            }
        }
        logInstallSummary(
            "沿用已安装应用签名授予权限",
            methods.size,
            installed,
        )
    }

    private fun findInstalledParsedPackage(
        helper: Any,
        packageName: String,
    ): Any? =
        runCatching {
            val packageManager =
                HostReflection.readField(helper, "mPm")
                    ?: return@runCatching null
            val snapshot =
                HostReflection.findMethod(
                    packageManager.javaClass,
                    "snapshotComputer",
                    parameterCount = 0,
                )?.let { method ->
                    HostReflection.invoke(packageManager, method)
                } ?: return@runCatching null
            val state =
                HostReflection.findMethod(
                    snapshot.javaClass,
                    "getPackageStateInternal",
                    parameterCount = 1,
                ) { method ->
                    method.parameterTypes[0] == String::class.java
                }?.let { method ->
                    HostReflection.invoke(snapshot, method, packageName)
                } ?: return@runCatching null
            HostReflection.findMethod(
                state.javaClass,
                "getAndroidPackage",
                parameterCount = 0,
            )?.let { method ->
                HostReflection.invoke(state, method)
            }
        }
            .onFailure { error ->
                logFailure(
                    CorePatchOption.USE_PREVIOUS_SIGNATURES,
                    "lookup installed parsed package",
                    error,
                )
            }
            .getOrNull()

    private fun installBooleanReturn(
        methods: List<Method>,
        option: CorePatchOption,
        value: Boolean,
        label: String,
    ): Int =
        methods.count { method ->
            installHook(option, label) {
                hookMethod(method).intercept { param ->
                    if (!isEnabled(option)) {
                        return@intercept param.callOriginal()
                    }
                    logApplied(option, label)
                    value
                }
            }
        }

    private fun installVoidReturn(
        methods: List<Method>,
        option: CorePatchOption,
        label: String,
    ): Int =
        methods.count { method ->
            installHook(option, label) {
                hookMethod(method).intercept { param ->
                    if (!isEnabled(option)) {
                        return@intercept param.callOriginal()
                    }
                    logApplied(option, label)
                    null
                }
            }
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

    private fun isEnabled(option: CorePatchOption): Boolean =
        try {
            session.isCorePatchEnabled(option)
        } catch (error: Throwable) {
            logFailure(option, "读取开关", error)
            false
        }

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

    private fun isNoCertificateParseError(value: Any?): Boolean =
        value != null && parseErrorCode(value) == INSTALL_PARSE_FAILED_NO_CERTIFICATES

    private fun parseErrorCode(value: Any): Int? =
        runCatching {
                val isError =
                    HostReflection.findMethod(
                        value.javaClass,
                        "isError",
                        parameterCount = 0,
                    )?.let { method ->
                        HostReflection.invoke(value, method) as? Boolean
                    } ?: return@runCatching null
                if (!isError) return@runCatching null
                HostReflection.findMethod(
                    value.javaClass,
                    "getErrorCode",
                    parameterCount = 0,
                )?.let { method ->
                    HostReflection.invoke(value, method) as? Int
                }
            }
            .getOrNull()

    private fun errorCode(error: Throwable): Int? {
        var current: Throwable? = error
        repeat(ERROR_CAUSE_DEPTH) {
            val candidate = current ?: return null
            val field =
                HostReflection.findField(candidate.javaClass, "error")
            if (field != null && field.type == Int::class.javaPrimitiveType) {
                val value =
                    runCatching { field.getInt(candidate) }.getOrNull()
                if (value != null) return value
            }
            current = candidate.cause
        }
        return null
    }

    private fun isPackageInstallCaller(): Boolean =
        Thread.currentThread().stackTrace.any { frame ->
            frame.methodName in PACKAGE_INSTALL_CALLERS
        }

    override fun restoreNativeState() {
        OEnhanceLog.i("核心破解系统框架 Hook 已恢复原生校验行为")
    }

    private companion object {
        const val PACKAGE_MANAGER_SERVICE_UTILS =
            "com.android.server.pm.PackageManagerServiceUtils"
        const val PACKAGE_INFO_LITE = "android.content.pm.PackageInfoLite"
        const val INSTALL_DISABLE_VERIFICATION = 0x00080000
        const val INSTALL_PARSE_FAILED_NO_CERTIFICATES = -103
        const val DIGEST_LENGTH_BYTES = 32
        const val CAPABILITY_SHARED_USER_ID = 2
        const val CAPABILITY_PERMISSION = 4
        const val CAPABILITY_AUTH = 16
        const val ERROR_CAUSE_DEPTH = 4
        const val SYSTEM_APPLICATION_FLAGS = 0x00000001 or 0x00000080
        val PACKAGE_INSTALL_CALLERS =
            setOf(
                "installPackageLI",
                "preparePackageLI",
                "preparePackage",
                "reconcileInstallPackages",
            )
        val LEGACY_MIN_SDK_CLASSES =
            listOf(
                "android.content.pm.parsing.FrameworkParsingPackageUtils",
                "android.content.pm.parsing.ParsingPackageUtils",
                "android.content.pm.PackageParser",
            )
    }
}
