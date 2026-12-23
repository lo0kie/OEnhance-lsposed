package com.lookie.oenhance.inject.feature.xiaobu

import com.lookie.oenhance.contract.XIAOBU_KEYBOARD_PACKAGE
import com.lookie.oenhance.inject.host.ComponentVersionRange
import com.lookie.oenhance.inject.host.HookCompatibility

internal data class XiaobuHostProfile(
    val adapterId: String,
    val compatibility: HookCompatibility,
    val gateClass: String,
    val callerClass: String,
    val callerMethod: String,
    val sdkClass: String,
    val blurParamClass: String,
    val viewRootManagerClass: String,
    val styleWriterClass: String,
    val cornerWriterClass: String,
    val outlineClass: String,
    val materialMinSdkVersion: Int,
)

internal object XiaobuHostProfiles {
    val current =
        XiaobuHostProfile(
            adapterId = "xiaobu-material-coloros17",
            compatibility =
                HookCompatibility(
                    components =
                        listOf(
                            ComponentVersionRange(
                                packageName = XIAOBU_KEYBOARD_PACKAGE,
                            ),
                        ),
                ),
            gateClass = "com.oplus.keyboard.base.util.f",
            callerClass = "com.oplus.keyboard.input.manager.v",
            callerMethod = "a",
            sdkClass = "com.oplus.dmp.sdk.d",
            blurParamClass = "com.oplus.graphics.OplusBlurParam",
            viewRootManagerClass = "com.oplus.view.ViewRootManager",
            styleWriterClass = "com.heytap.common.bean.d",
            cornerWriterClass = "com.heytap.common.bean.d",
            outlineClass = "com.oplus.keyboard.base.util.v",
            materialMinSdkVersion = 40,
        )
}
