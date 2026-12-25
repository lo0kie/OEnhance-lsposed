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
    private val namespace: YukiHookDataChannel.Namespace =
        context.applicationContext.dataChannel(SYSTEM_UI_PACKAGE)
    private val mutableSlots = MutableStateFlow<Set<String>>(emptySet())

    override val slots: StateFlow<Set<String>> = mutableSlots

    init {
        namespace.with {
            wait<String>(StatusBarVisibleIconsWire.RESPONSE_KEY) { raw ->
                runCatching {
                        val decoded = StatusBarVisibleIconsWire.decode(raw)
                        if (decoded != mutableSlots.value) {
                            mutableSlots.value = decoded
                            OEnhanceLog.i(
                                "状态栏当前显示图标已更新：count=${decoded.size}",
                            )
                        }
                    }
                    .onFailure { error ->
                        OEnhanceLog.w("状态栏可见图标数据解析失败", error)
                    }
            }
        }
    }

    fun refresh() {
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
}
