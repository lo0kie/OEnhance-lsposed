package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureLifecycleTest {
    @Test
    fun `resource scope releases resources once in reverse order`() {
        val scope = FeatureResourceScope()
        val released = mutableListOf<Int>()

        scope.add { released += 1 }
        scope.add { released += 2 }
        scope.disposeAll()
        scope.disposeAll()

        assertEquals(listOf(2, 1), released)
    }

    @Test
    fun `failed resource does not prevent remaining cleanup`() {
        val scope = FeatureResourceScope()
        val released = mutableListOf<String>()

        scope.add { released += "first" }
        scope.add { error("broken resource") }
        scope.add { released += "last" }
        scope.disposeAll()

        assertEquals(listOf("last", "first"), released)
    }

    @Test
    fun `resource added after disposal is released immediately`() {
        val scope = FeatureResourceScope()
        var released = false

        scope.disposeAll()
        scope.add { released = true }

        assertTrue(released)
    }

    @Test
    fun `feature lifecycle registration is disposed only once`() {
        var disposeCount = 0
        val registration =
            FeatureLifecycleRegistry.Registration("test") {
                disposeCount += 1
            }

        registration.dispose()
        registration.dispose()

        assertEquals(1, disposeCount)
    }

    @Test
    fun `feature activation installs restores and reinstalls in order`() {
        val events = mutableListOf<String>()
        val controller =
            FeatureActivationController(
                label = "clock",
                shouldActivate = { it.statusBarSecondsEnabled },
                install = { scope ->
                    events += "install"
                    scope.add { events += "unregister" }
                },
                restore = { events += "restore" },
                onSettingsChanged = { _, current ->
                    events += "settings:${current.statusBarSecondsEnabled}"
                },
            )

        controller.update(EnhancementSettings(revision = 1))
        assertTrue(events.isEmpty())

        controller.update(
            EnhancementSettings(
                statusBarSecondsEnabled = true,
                revision = 2,
            ),
        )
        assertEquals(listOf("install", "settings:true"), events)

        controller.update(
            EnhancementSettings(
                statusBarSecondsEnabled = true,
                revision = 3,
            ),
        )
        assertEquals(
            listOf("install", "settings:true", "settings:true"),
            events,
        )

        controller.update(
            EnhancementSettings(
                statusBarSecondsEnabled = false,
                revision = 4,
            ),
        )
        assertEquals(
            listOf(
                "install",
                "settings:true",
                "settings:true",
                "settings:false",
                "unregister",
                "restore",
            ),
            events,
        )

        controller.update(
            EnhancementSettings(
                statusBarSecondsEnabled = true,
                revision = 5,
            ),
        )
        assertEquals("install", events[6])
        controller.dispose()
        assertEquals("unregister", events.last())
        assertEquals(1, events.count { it == "restore" })
    }

    @Test
    fun `failed native restore still unregisters hooks`() {
        var unregistered = false
        val controller =
            FeatureActivationController(
                label = "memory",
                shouldActivate = { it.showRecentMemoryInfoEnabled },
                install = { scope ->
                    scope.add { unregistered = true }
                },
                restore = { error("restore failed") },
            )

        controller.update(
            EnhancementSettings(showRecentMemoryInfoEnabled = true),
        )
        controller.update(EnhancementSettings())

        assertTrue(unregistered)
    }

    @Test
    fun `revision tracker dispatches only changed revisions`() {
        val tracker = FeatureRevisionTracker()

        assertTrue(tracker.accept(1L))
        assertTrue(!tracker.accept(1L))
        assertTrue(tracker.accept(2L))
        tracker.reset()
        assertTrue(tracker.accept(2L))
    }
}
