package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.OEnhanceLog

data class PublishedRelease(
    val tagName: String,
    val versionName: String,
    val versionCode: Long,
    val title: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val downloadUrl: String?,
)

enum class UpdateCheckFailure {
    NO_RELEASE,
    RATE_LIMITED,
    NETWORK,
    INVALID_RESPONSE,
    UNKNOWN,
}

sealed interface LatestReleaseResult {
    data class Found(val release: PublishedRelease) : LatestReleaseResult

    data class Unavailable(val failure: UpdateCheckFailure) : LatestReleaseResult
}

interface UpdateSource {
    suspend fun fetchLatest(): LatestReleaseResult
}

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersionName: String) : UpdateCheckResult

    data class UpdateAvailable(
        val currentVersionName: String,
        val release: PublishedRelease,
    ) : UpdateCheckResult

    data class Failed(val failure: UpdateCheckFailure) : UpdateCheckResult
}

class CheckForUpdateUseCase(
    private val updateSource: UpdateSource,
    private val currentVersionCode: Long,
    private val currentVersionName: String,
) {
    suspend fun check(): UpdateCheckResult {
        OEnhanceLog.i(
            "开始检查更新：currentVersionName=$currentVersionName, " +
                "currentVersionCode=$currentVersionCode",
        )
        return when (val latest = updateSource.fetchLatest()) {
            is LatestReleaseResult.Unavailable -> {
                OEnhanceLog.w("检查更新失败：${latest.failure.name}")
                UpdateCheckResult.Failed(latest.failure)
            }
            is LatestReleaseResult.Found -> {
                val release = latest.release
                if (release.versionCode > currentVersionCode) {
                    OEnhanceLog.i(
                        "检查更新完成：发现新版本 ${release.versionName} " +
                            "(versionCode=${release.versionCode})",
                    )
                    UpdateCheckResult.UpdateAvailable(
                        currentVersionName = currentVersionName,
                        release = release,
                    )
                } else {
                    OEnhanceLog.i("检查更新完成：当前已是最新版本")
                    UpdateCheckResult.UpToDate(currentVersionName)
                }
            }
        }
    }
}
