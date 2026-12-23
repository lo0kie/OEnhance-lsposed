package com.lookie.oenhance

import android.content.Context
import com.highcapable.yukihookapi.hook.factory.preferences
import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.REMOTE_PREFERENCES_GROUP
import com.lookie.oenhance.contract.SettingsCodec
import com.lookie.oenhance.domain.SettingsPublisher

class YukiHookRemoteSettingsPublisher(
    context: Context,
) : SettingsPublisher {
    private val preferences: YukiHookPreferences =
        context.applicationContext.preferences(REMOTE_PREFERENCES_GROUP)

    override fun publish(settings: EnhancementSettings) {
        OEnhanceLog.d {
            "远程配置发布请求：revision=${settings.revision}, " +
                "corePatch=${settings.corePatchOptions}"
        }
        runCatching {
                val encoded = SettingsCodec.encodeForHooks(settings)
                preferences.edit {
                    encoded.booleans.forEach { (key, value) ->
                        putBoolean(key, value)
                    }
                    encoded.ints.forEach { (key, value) ->
                        putInt(key, value)
                    }
                    encoded.longs.forEach { (key, value) ->
                        putLong(key, value)
                    }
                    encoded.strings.forEach { (key, value) ->
                        putString(key, value)
                    }
                    putInt(
                        SettingsCodec.KEY_WIRE_SCHEMA_VERSION,
                        SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION,
                    )
                }
                OEnhanceLog.i(
                    "YukiHook 配置已发布：revision=${settings.revision}",
                )
            }
            .onFailure { OEnhanceLog.w("同步 YukiHook 配置失败", it) }
    }
}
