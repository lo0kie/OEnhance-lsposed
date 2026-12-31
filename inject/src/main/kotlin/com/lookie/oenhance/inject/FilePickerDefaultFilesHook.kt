package com.lookie.oenhance.inject

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class FilePickerDefaultFilesHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.FILE_PICKER_DEFAULT_FILES)
    private val failureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val pickerFragmentClass =
            runCatching { hostLoader.loadClass(PICKER_FRAGMENT_CLASS) }
                .onFailure {
                    OEnhanceLog.w("未找到 ColorOS 文件选择器宿主类，保留原生默认页", it)
                }
                .getOrNull()
                ?: return
        val mainFragmentClass = resolveMainFragmentClass(pickerFragmentClass)
        if (mainFragmentClass == null) {
            OEnhanceLog.w("未找到 ColorOS 文件选择器主页面类，保留原生默认页")
            return
        }
        val initMethod = findInitMethod(mainFragmentClass)
        if (initMethod == null) {
            OEnhanceLog.w("未找到 ColorOS 文件选择器主页面初始化方法，保留原生默认页")
            return
        }
        val tabField =
            HostReflection.findField(mainFragmentClass, MAIN_TAB_FIELD)
                ?.takeIf { it.type == Int::class.javaPrimitiveType }
        val setTabMethod = findSetTabMethod(mainFragmentClass)
        if (tabField == null && setTabMethod == null) {
            OEnhanceLog.w("未找到 ColorOS 文件选择器默认页字段，保留原生默认页")
            return
        }
        hookMethod(initMethod).intercept { param ->
            val target = param.instanceOrNull<Any>()
            val shouldDefaultToFiles =
                target != null &&
                    param.args.getOrNull(0) == null &&
                    isTwoTabAction(activityOf(target)?.intent?.action) &&
                    isEnabled()
            val writeBeforeOriginal = shouldDefaultToFiles && tabField != null
            if (writeBeforeOriginal) {
                runCatching { tabField.setInt(target, FILES_TAB_POSITION) }
                    .onSuccess {
                        OEnhanceLog.i("ColorOS 文件选择器已默认切换到「文件」页")
                    }
                    .onFailure { error ->
                        logFailure("写入文件选择器默认页失败，保留原生默认页", error)
                    }
            }
            val original = param.callOriginal()
            if (shouldDefaultToFiles && !writeBeforeOriginal && setTabMethod != null) {
                runCatching { HostReflection.invoke(target, setTabMethod, FILES_TAB_POSITION) }
                    .onSuccess {
                        OEnhanceLog.i("ColorOS 文件选择器已默认切换到「文件」页")
                    }
                    .onFailure { error ->
                        logFailure("切换文件选择器默认页失败，保留原生默认页", error)
                    }
            }
            original
        }
        OEnhanceLog.i("ColorOS 文件选择器默认文件页 Hook 安装完成")
    }

    private fun resolveMainFragmentClass(pickerFragmentClass: Class<*>): Class<*>? {
        HostReflection.findField(pickerFragmentClass, MAIN_FRAGMENT_FIELD)
            ?.type
            ?.let { return it }
        return runCatching { hostLoader.loadClass(FALLBACK_MAIN_FRAGMENT_CLASS) }.getOrNull()
    }

    private fun findInitMethod(mainFragmentClass: Class<*>): Method? {
        HostReflection.findMethod(
            mainFragmentClass,
            INIT_METHOD_NAME,
            parameterCount = 1,
        ) { method ->
            method.returnType == Void.TYPE &&
                method.parameterTypes[0] == Bundle::class.java
        }?.let { return it }
        return runCatching { mainFragmentClass.declaredMethods.toList() }
            .getOrDefault(emptyList())
            .firstOrNull { method ->
                method.name != "onSaveInstanceState" &&
                    method.returnType == Void.TYPE &&
                    method.parameterTypes.size == 1 &&
                    method.parameterTypes[0] == Bundle::class.java
            }
            ?.also { runCatching { it.isAccessible = true }.fold({}, {}) }
    }

    private fun findSetTabMethod(mainFragmentClass: Class<*>): Method? =
        HostReflection.findMethod(
            mainFragmentClass,
            SET_TAB_METHOD,
            parameterCount = 1,
        ) { method ->
            method.returnType == Void.TYPE &&
                method.parameterTypes[0] == Int::class.javaPrimitiveType
        }

    private fun activityOf(fragment: Any): Activity? =
        runCatching {
            HostReflection.findMethod(fragment.javaClass, "getActivity", parameterCount = 0)
                ?.let { method -> HostReflection.invoke(fragment, method) as? Activity }
        }.getOrNull()

    private fun isTwoTabAction(action: String?): Boolean =
        action == Intent.ACTION_OPEN_DOCUMENT || action == Intent.ACTION_GET_CONTENT

    private fun isEnabled(): Boolean =
        try {
            session.isEffective(EnhancementFeature.FILE_PICKER_DEFAULT_FILES)
        } catch (error: Throwable) {
            logFailure("读取文件选择器默认文件页开关失败，保留原生默认页", error)
            false
        }

    private fun logFailure(message: String, error: Throwable) {
        if (failureLogged.compareAndSet(false, true)) {
            OEnhanceLog.w(message, error)
        }
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("ColorOS 文件选择器已恢复原生默认页")
    }

    private companion object {
        const val PICKER_FRAGMENT_CLASS = "com.oplus.filemanager.picker.PickerFragment"
        const val MAIN_FRAGMENT_FIELD = "mPickerMainFragment"
        const val FALLBACK_MAIN_FRAGMENT_CLASS = "db5"
        const val INIT_METHOD_NAME = "v1"
        const val MAIN_TAB_FIELD = "m"
        const val SET_TAB_METHOD = "Z1"
        const val FILES_TAB_POSITION = 1
    }
}
