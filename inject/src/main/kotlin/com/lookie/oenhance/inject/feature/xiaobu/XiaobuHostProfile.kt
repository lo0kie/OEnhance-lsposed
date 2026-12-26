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
    val sdkVersionMethod: String?,
    val blurParamClass: String,
    val viewRootManagerClass: String,
    val styleWriterClass: String,
    val styleWriterMethod: String,
    val cornerWriterClass: String,
    val cornerWriterMethod: String,
    val outlineClass: String,
    val candidateViewClass: String,
    val candidateTextPaintFields: List<String>,
    val composingViewClass: String,
    val composingTextPaintFields: List<String>,
    val materialMinSdkVersion: Int,
)

internal object XiaobuHostProfiles {
    /** 1.10.23.17-mkt（versionCode 1520023）起样式/圆角写入器被重命名并搬迁。 */
    const val V10_MIN_VERSION_CODE = 1520023L

    val legacy =
        XiaobuHostProfile(
            adapterId = "xiaobu-material-coloros17",
            compatibility =
                HookCompatibility(
                    components =
                        listOf(
                            ComponentVersionRange(
                                packageName = XIAOBU_KEYBOARD_PACKAGE,
                                versionCode = 0L..V10_MIN_VERSION_CODE - 1,
                            ),
                        ),
                ),
            gateClass = "com.oplus.keyboard.base.util.f",
            callerClass = "com.oplus.keyboard.input.manager.v",
            callerMethod = "a",
            sdkClass = "com.oplus.dmp.sdk.d",
            sdkVersionMethod = "v",
            blurParamClass = "com.oplus.graphics.OplusBlurParam",
            viewRootManagerClass = "com.oplus.view.ViewRootManager",
            styleWriterClass = "com.heytap.common.bean.d",
            styleWriterMethod = "i",
            cornerWriterClass = "com.heytap.common.bean.d",
            cornerWriterMethod = "a",
            outlineClass = "com.oplus.keyboard.base.util.v",
            candidateViewClass = "com.oplus.keyboard.input.view.head.y",
            candidateTextPaintFields = listOf("x", "y", "z"),
            composingViewClass = "com.oplus.keyboard.input.view.head.E",
            composingTextPaintFields = listOf("b"),
            materialMinSdkVersion = 40,
        )

    val v10 =
        XiaobuHostProfile(
            adapterId = "xiaobu-material-coloros17-v10",
            compatibility =
                HookCompatibility(
                    components =
                        listOf(
                            ComponentVersionRange(
                                packageName = XIAOBU_KEYBOARD_PACKAGE,
                                versionCode = V10_MIN_VERSION_CODE..Long.MAX_VALUE,
                            ),
                        ),
                ),
            gateClass = "com.oplus.keyboard.base.util.f",
            callerClass = "com.oplus.keyboard.input.manager.v",
            callerMethod = "a",
            sdkClass = "com.oplus.dmp.sdk.d",
            sdkVersionMethod = null,
            blurParamClass = "com.oplus.graphics.OplusBlurParam",
            viewRootManagerClass = "com.oplus.view.ViewRootManager",
            styleWriterClass = "androidx.work.impl.z",
            styleWriterMethod = "h",
            cornerWriterClass = "androidx.work.impl.z",
            cornerWriterMethod = "a",
            outlineClass = "com.oplus.keyboard.base.util.w",
            candidateViewClass = "com.oplus.keyboard.input.view.head.A",
            candidateTextPaintFields = listOf("y", "z", "A"),
            composingViewClass = "com.oplus.keyboard.input.view.head.S",
            composingTextPaintFields = listOf("b"),
            materialMinSdkVersion = 40,
        )

    val all: List<XiaobuHostProfile> = listOf(legacy, v10)
    val current: XiaobuHostProfile = legacy

    fun select(versionCode: Long?): XiaobuHostProfile =
        if (versionCode != null && versionCode >= V10_MIN_VERSION_CODE) v10 else legacy
}
