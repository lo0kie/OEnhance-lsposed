package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

internal class FeatureResourceScope {
    private val lock = Any()
    private val disposers = ArrayDeque<() -> Unit>()
    private var disposed = false

    fun <T> own(
        value: T,
        dispose: (T) -> Unit,
    ): T {
        add { dispose(value) }
        return value
    }

    fun add(disposer: () -> Unit) {
        val disposeImmediately =
            synchronized(lock) {
                if (disposed) {
                    true
                } else {
                    disposers.addLast(disposer)
                    false
                }
            }
        if (disposeImmediately) dispose(disposer)
    }

    fun disposeAll() {
        val pending =
            synchronized(lock) {
                if (disposed) return
                disposed = true
                buildList {
                    while (disposers.isNotEmpty()) add(disposers.removeLast())
                }
            }
        pending.forEach(::dispose)
    }

    private fun dispose(disposer: () -> Unit) {
        runCatching(disposer).onFailure { error ->
            OEnhanceLog.w("功能资源释放失败", error)
        }
    }
}

internal class FeatureActivationController(
    private val label: String,
    private val shouldActivate: (EnhancementSettings) -> Boolean,
    private val install: (FeatureResourceScope) -> Unit,
    private val restore: () -> Unit,
    private val onSettingsChanged: (EnhancementSettings?, EnhancementSettings) -> Unit =
        { _, _ -> },
) {
    private val lock = Any()
    private var activeScope: FeatureResourceScope? = null
    private var lastSettings: EnhancementSettings? = null
    private var disposed = false

    fun update(settings: EnhancementSettings) {
        synchronized(lock) {
            if (disposed) return
            val previous = lastSettings
            lastSettings = settings
            if (previous == settings) return
            val desired = shouldActivate(settings)
            val scope = activeScope
            when {
                desired && scope == null -> activate(settings)
                desired && scope != null -> notifySettingsChanged(previous, settings)
                !desired && scope != null -> deactivate(previous, settings, scope)
            }
        }
    }

    fun dispose() {
        synchronized(lock) {
            if (disposed) return
            disposed = true
            val scope = activeScope ?: return
            activeScope = null
            scope.disposeAll()
        }
    }

    private fun activate(settings: EnhancementSettings) {
        val scope = FeatureResourceScope()
        activeScope = scope
        runCatching { install(scope) }.onFailure { error ->
            OEnhanceLog.e("功能启用失败：$label", error)
        }
        notifySettingsChanged(null, settings)
        OEnhanceLog.i("功能已启用并安装 Hook：$label")
    }

    private fun deactivate(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
        scope: FeatureResourceScope,
    ) {
        activeScope = null
        notifySettingsChanged(previous, current)
        scope.disposeAll()
        runRestore()
        OEnhanceLog.i("功能已关闭并注销 Hook：$label")
    }

    private fun runRestore() {
        runCatching(restore).onFailure { error ->
            OEnhanceLog.e("功能恢复系统原状失败：$label", error)
        }
    }

    private fun notifySettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        runCatching { onSettingsChanged(previous, current) }.onFailure { error ->
            OEnhanceLog.e("功能设置生命周期回调失败：$label", error)
        }
    }
}

internal class FeatureRevisionTracker {
    private var lastRevision: Long? = null

    fun accept(revision: Long): Boolean =
        synchronized(this) {
            if (lastRevision == revision) {
                false
            } else {
                lastRevision = revision
                true
            }
        }

    fun reset() {
        synchronized(this) {
            lastRevision = null
        }
    }
}

internal object FeatureRuntimeMonitor {
    private data class Entry(
        val revisionSource: () -> Long?,
        val refresh: () -> Unit,
    )

    internal class Handle(
        private val remove: () -> Unit,
    ) {
        private val disposed = AtomicBoolean(false)

        fun dispose() {
            if (disposed.compareAndSet(false, true)) remove()
        }
    }

    private val entries = CopyOnWriteArrayList<Entry>()
    private val lock = Any()
    private var executor: ScheduledExecutorService? = null
    private val revisions = FeatureRevisionTracker()
    @Volatile private var running = false

    fun register(
        revisionSource: () -> Long?,
        refresh: () -> Unit,
    ): Handle {
        val entry = Entry(revisionSource, refresh)
        entries += entry
        ensureStarted()
        refresh()
        return Handle {
            entries.remove(entry)
        }
    }

    fun pollNow() {
        if (!running) return
        val source = entries.firstOrNull()?.revisionSource ?: return
        val revision = runCatching(source).getOrNull() ?: return
        if (!revisions.accept(revision)) return
        entries.toList().forEach { entry ->
            runCatching(entry.refresh).onFailure { error ->
                OEnhanceLog.w("刷新功能配置失败", error)
            }
        }
    }

    fun disposeAll() {
        synchronized(lock) {
            running = false
            executor?.shutdownNow()
            executor = null
            revisions.reset()
        }
        entries.clear()
    }

    private fun ensureStarted() {
        synchronized(lock) {
            if (executor != null) return
            running = true
            executor =
                Executors.newSingleThreadScheduledExecutor { runnable ->
                    Thread(runnable, "OEnhanceSettingsWatch").apply {
                        isDaemon = true
                    }
                }.also { scheduler ->
                    scheduler.scheduleWithFixedDelay(
                        ::pollNow,
                        POLL_INTERVAL_MILLIS,
                        POLL_INTERVAL_MILLIS,
                        TimeUnit.MILLISECONDS,
                    )
                }
        }
    }

    private const val POLL_INTERVAL_MILLIS = 250L
}

internal object FeatureLifecycleRegistry {
    private val registrations = CopyOnWriteArrayList<Registration>()

    fun register(
        label: String,
        onDispose: () -> Unit,
    ): Registration {
        val registration = Registration(label, onDispose)
        registrations += registration
        return registration
    }

    fun disposeAll() {
        FeatureRuntimeMonitor.disposeAll()
        val pending = registrations.toList().asReversed()
        registrations.clear()
        pending.forEach(Registration::dispose)
    }

    internal class Registration(
        private val label: String,
        private val onDispose: () -> Unit,
    ) {
        private val disposed = AtomicBoolean(false)

        fun dispose() {
            if (!disposed.compareAndSet(false, true)) return
            runCatching(onDispose).onFailure { error ->
                OEnhanceLog.w("功能生命周期释放失败：$label", error)
            }
        }
    }
}
