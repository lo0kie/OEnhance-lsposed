package com.lookie.oenhance.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun `newer release is reported as available`() =
        runBlocking {
            val release = release(versionCode = 209L, versionName = "0.1.0-build.209")
            val result =
                CheckForUpdateUseCase(
                    updateSource = source(LatestReleaseResult.Found(release)),
                    currentVersionCode = 208L,
                    currentVersionName = "0.1.0-build.208",
                ).check()

            assertTrue(result is UpdateCheckResult.UpdateAvailable)
            result as UpdateCheckResult.UpdateAvailable
            assertEquals("0.1.0-build.208", result.currentVersionName)
            assertEquals(release, result.release)
        }

    @Test
    fun `same or older release is up to date`() =
        runBlocking {
            val result =
                CheckForUpdateUseCase(
                    updateSource =
                        source(
                            LatestReleaseResult.Found(
                                release(versionCode = 208L, versionName = "0.1.0-build.208"),
                            ),
                        ),
                    currentVersionCode = 208L,
                    currentVersionName = "0.1.0-build.208",
                ).check()

            assertEquals(
                UpdateCheckResult.UpToDate("0.1.0-build.208"),
                result,
            )
        }

    @Test
    fun `source failure is propagated`() =
        runBlocking {
            val result =
                CheckForUpdateUseCase(
                    updateSource =
                        source(
                            LatestReleaseResult.Unavailable(UpdateCheckFailure.RATE_LIMITED),
                        ),
                    currentVersionCode = 208L,
                    currentVersionName = "0.1.0-build.208",
                ).check()

            assertEquals(
                UpdateCheckResult.Failed(UpdateCheckFailure.RATE_LIMITED),
                result,
            )
        }

    private fun source(result: LatestReleaseResult): UpdateSource =
        object : UpdateSource {
            override suspend fun fetchLatest(): LatestReleaseResult = result
        }

    private fun release(
        versionCode: Long,
        versionName: String,
    ): PublishedRelease =
        PublishedRelease(
            tagName = "v$versionName",
            versionName = versionName,
            versionCode = versionCode,
            title = "OEnhance $versionName",
            releaseNotes = "更新说明",
            releaseUrl = "https://github.com/lo0kie/OEnhance-lsposed/releases/tag/v$versionName",
            downloadUrl = null,
        )
}
