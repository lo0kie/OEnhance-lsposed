package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.StartupCheck
import com.lookie.oenhance.contract.StartupEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupEnvironmentCheckerTest {
    private val checker = StartupEnvironmentChecker()

    @Test
    fun `supported OnePlus ColorOS device passes every startup check`() {
        val report = checker.check(validEnvironment())

        assertTrue(report.passed)
        assertTrue(report.failedChecks.isEmpty())
    }

    @Test
    fun `runs every check and reports all incompatible requirements`() {
        val report =
            checker.check(
                StartupEnvironment(
                    model = "",
                    brand = "Xiaomi",
                    manufacturer = "OPPO",
                    colorOsVersion = "12.1.0",
                    displayId = "unknown",
                    androidVersion = "12",
                    sdkInt = 32,
                    supportedAbis = listOf("x86_64"),
                ),
            )

        assertFalse(report.passed)
        assertEquals(StartupCheck.entries.toSet(), report.failedChecks.toSet())
    }

    @Test
    fun `parses ColorOS major from display builds and tolerates case`() {
        val report =
            checker.check(
                validEnvironment().copy(
                    brand = " oneplus ",
                    manufacturer = "ONEPLUS",
                    colorOsVersion = "PLK110_17.0.2.301(CN01)",
                    supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                ),
            )

        assertTrue(report.passed)
    }

    private fun validEnvironment(): StartupEnvironment =
        StartupEnvironment(
            model = "PLK110",
            brand = "OnePlus",
            manufacturer = "OnePlus",
            colorOsVersion = "17.0.2.301",
            displayId = "PLK110_17.0.2.301(CN01)",
            androidVersion = "17",
            sdkInt = 37,
            supportedAbis = listOf("arm64-v8a"),
        )
}
