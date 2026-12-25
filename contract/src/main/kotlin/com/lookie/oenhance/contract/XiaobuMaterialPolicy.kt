package com.lookie.oenhance.contract

object XiaobuMaterialPolicy {
    fun cornerRadiusDp(
        enabled: Boolean,
        smartCornersEnabled: Boolean,
        thirdPartyApp: Boolean,
        previewApp: Boolean,
        searchAction: Boolean,
        sendAction: Boolean,
        multiline: Boolean,
    ): Int {
        if (!enabled || !thirdPartyApp) return -1
        if (!smartCornersEnabled) return -1
        if (previewApp || searchAction) return -1
        if (!sendAction && multiline) return 12
        return 0
    }

    fun withOpacity(
        source: FloatArray,
        opacityPercent: Int,
    ): FloatArray {
        require(source.size == 4) { "材质颜色必须包含四个通道" }
        val result = source.copyOf()
        if (opacityPercent in 0..100) {
            result[3] = opacityPercent / 100f
        }
        return result
    }
}
