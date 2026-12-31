package com.lookie.oenhance.contract

fun normalizeUiScalePercent(value: Int): Int =
    normalizePercent(
        value = value,
        min = UI_SCALE_MIN_PERCENT,
        max = UI_SCALE_MAX_PERCENT,
        step = UI_SCALE_STEP_PERCENT,
    )

fun normalizeFontSizePercent(value: Int): Int =
    normalizePercent(
        value = value,
        min = FONT_SIZE_MIN_PERCENT,
        max = FONT_SIZE_MAX_PERCENT,
        step = FONT_SIZE_STEP_PERCENT,
    )

fun normalizeXiaobuStyleOpacityPercent(value: Int): Int =
    if (value in XIAOBU_STYLE_OPACITY_MIN_PERCENT..XIAOBU_STYLE_OPACITY_MAX_PERCENT) {
        normalizePercent(
            value = value,
            min = XIAOBU_STYLE_OPACITY_MIN_PERCENT,
            max = XIAOBU_STYLE_OPACITY_MAX_PERCENT,
            step = XIAOBU_STYLE_OPACITY_STEP_PERCENT,
        )
    } else {
        XIAOBU_STYLE_VALUE_FOLLOW_NATIVE
    }

fun normalizeXiaobuStyleBlurRadiusPx(value: Int): Int =
    if (value in XIAOBU_STYLE_BLUR_MIN_PX..XIAOBU_STYLE_BLUR_MAX_PX) {
        normalizePercent(
            value = value,
            min = XIAOBU_STYLE_BLUR_MIN_PX,
            max = XIAOBU_STYLE_BLUR_MAX_PX,
            step = XIAOBU_STYLE_BLUR_STEP_PX,
        )
    } else {
        XIAOBU_STYLE_VALUE_FOLLOW_NATIVE
    }

fun normalizeXiaobuFontWeight(value: Int): Int =
    normalizePercent(
        value = value,
        min = XIAOBU_FONT_WEIGHT_MIN,
        max = XIAOBU_FONT_WEIGHT_MAX,
        step = XIAOBU_FONT_WEIGHT_STEP,
    )

fun normalizeNetworkSpeedRefreshIntervalMs(value: Int): Int =
    normalizePercent(
        value = value,
        min = NETWORK_SPEED_REFRESH_INTERVAL_MIN_MS,
        max = NETWORK_SPEED_REFRESH_INTERVAL_MAX_MS,
        step = NETWORK_SPEED_REFRESH_INTERVAL_STEP_MS,
    )

fun normalizeFluidCloudAutoHideSeconds(value: Int): Int =
    normalizePercent(
        value = value,
        min = FLUID_CLOUD_AUTO_HIDE_SECONDS_MIN,
        max = FLUID_CLOUD_AUTO_HIDE_SECONDS_MAX,
        step = FLUID_CLOUD_AUTO_HIDE_SECONDS_STEP,
    )

private fun normalizePercent(
    value: Int,
    min: Int,
    max: Int,
    step: Int,
): Int {
    val clamped = value.coerceIn(min, max)
    val offset = clamped - min
    return (min + ((offset + step / 2) / step) * step).coerceIn(min, max)
}
