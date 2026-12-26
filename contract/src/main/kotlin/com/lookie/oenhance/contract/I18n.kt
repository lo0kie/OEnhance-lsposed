package com.lookie.oenhance.contract

enum class AppLanguage(
    val code: String,
) {
    ZH_CN("zh-CN"),
}

object I18n {
    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.ZH_CN
        set(value) {
            field = value
            reload()
        }

    @Volatile
    private var reader: (() -> Map<String, String>)? = null

    @Volatile
    private var changed: (() -> Unit)? = null

    fun installUiBridge(
        read: () -> Map<String, String>,
        onChanged: () -> Unit,
    ) {
        reader = read
        changed = onChanged
        ignoreFailure(onChanged)
    }

    fun snapshot(): Map<String, String> = reader?.invoke() ?: emptyMap()

    fun reload() {
        ignoreFailure { changed?.invoke() }
    }

    operator fun get(key: String): String =
        reader?.invoke()?.get(key)?.takeIf { it.isNotEmpty() } ?: key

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
}

private inline fun ignoreFailure(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {}
}
