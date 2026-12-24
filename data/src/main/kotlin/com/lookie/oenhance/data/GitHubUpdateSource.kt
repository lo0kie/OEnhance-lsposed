package com.lookie.oenhance.data

import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.domain.LatestReleaseResult
import com.lookie.oenhance.domain.PublishedRelease
import com.lookie.oenhance.domain.UpdateCheckFailure
import com.lookie.oenhance.domain.UpdateSource
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class GitHubUpdateSource(
    private val endpoint: String = DEFAULT_RELEASE_ENDPOINT,
    private val connectTimeoutMillis: Int = DEFAULT_TIMEOUT_MILLIS,
    private val readTimeoutMillis: Int = DEFAULT_TIMEOUT_MILLIS,
) : UpdateSource {
    override suspend fun fetchLatest(): LatestReleaseResult =
        try {
            withContext(Dispatchers.IO) {
                fetchLatestBlocking()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: IOException) {
            OEnhanceLog.w("检查更新网络请求失败", error)
            LatestReleaseResult.Unavailable(UpdateCheckFailure.NETWORK)
        } catch (error: SerializationException) {
            OEnhanceLog.w("解析 GitHub Release 响应失败", error)
            LatestReleaseResult.Unavailable(UpdateCheckFailure.INVALID_RESPONSE)
        } catch (error: IllegalArgumentException) {
            OEnhanceLog.w("GitHub Release 响应格式无效", error)
            LatestReleaseResult.Unavailable(UpdateCheckFailure.INVALID_RESPONSE)
        } catch (error: Throwable) {
            OEnhanceLog.w("检查更新发生未知错误", error)
            LatestReleaseResult.Unavailable(UpdateCheckFailure.UNKNOWN)
        }

    private fun fetchLatestBlocking(): LatestReleaseResult {
        OEnhanceLog.i("请求 GitHub 最新 Release：$endpoint")
        val connection =
            (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMillis
                readTimeout = readTimeoutMillis
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", USER_AGENT)
            }
        return try {
            val status = connection.responseCode
            when {
                status == HttpURLConnection.HTTP_NOT_FOUND -> {
                    OEnhanceLog.w("GitHub 仓库尚未发布 Release")
                    LatestReleaseResult.Unavailable(UpdateCheckFailure.NO_RELEASE)
                }
                status == HttpURLConnection.HTTP_FORBIDDEN ||
                    status == HTTP_TOO_MANY_REQUESTS -> {
                    OEnhanceLog.w("GitHub Release 请求被限流：HTTP $status")
                    LatestReleaseResult.Unavailable(UpdateCheckFailure.RATE_LIMITED)
                }
                status !in HTTP_OK..HTTP_OK_MAX -> {
                    OEnhanceLog.w("GitHub Release 请求失败：HTTP $status")
                    LatestReleaseResult.Unavailable(UpdateCheckFailure.NETWORK)
                }
                else -> {
                    val body =
                        connection.inputStream
                            .bufferedReader(Charsets.UTF_8)
                            .use { reader -> reader.readText() }
                    val result = GitHubReleaseJsonParser.parse(body)
                    when (result) {
                        is LatestReleaseResult.Found ->
                            OEnhanceLog.i(
                                "读取到最新 Release：${result.release.versionName} " +
                                    "(versionCode=${result.release.versionCode})",
                            )
                        is LatestReleaseResult.Unavailable ->
                            OEnhanceLog.w("最新 Release 数据无效：${result.failure.name}")
                    }
                    result
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val DEFAULT_RELEASE_ENDPOINT =
            "https://api.github.com/repos/lo0kie/OEnhance-lsposed/releases/latest"
        const val DEFAULT_TIMEOUT_MILLIS = 10_000
        const val USER_AGENT = "OEnhance-UpdateChecker"
        const val HTTP_OK = 200
        const val HTTP_OK_MAX = 299
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}

internal object GitHubReleaseJsonParser {
    private val tagPattern = Regex("""^v?(.+)-build\.([1-9][0-9]*)$""")

    fun parse(payload: String): LatestReleaseResult {
        val root =
            try {
                Json.parseToJsonElement(payload) as? JsonObject
            } catch (_: SerializationException) {
                null
            } ?: return invalid()

        val tagName = root.string("tag_name")?.takeIf { it.isNotBlank() } ?: return invalid()
        val match = tagPattern.matchEntire(tagName) ?: return invalid()
        val versionName = tagName.removePrefix("v")
        val versionCode =
            match.groupValues[2].toLongOrNull()?.takeIf { it > 0L } ?: return invalid()
        val releaseUrl =
            root.string("html_url")?.takeIf { it.isNotBlank() } ?: return invalid()
        val title =
            root.string("name")
                ?.takeIf { it.isNotBlank() }
                ?: tagName.removePrefix("v")
        val assets =
            (root["assets"] as? JsonArray)
                ?.mapNotNull { element -> element as? JsonObject }
                .orEmpty()
        val apkUrl =
            assets
                .firstNotNullOfOrNull { asset ->
                    val name = asset.string("name") ?: return@firstNotNullOfOrNull null
                    if (!name.endsWith(".apk", ignoreCase = true)) {
                        return@firstNotNullOfOrNull null
                    }
                    asset.string("browser_download_url")?.takeIf { it.isNotBlank() }
                }
        return LatestReleaseResult.Found(
            PublishedRelease(
                tagName = tagName,
                versionName = versionName,
                versionCode = versionCode,
                title = title,
                releaseNotes = root.string("body").orEmpty(),
                releaseUrl = releaseUrl,
                downloadUrl = apkUrl,
            ),
        )
    }

    private fun invalid(): LatestReleaseResult.Unavailable =
        LatestReleaseResult.Unavailable(UpdateCheckFailure.INVALID_RESPONSE)

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
}
