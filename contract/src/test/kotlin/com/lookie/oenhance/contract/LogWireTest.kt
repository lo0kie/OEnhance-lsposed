package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogWireTest {
    @Test
    fun `request round trip preserves protocol and correlation id`() {
        val request =
            LogRequest(
                protocolVersion = LogWire.PROTOCOL_VERSION,
                requestId = "request-1",
            )

        val decoded =
            LogWire.decodeRequest(LogWire.encodeRequest(request))

        assertEquals(request, decoded)
    }

    @Test
    fun `response round trip preserves host process and lines`() {
        val response =
            LogResponse(
                requestId = "request-2",
                hostPackage = "com.android.systemui",
                processName = "com.android.systemui",
                lines = listOf("line-1", "line-2\nstack"),
            )

        val decoded =
            LogWire.decodeResponse(LogWire.encodeResponse(response))

        assertEquals(response, decoded)
    }

    @Test
    fun `unsupported and malformed envelopes are rejected`() {
        val oldRequest =
            LogWire.encodeRequest(
                LogRequest(
                    protocolVersion = LogWire.PROTOCOL_VERSION - 1,
                    requestId = "old-request",
                ),
            )
        val oldResponse =
            LogWire.encodeResponse(
                LogResponse(
                    protocolVersion = LogWire.PROTOCOL_VERSION - 1,
                    requestId = "old-request",
                    hostPackage = "host",
                    processName = "host",
                    lines = emptyList(),
                ),
            )

        assertNull(LogWire.decodeRequest(oldRequest))
        assertNull(LogWire.decodeResponse(oldResponse))
        assertNull(LogWire.decodeRequest("""["legacy-raw-log-array"]"""))
        assertNull(LogWire.decodeResponse("{broken"))
    }

    @Test
    fun `response correlation rejects stale request and wrong host`() {
        val response =
            LogResponse(
                requestId = "current-request",
                hostPackage = "com.android.systemui",
                processName = "com.android.systemui",
                lines = emptyList(),
            )

        assertTrue(response.matches("current-request", "com.android.systemui"))
        assertFalse(response.matches("stale-request", "com.android.systemui"))
        assertFalse(response.matches("current-request", "com.android.settings"))
    }
}
