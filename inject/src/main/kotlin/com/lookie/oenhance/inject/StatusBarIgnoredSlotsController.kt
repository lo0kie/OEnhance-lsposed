package com.lookie.oenhance.inject

import android.view.ViewGroup
import com.lookie.oenhance.inject.HostReflection
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.Collections
import java.util.Optional
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal class StatusBarIgnoredSlotsController(
    private val desiredHiddenSlots: () -> Set<String>,
) {
    private val ignoredSlotsFields =
        ConcurrentHashMap<Class<*>, Optional<Field>>()
    private val ignoredSlotMethods =
        ConcurrentHashMap<String, Optional<Method>>()
    private val moduleIgnoredSlots =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, MutableSet<String>>(),
        )
    private val systemIgnoredSlots =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, MutableSet<String>>(),
        )
    private val moduleIgnoredMutation = ThreadLocal<Boolean>()

    fun registerContainer(container: ViewGroup) {
        synchronized(systemIgnoredSlots) {
            if (!systemIgnoredSlots.containsKey(container)) {
                val current = readIgnoredSlots(container).orEmpty()
                val moduleOwned =
                    synchronized(moduleIgnoredSlots) {
                        moduleIgnoredSlots[container]?.toSet().orEmpty()
                    }
                systemIgnoredSlots[container] =
                    (current - moduleOwned).toMutableSet()
            }
        }
    }

    fun systemIgnored(container: ViewGroup): Set<String> =
        synchronized(systemIgnoredSlots) {
            systemIgnoredOf(container).toSet()
        }

    fun moduleIgnored(container: ViewGroup): Set<String> =
        synchronized(moduleIgnoredSlots) {
            moduleIgnoredOf(container).toSet()
        }

    fun isModuleMutationActive(): Boolean = moduleIgnoredMutation.get() == true

    fun syncIgnoredSlots(
        container: ViewGroup,
        hiddenSlots: Set<String>,
    ) {
        val added = moduleIgnoredOf(container)
        val system = systemIgnoredOf(container)
        val currentAdded =
            synchronized(moduleIgnoredSlots) { added.toList() }
        val currentSystem =
            synchronized(systemIgnoredSlots) { system.toSet() }
        currentAdded.forEach { slot ->
            if (slot !in hiddenSlots) {
                synchronized(moduleIgnoredSlots) { added.remove(slot) }
                if (slot !in currentSystem) {
                    invokeIgnoredSlotMethod(
                        container,
                        "removeIgnoredSlot",
                        slot,
                    )
                }
            }
        }
        hiddenSlots.forEach { slot ->
            val firstTime =
                synchronized(moduleIgnoredSlots) { added.add(slot) }
            if (firstTime && slot !in currentSystem) {
                invokeIgnoredSlotMethod(container, "addIgnoredSlot", slot)
            }
        }
    }

    fun reapplyIgnoredSlots(container: ViewGroup) {
        val hidden = desiredHiddenSlots()
        val added = moduleIgnoredOf(container)
        val system = systemIgnoredOf(container)
        val toAdd =
            synchronized(moduleIgnoredSlots) { added.toList() }
                .filter { slot ->
                    slot in hidden &&
                        synchronized(systemIgnoredSlots) {
                            slot !in system
                        }
                }
        toAdd.forEach { slot ->
            invokeIgnoredSlotMethod(container, "addIgnoredSlot", slot)
        }
    }

    fun rememberSystemIgnoredSlots(
        container: ViewGroup,
        slots: List<String>,
        ignored: Boolean,
    ) {
        val system = systemIgnoredOf(container)
        synchronized(systemIgnoredSlots) {
            if (ignored) {
                system.addAll(slots)
            } else {
                system.removeAll(slots.toSet())
            }
        }
    }

    private fun moduleIgnoredOf(container: ViewGroup): MutableSet<String> =
        synchronized(moduleIgnoredSlots) {
            moduleIgnoredSlots.getOrPut(container) { LinkedHashSet() }
        }

    private fun systemIgnoredOf(container: ViewGroup): MutableSet<String> =
        synchronized(systemIgnoredSlots) {
            systemIgnoredSlots.getOrPut(container) { LinkedHashSet() }
        }

    private fun invokeIgnoredSlotMethod(
        container: ViewGroup,
        name: String,
        slot: String,
    ) {
        val method =
            ignoredSlotMethods.getOrPut(name) {
                    Optional.ofNullable(
                        HostReflection.findMethod(
                            container.javaClass,
                            name,
                            1,
                        ),
                    )
                }
                .orElse(null)
                ?: return
        moduleIgnoredMutation.set(true)
        try {
            method.invoke(container, slot)
        } finally {
            moduleIgnoredMutation.set(false)
        }
    }

    private fun readIgnoredSlots(container: ViewGroup): Set<String>? {
        val field =
            ignoredSlotsFields.getOrPut(container.javaClass) {
                    Optional.ofNullable(
                        HostReflection.findField(
                            container.javaClass,
                            "mIgnoredSlots",
                        ),
                    )
                }
                .orElse(null)
                ?: return null
        return runCatching {
                (field.get(container) as? Collection<*>)
                    ?.filterIsInstance<String>()
                    ?.toSet()
            }
            .getOrNull()
    }
}
