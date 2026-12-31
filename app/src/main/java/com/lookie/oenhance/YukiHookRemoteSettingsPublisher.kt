package com.lookie.oenhance

import android.content.Context
import android.content.Intent
import com.highcapable.yukihookapi.hook.factory.preferences
import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.REMOTE_PREFERENCES_GROUP
import com.lookie.oenhance.contract.SETTINGS_UPDATED_ACTION
import com.lookie.oenhance.contract.SETTINGS_UPDATED_REVISION_EXTRA
import com.lookie.oenhance.contract.ScopeRestartContract
import com.lookie.oenhance.contract.SettingsCodec
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_PACKAGE
import com.lookie.oenhance.domain.SettingsPublisher

class YukiHookRemoteSettingsPublisher(
    context: Context,
) : SettingsPublisher {
    private val appContext = context.applicationContext
    private val preferences: YukiHookPreferences =
        appContext.preferences(REMOTE_PREFERENCES_GROUP)

    override fun publish(settings: EnhancementSettings) {
        OEnhanceLog.d {
            "远程配置发布请求：revision=${settings.revision}, " +
                "corePatch=${settings.corePatchOptions}"
        }
        runCatching<Unit> {
                val encoded = SettingsCodec.encodeForHooks(settings)
                val editor = preferences.edit()
                encoded.booleans.forEach { (key, value) ->
                    editor.putBoolean(key, value)
                }
                encoded.ints.forEach { (key, value) ->
                    editor.putInt(key, value)
                }
                encoded.longs.forEach { (key, value) ->
                    editor.putLong(key, value)
                }
                encoded.strings.forEach { (key, value) ->
                    editor.putString(key, value)
                }
                editor.putInt(
                    SettingsCodec.KEY_WIRE_SCHEMA_VERSION,
                    SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION,
                )
                check(editor.commit()) { "YukiHook 配置提交失败" }
                OEnhanceLog.i(
                    "YukiHook 配置已发布：revision=${settings.revision}",
                )
                val revision = settings.revision
                (ScopeRestartContract.APP_SCOPE_PACKAGES + SYSTEM_FRAMEWORK_PACKAGE).forEach { packageName ->
                    appContext.sendBroadcast(
                        Intent(SETTINGS_UPDATED_ACTION)
                            .setPackage(packageName)
                            .putExtra(SETTINGS_UPDATED_REVISION_EXTRA, revision),
                    )
                }
            }
            .onFailure { OEnhanceLog.w("同步 YukiHook 配置失败", it) }
    }
}
