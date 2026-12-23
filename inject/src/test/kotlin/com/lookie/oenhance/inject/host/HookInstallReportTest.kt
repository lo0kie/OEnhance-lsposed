package com.lookie.oenhance.inject.host

import org.junit.Assert.assertEquals
import org.junit.Test

class HookInstallReportTest {
    private val specification =
        HookAdapterSpec(
            featureId = "test_feature",
            adapterId = "test-adapter",
        )

    @Test
    fun `all discovered targets installed produces installed outcome`() {
        val collector = HookInstallReportCollector(specification)
        collector.targetDiscovered("one")
        collector.hookInstalled("one")
        collector.targetDiscovered("two")
        collector.hookInstalled("two")

        val report = collector.finish()

        assertEquals(HookInstallOutcome.INSTALLED, report.outcome)
        assertEquals(2, report.targetCount)
        assertEquals(2, report.installedCount)
    }

    @Test
    fun `missing target and failures are distinguished`() {
        val missing = HookInstallReportCollector(specification).finish()
        assertEquals(HookInstallOutcome.NO_TARGET, missing.outcome)

        val failed = HookInstallReportCollector(specification)
        failed.targetDiscovered("one")
        failed.failure("one", IllegalStateException("boom"))
        assertEquals(HookInstallOutcome.FAILED, failed.finish().outcome)

        val partial = HookInstallReportCollector(specification)
        partial.targetDiscovered("one")
        partial.hookInstalled("one")
        partial.targetDiscovered("two")
        assertEquals(HookInstallOutcome.PARTIAL, partial.finish().outcome)
    }
}
