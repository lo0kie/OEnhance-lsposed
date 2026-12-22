package com.lookie.oenhance.contract

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.io.InputStream
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipFile

enum class AppLanguage(
    val code: String,
    val fileName: String,
) {
    ZH_CN("zh-CN", "zh-CN.json"),
}

object I18n {
    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.ZH_CN
        set(value) {
            field = value
            reload()
        }

    @Volatile
    private var strings: Map<String, String> = emptyMap()

    @Volatile
    private var reader: (() -> Map<String, String>)? = null

    @Volatile
    private var changed: (() -> Unit)? = null

    @Volatile
    private var loadedFile: String? = null

    private val loadLock = Any()
    private val loadAttempts = AtomicInteger()

    @Volatile
    private var attemptsFile: String? = null

    init {
        reload()
    }

    fun installUiBridge(
        read: () -> Map<String, String>,
        onChanged: () -> Unit,
    ) {
        reader = read
        changed = onChanged
        ignoreFailure(onChanged)
    }

    fun snapshot(): Map<String, String> = strings

    fun reload() {
        val fileName = currentLanguage.fileName
        if (fileName == loadedFile) return
        synchronized(loadLock) {
            if (fileName == loadedFile) return
            if (fileName != attemptsFile) {
                attemptsFile = fileName
                loadAttempts.set(0)
            }
            if (loadAttempts.get() >= MAX_LOAD_ATTEMPTS) return
            val loaded = DictionaryLoader.read(fileName)
            if (loaded == null) {
                loadAttempts.incrementAndGet()
                return
            }
            loadedFile = fileName
            strings = loaded
            loadAttempts.set(0)
        }
        ignoreFailure { changed?.invoke() }
    }

    operator fun get(key: String): String =
        dict()[key]?.takeIf { it.isNotEmpty() } ?: key

    fun format(
        key: String,
        vararg arguments: Pair<String, String>,
    ): String {
        var result = get(key)
        for ((name, value) in arguments) {
            result = result.replace("{$name}", value)
        }
        return result
    }

    private fun dict(): Map<String, String> {
        reader?.let { return it() }
        if (strings.isEmpty() && loadAttempts.get() < MAX_LOAD_ATTEMPTS) {
            reload()
        }
        return strings
    }

    private const val MAX_LOAD_ATTEMPTS = 3
}

private inline fun ignoreFailure(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {}
}

object DictionaryLoader {
    fun read(fileName: String): Map<String, String>? {
        val content =
            fromClasspath(fileName)
                ?: fromModuleApk(fileName)
                ?: return null
        return parse(content)
    }

    private fun parse(content: String): Map<String, String>? =
        runCatching {
                Json
                    .parseToJsonElement(content)
                    .jsonObject
                    .mapValues { (_, element) ->
                        if (element is JsonPrimitive && element !is JsonNull) {
                            element.content
                        } else {
                            ""
                        }
                    }
            }
            .getOrNull()

    private fun fromClasspath(fileName: String): String? {
        val candidates =
            listOf(
                "locales/$fileName",
                "assets/locales/$fileName",
                "/locales/$fileName",
                "/assets/locales/$fileName",
            )
        for (path in candidates) {
            val stream = openResourceStream(path) ?: continue
            val content =
                runCatching {
                        stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    }
                    .getOrNull()
            if (content != null) return content
        }
        return null
    }

    private fun openResourceStream(path: String): InputStream? =
        runCatching {
                DictionaryLoader::class.java.classLoader?.getResourceAsStream(path)
                    ?: Thread.currentThread().contextClassLoader?.getResourceAsStream(path)
                    ?: DictionaryLoader::class.java.getResourceAsStream("/$path")
                    ?: DictionaryLoader::class.java.getResourceAsStream(path)
            }
            .getOrNull()

    private fun fromModuleApk(fileName: String): String? =
        fromCodeSource(fileName) ?: fromActivityThread(fileName)

    private fun fromCodeSource(fileName: String): String? =
        runCatching {
                val location =
                    DictionaryLoader::class.java.protectionDomain?.codeSource?.location
                        ?: return@runCatching null
                val file = File(location.path)
                if (!file.isFile) return@runCatching null
                readFromApk(file, fileName)
            }
            .getOrNull()

    private fun fromActivityThread(fileName: String): String? =
        runCatching {
                val loader = DictionaryLoader::class.java.classLoader ?: return@runCatching null
                val activityThread =
                    Class.forName("android.app.ActivityThread", false, loader)
                val application =
                    activityThread.getMethod("currentApplication").invoke(null)
                        ?: return@runCatching null
                val packageManager =
                    application.javaClass.getMethod("getPackageManager").invoke(application)
                        ?: return@runCatching null
                val applicationInfo =
                    packageManager.javaClass
                        .getMethod(
                            "getApplicationInfo",
                            String::class.java,
                            Int::class.javaPrimitiveType,
                        )
                        .invoke(packageManager, MODULE_PACKAGE, 0)
                        ?: return@runCatching null
                val sourceDir =
                    applicationInfo.javaClass.getField("sourceDir").get(applicationInfo) as? String
                        ?: return@runCatching null
                readFromApk(File(sourceDir), fileName)
            }
            .getOrNull()

    private fun readFromApk(
        apk: File,
        fileName: String,
    ): String? =
        runCatching {
                ZipFile(apk).use { zip ->
                    val entry = zip.getEntry("assets/locales/$fileName") ?: return@use null
                    zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
            }
            .getOrNull()
}
