package com.lookie.oenhance.inject.feature.corepatch

import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.inject.HostReflection
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.security.cert.Certificate

internal class CorePatchSigningSupport(
    private val hostLoader: ClassLoader,
    private val isEnabled: (CorePatchOption) -> Boolean,
    private val logApplied: (CorePatchOption, String) -> Unit,
    private val logFailure: (CorePatchOption, String, Throwable) -> Unit,
) {
    fun buildV1RecoveryResult(
        method: Method,
        args: Array<Any?>,
    ): Any? =
        runCatching {
                val signingDetails = createV1RecoverySigningDetails(method, args)
                val signingValue = wrapSigningDetailsIfNeeded(signingDetails)
                val returnType = method.returnType
                when {
                    returnType.name.contains("ParseResult") -> {
                        val inputIndex =
                            method.parameterTypes.indexOfFirst { type ->
                                type.name == PARSING_INPUT_CLASS
                            }
                        val input =
                            args.getOrNull(inputIndex)
                                ?: args.firstOrNull { arg ->
                                    arg != null &&
                                        arg.javaClass.name.contains("ParseInput")
                                }
                                ?: return@runCatching null
                        val resetMethod =
                            HostReflection.findMethod(
                                input.javaClass,
                                "reset",
                                parameterCount = 0,
                            ) ?: return@runCatching null
                        val successMethod =
                            HostReflection.findMethod(
                                input.javaClass,
                                "success",
                                parameterCount = 1,
                            ) ?: return@runCatching null
                        resetMethod.invoke(input)
                        HostReflection.invoke(input, successMethod, signingValue)
                    }

                    returnType.name.endsWith("SigningDetailsWithDigests") ->
                        signingValue

                    returnType.name.endsWith("SigningDetails") ->
                        signingDetails

                    else -> null
                }
            }
            .getOrNull()

    fun createV1RecoverySigningDetails(
        method: Method,
        args: Array<Any?>,
    ): Any {
        if (
            isEnabled(CorePatchOption.BYPASS_SIGNATURE_VERIFICATION) &&
                isEnabled(CorePatchOption.USE_PREVIOUS_SIGNATURES)
        ) {
            loadPreviousSigningDetails(method, args)?.let { signingDetails ->
                logApplied(
                    CorePatchOption.USE_PREVIOUS_SIGNATURES,
                    "verifyV1Signature(installed signatures)",
                )
                return signingDetails
            }
        }
        return createFallbackSigningDetails()
    }

    fun loadPreviousSigningDetails(
        method: Method,
        args: Array<Any?>,
    ): Any? =
        runCatching {
            val apkPathIndex =
                method.parameterTypes.indexOfFirst { type ->
                    type == String::class.java
                }
            val apkPath = args.getOrNull(apkPathIndex) as? String
                ?: return@runCatching null
            val packageManager = obtainSystemPackageManager()
                ?: return@runCatching null
            val archiveInfo =
                HostReflection.findMethod(
                    packageManager.javaClass,
                    "getPackageArchiveInfo",
                    parameterCount = 2,
                ) { candidate ->
                    candidate.parameterTypes[0] == String::class.java &&
                        candidate.parameterTypes[1] == Int::class.javaPrimitiveType
                }?.let { candidate ->
                    HostReflection.invoke(packageManager, candidate, apkPath, 0)
                } ?: return@runCatching null
            val packageName =
                HostReflection.readField(archiveInfo, "packageName") as? String
                    ?: return@runCatching null
            val installedInfo =
                HostReflection.findMethod(
                    packageManager.javaClass,
                    "getPackageInfo",
                    parameterCount = 2,
                ) { candidate ->
                    candidate.parameterTypes[0] == String::class.java &&
                        candidate.parameterTypes[1] == Int::class.javaPrimitiveType
                }?.let { candidate ->
                    HostReflection.invoke(
                        packageManager,
                        candidate,
                        packageName,
                        PACKAGE_MANAGER_GET_SIGNING_CERTIFICATES,
                    )
                } ?: return@runCatching null
            val signingInfo =
                HostReflection.readField(installedInfo, "signingInfo")
                    ?: return@runCatching null
            val signatures =
                HostReflection.readField(
                    signingInfo,
                    "signingCertificateHistory",
                ) as? Array<*>
                    ?: HostReflection.readField(
                        signingInfo,
                        "apkContentsSigners",
                    ) as? Array<*>
                    ?: return@runCatching null
            createSigningDetailsFromSignatures(signatures)
        }
            .onFailure { error ->
                logFailure(
                    CorePatchOption.USE_PREVIOUS_SIGNATURES,
                    "读取已安装应用签名",
                    error,
                )
            }
            .getOrNull()

    fun obtainSystemPackageManager(): Any? {
        val activityThreadClass =
            runCatching {
                    hostLoader.loadClass("android.app.ActivityThread")
                }
                .getOrNull() ?: return null
        val currentApplication =
            runCatching {
                    HostReflection.findMethod(
                        activityThreadClass,
                        "currentApplication",
                        parameterCount = 0,
                    )?.invoke(null)
                }
                .getOrNull()
        val applicationPackageManager =
            currentApplication?.let { application ->
                runCatching {
                        HostReflection.findMethod(
                            application.javaClass,
                            "getPackageManager",
                            parameterCount = 0,
                        )?.let { method ->
                            HostReflection.invoke(application, method)
                        }
                    }
                    .getOrNull()
            }
        if (applicationPackageManager != null) {
            return applicationPackageManager
        }
        return runCatching {
                val currentThread =
                    HostReflection.findMethod(
                        activityThreadClass,
                        "currentActivityThread",
                        parameterCount = 0,
                    )?.invoke(null) ?: return@runCatching null
                val systemContext =
                    HostReflection.findMethod(
                        currentThread.javaClass,
                        "getSystemContext",
                        parameterCount = 0,
                    )?.let { method ->
                        HostReflection.invoke(currentThread, method)
                    } ?: return@runCatching null
                HostReflection.findMethod(
                    systemContext.javaClass,
                    "getPackageManager",
                    parameterCount = 0,
                )?.let { method ->
                    HostReflection.invoke(systemContext, method)
                }
            }
            .getOrNull()
    }

    fun createSigningDetailsFromSignatures(
        signatures: Array<*>,
    ): Any? {
        val loader = hostLoader
        val signingClass = loader.loadClass("android.content.pm.SigningDetails")
        val signatureClass = loader.loadClass("android.content.pm.Signature")
        val usableSignatures =
            signatures.filter { signature ->
                signature != null && signatureClass.isInstance(signature)
            }
        if (usableSignatures.isEmpty()) {
            return null
        }
        val signatureArray =
            java.lang.reflect.Array.newInstance(signatureClass, usableSignatures.size)
        usableSignatures.forEachIndexed { index, signature ->
            java.lang.reflect.Array.set(signatureArray, index, signature)
        }
        val constructor =
            signingClass.declaredConstructors.firstOrNull { candidate ->
                candidate.parameterCount == 2 &&
                    candidate.parameterTypes[0].componentType == signatureClass &&
                    candidate.parameterTypes[1] == Int::class.javaPrimitiveType
            } ?: return null
        constructor.isAccessible = true
        return constructor.newInstance(signatureArray, SIGNATURE_SCHEME_JAR)
    }

    fun createFallbackSigningDetails(): Any {
        val loader = hostLoader
        val signingClass = loader.loadClass("android.content.pm.SigningDetails")
        val signatureClass = loader.loadClass("android.content.pm.Signature")
        val signature =
            signatureClass
                .getConstructor(ByteArray::class.java)
                .newInstance(FALLBACK_SIGNATURE_BYTES)
        val signatureArray =
            java.lang.reflect.Array.newInstance(signatureClass, 1)
        java.lang.reflect.Array.set(signatureArray, 0, signature)
        val constructor =
            signingClass.declaredConstructors.first { candidate ->
                candidate.parameterCount == 2 &&
                    candidate.parameterTypes[0].componentType == signatureClass &&
                    candidate.parameterTypes[1] == Int::class.javaPrimitiveType
            }
        constructor.isAccessible = true
        return constructor.newInstance(signatureArray, 1)
    }

    fun wrapSigningDetailsIfNeeded(signingDetails: Any): Any {
        val loader = hostLoader
        val wrapperClass =
            runCatching {
                    loader.loadClass(
                        "android.util.apk.ApkSignatureVerifier\$SigningDetailsWithDigests",
                    )
                }
                .getOrNull()
                ?: return signingDetails
        val constructor =
            wrapperClass.declaredConstructors.firstOrNull { candidate ->
                candidate.parameterCount == 2 &&
                    candidate.parameterTypes[0] == signingDetails.javaClass &&
                    candidate.parameterTypes[1] == Map::class.java
            } ?: return signingDetails
        constructor.isAccessible = true
        return constructor.newInstance(signingDetails, null)
    }
    private companion object {
        const val PARSING_INPUT_CLASS =
            "android.content.pm.parsing.result.ParseInput"
        const val PACKAGE_MANAGER_GET_SIGNING_CERTIFICATES = 0x08000000
        const val SIGNATURE_SCHEME_JAR = 1
        const val FALLBACK_SIGNATURE_CERTIFICATE_BASE64 =
            "MIIDNDCCAhygAwIBAgIUFe3PQAj7MuzGORprh1t22kPkITowDQYJKoZIhvcNAQELBQAwOTEkMCIGA1UEAwwbT0VuaGFuY2UgQ29yZVBhdGNoIEZhbGxiYWNrMREwDwYDVQQKDAhPRW5oYW5jZTAgFw0yNjEyMjMwNzQyMDBaGA8yMTI2MTEyOTA3NDIwMFowOTEkMCIGA1UEAwwbT0VuaGFuY2UgQ29yZVBhdGNoIEZhbGxiYWNrMREwDwYDVQQKDAhPRW5oYW5jZTCCASIwDQYJKoZIhvcNAQEBBQADggEPADCCAQoCggEBALkoibDFYgzm7ZlQGIEvSoh8jEP5CdLxsUYI3A6bOlO579pu31/9+ZVJM4cZisiTc3yPbmgXZLs8PTcl57WVVHTyeOkZFHw+A3jVxgl1F+VVAdP5JGPzS1ewj3ze9PFnL5/3HhenVFbrKvyGsdmIxolMLjJ8Ahv3FUsOkaBPjbZGfd0K0wRt41diXnZoIw4gll90aXYMMlOKDNb2h6twDIIVj09zYcfebS3Avgy0J47xR/NQLwKcRBHxFB3YoRXA50Rx6+0FQFtxi9X+Ybtjq7fbVk+u8vlbdOnHyNr/XT31qFGK97yIx1hVF9RIobw91rvUyrVGjCn2KbB1hvKBgsMCAwEAAaMyMDAwHQYDVR0OBBYEFEXvGmR5Kea4CUiriKsnRlkgGb9nMA8GA1UdEwEB/wQFMAMBAf8wDQYJKoZIhvcNAQELBQADggEBACdVGD4/U/RCc9jHdQFbZ6UWS8VFtoUln2u7r6ot2ASk+MjOjEHRLRwuXKmKxCdQJoYMLvxTaJmtFs8LwIz+3MZXNfhIF8Uq5RL7chGtmn8+IhvDkWL+gK2KHnniO1qXOf24CyLYiLXmLjCDMfdHiCHUQFSeqG9zlsk4sxYAHKkfMM5kSaQ+n4Q/BwBTvHi5gIJT9SDkxqb1mfRXq8TlmMo8NRLCwfrvL3gFTher4PTCdo18GDobZhmAMWsp7u1RTbVIpVSJ8B74vuTSCDHQWz+gj5VZ7AhgKZ9MWZ9EPMKuuc/mwhdBVsHSAMctUNJ3Lvn+xCLd2YBgW6IblXed8xQ="
        val FALLBACK_SIGNATURE_BYTES =
            android.util.Base64.decode(
                FALLBACK_SIGNATURE_CERTIFICATE_BASE64,
                android.util.Base64.DEFAULT,
            )

    }
}

