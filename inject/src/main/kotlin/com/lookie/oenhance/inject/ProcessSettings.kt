package com.lookie.oenhance.inject

import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences

internal object ProcessSettings {
    private val lock = Any()
    @Volatile private var reader: RemoteSettingsReader? = null

    fun attach(source: YukiHookPreferences): RemoteSettingsReader {
        reader?.let { return it }
        return synchronized(lock) {
            reader ?: RemoteSettingsReader(source).also { reader = it }
        }
    }

    fun dispose() {
        synchronized(lock) {
            reader = null
        }
    }

    fun reloadFromService(): Long? = reader?.forceReloadFromService()?.revision
}
