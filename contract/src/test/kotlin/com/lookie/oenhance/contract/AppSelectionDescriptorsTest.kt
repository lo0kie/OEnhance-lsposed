package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSelectionDescriptorsTest {
    @Test
    fun `every app selection key has exactly one descriptor`() {
        assertEquals(
            AppSelectionKey.entries.toSet(),
            APP_SELECTION_DESCRIPTORS.map { descriptor -> descriptor.key }.toSet(),
        )
        assertEquals(
            APP_SELECTION_DESCRIPTORS.size,
            APP_SELECTION_DESCRIPTORS.map { descriptor -> descriptor.key }.toSet().size,
        )
    }

    @Test
    fun `descriptor destinations are unique and map back to their key`() {
        val destinations = APP_SELECTION_DESCRIPTORS.mapNotNull { it.destination }
        assertEquals(destinations.size, destinations.toSet().size)
        APP_SELECTION_DESCRIPTORS.forEach { descriptor ->
            assertEquals(descriptor.feature, descriptor.key.feature())
            assertEquals(descriptor.titleKey, descriptor.key.titleKey())
            assertTrue(descriptor.titleKey.isNotBlank())
            descriptor.destination?.let { destination ->
                assertEquals(descriptor.key, destination.appSelectionKey())
                assertEquals(descriptor, destination.appSelectionDescriptor())
            }
        }
        assertNull(FeatureDestination.STATUS_BAR_TIME_DISPLAY.appSelectionDescriptor())
        assertNull(FeatureDestination.STATUS_BAR_TIME_DISPLAY.appSelectionKey())
    }

    @Test
    fun `descriptor features resolve to their catalog feature`() {
        APP_SELECTION_DESCRIPTORS.forEach { descriptor ->
            assertNotNull(descriptor.feature)
            assertTrue(
                EnhancementFeature.entries.contains(descriptor.feature),
            )
        }
    }
}
