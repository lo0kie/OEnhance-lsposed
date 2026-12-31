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
        collector.targetDiscovered()
        collector.hookInstalled()
        collector.targetDiscovered()
        collector.hookInstalled()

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
        failed.targetDiscovered()
        failed.failure("one", IllegalStateException("boom"))
        assertEquals(HookInstallOutcome.FAILED, failed.finish().outcome)

        val partial = HookInstallReportCollector(specification)
        partial.targetDiscovered()
        partial.hookInstalled()
        partial.targetDiscovered()
        assertEquals(HookInstallOutcome.PARTIAL, partial.finish().outcome)
    }
}
