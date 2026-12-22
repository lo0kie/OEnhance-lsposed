package com.lookie.oenhance.inject

import java.lang.reflect.Field
import java.lang.reflect.Method
import com.lookie.oenhance.contract.OEnhanceLog

internal object HostReflection {
    fun findMethod(
        type: Class<*>,
        name: String,
        parameterCount: Int? = null,
        predicate: ((Method) -> Boolean)? = null,
    ): Method? {
        var current: Class<*>? = type
        while (current != null && current != Any::class.java) {
            val method =
                runCatching { current.declaredMethods.toList() }
                    .getOrDefault(emptyList())
                    .firstOrNull { candidate ->
                        candidate.name == name &&
                            (parameterCount == null || candidate.parameterTypes.size == parameterCount) &&
                            (predicate == null || predicate(candidate))
                    }
            if (method != null) {
                OEnhanceLog.d { "找到宿主方法：${type.simpleName}#$name" }
                runCatching { method.isAccessible = true }.fold({}, {})
                return method
            }
            current = current.superclass
        }
        OEnhanceLog.d { "未找到宿主方法：${type.simpleName}#$name" }
        return null
    }

    fun findField(type: Class<*>, name: String): Field? {
        var current: Class<*>? = type
        while (current != null && current != Any::class.java) {
            val field = runCatching { current.getDeclaredField(name) }.getOrNull()
            if (field != null) {
                OEnhanceLog.d { "找到宿主字段：${type.simpleName}#$name" }
                runCatching { field.isAccessible = true }.fold({}, {})
                return field
            }
            current = current.superclass
        }
        OEnhanceLog.d { "未找到宿主字段：${type.simpleName}#$name" }
        return null
    }

    fun readField(instance: Any, name: String): Any? =
        runCatching { findField(instance.javaClass, name)?.get(instance) }.getOrNull()

    fun writeField(instance: Any, name: String, value: Any?): Boolean =
        runCatching {
                val field = findField(instance.javaClass, name) ?: return false
                field.set(instance, value)
                true
            }
            .getOrDefault(false)

    fun invoke(instance: Any, method: Method, vararg args: Any?): Any? {
        method.isAccessible = true
        return method.invoke(instance, *args)
    }
}
