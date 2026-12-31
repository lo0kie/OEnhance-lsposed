package com.lookie.oenhance.inject

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.HandlerThread
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SETTINGS_UPDATED_ACTION
import com.lookie.oenhance.contract.SETTINGS_UPDATED_REVISION_EXTRA

internal object SettingsRefreshBridge {
    private const val MISSING_REVISION = -1L
    private const val FALLBACK_RETRY_DELAY_MILLIS = 120L
    private const val FIRST_RETRY_DELAY_MILLIS = 40L
    private const val SECOND_RETRY_DELAY_MILLIS = 80L
    private const val THIRD_RETRY_DELAY_MILLIS = 150L
    private const val FOURTH_RETRY_DELAY_MILLIS = 300L
    private const val FIFTH_RETRY_DELAY_MILLIS = 600L
    private const val SIXTH_RETRY_DELAY_MILLIS = 1000L
    private val retryDelaysMillis =
        longArrayOf(
            FIRST_RETRY_DELAY_MILLIS,
            SECOND_RETRY_DELAY_MILLIS,
            THIRD_RETRY_DELAY_MILLIS,
            FOURTH_RETRY_DELAY_MILLIS,
            FIFTH_RETRY_DELAY_MILLIS,
            SIXTH_RETRY_DELAY_MILLIS,
        )

    private val lock = Any()
    private var registeredContext: Context? = null
    private var registeredReceiver: BroadcastReceiver? = null
    private var refreshHandler: Handler? = null
    private var refreshGeneration = 0L

    fun register(
        context: Context?,
        hostPackageName: String? = null,
        onSettingsUpdated: () -> Long?,
    ) {
        val candidates = resolveContextCandidates(context, hostPackageName)
        synchronized(lock) {
            val existingContext = registeredContext
            if (existingContext == null || registeredReceiver == null) {
                val receiver =
                    object : BroadcastReceiver() {
                        override fun onReceive(
                            context: Context?,
                            intent: Intent?,
                        ) {
                            if (intent?.action != SETTINGS_UPDATED_ACTION) return
                            val expectedRevision =
                                intent.getLongExtra(
                                    SETTINGS_UPDATED_REVISION_EXTRA,
                                    MISSING_REVISION,
                                )
                            scheduleRefresh(expectedRevision, onSettingsUpdated)
                        }
                    }
                var lastError: Throwable? = null
                candidates.forEach { candidate ->
                    if (registeredContext == null) {
                        runCatching {
                                candidate.registerReceiver(
                                    receiver,
                                    IntentFilter(SETTINGS_UPDATED_ACTION),
                                    Context.RECEIVER_EXPORTED,
                                )
                            }
                            .onSuccess {
                                registeredContext = candidate
                                registeredReceiver = receiver
                            }
                            .onFailure { error -> lastError = error }
                    }
                }
                if (registeredContext == null) {
                    registeredReceiver = null
                    val error = lastError
                    if (error != null) {
                        OEnhanceLog.w("设置更新广播注册失败", error)
                    }
                } else {
                    OEnhanceLog.i("设置更新广播已注册：package=$hostPackageName")
                }
            }
        }
    }

    fun unregister() {
        synchronized(lock) {
            refreshGeneration += 1
            refreshHandler?.removeCallbacksAndMessages(null)
            val context = registeredContext
            val receiver = registeredReceiver
            registeredContext = null
            registeredReceiver = null
            if (context != null && receiver != null) {
                runCatching { context.unregisterReceiver(receiver) }
                    .onFailure { OEnhanceLog.w("设置更新广播反注册失败", it) }
            }
        }
    }

    private fun scheduleRefresh(
        expectedRevision: Long,
        onSettingsUpdated: () -> Long?,
    ) {
        val handler = refreshHandler()
        val generation =
            synchronized(lock) {
                refreshGeneration += 1
                refreshGeneration
            }
        val task =
            RefreshTask(
                handler = handler,
                generation = generation,
                expectedRevision = expectedRevision,
                attempt = 0,
                onSettingsUpdated = onSettingsUpdated,
            )
        handler.post { refreshWithRetry(task) }
    }

    private fun refreshWithRetry(task: RefreshTask) {
        if (task.generation != currentGeneration()) return
        val actualRevision =
            runCatching { task.onSettingsUpdated() }
                .onFailure { OEnhanceLog.w("设置刷新回调失败", it) }
                .getOrNull()
        when {
            task.generation != currentGeneration() -> Unit
            task.expectedRevision == MISSING_REVISION -> {
                if (task.attempt == 0) {
                    scheduleRetry(task, FALLBACK_RETRY_DELAY_MILLIS)
                }
            }
            actualRevision != null && actualRevision >= task.expectedRevision -> Unit
            task.attempt >= retryDelaysMillis.size -> {
                OEnhanceLog.w(
                    "设置刷新未追平：expected=${task.expectedRevision}, " +
                        "actual=$actualRevision",
                )
            }
            else -> {
                scheduleRetry(task, retryDelaysMillis[task.attempt])
            }
        }
    }

    private fun scheduleRetry(
        task: RefreshTask,
        delayMillis: Long,
    ) {
        task.handler.postDelayed(
            { refreshWithRetry(task.copy(attempt = task.attempt + 1)) },
            delayMillis,
        )
    }

    private data class RefreshTask(
        val handler: Handler,
        val generation: Long,
        val expectedRevision: Long,
        val attempt: Int,
        val onSettingsUpdated: () -> Long?,
    )

    private fun refreshHandler(): Handler =
        synchronized(lock) {
            refreshHandler ?: run {
                val thread = HandlerThread("OEnhanceSettingsRefresh").apply { start() }
                Handler(thread.looper).also { refreshHandler = it }
            }
        }

    private fun currentGeneration(): Long = synchronized(lock) { refreshGeneration }

    private fun resolveContextCandidates(
        context: Context?,
        hostPackageName: String?,
    ): List<Context> {
        val packageName = hostPackageName?.takeIf { it.isNotBlank() }
        val matchesHost = { candidate: Context? ->
            candidate != null &&
                (packageName == null || candidate.packageName == packageName)
        }
        val candidates = linkedSetOf<Context>()
        if (matchesHost(context)) {
            context?.let { candidates.add(it) }
        }
        val application = runCatching { context?.applicationContext }.getOrNull()
        if (matchesHost(application)) {
            application?.let { candidates.add(it) }
        }
        if (packageName != null && context != null && context.packageName != packageName) {
            runCatching { context.createPackageContext(packageName, 0) }
                .getOrNull()
                ?.let { candidates.add(it) }
        }
        return candidates.toList()
    }
}
