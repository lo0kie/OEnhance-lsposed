package com.lookie.oenhance

import android.content.Context
import com.highcapable.yukihookapi.hook.factory.dataChannel
import com.highcapable.yukihookapi.hook.xposed.channel.YukiHookDataChannel
import com.highcapable.yukihookapi.hook.xposed.channel.data.ChannelData
import com.lookie.oenhance.contract.LogRequest
import com.lookie.oenhance.contract.LogResponse
import com.lookie.oenhance.contract.LogWire
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.ScopeRestartContract
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal class YukiHookLogChannelClient(context: Context) {
    val hostCount: Int = LOG_HOST_PACKAGES.size
    @Volatile var onVersionStateChanged: (() -> Unit)? = null

    private val applicationContext = context.applicationContext
    private val registrationLock = Any()
    @Volatile private var registeredNamespaces: Map<String, YukiHookDataChannel.Namespace>? = null
    private val versionLock = Any()
    private val versionMatches = mutableMapOf<String, Boolean>()
    private val collectionLock = ReentrantLock()
    private val collectionChanged = collectionLock.newCondition()
    private val pendingHosts = linkedSetOf<String>()
    private val responses = linkedMapOf<String, List<String>>()
    private var activeRequestId: String? = null
    private var lastResponseTimeNanos = 0L
    @Volatile private var progressCallback: ((LogExportProgress) -> Unit)? = null

    fun initialize() {
        namespaces()
    }

    private fun namespaces(): Map<String, YukiHookDataChannel.Namespace> {
        registeredNamespaces?.let { return it }
        return synchronized(registrationLock) {
            registeredNamespaces ?: registerNamespaces().also { created ->
                registeredNamespaces = created
            }
        }
    }

    private fun registerNamespaces(): Map<String, YukiHookDataChannel.Namespace> {
        val created =
            LOG_HOST_PACKAGES.associateWith { hostPackage ->
                applicationContext.dataChannel(hostPackage)
            }
        created.forEach { (hostPackage, namespace) ->
            namespace.with {
                wait<String>(RESPONSE_KEY) { raw ->
                    runCatching { handleResponse(hostPackage, raw) }
                        .onFailure { error ->
                            OEnhanceLog.w("日志通道响应处理失败：$hostPackage", error)
                        }
                }
            }
        }
        return created
    }

    fun refreshVersionChecks() {
        namespaces().forEach { (hostPackage, namespace) ->
            namespace.with {
                checkVersionMatch { matched ->
                    runCatching {
                            val changed =
                                synchronized(versionLock) {
                                    versionMatches.put(hostPackage, matched) != matched
                                }
                            if (changed) {
                                if (matched) {
                                    OEnhanceLog.i("日志通道版本匹配：$hostPackage")
                                } else {
                                    OEnhanceLog.w("日志通道版本不匹配，忽略旧模块数据：$hostPackage")
                                }
                                onVersionStateChanged?.invoke()
                            }
                        }
                        .onFailure { error ->
                            OEnhanceLog.w("日志通道版本状态回调失败：$hostPackage", error)
                        }
                }
            }
        }
    }

    fun mismatchedPackages(): Set<String> =
        synchronized(versionLock) {
            versionMatches
                .filterValues { matched -> !matched }
                .keys
                .toSet()
        }

    fun collect(onProgress: (LogExportProgress) -> Unit): Map<String, List<String>> {
        refreshVersionChecks()
        val requestId = UUID.randomUUID().toString()
        collectionLock.withLock {
            pendingHosts.clear()
            pendingHosts.addAll(LOG_HOST_PACKAGES)
            responses.clear()
            activeRequestId = requestId
            lastResponseTimeNanos = 0L
            progressCallback = onProgress
        }
        val request = LogRequest(requestId = requestId)
        namespaces().forEach { (hostPackage, namespace) ->
            runCatching {
                    namespace.put(
                        ChannelData(
                            LogWire.ACTION_COLLECT,
                            LogWire.encodeRequest(request),
                        ),
                    )
                }
                .onFailure { error ->
                    OEnhanceLog.w("发送日志收集请求失败：$hostPackage", error)
                }
        }
        val startedAt = System.nanoTime()
        val hardDeadline = startedAt + TimeUnit.SECONDS.toNanos(COLLECT_WAIT_SECONDS)
        val missing =
            collectionLock.withLock {
                while (pendingHosts.isNotEmpty()) {
                    val now = System.nanoTime()
                    val deadline =
                        if (lastResponseTimeNanos == 0L) {
                            minOf(
                                hardDeadline,
                                startedAt +
                                    TimeUnit.MILLISECONDS.toNanos(
                                        COLLECT_FIRST_RESPONSE_TIMEOUT_MS,
                                    ),
                            )
                        } else {
                            minOf(
                                hardDeadline,
                                lastResponseTimeNanos +
                                    TimeUnit.MILLISECONDS.toNanos(
                                        COLLECT_QUIET_WINDOW_MS,
                                    ),
                            )
                        }
                    val remainingNanos = deadline - now
                    if (remainingNanos <= 0L) break
                    try {
                        collectionChanged.awaitNanos(remainingNanos)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        break
                    }
                }
                pendingHosts.toSet()
            }
        val result =
            collectionLock.withLock {
                activeRequestId = null
                pendingHosts.clear()
                progressCallback = null
                responses.toMap()
            }
        if (missing.isNotEmpty()) {
            OEnhanceLog.w("未收到宿主日志：${missing.sorted().joinToString()}")
        }
        return result
    }

    private fun handleResponse(
        expectedHostPackage: String,
        raw: String,
    ) {
        val response = LogWire.decodeResponse(raw) ?: return
        if (response.hostPackage != expectedHostPackage) {
            OEnhanceLog.w(
                "忽略来源不匹配的日志响应：expected=$expectedHostPackage, " +
                    "actual=${response.hostPackage}",
            )
            return
        }
        val progress =
            collectionLock.withLock {
                val requestId = activeRequestId
                if (
                    requestId == null ||
                        !response.matches(
                            expectedRequestId = requestId,
                            expectedHostPackage = expectedHostPackage,
                        )
                ) {
                    return@withLock null
                }
                acceptResponse(response)
                LogExportProgress(
                    completed = hostCount - pendingHosts.size,
                    total = hostCount,
                )
            }
        progress?.let { value ->
            progressCallback?.invoke(value)
        }
    }

    private fun acceptResponse(response: LogResponse) {
        val safeProcess =
            response.processName
                .trim()
                .replace(UNSAFE_NAME, "_")
                .ifBlank { response.hostPackage }
        val displayName =
            if (safeProcess == response.hostPackage) {
                safeProcess
            } else {
                "${response.hostPackage}:$safeProcess"
            }
        responses[displayName] = response.lines
        pendingHosts.remove(response.hostPackage)
        lastResponseTimeNanos = System.nanoTime()
        collectionChanged.signalAll()
    }

    private companion object {
        val LOG_HOST_PACKAGES = ScopeRestartContract.APP_SCOPE_PACKAGES
        const val RESPONSE_KEY = "oenhance_log_response"
        const val COLLECT_WAIT_SECONDS = 4L
        const val COLLECT_FIRST_RESPONSE_TIMEOUT_MS = 1_000L
        const val COLLECT_QUIET_WINDOW_MS = 500L
        val UNSAFE_NAME = Regex("[^A-Za-z0-9_.-]")
    }
}