internal class StrictJarCertificateRecovery private constructor(
    private val constructor: Constructor<*>,
    private val getSignerInfos: Method,
    private val getCertificateChain: Method,
) {
    fun recover(blockBytes: ByteArray): Array<Certificate>? =
        runCatching {
                val block = constructor.newInstance(blockBytes)
                val signerInfos =
                    getSignerInfos.invoke(block) as? Array<*>
                        ?: return@runCatching null
                val signerInfo =
                    signerInfos.firstOrNull()
                        ?: return@runCatching null
                val chain =
                    getCertificateChain.invoke(signerInfo, block)
                val certificates =
                    when (chain) {
                        is Array<*> -> chain.asList()
                        is Iterable<*> -> chain.toList()
                        else -> return@runCatching null
                    }.filterIsInstance<Certificate>()
                certificates.takeIf { it.isNotEmpty() }?.toTypedArray()
            }
            .getOrNull()

    companion object {
        fun create(loader: ClassLoader): StrictJarCertificateRecovery? =
            runCatching {
                    val pkcs7 =
                        loader.loadClass("sun.security.pkcs.PKCS7")
                    val constructor =
                        pkcs7.declaredConstructors.firstOrNull { candidate ->
                            candidate.parameterCount == 1 &&
                                candidate.parameterTypes[0] ==
                                ByteArray::class.java
                        } ?: return@runCatching null
                    constructor.isAccessible = true
                    val getSignerInfos =
                        pkcs7.getDeclaredMethod("getSignerInfos")
                            .apply { isAccessible = true }
                    val signerInfo =
                        loader.loadClass("sun.security.pkcs.SignerInfo")
                    val getCertificateChain =
                        signerInfo
                            .getDeclaredMethod(
                                "getCertificateChain",
                                pkcs7,
                            )
                            .apply { isAccessible = true }
                    StrictJarCertificateRecovery(
                        constructor = constructor,
                        getSignerInfos = getSignerInfos,
                        getCertificateChain = getCertificateChain,
                    )
                }
                .getOrNull()
    }
}
