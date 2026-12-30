package com.lookie.oenhance

import android.content.Context
import com.highcapable.yukihookapi.hook.factory.dataChannel
import com.highcapable.yukihookapi.hook.xposed.channel.YukiHookDataChannel
import com.highcapable.yukihookapi.hook.xposed.channel.data.ChannelData
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.contract.StatusBarVisibleIconsWire
import com.lookie.oenhance.domain.StatusBarVisibleIconsSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class YukiHookStatusBarVisibleIconsClient(
    context: Context,
) : StatusBarVisibleIconsSource {
    private val applicationContext = context.applicationContext
    private val mutableSlots = MutableStateFlow<Set<String>>(emptySet())
    private val registrationLock = Any()

    @Volatile
    private var registeredNamespace: YukiHookDataChannel.Namespace? = null
    private var pendingRefresh = false

    override val slots: StateFlow<Set<String>> = mutableSlots

    fun initialize() {
        val namespace =
            registeredNamespace ?: synchronized(registrationLock) {
                registeredNamespace ?: registerNamespace()
            }
        val shouldRefresh =
            synchronized(registrationLock) {
                if (pendingRefresh) {
                    pendingRefresh = false
                    true
                } else {
                    false
                }
            }
        if (shouldRefresh) {
            sendRefresh(namespace)
        }
    }

    fun refresh() {
        val namespace =
            synchronized(registrationLock) {
                val current = registeredNamespace
                if (current == null) {
                    pendingRefresh = true
                    null
                } else {
                    current
                }
            }
        if (namespace != null) {
            sendRefresh(namespace)
        }
    }

    private fun registerNamespace(): YukiHookDataChannel.Namespace {
        val created = applicationContext.dataChannel(SYSTEM_UI_PACKAGE)
        created.with {
            wait<String>(StatusBarVisibleIconsWire.RESPONSE_KEY) { raw ->
                handleResponse(raw)
            }
        }
        registeredNamespace = created
        return created
    }

    private fun sendRefresh(namespace: YukiHookDataChannel.Namespace) {
        runCatching {
                namespace.put(
                    ChannelData(
                        StatusBarVisibleIconsWire.ACTION_REQUEST,
                        "",
                    ),
                )
            }
            .onFailure { error ->
                OEnhanceLog.w("请求状态栏当前显示图标失败", error)
            }
    }

    private fun handleResponse(raw: String) {
        runCatching {
                val decoded = StatusBarVisibleIconsWire.decode(raw)
                if (decoded != mutableSlots.value) {
                    mutableSlots.value = decoded
                }
            }
            .onFailure { error ->
                OEnhanceLog.w("状态栏可见图标数据解析失败", error)
            }
    }
}
