package com.lookie.oenhance.inject

import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

internal data class MethodParameterSlot(
    val index: Int,
    val type: Class<*>,
    val firstString: Boolean,
)

internal object MethodParameterLayouts {
    private val layouts = ConcurrentHashMap<Method, Array<MethodParameterSlot>>()

    fun get(method: Method): Array<MethodParameterSlot> =
        layouts.computeIfAbsent(method) { target ->
            val types = target.parameterTypes
            val firstString = types.indexOfFirst { type -> type == String::class.java }
            Array(types.size) { index ->
                MethodParameterSlot(
                    index = index,
                    type = types[index],
                    firstString = index == firstString,
                )
            }
        }
}
