package com.lookie.oenhance.inject

import java.lang.reflect.Method

internal fun isSplashWindowBackgroundColorMethod(method: Method): Boolean =
    method.name == ColorOsTargets.SYSTEM_UI_SET_WINDOW_BG_COLOR &&
        method.parameterCount == 1 &&
        method.parameterTypes[0] == Int::class.javaPrimitiveType
