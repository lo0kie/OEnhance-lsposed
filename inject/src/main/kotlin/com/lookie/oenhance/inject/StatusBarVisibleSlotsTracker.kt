package com.lookie.oenhance.inject

import android.view.ViewGroup
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.Collections
import java.util.WeakHashMap

internal class StatusBarVisibleSlotsTracker(
    private val onPublish: (List<String>) -> Unit,
) {
    private val containerVisibleSlots =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, List<String>>(),
        )

    @Volatile private var lastVisibleSlots: List<String> = emptyList()
    @Volatile private var lastPublishedVisibleSlots: List<String>? = null

    fun clear() {
        synchronized(containerVisibleSlots) { containerVisibleSlots.clear() }
    }

    fun update(
        containers: Set<ViewGroup>,
        container: ViewGroup,
        slots: List<String>,
    ): List<String> {
        val normalized = normalize(slots)
        return synchronized(containerVisibleSlots) {
            containerVisibleSlots[container] = normalized
            visibleSlotsUnionLocked(containers)
        }
    }

    fun remove(
        containers: Set<ViewGroup>,
        container: ViewGroup,
    ): List<String> =
        synchronized(containerVisibleSlots) {
            containerVisibleSlots.remove(container)
            visibleSlotsUnionLocked(containers)
        }

    fun publish(
        slots: List<String>,
        force: Boolean = false,
    ) {
        val normalized = normalize(slots)
        lastVisibleSlots = normalized
        if (!force && lastPublishedVisibleSlots == normalized) return
        runCatching { onPublish(normalized) }
            .onSuccess { lastPublishedVisibleSlots = normalized }
            .onFailure { error ->
                OEnhanceLog.w("状态栏当前显示图标同步失败", error)
            }
    }

    fun publishLatest(force: Boolean = false) {
        publish(lastVisibleSlots, force)
    }

    private fun normalize(slots: List<String>): List<String> =
        slots
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()

    private fun visibleSlotsUnionLocked(containers: Set<ViewGroup>): List<String> {
        val knownContainers =
            synchronized(containers) {
                containers.toList()
            }
        val union = LinkedHashSet<String>()
        knownContainers.forEach { container ->
            containerVisibleSlots[container]?.let(union::addAll)
        }
        return union.toList()
    }
}
