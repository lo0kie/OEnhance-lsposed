package com.lookie.oenhance.inject

import android.content.Context
import android.provider.Settings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SETTINGS_PACKAGE

internal class SettingsClockSecondsHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.STATUS_BAR_SECONDS)
    private val feature = com.lookie.oenhance.contract.EnhancementFeature.STATUS_BAR_SECONDS
    private var persistentIndex: Int = -1

    override fun onHookHost() {
        val controllerClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.SETTINGS_CLOCK_CONTROLLER)
                }
                .onFailure { OEnhanceLog.e("未找到设置时间显示控制器", it) }
                .getOrNull()
                ?: return
        val getItems =
            HostReflection.findMethod(
                controllerClass,
                ColorOsTargets.GET_ITEMS,
                parameterCount = 0,
            )
        val getCheckedItem =
            HostReflection.findMethod(
                controllerClass,
                ColorOsTargets.GET_CHECKED_ITEM,
                parameterCount = 0,
            )
        val onMenuSelection =
            HostReflection.findMethod(
                controllerClass,
                ColorOsTargets.ON_MENU_SELECTION,
                parameterCount = 2,
            ) { method ->
                method.parameterTypes.getOrNull(1) == Int::class.javaPrimitiveType
            }
        if (getItems == null || getCheckedItem == null || onMenuSelection == null) {
            OEnhanceLog.w(
                "设置时间显示 Hook 入口不完整，跳过安装：getItems=${getItems != null}, " +
                    "getCheckedItem=${getCheckedItem != null}, " +
                    "onMenuSelection=${onMenuSelection != null}",
            )
            return
        }

        hookMethod(getItems).intercept { param ->
            val result = param.callOriginal()
            if (!session.isEffective(feature)) return@intercept result
            runCatching {
                    val index = appendPersistentItem(result)
                    if (index != null) persistentIndex = index
                    OEnhanceLog.d { "已追加持续显示秒选项" }
                }
                .onFailure { OEnhanceLog.w("追加「${clockSecondsKeepTitle(hostApplication)}」失败", it) }
            result
        }

        hookMethod(getCheckedItem).intercept { param ->
            if (!session.isEffective(feature)) return@intercept param.callOriginal()
            val mode =
                runCatching {
                        val controllerContext = resolveContext(param.instanceOrNull<Any>(), null)
                            ?: return@runCatching null
                        Settings.Secure.getInt(
                            controllerContext.contentResolver,
                            ColorOsTargets.CLOCK_SECONDS_MODE,
                            ColorOsTargets.CLOCK_MODE_OFF,
                        )
                    }
                    .getOrNull()
            if (mode == ColorOsTargets.CLOCK_MODE_PERSISTENT) {
                OEnhanceLog.d { "设置页报告持续显示秒已选中" }
                if (persistentIndex >= 0) persistentIndex else param.callOriginal()
            } else {
                param.callOriginal()
            }
        }

        hookMethod(onMenuSelection).intercept { param ->
            val selection = param.args.getOrNull(1) as? Int
            if (
                !session.isEffective(feature) ||
                    persistentIndex < 0 ||
                    selection != persistentIndex
            ) {
                return@intercept param.callOriginal()
            }
            OEnhanceLog.i("用户在设置页选择持续显示秒")
            val controller = param.instanceOrNull<Any>() ?: error("未找到时间设置控制器")
            val preference = param.args.getOrNull(0)
            val handled =
                runCatching {
                        val controllerContext = resolveContext(controller, preference)
                            ?: error("无法获取设置上下文")
                        applyPersistentMode(controllerContext)
                        runCatching {
                                if (preference != null) {
                                    val setAssignment =
                                        HostReflection.findMethod(
                                            preference.javaClass,
                                            ColorOsTargets.SET_ASSIGNMENT,
                                            parameterCount = 1,
                                        ) { method ->
                                            method.parameterTypes[0].isAssignableFrom(
                                                String::class.java,
                                            )
                                        } ?: error("未找到 setAssignment")
                                    HostReflection.invoke(
                                        preference,
                                        setAssignment,
                                        clockSecondsKeepTitle(hostApplication),
                                    )
                                }
                                val updateParent =
                                    HostReflection.findMethod(
                                        controller.javaClass,
                                        ColorOsTargets.UPDATE_PARENT_PREFERENCE,
                                        parameterCount = 0,
                                    ) ?: error("未找到 updateParentPreference")
                                HostReflection.invoke(controller, updateParent)
                            }
                            .onFailure {
                                OEnhanceLog.w(
                                    "更新「${clockSecondsKeepTitle(hostApplication)}」菜单显示失败，模式已写入",
                                    it,
                                )
                            }
                        true
                    }
                    .onFailure {
                        OEnhanceLog.e("写入「${clockSecondsKeepTitle(hostApplication)}」失败，回退原生逻辑", it)
                    }
                    .getOrDefault(false)
            if (handled) true else param.callOriginal()
        }
        OEnhanceLog.i("设置时间显示 Hook 安装完成")
    }

    override fun restoreNativeState() {
        restoreClockSecondsNativeState(hostApplication)
    }

    private fun appendPersistentItem(result: Any?): Int? {
        if (result == null) {
            OEnhanceLog.w("设置时间菜单返回 null，无法追加持续显示秒")
            return null
        }
        @Suppress("UNCHECKED_CAST")
        val items = result as? MutableList<Any?> ?: run {
            OEnhanceLog.w("设置时间菜单不是可变列表，无法追加持续显示秒")
            return null
        }
        if (items.isEmpty()) {
            OEnhanceLog.w("设置时间菜单为空，无法追加持续显示秒")
            return null
        }
        val title = clockSecondsKeepTitle(hostApplication)
        val existingIndex =
            items.indexOfFirst { item ->
                item != null &&
                    HostReflection.readField(item, ColorOsTargets.STATUS_ICON_TITLE_FIELD) == title
            }
        if (existingIndex >= 0) {
            OEnhanceLog.d { "持续显示秒选项已存在，跳过重复追加" }
            return existingIndex
        }
        val template = items.lastOrNull() ?: return null
        val dialogItem =
            HostReflection.readField(template, ColorOsTargets.STATUS_ICON_DIALOG_ITEM_FIELD)
                ?: run {
                    OEnhanceLog.w("设置时间菜单模板缺少 dialog item，无法追加持续显示秒")
                    return null
                }
        val constructor =
            template.javaClass.declaredConstructors.firstOrNull { candidate ->
                candidate.parameterTypes.size == 2 &&
                    candidate.parameterTypes[0] == String::class.java &&
                    candidate.parameterTypes[1].isInstance(dialogItem)
            } ?: run {
                OEnhanceLog.w("设置时间菜单模板没有合适的构造器，无法追加持续显示秒")
                return null
            }
        constructor.isAccessible = true
        items.add(constructor.newInstance(title, dialogItem))
        return items.lastIndex
    }

    private fun resolveContext(controller: Any?, preference: Any?): Context? {
        if (controller != null) {
            (HostReflection.readField(controller, ColorOsTargets.CONTEXT_FIELD) as? Context)?.let {
                return it
            }
        }
        if (preference != null) {
            val getContext =
                HostReflection.findMethod(
                    preference.javaClass,
                    ColorOsTargets.GET_CONTEXT,
                    parameterCount = 0,
                )
            if (getContext != null) {
                (HostReflection.invoke(preference, getContext) as? Context)?.let { return it }
            }
        }
        return null
    }

    private fun clockSecondsKeepTitle(context: Context?): String =
        context?.getString(R.string.settings_clock_seconds_keep_title) ?: "时分秒 (保持)"

    private fun applyPersistentMode(context: Context) {
        val resolver = context.contentResolver
        Settings.Secure.putInt(
            resolver,
            ColorOsTargets.CLOCK_SECONDS_MODE,
            ColorOsTargets.CLOCK_MODE_PERSISTENT,
        )
        Settings.Secure.putLong(
            resolver,
            ColorOsTargets.CLOCK_SECONDS_DEADLINE,
            ColorOsTargets.CLOCK_PERSISTENT_DEADLINE,
        )
        Settings.Secure.putInt(resolver, ColorOsTargets.CLOCK_SECONDS_LEGACY, 1)
        OEnhanceLog.i("持续显示秒模式已写入 Settings.Secure")
    }
}
