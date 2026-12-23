package com.lookie.oenhance.platform

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidFeatureDestinationLauncherTest {
    @Test
    fun `enables settings adapters only for the verified ColorOS 17 build`() {
        assertTrue(isSupportedColorOs17Settings(sdkInt = 37, settingsVersionCode = 17_000_000L))
        assertFalse(isSupportedColorOs17Settings(sdkInt = 36, settingsVersionCode = 17_000_000L))
        assertFalse(isSupportedColorOs17Settings(sdkInt = 37, settingsVersionCode = 17_000_001L))
    }
}
