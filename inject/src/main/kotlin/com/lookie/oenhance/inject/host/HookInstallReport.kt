package com.lookie.oenhance.inject.host

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

internal enum class HookInstallOutcome {
    INSTALLED,
    PARTIAL,
    NO_TARGET,
    FAILED,
    UNSUPPORTED,
}

internal data class HookInstallIssue(
    val stage: String,
    val errorType: String,
    val message: String?,
)

internal data class HookInstallReport(
    val featureId: String,
    val adapterId: String,
    val outcome: HookInstallOutcome,
    val targetCount: Int,
    val installedCount: Int,
    val issues: List<HookInstallIssue>,
) {
    fun summary(profile: HostProfile): String =
        "安装报告：feature=$featureId, adapter=$adapterId, " +
            "outcome=$outcome, targets=$targetCount, " +
            "installed=$installedCount, issues=${issues.size}, " +
            "host={${profile.summary()}}" +
            if (issues.isEmpty()) {
                ""
            } else {
                ", lastIssue=${issues.last().stage}:" +
                    issues.last().errorType
            }
}

internal class HookInstallReportCollector(
    private val specification: HookAdapterSpec,
) {
    private val targetCount = AtomicInteger(0)
    private val installedCount = AtomicInteger(0)
    private val issues = CopyOnWriteArrayList<HookInstallIssue>()

    fun targetDiscovered(target: String) {
        targetCount.incrementAndGet()
    }

    fun hookInstalled(target: String) {
        installedCount.incrementAndGet()
    }

    fun failure(
        stage: String,
        error: Throwable?,
    ) {
        issues +=
            HookInstallIssue(
                stage = stage,
                errorType = error?.javaClass?.simpleName ?: "MissingTarget",
                message = error?.message,
            )
    }

    fun finish(): HookInstallReport {
        val targets = targetCount.get()
        val installed = installedCount.get()
        val outcome =
            when {
                issues.isNotEmpty() && installed == 0 ->
                    HookInstallOutcome.FAILED
                issues.isNotEmpty() || installed < targets ->
                    HookInstallOutcome.PARTIAL
                installed == 0 -> HookInstallOutcome.NO_TARGET
                else -> HookInstallOutcome.INSTALLED
            }
        return HookInstallReport(
            featureId = specification.featureId,
            adapterId = specification.adapterId,
            outcome = outcome,
            targetCount = targets,
            installedCount = installed,
            issues = issues.toList(),
        )
    }
}
