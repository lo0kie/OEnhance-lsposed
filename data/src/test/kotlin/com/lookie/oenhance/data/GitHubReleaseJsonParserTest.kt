package com.lookie.oenhance.data

import com.lookie.oenhance.domain.LatestReleaseResult
import com.lookie.oenhance.domain.UpdateCheckFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseJsonParserTest {
    @Test
    fun `parses release version build number and apk asset`() {
        val result =
            GitHubReleaseJsonParser.parse(
                """
                {
                  "tag_name": "v0.1.0-build.209",
                  "name": "OEnhance v0.1.0-build.209",
                  "body": "修复问题\n增加功能",
                  "html_url": "https://github.com/lo0kie/OEnhance-lsposed/releases/tag/v0.1.0-build.209",
                  "assets": [
                    {
                      "name": "OEnhance-v0.1.0-build.209.apk",
                      "browser_download_url": "https://github.com/lo0kie/OEnhance-lsposed/releases/download/v0.1.0-build.209/OEnhance-v0.1.0-build.209.apk"
                    }
                  ]
                }
                """.trimIndent(),
            )

        assertTrue(result is LatestReleaseResult.Found)
        result as LatestReleaseResult.Found
        assertEquals("v0.1.0-build.209", result.release.tagName)
        assertEquals("0.1.0-build.209", result.release.versionName)
        assertEquals(209L, result.release.versionCode)
        assertEquals("修复问题\n增加功能", result.release.releaseNotes)
        assertTrue(result.release.downloadUrl?.endsWith(".apk") == true)
    }

    @Test
    fun `treats null body and name as absent`() {
        val result =
            GitHubReleaseJsonParser.parse(
                """
                {
                  "tag_name": "v0.1.0-build.210",
                  "name": null,
                  "body": null,
                  "html_url": "https://github.com/lo0kie/OEnhance-lsposed/releases/tag/v0.1.0-build.210",
                  "assets": []
                }
                """.trimIndent(),
            )

        assertTrue(result is LatestReleaseResult.Found)
        result as LatestReleaseResult.Found
        assertEquals("0.1.0-build.210", result.release.title)
        assertEquals("", result.release.releaseNotes)
        assertEquals(null, result.release.downloadUrl)
    }

    @Test
    fun `rejects release tag without build number`() {
        val result =
            GitHubReleaseJsonParser.parse(
                """
                {
                  "tag_name": "v0.1.0",
                  "html_url": "https://github.com/lo0kie/OEnhance-lsposed/releases/tag/v0.1.0"
                }
                """.trimIndent(),
            )

        assertEquals(
            LatestReleaseResult.Unavailable(UpdateCheckFailure.INVALID_RESPONSE),
            result,
        )
    }
}
